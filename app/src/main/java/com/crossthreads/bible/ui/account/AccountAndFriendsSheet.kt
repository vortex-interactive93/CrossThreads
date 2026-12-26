package com.crossthreads.bible.ui.account

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.repository.AccountValidation
import com.crossthreads.bible.data.repository.FriendRecord
import com.crossthreads.bible.data.repository.FriendsSnapshot
import com.crossthreads.bible.data.repository.VerseInboxItem
import com.crossthreads.bible.di.rememberAppContainer
import com.crossthreads.bible.ui.common.rememberIsWideStudySpread
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.UiFontFamily
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatEpoch(ms: Long): String {
    if (ms <= 0L) return "Not synced yet"
    return SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US).format(Date(ms))
}

/**
 * Non-bouncing Scriptorium Dialog Sheet for optional CrossThreads Accounts,
 * Cloudflare D1 Cloud Study Sync, Friends, Verse/Prayer Inbox, and
 * Google Play compliant Block / Report / Delete Account controls.
 */
@Composable
fun AccountAndFriendsSheet(
    initialTab: Int = 0, // 0 = Account & Sync, 1 = Friends, 2 = Inbox
    onNavigateToVerse: (String, Int, Int) -> Unit = { _, _, _ -> },
    onOpenScriptoriumPlus: () -> Unit = {},
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val appContainer = rememberAppContainer()
    val accountRepo = appContainer.accountSyncRepository
    val billingRepo = appContainer.billingRepository
    val scope = rememberCoroutineScope()
    val isWideSpread = rememberIsWideStudySpread()

    val account by accountRepo.currentAccount.collectAsState()
    val currentTier by billingRepo.entitlementTier.collectAsState()

    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var isCreateMode by remember { mutableStateOf(true) }
    var handleInput by remember { mutableStateOf("") }
    var displayNameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var passphraseInput by remember { mutableStateOf("") }
    var showPassphrase by remember { mutableStateOf(false) }

    var isBusy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var friendsSnapshot by remember { mutableStateOf(FriendsSnapshot()) }
    var inboxItems by remember { mutableStateOf<List<VerseInboxItem>>(emptyList()) }
    var friendSearchInput by remember { mutableStateOf("") }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pendingReportFriend by remember { mutableStateOf<FriendRecord?>(null) }
    var pendingBlockFriend by remember { mutableStateOf<FriendRecord?>(null) }

    var verifyCodeInput by remember { mutableStateOf("") }
    var addRecoveryEmailInput by remember { mutableStateOf("") }
    var showForgotDialog by remember { mutableStateOf(false) }
    var forgotStep by remember { mutableIntStateOf(0) } // 0 = enter handle/email, 1 = enter 6-digit code + new passphrase
    var forgotIdentifier by remember { mutableStateOf("") }
    var forgotCode by remember { mutableStateOf("") }
    var forgotNewPassphrase by remember { mutableStateOf("") }
    var forgotFeedback by remember { mutableStateOf<String?>(null) }
    var forgotBusy by remember { mutableStateOf(false) }

    suspend fun reloadSocialData() {
        if (!accountRepo.isSignedIn) return
        accountRepo.refreshProfile()
        accountRepo.fetchFriends().onSuccess { friendsSnapshot = it }
        accountRepo.fetchInbox().onSuccess { inboxItems = it }
    }

    fun submitAuthForm() {
        if (isBusy) return
        isBusy = true
        errorMessage = null
        statusMessage = null
        scope.launch {
            val result = if (isCreateMode) {
                accountRepo.register(handleInput, displayNameInput, passphraseInput, emailInput)
            } else {
                accountRepo.login(handleInput, passphraseInput)
            }
            isBusy = false
            result.onSuccess { acct ->
                passphraseInput = ""
                statusMessage = if (isCreateMode && !acct.email.isNullOrBlank() && !acct.emailVerified) {
                    "Welcome, ${acct.displayName}! We emailed a 6-digit verification code to ${acct.email}."
                } else {
                    "Welcome, ${acct.displayName}! Your invite code is ${acct.inviteCode}."
                }
                reloadSocialData()
            }.onFailure { err ->
                errorMessage = err.message
            }
        }
    }

    LaunchedEffect(account?.id) {
        if (account != null) {
            reloadSocialData()
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.60f))
                .clickable { onDismissRequest() }
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.30f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(
                        if (isWideSpread) {
                            Modifier.widthIn(max = 640.dp).fillMaxWidth().fillMaxHeight(0.90f)
                        } else {
                            Modifier.fillMaxWidth().fillMaxHeight(0.92f)
                        }
                    )
                    .clickable(enabled = false) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(AntiqueGold.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (account == null) "Account & Cloud Sync" else account!!.displayName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (account == null) {
                                        "Optional · Offline reading always works without signing in"
                                    } else {
                                        "@${account!!.handle} · ${account!!.inviteCode}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AntiqueGold
                                )
                            }
                        }

                        IconButton(onClick = onDismissRequest) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    if (account != null) {
                        val unreadCount = inboxItems.count { !it.isRead }
                        val pendingCount = friendsSnapshot.incoming.size
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val tabs = listOf(
                                Triple(0, "Sync", Icons.Default.CloudUpload),
                                Triple(1, if (pendingCount > 0) "Friends ($pendingCount)" else "Friends", Icons.Default.People),
                                Triple(2, if (unreadCount > 0) "Inbox ($unreadCount)" else "Inbox", Icons.Default.Inbox)
                            )
                            tabs.forEach { (idx, label, icon) ->
                                val isSelected = activeTab == idx
                                Surface(
                                    onClick = {
                                        activeTab = idx
                                        statusMessage = null
                                        errorMessage = null
                                        scope.launch { reloadSocialData() }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = AntiqueGold.copy(alpha = 0.22f))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        statusMessage?.let { msg ->
                            item(key = "acct_status_banner") {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AntiqueGold.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                                }
                            }
                        }

                        errorMessage?.let { err ->
                            item(key = "acct_error_banner") {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFE06C65).copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color(0xFFE06C65).copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(err, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                                }
                            }
                        }

                        if (account == null) {
                            item(key = "acct_signed_out_intro") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = AntiqueGold.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Create an optional account to back up bookmarks, notes, prayers & reading plans to the cloud and share verses privately with friends.",
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }

                            item(key = "acct_auth_mode_toggle") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(true to "Create Account", false to "Sign In").forEach { (create, title) ->
                                        val sel = isCreateMode == create
                                        Surface(
                                            onClick = {
                                                isCreateMode = create
                                                errorMessage = null
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (sel) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(1.dp, if (sel) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (sel) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "acct_auth_form") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = handleInput,
                                        onValueChange = { handleInput = it },
                                        label = { Text("Handle (e.g. thomas)") },
                                        prefix = { Text("@", color = AntiqueGold) },
                                        supportingText = if (isCreateMode) {
                                            {
                                                Text(
                                                    text = "3–20 lowercase letters, numbers, or _",
                                                    color = if (handleInput.isNotBlank() && AccountValidation.isValidHandle(handleInput)) {
                                                        AntiqueGold
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Ascii,
                                            autoCorrectEnabled = false,
                                            imeAction = ImeAction.Next
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AntiqueGold),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (isCreateMode) {
                                        OutlinedTextField(
                                            value = displayNameInput,
                                            onValueChange = { displayNameInput = it },
                                            label = { Text("Display Name") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(
                                                imeAction = ImeAction.Next
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AntiqueGold),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        OutlinedTextField(
                                            value = emailInput,
                                            onValueChange = { emailInput = it },
                                            label = { Text("Email (optional)") },
                                            supportingText = {
                                                Text("Optional · We'll email a 6-digit code to verify for recovery")
                                            },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Email,
                                                autoCorrectEnabled = false,
                                                imeAction = ImeAction.Next
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AntiqueGold),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    OutlinedTextField(
                                        value = passphraseInput,
                                        onValueChange = { passphraseInput = it },
                                        label = { Text("Passphrase (6+ characters)") },
                                        visualTransformation = if (showPassphrase) {
                                            VisualTransformation.None
                                        } else {
                                            PasswordVisualTransformation()
                                        },
                                        trailingIcon = {
                                            IconButton(onClick = { showPassphrase = !showPassphrase }) {
                                                Icon(
                                                    imageVector = if (showPassphrase) {
                                                        Icons.Default.VisibilityOff
                                                    } else {
                                                        Icons.Default.Visibility
                                                    },
                                                    contentDescription = if (showPassphrase) {
                                                        "Hide passphrase"
                                                    } else {
                                                        "Show passphrase"
                                                    },
                                                    tint = if (showPassphrase) {
                                                        AntiqueGold
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                            }
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            autoCorrectEnabled = false,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = { submitAuthForm() }
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AntiqueGold),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Button(
                                        onClick = { submitAuthForm() },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AntiqueGold,
                                            contentColor = Color(0xFF121212)
                                        ),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(
                                                color = Color(0xFF121212),
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Text(
                                                text = if (isCreateMode) "Create Free Account" else "Sign In",
                                                fontFamily = UiFontFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    if (!isCreateMode) {
                                        Box(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            TextButton(
                                                onClick = {
                                                    forgotIdentifier = handleInput.trim()
                                                    forgotCode = ""
                                                    forgotNewPassphrase = ""
                                                    forgotFeedback = null
                                                    forgotStep = 0
                                                    showForgotDialog = true
                                                }
                                            ) {
                                                Text(
                                                    text = "Forgot passphrase?",
                                                    color = AntiqueGold,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "acct_plus_shortcut_signed_out") {
                                MembershipShortcutCard(
                                    tierLabel = currentTier.displayLabel,
                                    onClick = {
                                        onDismissRequest()
                                        onOpenScriptoriumPlus()
                                    }
                                )
                            }
                        } else {
                            when (activeTab) {
                                0 -> {
                                    val acct = account!!
                                    item(key = "acct_profile_card") {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = AntiqueGold.copy(alpha = 0.08f),
                                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.42f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column {
                                                        Text(
                                                            text = "YOUR INVITE CODE",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            letterSpacing = 1.sp,
                                                            color = AntiqueGold
                                                        )
                                                        Text(
                                                            text = acct.inviteCode,
                                                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = UiFontFamily),
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        IconButton(
                                                            onClick = {
                                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                                cm.setPrimaryClip(ClipData.newPlainText("CrossThreads Invite", acct.inviteCode))
                                                                statusMessage = "Copied ${acct.inviteCode}!"
                                                            }
                                                        ) {
                                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy invite code", tint = AntiqueGold)
                                                        }
                                                        IconButton(
                                                            onClick = {
                                                                val share = Intent(Intent.ACTION_SEND).apply {
                                                                    type = "text/plain"
                                                                    putExtra(
                                                                        Intent.EXTRA_TEXT,
                                                                        "Add me on CrossThreads Bible! My handle is @${acct.handle} or invite code ${acct.inviteCode}."
                                                                    )
                                                                }
                                                                context.startActivity(Intent.createChooser(share, "Share Invite Code"))
                                                            }
                                                        ) {
                                                            Icon(Icons.Default.Share, contentDescription = "Share invite code", tint = AntiqueGold)
                                                        }
                                                    }
                                                }
                                                if (acct.email != null && acct.emailVerified) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(Icons.Default.MarkEmailRead, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(16.dp))
                                                        Text(
                                                            text = "Verified · ${acct.email}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                                if (billingRepo.isFoundingReader2026) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(Icons.Default.Verified, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(16.dp))
                                                        Text(
                                                            text = "Founding Reader · 2026",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = AntiqueGold
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "Last cloud sync: ${formatEpoch(acct.lastSyncAt)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    if (!acct.emailVerified) {
                                        item(key = "acct_email_verification_card") {
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.48f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.MarkEmailRead,
                                                            contentDescription = null,
                                                            tint = AntiqueGold,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Text(
                                                            text = if (acct.email.isNullOrBlank()) {
                                                                "Add a Recovery Email (Optional)"
                                                            } else {
                                                                "Verify Your Email"
                                                            },
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }

                                                    if (acct.email.isNullOrBlank()) {
                                                        Text(
                                                            text = "Verify an email so you can reset your passphrase anytime if you switch devices.",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        OutlinedTextField(
                                                            value = addRecoveryEmailInput,
                                                            onValueChange = { addRecoveryEmailInput = it },
                                                            label = { Text("Email address") },
                                                            singleLine = true,
                                                            keyboardOptions = KeyboardOptions(
                                                                keyboardType = KeyboardType.Email,
                                                                autoCorrectEnabled = false,
                                                                imeAction = ImeAction.Done
                                                            ),
                                                            shape = RoundedCornerShape(12.dp),
                                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AntiqueGold),
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                        Button(
                                                            onClick = {
                                                                isBusy = true
                                                                errorMessage = null
                                                                statusMessage = null
                                                                scope.launch {
                                                                    val res = accountRepo.sendVerificationCode(addRecoveryEmailInput)
                                                                    isBusy = false
                                                                    res.onSuccess { sentTo ->
                                                                        statusMessage = "Sent a 6-digit verification code to $sentTo!"
                                                                    }.onFailure { err -> errorMessage = err.message }
                                                                }
                                                            },
                                                            enabled = !isBusy && AccountValidation.isValidEmail(addRecoveryEmailInput),
                                                            shape = RoundedCornerShape(12.dp),
                                                            colors = ButtonDefaults.buttonColors(
                                                                containerColor = AntiqueGold,
                                                                contentColor = Color(0xFF121212)
                                                            ),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Text("Send 6-Digit Code", fontWeight = FontWeight.Bold)
                                                        }
                                                    } else {
                                                        Text(
                                                            text = "Enter the 6-digit code sent to ${acct.email} (expires in 15 min).",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        OutlinedTextField(
                                                            value = verifyCodeInput,
                                                            onValueChange = { raw ->
                                                                verifyCodeInput = raw.filter { it.isDigit() }.take(6)
                                                            },
                                                            label = { Text("6-digit verification code") },
                                                            singleLine = true,
                                                            keyboardOptions = KeyboardOptions(
                                                                keyboardType = KeyboardType.Number,
                                                                autoCorrectEnabled = false,
                                                                imeAction = ImeAction.Done
                                                            ),
                                                            shape = RoundedCornerShape(12.dp),
                                                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AntiqueGold),
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Button(
                                                                onClick = {
                                                                    isBusy = true
                                                                    errorMessage = null
                                                                    statusMessage = null
                                                                    scope.launch {
                                                                        val res = accountRepo.verifyEmailCode(verifyCodeInput)
                                                                        isBusy = false
                                                                        res.onSuccess {
                                                                            verifyCodeInput = ""
                                                                            statusMessage = "Email verified! Recovery is now active."
                                                                        }.onFailure { err -> errorMessage = err.message }
                                                                    }
                                                                },
                                                                enabled = !isBusy && AccountValidation.isValidSixDigitCode(verifyCodeInput),
                                                                shape = RoundedCornerShape(12.dp),
                                                                colors = ButtonDefaults.buttonColors(
                                                                    containerColor = AntiqueGold,
                                                                    contentColor = Color(0xFF121212)
                                                                ),
                                                                modifier = Modifier.weight(1f)
                                                            ) {
                                                                Text("Verify Code", fontWeight = FontWeight.Bold)
                                                            }
                                                            OutlinedButton(
                                                                onClick = {
                                                                    isBusy = true
                                                                    errorMessage = null
                                                                    statusMessage = null
                                                                    scope.launch {
                                                                        val res = accountRepo.sendVerificationCode()
                                                                        isBusy = false
                                                                        res.onSuccess { sentTo ->
                                                                            statusMessage = "Fresh 6-digit code sent to $sentTo!"
                                                                        }.onFailure { err -> errorMessage = err.message }
                                                                    }
                                                                },
                                                                enabled = !isBusy,
                                                                shape = RoundedCornerShape(12.dp),
                                                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f)),
                                                                modifier = Modifier.weight(1f)
                                                            ) {
                                                                Text("Resend Code", color = AntiqueGold, fontWeight = FontWeight.SemiBold)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    item(key = "acct_sync_actions") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                            Button(
                                                onClick = {
                                                    isBusy = true
                                                    statusMessage = null
                                                    errorMessage = null
                                                    scope.launch {
                                                        val res = accountRepo.uploadStudyBackup(appContainer)
                                                        isBusy = false
                                                        res.onSuccess { s ->
                                                            statusMessage = "Synced to cloud! (${s.bookmarkCount} bookmarks, ${s.annotationCount} notes, ${s.journalEntryCount} prayers)"
                                                        }.onFailure { err -> errorMessage = err.message }
                                                    }
                                                },
                                                enabled = !isBusy,
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = Color(0xFF121212)),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(17.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Sync Up", fontWeight = FontWeight.Bold)
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    isBusy = true
                                                    statusMessage = null
                                                    errorMessage = null
                                                    scope.launch {
                                                        val res = accountRepo.restoreStudyBackup(appContainer)
                                                        isBusy = false
                                                        res.onSuccess { s ->
                                                            statusMessage = "Restored from cloud! (${s.bookmarkCount} bookmarks, ${s.journalEntryCount} prayers)"
                                                        }.onFailure { err -> errorMessage = err.message }
                                                    }
                                                },
                                                enabled = !isBusy,
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f)),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.CloudDownload, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(17.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Restore", color = AntiqueGold, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }

                                    item(key = "acct_plus_shortcut_signed_in") {
                                        MembershipShortcutCard(
                                            tierLabel = currentTier.displayLabel,
                                            onClick = {
                                                onDismissRequest()
                                                onOpenScriptoriumPlus()
                                            }
                                        )
                                    }

                                    item(key = "acct_sign_out_delete") {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    scope.launch {
                                                        accountRepo.logout()
                                                        statusMessage = "Signed out. Your offline study data stays on this device."
                                                    }
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Sign Out")
                                            }
                                            TextButton(
                                                onClick = { showDeleteConfirm = true },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteForever,
                                                    contentDescription = null,
                                                    tint = Color(0xFFE06C65),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Delete Account & Cloud Data",
                                                    color = Color(0xFFE06C65),
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        }
                                    }
                                }

                                1 -> {
                                    // Friends Tab
                                    item(key = "friends_add_row") {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = friendSearchInput,
                                                onValueChange = { friendSearchInput = it },
                                                placeholder = { Text("@handle or CT-XXXX", fontSize = 13.sp) },
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AntiqueGold),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Button(
                                                onClick = {
                                                    if (friendSearchInput.isBlank()) return@Button
                                                    isBusy = true
                                                    statusMessage = null
                                                    errorMessage = null
                                                    scope.launch {
                                                        val res = accountRepo.sendFriendRequest(friendSearchInput)
                                                        isBusy = false
                                                        res.onSuccess { friend ->
                                                            friendSearchInput = ""
                                                            statusMessage = "Friend request sent to @${friend.handle}!"
                                                            reloadSocialData()
                                                        }.onFailure { err -> errorMessage = err.message }
                                                    }
                                                },
                                                enabled = !isBusy,
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = Color(0xFF121212)),
                                                modifier = Modifier.height(52.dp)
                                            ) {
                                                Icon(Icons.Default.PersonAdd, contentDescription = "Add Friend", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }

                                    if (friendsSnapshot.incoming.isNotEmpty()) {
                                        item(key = "friends_incoming_header") {
                                            Text(
                                                text = "FRIEND REQUESTS (${friendsSnapshot.incoming.size})",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = AntiqueGold
                                            )
                                        }
                                        items(friendsSnapshot.incoming, key = { "friend_in_${it.friendshipId}" }) { req ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = AntiqueGold.copy(alpha = 0.08f),
                                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(req.displayName, fontWeight = FontWeight.Bold)
                                                        Text("@${req.handle}", style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
                                                    }
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        TextButton(onClick = {
                                                            scope.launch {
                                                                accountRepo.respondToFriend(req.friendshipId, "decline")
                                                                reloadSocialData()
                                                            }
                                                        }) { Text("Decline") }
                                                        Button(
                                                            onClick = {
                                                                scope.launch {
                                                                    accountRepo.respondToFriend(req.friendshipId, "accept")
                                                                    statusMessage = "You and @${req.handle} are now friends!"
                                                                    reloadSocialData()
                                                                }
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = Color(0xFF121212))
                                                        ) { Text("Accept", fontWeight = FontWeight.Bold) }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    item(key = "friends_accepted_header") {
                                        Text(
                                            text = "YOUR FRIENDS (${friendsSnapshot.accepted.size})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (friendsSnapshot.accepted.isEmpty()) {
                                        item(key = "friends_empty") {
                                            Text(
                                                text = "No friends added yet. Share your invite code ${account!!.inviteCode} or enter theirs above!",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    } else {
                                        items(friendsSnapshot.accepted, key = { "friend_acc_${it.friendshipId}" }) { friend ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(friend.displayName, fontWeight = FontWeight.Bold)
                                                        Text("@${friend.handle} · ${friend.inviteCode}", style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
                                                    }
                                                    Row {
                                                        IconButton(onClick = { pendingBlockFriend = friend }) {
                                                            Icon(Icons.Default.Block, contentDescription = "Block user", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                                        }
                                                        IconButton(onClick = { pendingReportFriend = friend }) {
                                                            Icon(Icons.Default.Flag, contentDescription = "Report user", tint = Color(0xFFE06C65), modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                else -> {
                                    // Inbox Tab
                                    if (inboxItems.isEmpty()) {
                                        item(key = "inbox_empty") {
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "Your Verse Inbox is quiet right now. Open any verse in the Reader → Share → Send to Friend to encourage someone!",
                                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(16.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        items(inboxItems, key = { "inbox_item_${it.id}" }) { item ->
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (!item.isRead) AntiqueGold.copy(alpha = 0.09f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = if (!item.isRead) 0.55f else 0.25f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "${item.senderDisplayName} (@${item.senderHandle})",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = AntiqueGold
                                                        )
                                                        Text(
                                                            text = if (item.shareType == "PRAYER") "PRAYER" else "VERSE",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = AntiqueGold
                                                        )
                                                    }
                                                    Text(
                                                        text = "${item.bookName} ${item.chapter}:${item.verseNumber}",
                                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = ScriptureFontFamily),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "“${item.verseText}”",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = ScriptureFontFamily, lineHeight = 19.sp),
                                                        fontStyle = FontStyle.Italic
                                                    )
                                                    if (item.note.isNotBlank()) {
                                                        Text(
                                                            text = item.note,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        Button(
                                                            onClick = {
                                                                scope.launch { accountRepo.markShareRead(item.id) }
                                                                onDismissRequest()
                                                                onNavigateToVerse(item.bookId, item.chapter, item.verseNumber)
                                                            },
                                                            shape = RoundedCornerShape(10.dp),
                                                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = Color(0xFF121212))
                                                        ) {
                                                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(15.dp))
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text("Read Verse", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                        }
                                                        OutlinedButton(
                                                            onClick = {
                                                                scope.launch {
                                                                    accountRepo.prayForShare(item.id)
                                                                    statusMessage = "Marked as prayed for ${item.senderDisplayName}!"
                                                                    reloadSocialData()
                                                                }
                                                            },
                                                            shape = RoundedCornerShape(10.dp),
                                                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f))
                                                        ) {
                                                            Icon(Icons.Default.VolunteerActivism, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(15.dp))
                                                            Spacer(modifier = Modifier.width(5.dp))
                                                            Text(
                                                                text = if (item.prayedCount > 0) "Prayed (${item.prayedCount})" else "Praying",
                                                                color = AntiqueGold,
                                                                fontSize = 12.sp
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "acct_bottom_spacer") {
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account Permanently?") },
            text = { Text("This immediately erases your CrossThreads account, cloud backup, friendships, and inbox shares. Your local offline study notes on this phone stay untouched.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    scope.launch {
                        accountRepo.deleteAccount()
                            .onSuccess { statusMessage = "Account and cloud data permanently deleted." }
                            .onFailure { err -> errorMessage = err.message }
                    }
                }) { Text("Delete Permanently", color = Color(0xFFE06C65), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    pendingBlockFriend?.let { friend ->
        AlertDialog(
            onDismissRequest = { pendingBlockFriend = null },
            title = { Text("Block @${friend.handle}?") },
            text = { Text("They will be removed from your friends list and all messages between you will be deleted.") },
            confirmButton = {
                TextButton(onClick = {
                    val target = friend.userId
                    pendingBlockFriend = null
                    scope.launch {
                        accountRepo.blockUser(target)
                        statusMessage = "Blocked @${friend.handle}."
                        reloadSocialData()
                    }
                }) { Text("Block", color = Color(0xFFE06C65), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingBlockFriend = null }) { Text("Cancel") }
            }
        )
    }

    pendingReportFriend?.let { friend ->
        AlertDialog(
            onDismissRequest = { pendingReportFriend = null },
            title = { Text("Report & Block @${friend.handle}?") },
            text = { Text("We will record your report for review, block this user, and remove their messages immediately.") },
            confirmButton = {
                TextButton(onClick = {
                    val target = friend.userId
                    pendingReportFriend = null
                    scope.launch {
                        accountRepo.reportUser(target, "Reported from Friends list")
                        statusMessage = "Reported and blocked @${friend.handle}."
                        reloadSocialData()
                    }
                }) { Text("Report & Block", color = Color(0xFFE06C65), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingReportFriend = null }) { Text("Cancel") }
            }
        )
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { if (!forgotBusy) showForgotDialog = false },
            title = { Text(if (forgotStep == 0) "Reset Passphrase" else "Enter 6-Digit Reset Code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (forgotStep == 0) {
                        Text(
                            text = "Enter your @handle or recovery email. If a recovery email is on file, we'll send a 6-digit reset code.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = forgotIdentifier,
                            onValueChange = { forgotIdentifier = it },
                            label = { Text("@handle or recovery email") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = "Enter the 6-digit code from your email and choose a new passphrase (6+ characters).",
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = forgotCode,
                            onValueChange = { raw -> forgotCode = raw.filter { it.isDigit() }.take(6) },
                            label = { Text("6-digit code") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = forgotNewPassphrase,
                            onValueChange = { forgotNewPassphrase = it },
                            label = { Text("New passphrase (6+ chars)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    forgotFeedback?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
                    }
                }
            },
            confirmButton = {
                if (forgotStep == 0) {
                    Button(
                        onClick = {
                            forgotBusy = true
                            forgotFeedback = null
                            scope.launch {
                                val res = accountRepo.requestPassphraseReset(forgotIdentifier)
                                forgotBusy = false
                                res.onSuccess { msg ->
                                    forgotFeedback = msg
                                    forgotStep = 1
                                }.onFailure { err ->
                                    forgotFeedback = err.message
                                }
                            }
                        },
                        enabled = !forgotBusy && forgotIdentifier.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = Color(0xFF121212))
                    ) { Text("Send Code", fontWeight = FontWeight.Bold) }
                } else {
                    Button(
                        onClick = {
                            forgotBusy = true
                            forgotFeedback = null
                            scope.launch {
                                val res = accountRepo.resetPassphrase(forgotIdentifier, forgotCode, forgotNewPassphrase)
                                forgotBusy = false
                                res.onSuccess { acct ->
                                    showForgotDialog = false
                                    passphraseInput = ""
                                    statusMessage = "Passphrase updated! Welcome back, ${acct.displayName}."
                                    reloadSocialData()
                                }.onFailure { err ->
                                    forgotFeedback = err.message
                                }
                            }
                        },
                        enabled = !forgotBusy && AccountValidation.isValidSixDigitCode(forgotCode) && AccountValidation.isValidPassphrase(forgotNewPassphrase),
                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = Color(0xFF121212))
                    ) { Text("Reset & Sign In", fontWeight = FontWeight.Bold) }
                }
            },
            dismissButton = {
                TextButton(onClick = { if (!forgotBusy) showForgotDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MembershipShortcutCard(
    tierLabel: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = AntiqueGold)
                Column {
                    Text("Scriptorium+ & Founding Patron", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Text("Status: $tierLabel · Support the mission", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text("View", color = AntiqueGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/**
 * Compact dialog allowing signed-in readers to send any Bible verse + note or prayer request
 * directly to an accepted CrossThreads friend's inbox.
 */
@Composable
fun SendVerseToFriendDialog(
    verse: BibleVerse,
    onOpenAccountSheet: () -> Unit = {},
    onDismissRequest: () -> Unit
) {
    val accountRepo = rememberAppContainer().accountSyncRepository
    val scope = rememberCoroutineScope()
    val account by accountRepo.currentAccount.collectAsState()

    var friends by remember { mutableStateOf<List<FriendRecord>>(emptyList()) }
    var selectedFriendId by remember { mutableStateOf<String?>(null) }
    var noteText by remember { mutableStateOf("") }
    var shareType by remember { mutableStateOf("VERSE") }
    var isLoading by remember { mutableStateOf(account != null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(account?.id) {
        if (account != null) {
            isLoading = true
            accountRepo.fetchFriends().onSuccess { snap ->
                friends = snap.accepted
                selectedFriendId = snap.accepted.firstOrNull()?.userId
            }
            isLoading = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Send ${verse.verseKey} to Friend") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (account == null) {
                    Text("Sign in to your optional CrossThreads account to add friends and send verses directly in-app.")
                } else if (isLoading) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AntiqueGold, modifier = Modifier.size(24.dp))
                    }
                } else if (friends.isEmpty()) {
                    Text("No accepted friends yet. Open Account & Friends to share your invite code ${account!!.inviteCode}!")
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("VERSE" to "Encouragement", "PRAYER" to "Prayer Request").forEach { (type, label) ->
                            val sel = shareType == type
                            Surface(
                                onClick = { shareType = type },
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (sel) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (sel) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    friends.take(5).forEach { f ->
                        val sel = selectedFriendId == f.userId
                        Surface(
                            onClick = { selectedFriendId = f.userId },
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) AntiqueGold.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, if (sel) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${f.displayName} (@${f.handle})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Add a short note (optional)") },
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                feedback?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
                }
            }
        },
        confirmButton = {
            if (account == null || friends.isEmpty()) {
                Button(
                    onClick = {
                        onDismissRequest()
                        onOpenAccountSheet()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = Color(0xFF121212))
                ) { Text("Open Account & Friends", fontWeight = FontWeight.Bold) }
            } else {
                Button(
                    onClick = {
                        val recipient = selectedFriendId ?: return@Button
                        scope.launch {
                            accountRepo.sendVerseToFriend(
                                recipientUserId = recipient,
                                bookId = verse.bookId,
                                bookName = verse.bookName,
                                chapter = verse.chapter,
                                verseNumber = verse.verseNumber,
                                verseText = verse.plainText,
                                note = noteText,
                                shareType = shareType
                            ).onSuccess {
                                onDismissRequest()
                            }.onFailure { err ->
                                feedback = err.message
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = Color(0xFF121212))
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Send", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text("Cancel") }
        }
    )
}
