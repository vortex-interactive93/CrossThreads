package com.crossthreads.bible.ui.navigation

import android.content.Intent
import java.net.URI
import java.util.Locale

data class ParsedDeepLink(
    val bookId: String?,
    val chapter: Int?,
    val verseNumber: Int?,
    val openThreads: Boolean,
    val openDailyScriptorium: Boolean = false
)

/**
 * Parses `crossthreads://` deep-link URIs and AppWidget intent extras into [ParsedDeepLink].
 * Kept pure-JVM friendly in [parseUri] so deep-link routing can be unit tested directly.
 */
object DeepLinkParser {

    fun parseUri(uriString: String?): ParsedDeepLink? {
        if (uriString.isNullOrBlank()) return null
        val uri = try {
            URI(uriString.trim())
        } catch (_: Exception) {
            return null
        }

        if (!uri.scheme.equals("crossthreads", ignoreCase = true)) return null

        val host = uri.host?.lowercase(Locale.US).orEmpty()
        if (host == "quiet-time" || host == "daily-scriptorium") {
            return ParsedDeepLink(
                bookId = null,
                chapter = null,
                verseNumber = null,
                openThreads = false,
                openDailyScriptorium = true
            )
        }
        val segments = uri.path
            ?.split('/')
            ?.filter { it.isNotBlank() }
            .orEmpty()

        val bookId = segments.getOrNull(0)?.uppercase(Locale.US)?.takeIf { it.isNotBlank() }
        val chapter = segments.getOrNull(1)?.toIntOrNull()?.takeIf { it > 0 }
        val verse = segments.getOrNull(2)?.toIntOrNull()?.takeIf { it > 0 }

        val queryOpenThreads = parseBooleanQueryParam(uri.query, "openThreads")
        val openThreads = host == "thread" || queryOpenThreads

        if (bookId != null && chapter != null) {
            return ParsedDeepLink(
                bookId = bookId,
                chapter = chapter,
                verseNumber = verse,
                openThreads = openThreads
            )
        }
        return null
    }

    fun parseIntent(intent: Intent?): ParsedDeepLink? {
        if (intent == null) return null

        // 1. URI Deep Link Handling (crossthreads://verse/{bookId}/{chapter}/{verse} or crossthreads://thread/...)
        val fromUri = parseUri(intent.data?.toString())
        if (fromUri != null) return fromUri

        // 2. Intent Extras (AppWidget deep links)
        if (intent.getBooleanExtra("extra_open_quiet_time", false)) {
            return ParsedDeepLink(
                bookId = null,
                chapter = null,
                verseNumber = null,
                openThreads = false,
                openDailyScriptorium = true
            )
        }
        val extraBookId = intent.getStringExtra("extra_book_id")?.uppercase(Locale.US)
        val extraChapter = intent.getIntExtra("extra_chapter", -1).takeIf { it > 0 }
        val extraVerse = intent.getIntExtra("extra_verse_number", -1).takeIf { it > 0 }
            ?: intent.getIntExtra("extra_verse", -1).takeIf { it > 0 }
        val extraOpenThreads = intent.getBooleanExtra("extra_open_threads", false)

        if (extraBookId != null && extraChapter != null) {
            return ParsedDeepLink(
                bookId = extraBookId,
                chapter = extraChapter,
                verseNumber = extraVerse,
                openThreads = extraOpenThreads
            )
        }

        return null
    }

    private fun parseBooleanQueryParam(query: String?, key: String): Boolean {
        if (query.isNullOrBlank()) return false
        return query.split('&').any { pair ->
            val parts = pair.split('=', limit = 2)
            val paramKey = parts.getOrNull(0)
            val paramValue = parts.getOrNull(1)?.lowercase(Locale.US)
            paramKey == key && (paramValue == "true" || paramValue == "1")
        }
    }
}
