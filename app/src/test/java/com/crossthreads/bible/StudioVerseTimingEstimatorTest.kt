package com.crossthreads.bible

import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.ui.reader.StudioVerseTimingEstimator
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StudioVerseTimingEstimatorTest {

    private fun sampleVerse(number: Int, text: String) = BibleVerse(
        bookId = "JHN",
        bookName = "John",
        chapter = 1,
        verseNumber = number,
        text = text
    )

    @Test
    fun estimateTimeline_handlesEmptyAndZeroDuration() {
        assertTrue(StudioVerseTimingEstimator.estimateTimeline("John", 1, emptyList(), 60_000).isEmpty())
        assertTrue(
            StudioVerseTimingEstimator.estimateTimeline(
                "John",
                1,
                listOf(sampleVerse(1, "In the beginning.")),
                0
            ).isEmpty()
        )
        assertNull(StudioVerseTimingEstimator.findActiveVerseNumber(emptyList(), 1_000))
        assertNull(StudioVerseTimingEstimator.findVerseStartMs(emptyList(), 0))
    }

    @Test
    fun estimateTimeline_coversFullDurationWithoutGaps() {
        val verses = listOf(
            sampleVerse(1, "In the beginning was the Word, and the Word was with God."),
            sampleVerse(2, "He was with God in the beginning."),
            sampleVerse(3, "Through Him all things were made, and without Him nothing was made that has been made.")
        )
        val totalMs = 30_000
        val timeline = StudioVerseTimingEstimator.estimateTimeline("John", 1, verses, totalMs)

        assertEquals(3, timeline.size)
        assertEquals(0, timeline.first().startMs)
        assertEquals(totalMs, timeline.last().endMs)

        for (i in timeline.indices) {
            assertTrue("Verse ${timeline[i].verseNumber} startMs <= endMs", timeline[i].startMs <= timeline[i].endMs)
            if (i > 0) {
                assertEquals(
                    "Contiguous timeline between ${timeline[i - 1].verseNumber} and ${timeline[i].verseNumber}",
                    timeline[i - 1].endMs,
                    timeline[i].startMs
                )
            }
        }
    }

    @Test
    fun estimateTimeline_weightsLongerVersesLongerThanShortVerses() {
        val shortVerse = sampleVerse(1, "Jesus wept.")
        val longVerse = sampleVerse(
            2,
            "And when He had said these things, He cried out with a loud voice, Lazarus, come out! " +
                "The man who had died came out, his hands and feet bound with linen strips, and his face wrapped."
        )
        val timeline = StudioVerseTimingEstimator.estimateTimeline(
            bookName = "John",
            chapter = 11,
            verses = listOf(shortVerse, longVerse),
            totalDurationMs = 40_000
        )

        val shortSpan = timeline[0].endMs - timeline[0].startMs
        val longSpan = timeline[1].endMs - timeline[1].startMs
        assertTrue("Expected long verse ($longSpan ms) > short verse ($shortSpan ms)", longSpan > shortSpan)
    }

    @Test
    fun findActiveVerseNumber_andStartMs_trackMonotonically() {
        val verses = listOf(
            sampleVerse(1, "The LORD is my shepherd; I shall not want."),
            sampleVerse(2, "He makes me lie down in green pastures; He leads me beside quiet waters."),
            sampleVerse(3, "He restores my soul; He guides me in the paths of righteousness.")
        )
        val totalMs = 24_000
        val timeline = StudioVerseTimingEstimator.estimateTimeline("Psalm", 23, verses, totalMs)

        assertEquals(1, StudioVerseTimingEstimator.findActiveVerseNumber(timeline, -100))
        assertEquals(1, StudioVerseTimingEstimator.findActiveVerseNumber(timeline, 0))

        val v2Start = StudioVerseTimingEstimator.findVerseStartMs(timeline, 1)
        val v3Start = StudioVerseTimingEstimator.findVerseStartMs(timeline, 2)
        assertNotNull(v2Start)
        assertNotNull(v3Start)
        assertTrue(v2Start!! > 0)
        assertTrue(v3Start!! > v2Start)

        assertEquals(2, StudioVerseTimingEstimator.findActiveVerseNumber(timeline, v2Start))
        assertEquals(3, StudioVerseTimingEstimator.findActiveVerseNumber(timeline, v3Start))
        assertEquals(3, StudioVerseTimingEstimator.findActiveVerseNumber(timeline, totalMs + 5_000))
    }

    @Test
    fun bundledBsbVerseTimingsAsset_hasExactAlignedJohn1Timings() {
        val candidates = listOf(
            File("src/main/assets/audio/bsb_verse_timings.json"),
            File("app/src/main/assets/audio/bsb_verse_timings.json")
        )
        val assetFile = candidates.firstOrNull { it.exists() }
        assertNotNull("Expected bsb_verse_timings.json asset to exist", assetFile)

        val root = JSONObject(assetFile!!.readText())
        assertTrue("Expected high-confidence coverage (> 800 chapters)", root.length() > 800)

        val john1 = root.getJSONArray("JHN|1")
        assertTrue("Expected JHN|1 packed verse/startMs pairs", john1.length() >= 100 && john1.length() % 2 == 0)
        // Verse 1 starts at 4160ms; Verse 2 starts at 11400ms (after "and the Word was God")
        assertEquals(1, john1.getInt(0))
        assertEquals(4160, john1.getInt(1))
        assertEquals(2, john1.getInt(2))
        assertEquals(11400, john1.getInt(3))
    }
}
