package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import com.crossthreads.bible.di.AppContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class CrossThreadsAccount(
    val id: String,
    val handle: String,
    val displayName: String,
    val email: String?,
    val inviteCode: String,
    val tier: String,
    val emailVerified: Boolean = false,
    val lastSyncAt: Long = 0L,
    val lastSyncDevice: String = ""
)

data class FriendRecord(
    val friendshipId: String,
    val userId: String,
    val handle: String,
    val displayName: String,
    val inviteCode: String,
    val status: String
)

data class FriendsSnapshot(
    val accepted: List<FriendRecord> = emptyList(),
    val incoming: List<FriendRecord> = emptyList(),
    val outgoing: List<FriendRecord> = emptyList()
)

data class VerseInboxItem(
    val id: String,
    val senderId: String,
    val senderHandle: String,
    val senderDisplayName: String,
    val bookId: String,
    val bookName: String,
    val chapter: Int,
    val verseNumber: Int,
    val verseText: String,
    val note: String,
    val shareType: String,
    val prayedCount: Int,
    val isRead: Boolean,
    val createdAt: Long
)

/**
 * Pure JVM-testable input validator for optional CrossThreads accounts and invite codes.
 */
object AccountValidation {
    private val HANDLE_REGEX = Regex("""^[a-z0-9_]{3,20}$""")
    private val INVITE_CODE_REGEX = Regex("""^CT-[A-Z0-9]{4}$""")
    private val EMAIL_REGEX = Regex("""^[^\s@]+@[^\s@]+\.[^\s@]{2,}$""")

    fun normalizeHandle(raw: String): String =
        raw.trim().removePrefix("@").lowercase(Locale.US)

    fun isValidHandle(raw: String): Boolean =
        HANDLE_REGEX.matches(normalizeHandle(raw))

    fun isValidDisplayName(raw: String): Boolean {
        val len = raw.trim().length
        return len in 1..32
    }

    fun isValidPassphrase(raw: String): Boolean =
        raw.length >= 6

    fun isValidInviteCode(raw: String): Boolean =
        INVITE_CODE_REGEX.matches(raw.trim().uppercase(Locale.US))

    fun isValidEmail(raw: String): Boolean =
        EMAIL_REGEX.matches(raw.trim().lowercase(Locale.US))

    fun isValidSixDigitCode(raw: String): Boolean =
        raw.filter { it.isDigit() }.length == 6
}

/**
 * Manages optional CrossThreads accounts, Cloudflare D1 cloud study sync,
 * accepted friends, private verse/prayer inbox, and Google Play compliant
 * block/report/delete-account flows. 100% optional — offline study works without signing in.
 */
class AccountSyncRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        const val SYNC_BASE_URL = "https://sync.crossthreads.app"
        private const val PREFS_NAME = "crossthreads_account_prefs"
        private const val KEY_TOKEN = "session_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_HANDLE = "user_handle"
        private const val KEY_DISPLAY_NAME = "user_display_name"
        private const val KEY_EMAIL = "user_email"
        private const val KEY_EMAIL_VERIFIED = "user_email_verified"
        private const val KEY_INVITE_CODE = "user_invite_code"
        private const val KEY_TIER = "user_tier"
        private const val KEY_LAST_SYNC_AT = "last_sync_at"
        private const val KEY_LAST_SYNC_DEVICE = "last_sync_device"
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 20_000
    }

    private val _currentAccount = MutableStateFlow(loadStoredAccount())
    val currentAccount: StateFlow<CrossThreadsAccount?> = _currentAccount.asStateFlow()

    private val _badgeCount = MutableStateFlow(0)
    val badgeCount: StateFlow<Int> = _badgeCount.asStateFlow()

    val isSignedIn: Boolean
        get() = _currentAccount.value != null && !prefs.getString(KEY_TOKEN, null).isNullOrBlank()

    private fun loadStoredAccount(): CrossThreadsAccount? {
        val token = prefs.getString(KEY_TOKEN, null)
        val id = prefs.getString(KEY_USER_ID, null)
        val handle = prefs.getString(KEY_HANDLE, null)
        val displayName = prefs.getString(KEY_DISPLAY_NAME, null)
        val inviteCode = prefs.getString(KEY_INVITE_CODE, null)
        if (token.isNullOrBlank() || id.isNullOrBlank() || handle.isNullOrBlank() || displayName.isNullOrBlank() || inviteCode.isNullOrBlank()) {
            return null
        }
        return CrossThreadsAccount(
            id = id,
            handle = handle,
            displayName = displayName,
            email = prefs.getString(KEY_EMAIL, null),
            inviteCode = inviteCode,
            tier = prefs.getString(KEY_TIER, "free") ?: "free",
            emailVerified = prefs.getBoolean(KEY_EMAIL_VERIFIED, false),
            lastSyncAt = prefs.getLong(KEY_LAST_SYNC_AT, 0L),
            lastSyncDevice = prefs.getString(KEY_LAST_SYNC_DEVICE, "") ?: ""
        )
    }

    private fun saveSession(token: String?, userObj: JSONObject, lastSyncAt: Long, lastSyncDevice: String) {
        val editor = prefs.edit()
        if (!token.isNullOrBlank()) {
            editor.putString(KEY_TOKEN, token)
        }
        val account = CrossThreadsAccount(
            id = userObj.getString("id"),
            handle = userObj.getString("handle"),
            displayName = userObj.getString("displayName"),
            email = if (userObj.isNull("email")) null else userObj.optString("email", "").ifBlank { null },
            inviteCode = userObj.getString("inviteCode"),
            tier = userObj.optString("tier", "free"),
            emailVerified = userObj.optBoolean("emailVerified", false),
            lastSyncAt = lastSyncAt,
            lastSyncDevice = lastSyncDevice
        )
        editor.putString(KEY_USER_ID, account.id)
            .putString(KEY_HANDLE, account.handle)
            .putString(KEY_DISPLAY_NAME, account.displayName)
            .putString(KEY_EMAIL, account.email)
            .putBoolean(KEY_EMAIL_VERIFIED, account.emailVerified)
            .putString(KEY_INVITE_CODE, account.inviteCode)
            .putString(KEY_TIER, account.tier)
            .putLong(KEY_LAST_SYNC_AT, lastSyncAt)
            .putString(KEY_LAST_SYNC_DEVICE, lastSyncDevice)
            .apply()
        _currentAccount.value = account
    }

    private fun clearLocalSession() {
        prefs.edit().clear().apply()
        _currentAccount.value = null
        _badgeCount.value = 0
    }

    private suspend fun apiRequest(
        path: String,
        method: String = "GET",
        body: JSONObject? = null,
        requireAuth: Boolean = true
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val token = prefs.getString(KEY_TOKEN, null)
        if (requireAuth && token.isNullOrBlank()) {
            return@withContext Result.failure(Exception("Please sign in to continue."))
        }

        var conn: HttpURLConnection? = null
        try {
            val url = URL("$SYNC_BASE_URL$path")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "CrossThreads-Android")
                if (!token.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
            }

            if (body != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body.toString())
                }
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } } ?: "{}"
            val json = try {
                JSONObject(raw)
            } catch (_: Exception) {
                JSONObject().put("error", "Unexpected server response ($code).")
            }

            if (code in 200..299) {
                Result.success(json)
            } else {
                if (code == 401 && requireAuth) {
                    clearLocalSession()
                }
                Result.failure(Exception(json.optString("error", "Request failed ($code).")))
            }
        } catch (_: Exception) {
            Result.failure(Exception("Unable to reach CrossThreads Cloud. Check your connection and try again."))
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun register(
        handle: String,
        displayName: String,
        passphrase: String,
        email: String? = null
    ): Result<CrossThreadsAccount> {
        val normHandle = AccountValidation.normalizeHandle(handle)
        if (!AccountValidation.isValidHandle(normHandle)) {
            return Result.failure(Exception("Handle must be 3–20 lowercase letters, numbers, or underscores."))
        }
        if (!AccountValidation.isValidDisplayName(displayName)) {
            return Result.failure(Exception("Please enter a display name (up to 32 characters)."))
        }
        if (!AccountValidation.isValidPassphrase(passphrase)) {
            return Result.failure(Exception("Passphrase must be at least 6 characters."))
        }

        val payload = JSONObject().apply {
            put("handle", normHandle)
            put("displayName", displayName.trim())
            put("passphrase", passphrase)
            if (!email.isNullOrBlank()) put("email", email.trim())
        }

        return apiRequest("/auth/register", "POST", payload, requireAuth = false).map { res ->
            saveSession(
                token = res.getString("token"),
                userObj = res.getJSONObject("user"),
                lastSyncAt = res.optLong("lastSyncAt", 0L),
                lastSyncDevice = res.optString("lastSyncDevice", "")
            )
            _badgeCount.value = 0
            _currentAccount.value!!
        }
    }

    suspend fun login(handle: String, passphrase: String): Result<CrossThreadsAccount> {
        val normHandle = AccountValidation.normalizeHandle(handle)
        if (!AccountValidation.isValidHandle(normHandle) || passphrase.isBlank()) {
            return Result.failure(Exception("Enter your @handle and passphrase."))
        }
        val payload = JSONObject().apply {
            put("handle", normHandle)
            put("passphrase", passphrase)
        }
        return apiRequest("/auth/login", "POST", payload, requireAuth = false).map { res ->
            saveSession(
                token = res.getString("token"),
                userObj = res.getJSONObject("user"),
                lastSyncAt = res.optLong("lastSyncAt", 0L),
                lastSyncDevice = res.optString("lastSyncDevice", "")
            )
            _badgeCount.value = res.optInt("unreadInboxCount", 0) + res.optInt("pendingRequestsCount", 0)
            _currentAccount.value!!
        }
    }

    suspend fun refreshProfile(): Result<CrossThreadsAccount> {
        if (!isSignedIn) return Result.failure(Exception("Not signed in."))
        return apiRequest("/me", "GET").map { res ->
            saveSession(
                token = null,
                userObj = res.getJSONObject("user"),
                lastSyncAt = res.optLong("lastSyncAt", 0L),
                lastSyncDevice = res.optString("lastSyncDevice", "")
            )
            _badgeCount.value = res.optInt("unreadInboxCount", 0) + res.optInt("pendingRequestsCount", 0)
            _currentAccount.value!!
        }
    }

    suspend fun logout() {
        if (isSignedIn) {
            apiRequest("/auth/logout", "POST")
        }
        clearLocalSession()
    }

    suspend fun deleteAccount(): Result<Unit> {
        return apiRequest("/account", "DELETE").map {
            clearLocalSession()
        }
    }

    suspend fun sendVerificationCode(email: String? = null): Result<String> {
        val cleanEmail = email?.trim()?.lowercase(Locale.US)?.ifBlank { null }
        if (cleanEmail != null && !AccountValidation.isValidEmail(cleanEmail)) {
            return Result.failure(Exception("Please enter a valid email address."))
        }
        val body = JSONObject().apply {
            if (cleanEmail != null) put("email", cleanEmail)
        }
        return apiRequest("/auth/email/send-code", "POST", body).map { res ->
            val sentTo = res.optString("email", cleanEmail ?: _currentAccount.value?.email.orEmpty())
            if (sentTo.isNotBlank()) {
                val prev = _currentAccount.value
                if (prev != null && !prev.email.equals(sentTo, ignoreCase = true)) {
                    prefs.edit()
                        .putString(KEY_EMAIL, sentTo)
                        .putBoolean(KEY_EMAIL_VERIFIED, false)
                        .apply()
                    _currentAccount.value = prev.copy(email = sentTo, emailVerified = false)
                }
            }
            sentTo
        }
    }

    suspend fun verifyEmailCode(code: String): Result<CrossThreadsAccount> {
        val digits = code.filter { it.isDigit() }
        if (!AccountValidation.isValidSixDigitCode(digits)) {
            return Result.failure(Exception("Enter the 6-digit code from your email."))
        }
        return apiRequest("/auth/email/verify", "POST", JSONObject().put("code", digits)).map { res ->
            val prev = _currentAccount.value
            saveSession(
                token = null,
                userObj = res.getJSONObject("user"),
                lastSyncAt = prev?.lastSyncAt ?: 0L,
                lastSyncDevice = prev?.lastSyncDevice.orEmpty()
            )
            _currentAccount.value!!
        }
    }

    suspend fun requestPassphraseReset(identifier: String): Result<String> {
        val clean = identifier.trim()
        if (clean.isBlank()) {
            return Result.failure(Exception("Enter your @handle or recovery email."))
        }
        return apiRequest(
            path = "/auth/forgot-passphrase",
            method = "POST",
            body = JSONObject().put("identifier", clean),
            requireAuth = false
        ).map { res ->
            res.optString("message", "If a matching recovery email exists, a 6-digit code was sent.")
        }
    }

    suspend fun resetPassphrase(
        identifier: String,
        code: String,
        newPassphrase: String
    ): Result<CrossThreadsAccount> {
        val clean = identifier.trim()
        val digits = code.filter { it.isDigit() }
        if (clean.isBlank()) {
            return Result.failure(Exception("Enter your @handle or recovery email."))
        }
        if (!AccountValidation.isValidSixDigitCode(digits)) {
            return Result.failure(Exception("Enter the 6-digit code from your email."))
        }
        if (!AccountValidation.isValidPassphrase(newPassphrase)) {
            return Result.failure(Exception("New passphrase must be at least 6 characters."))
        }
        val body = JSONObject().apply {
            put("identifier", clean)
            put("code", digits)
            put("newPassphrase", newPassphrase)
        }
        return apiRequest("/auth/reset-passphrase", "POST", body, requireAuth = false).map { res ->
            saveSession(
                token = res.getString("token"),
                userObj = res.getJSONObject("user"),
                lastSyncAt = res.optLong("lastSyncAt", 0L),
                lastSyncDevice = res.optString("lastSyncDevice", "")
            )
            _badgeCount.value = res.optInt("unreadInboxCount", 0) + res.optInt("pendingRequestsCount", 0)
            _currentAccount.value!!
        }
    }

    suspend fun uploadStudyBackup(container: AppContainer): Result<BackupSummary> {
        val (encodedJson, summary) = StudyBackupManager.buildBackupJson(container)
        val deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android Device" }
        val payload = JSONObject().apply {
            put("payloadJson", encodedJson)
            put("deviceLabel", deviceLabel)
        }
        return apiRequest("/sync/backup", "PUT", payload).map { res ->
            val updatedAt = res.optLong("updatedAt", System.currentTimeMillis())
            prefs.edit()
                .putLong(KEY_LAST_SYNC_AT, updatedAt)
                .putString(KEY_LAST_SYNC_DEVICE, deviceLabel)
                .apply()
            _currentAccount.value = _currentAccount.value?.copy(
                lastSyncAt = updatedAt,
                lastSyncDevice = deviceLabel
            )
            container.cloudSyncRepository.clearPendingSync()
            summary
        }
    }

    suspend fun restoreStudyBackup(container: AppContainer): Result<BackupSummary> {
        return apiRequest("/sync/backup", "GET").mapCatching { res ->
            if (!res.optBoolean("exists", false)) {
                throw Exception("No cloud backup saved yet. Tap Sync Up to Cloud first!")
            }
            val payloadJson = res.optString("payloadJson", "")
            if (payloadJson.isBlank()) {
                throw Exception("Cloud backup is empty.")
            }
            val summary = StudyBackupManager.applyBackupJson(payloadJson, container)
            val updatedAt = res.optLong("updatedAt", 0L)
            val deviceLabel = res.optString("deviceLabel", "")
            prefs.edit()
                .putLong(KEY_LAST_SYNC_AT, updatedAt)
                .putString(KEY_LAST_SYNC_DEVICE, deviceLabel)
                .apply()
            _currentAccount.value = _currentAccount.value?.copy(
                lastSyncAt = updatedAt,
                lastSyncDevice = deviceLabel
            )
            summary
        }
    }

    suspend fun fetchFriends(): Result<FriendsSnapshot> {
        return apiRequest("/friends", "GET").map { res ->
            fun parseList(key: String): List<FriendRecord> {
                val arr = res.optJSONArray(key) ?: JSONArray()
                return buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            FriendRecord(
                                friendshipId = obj.getString("friendshipId"),
                                userId = obj.getString("userId"),
                                handle = obj.getString("handle"),
                                displayName = obj.getString("displayName"),
                                inviteCode = obj.getString("inviteCode"),
                                status = obj.getString("status")
                            )
                        )
                    }
                }
            }
            FriendsSnapshot(
                accepted = parseList("accepted"),
                incoming = parseList("incoming"),
                outgoing = parseList("outgoing")
            )
        }
    }

    suspend fun sendFriendRequest(target: String): Result<FriendRecord> {
        return apiRequest("/friends/request", "POST", JSONObject().put("target", target.trim())).map { res ->
            val obj = res.getJSONObject("friendship")
            FriendRecord(
                friendshipId = obj.getString("friendshipId"),
                userId = obj.getString("userId"),
                handle = obj.getString("handle"),
                displayName = obj.getString("displayName"),
                inviteCode = obj.getString("inviteCode"),
                status = obj.getString("status")
            )
        }
    }

    suspend fun respondToFriend(friendshipId: String, action: String): Result<Unit> {
        val body = JSONObject().apply {
            put("friendshipId", friendshipId)
            put("action", action)
        }
        return apiRequest("/friends/respond", "POST", body).map { }
    }

    suspend fun blockUser(targetUserId: String): Result<Unit> {
        return apiRequest("/friends/block", "POST", JSONObject().put("targetUserId", targetUserId)).map { }
    }

    suspend fun reportUser(targetUserId: String, reason: String): Result<Unit> {
        val body = JSONObject().apply {
            put("targetUserId", targetUserId)
            put("reason", reason.trim().ifBlank { "Inappropriate content" })
        }
        return apiRequest("/friends/report", "POST", body).map { }
    }

    suspend fun fetchInbox(): Result<List<VerseInboxItem>> {
        return apiRequest("/inbox", "GET").map { res ->
            val arr = res.optJSONArray("items") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        VerseInboxItem(
                            id = obj.getString("id"),
                            senderId = obj.getString("senderId"),
                            senderHandle = obj.getString("senderHandle"),
                            senderDisplayName = obj.getString("senderDisplayName"),
                            bookId = obj.getString("bookId"),
                            bookName = obj.getString("bookName"),
                            chapter = obj.getInt("chapter"),
                            verseNumber = obj.getInt("verseNumber"),
                            verseText = obj.getString("verseText"),
                            note = obj.optString("note", ""),
                            shareType = obj.optString("shareType", "VERSE"),
                            prayedCount = obj.optInt("prayedCount", 0),
                            isRead = obj.optBoolean("isRead", false),
                            createdAt = obj.optLong("createdAt", 0L)
                        )
                    )
                }
            }
        }
    }

    suspend fun sendVerseToFriend(
        recipientUserId: String,
        bookId: String,
        bookName: String,
        chapter: Int,
        verseNumber: Int,
        verseText: String,
        note: String,
        shareType: String = "VERSE"
    ): Result<Unit> {
        val body = JSONObject().apply {
            put("recipientUserId", recipientUserId)
            put("bookId", bookId)
            put("bookName", bookName)
            put("chapter", chapter)
            put("verseNumber", verseNumber)
            put("verseText", verseText)
            put("note", note.trim())
            put("shareType", shareType)
        }
        return apiRequest("/inbox/send", "POST", body).map { }
    }

    suspend fun prayForShare(shareId: String): Result<Unit> {
        return apiRequest("/inbox/pray", "POST", JSONObject().put("shareId", shareId)).map { }
    }

    suspend fun markShareRead(shareId: String): Result<Unit> {
        return apiRequest("/inbox/read", "POST", JSONObject().put("shareId", shareId)).map { }
    }
}
