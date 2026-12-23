package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID

enum class ScriptoriumQuickPrompt(
    val modeId: String,
    val label: String,
    val prompt: String
) {
    CONTEXT(
        modeId = "context",
        label = "Historical Context",
        prompt = "Briefly explain the historical, cultural, and literary context of this passage."
    ),
    SIMPLE(
        modeId = "simple",
        label = "Explain Simply",
        prompt = "Explain what this verse means in clear, warm, everyday language."
    ),
    CHRIST(
        modeId = "christ",
        label = "Points to Christ",
        prompt = "How does this passage connect to the broader story of Scripture and point to Jesus?"
    ),
    APPLY(
        modeId = "apply",
        label = "Life Application",
        prompt = "What is a grounded, practical way to live out this passage today?"
    ),
    QUESTIONS(
        modeId = "questions",
        label = "Study Questions",
        prompt = "Write 3 thoughtful personal or small-group study questions rooted directly in this passage."
    )
}

data class ScriptoriumAiResult(
    val answer: String,
    val cached: Boolean,
    val remainingToday: Int? = null
)

/**
 * Communicates with the CrossThreads Cloudflare Worker proxy (`crossthreads-ai`) so no API key
 * is ever embedded in the APK. Includes local SharedPreferences response caching so repeated
 * preset lookups work 100% offline.
 */
class ScriptoriumAiRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        const val AI_ENDPOINT_URL = "https://crossthreads-ai.crossthreads-audio.workers.dev/ask"
        private const val PREFS_NAME = "crossthreads_ai_prefs"
        private const val KEY_DEVICE_ID = "anon_device_id"
        private const val KEY_CACHE_PREFIX = "resp_"
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 25_000

        fun buildCacheKey(reference: String, translation: String, modeOrQuestion: String): String {
            val normRef = reference.trim().uppercase(Locale.US).replace(Regex("""\s+"""), "_")
            val normTr = translation.trim().uppercase(Locale.US)
            val normQ = modeOrQuestion.trim().lowercase(Locale.US).hashCode().toUInt().toString(16)
            return "$KEY_CACHE_PREFIX${normTr}_${normRef}_$normQ"
        }

        fun buildRequestPayload(
            reference: String,
            verseText: String,
            translation: String,
            question: String,
            mode: String?,
            deviceId: String
        ): JSONObject {
            return JSONObject().apply {
                put("reference", reference.trim().take(80))
                put("verseText", verseText.trim().take(1000))
                put("translation", translation.trim().uppercase(Locale.US).take(12))
                put("question", question.trim().take(300))
                if (!mode.isNullOrBlank()) {
                    put("mode", mode.trim().lowercase(Locale.US))
                }
                put("deviceId", deviceId)
            }
        }
    }

    private fun getOrCreateDeviceId(): String {
        val existing = prefs.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = UUID.randomUUID().toString().replace("-", "").take(24)
        prefs.edit().putString(KEY_DEVICE_ID, created).apply()
        return created
    }

    fun getCachedAnswer(reference: String, translation: String, modeOrQuestion: String): String? {
        val key = buildCacheKey(reference, translation, modeOrQuestion)
        return prefs.getString(key, null)?.takeIf { it.isNotBlank() }
    }

    private fun saveCachedAnswer(reference: String, translation: String, modeOrQuestion: String, answer: String) {
        val key = buildCacheKey(reference, translation, modeOrQuestion)
        prefs.edit().putString(key, answer).apply()
    }

    suspend fun getChapterSummary(
        bookName: String,
        chapter: Int,
        chapterSnippet: String,
        translation: String
    ): Result<ScriptoriumAiResult> {
        return askPassage(
            reference = "$bookName $chapter",
            verseText = chapterSnippet.take(900),
            translation = translation,
            question = "Give a concise Scriptorium chapter outline with 3 short parts: 1) Main Theme, 2) Key Movements in this chapter, and 3) How it points to Christ and faithful living today.",
            mode = "chapter_summary"
        )
    }

    suspend fun askPassage(
        reference: String,
        verseText: String,
        translation: String,
        question: String,
        mode: String? = null
    ): Result<ScriptoriumAiResult> = withContext(Dispatchers.IO) {
        val cacheToken = mode?.takeIf { it.isNotBlank() } ?: question
        getCachedAnswer(reference, translation, cacheToken)?.let { cached ->
            return@withContext Result.success(
                ScriptoriumAiResult(answer = cached, cached = true, remainingToday = null)
            )
        }

        var conn: HttpURLConnection? = null
        try {
            val url = URL(AI_ENDPOINT_URL)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "CrossThreads-Android")
            }

            val payload = buildRequestPayload(
                reference = reference,
                verseText = verseText,
                translation = translation,
                question = question,
                mode = mode,
                deviceId = getOrCreateDeviceId()
            )

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            }.orEmpty()

            if (status in 200..299) {
                val json = JSONObject(body)
                val answer = json.optString("answer", "").trim()
                if (answer.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Empty response from Scriptorium companion."))
                }
                val cached = json.optBoolean("cached", false)
                val remaining = if (json.has("remainingToday")) json.optInt("remainingToday") else null
                saveCachedAnswer(reference, translation, cacheToken, answer)
                Result.success(
                    ScriptoriumAiResult(
                        answer = answer,
                        cached = cached,
                        remainingToday = remaining
                    )
                )
            } else {
                val errMsg = try {
                    JSONObject(body).optString("error", "").takeIf { it.isNotBlank() }
                } catch (_: Exception) {
                    null
                } ?: when (status) {
                    429 -> "You've reached today's free study question limit. It resets tomorrow!"
                    else -> "Unable to reach the Scriptorium companion right now (HTTP $status)."
                }
                Result.failure(IllegalStateException(errMsg))
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("You appear to be offline. Your study notes, Strong's lexicon, and 68 guides remain 100% available offline!")
            )
        } finally {
            conn?.disconnect()
        }
    }
}
