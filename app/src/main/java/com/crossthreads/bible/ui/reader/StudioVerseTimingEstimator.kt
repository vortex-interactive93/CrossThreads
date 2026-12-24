package com.crossthreads.bible.ui.reader

import com.crossthreads.bible.data.model.BibleVerse

data class VerseTimeRange(
    val verseNumber: Int,
    val startMs: Int,
    val endMs: Int
)

/**
 * Estimates per-verse timestamp ranges for studio-recorded chapter audio (which ships as a
 * single continuous .m4a file per chapter without sidecar word-level timestamps).
 *
 * Weights each verse by its spoken text length, punctuation pauses, and inter-verse breath
 * pause after accounting for a brief spoken chapter header and trailing silence.
 */
object StudioVerseTimingEstimator {

    private const val MINOR_PAUSE_WEIGHT = 4.5f
    private const val MAJOR_PAUSE_WEIGHT = 8.5f
    private const val INTER_VERSE_PAUSE_WEIGHT = 11.0f
    private const val MIN_VERSE_WEIGHT = 12.0f

    fun estimateTimeline(
        bookName: String,
        chapter: Int,
        verses: List<BibleVerse>,
        totalDurationMs: Int
    ): List<VerseTimeRange> {
        if (verses.isEmpty() || totalDurationMs <= 0) return emptyList()

        val introMs = (3600 + bookName.length * 60 + chapter.toString().length * 140)
            .coerceIn(3900, 5600)
            .coerceAtMost((totalDurationMs * 0.16f).toInt())
        val outroMs = 1800.coerceAtMost((totalDurationMs * 0.06f).toInt())
        val speechMs = (totalDurationMs - introMs - outroMs).coerceAtLeast(1)

        val weights = verses.map { computeVerseWeight(it.plainText.trim()) }
        val totalWeight = weights.sum().coerceAtLeast(1f)

        val ranges = ArrayList<VerseTimeRange>(verses.size)
        var cumulativeWeight = 0f
        var previousEndMs = 0

        for (i in verses.indices) {
            val startMs = if (i == 0) 0 else previousEndMs
            cumulativeWeight += weights[i]
            val endMs = if (i == verses.lastIndex) {
                totalDurationMs
            } else {
                val estimatedEnd = introMs + ((cumulativeWeight / totalWeight) * speechMs).toInt()
                estimatedEnd.coerceIn(startMs, totalDurationMs)
            }
            ranges.add(
                VerseTimeRange(
                    verseNumber = verses[i].verseNumber,
                    startMs = startMs,
                    endMs = endMs
                )
            )
            previousEndMs = endMs
        }

        return ranges
    }

    fun findActiveVerseNumber(timeline: List<VerseTimeRange>, positionMs: Int): Int? {
        if (timeline.isEmpty()) return null
        if (positionMs <= timeline.first().startMs) return timeline.first().verseNumber
        for (range in timeline) {
            if (positionMs in range.startMs until range.endMs) {
                return range.verseNumber
            }
        }
        return timeline.last().verseNumber
    }

    fun findVerseStartMs(timeline: List<VerseTimeRange>, verseIndex: Int): Int? {
        return timeline.getOrNull(verseIndex)?.startMs
    }

    private fun computeVerseWeight(text: String): Float {
        if (text.isEmpty()) return MIN_VERSE_WEIGHT
        var weight = 0f
        for (ch in text) {
            weight += when {
                ch.isLetterOrDigit() -> 1.0f
                ch == ',' || ch == ';' || ch == ':' -> MINOR_PAUSE_WEIGHT
                ch == '.' || ch == '!' || ch == '?' || ch == '—' -> MAJOR_PAUSE_WEIGHT
                else -> 0f
            }
        }
        weight += INTER_VERSE_PAUSE_WEIGHT
        return weight.coerceAtLeast(MIN_VERSE_WEIGHT)
    }
}
