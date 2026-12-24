package com.crossthreads.bible.data.repository

import android.content.Context
import android.util.Log
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.ui.reader.VerseTimeRange
import org.json.JSONObject

/**
 * Loads exact, MIT-licensed verse-level forced-alignment timestamps for Barry Hays'
 * Berean Standard Bible (BSB) chapter audio from `assets/audio/bsb_verse_timings.json`
 * (source: BSB-publishing/bsb-align, filtered to high-confidence chapters).
 */
class BsbVerseTimingRepository(private val context: Context) {

    @Volatile
    private var loadedRoot: JSONObject? = null
    private val loadLock = Any()

    private fun ensureLoaded(): JSONObject? {
        loadedRoot?.let { return it }
        synchronized(loadLock) {
            loadedRoot?.let { return it }
            return try {
                val jsonText = context.assets.open("audio/bsb_verse_timings.json")
                    .bufferedReader()
                    .use { it.readText() }
                JSONObject(jsonText).also { loadedRoot = it }
            } catch (e: Exception) {
                Log.w("CrossThreadsAudio", "Failed to load bsb_verse_timings.json: ${e.message}")
                null
            }
        }
    }

    /**
     * Returns contiguous [VerseTimeRange] entries backed by exact aligned start timestamps
     * for [bookId] [chapter], or null when this chapter uses the fallback estimator.
     */
    fun getExactTimeline(
        bookId: String,
        chapter: Int,
        verses: List<BibleVerse>,
        totalDurationMs: Int
    ): List<VerseTimeRange>? {
        if (verses.isEmpty() || totalDurationMs <= 0) return null
        val root = ensureLoaded() ?: return null
        val key = "${bookId.uppercase()}|$chapter"
        val packed = root.optJSONArray(key) ?: return null
        if (packed.length() < 2 || packed.length() % 2 != 0) return null

        val startByVerse = HashMap<Int, Int>(packed.length() / 2)
        var i = 0
        while (i + 1 < packed.length()) {
            val vNum = packed.optInt(i, -1)
            val startMs = packed.optInt(i + 1, -1)
            if (vNum > 0 && startMs >= 0) {
                startByVerse[vNum] = startMs.coerceAtMost(totalDurationMs)
            }
            i += 2
        }

        // Require strong coverage across the chapter's verses before accepting exact alignment.
        val matchedCount = verses.count { startByVerse.containsKey(it.verseNumber) }
        if (matchedCount == 0 || matchedCount * 10 < verses.size * 8) {
            return null
        }

        val resolvedStarts = IntArray(verses.size) { idx ->
            startByVerse[verses[idx].verseNumber] ?: -1
        }

        // Fill any rare missing verse start by linear interpolation between known neighbors.
        var lastKnownIdx = -1
        for (idx in resolvedStarts.indices) {
            if (resolvedStarts[idx] >= 0) {
                if (lastKnownIdx + 1 < idx) {
                    val prevStart = if (lastKnownIdx >= 0) resolvedStarts[lastKnownIdx] else 0
                    val nextStart = resolvedStarts[idx]
                    val gapCount = idx - lastKnownIdx
                    for (fill in (lastKnownIdx + 1) until idx) {
                        val frac = (fill - lastKnownIdx).toFloat() / gapCount.toFloat()
                        resolvedStarts[fill] = (prevStart + ((nextStart - prevStart) * frac)).toInt()
                    }
                }
                lastKnownIdx = idx
            }
        }
        if (lastKnownIdx in 0 until resolvedStarts.lastIndex) {
            val prevStart = resolvedStarts[lastKnownIdx]
            val remaining = resolvedStarts.size - lastKnownIdx
            for (fill in (lastKnownIdx + 1) until resolvedStarts.size) {
                val frac = (fill - lastKnownIdx).toFloat() / remaining.toFloat()
                resolvedStarts[fill] = (prevStart + ((totalDurationMs - prevStart) * frac)).toInt()
            }
        }

        // Keep monotonic non-decreasing starts and contiguous gap-free endMs.
        var prevStart = 0
        for (idx in resolvedStarts.indices) {
            val clamped = resolvedStarts[idx].coerceIn(prevStart, totalDurationMs)
            resolvedStarts[idx] = clamped
            prevStart = clamped
        }

        return ArrayList<VerseTimeRange>(verses.size).apply {
            for (idx in verses.indices) {
                val startMs = resolvedStarts[idx]
                val endMs = if (idx == verses.lastIndex) {
                    totalDurationMs
                } else {
                    resolvedStarts[idx + 1].coerceAtLeast(startMs)
                }
                add(
                    VerseTimeRange(
                        verseNumber = verses[idx].verseNumber,
                        startMs = startMs,
                        endMs = endMs
                    )
                )
            }
        }
    }
}
