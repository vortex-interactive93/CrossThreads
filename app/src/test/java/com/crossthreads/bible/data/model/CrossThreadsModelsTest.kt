package com.crossthreads.bible.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CrossThreadsModelsTest {

    @Test
    fun bibleVerse_stripsWordsOfChristTagsForPlainText() {
        val verse = BibleVerse(
            bookId = "JHN",
            bookName = "John",
            chapter = 14,
            verseNumber = 6,
            text = "Jesus answered, <wj>\"I am the way and the truth and the life.\"</wj>"
        )

        assertEquals("JHN 14:6", verse.canonicalKey)
        assertEquals("John 14:6", verse.verseKey)
        assertEquals("Jesus answered, \"I am the way and the truth and the life.\"", verse.plainText)
    }

    @Test
    fun planPassage_formatsReferenceAcrossVariants() {
        val wholeChapter = PlanPassage("GEN", "Genesis", 1)
        val singleVerse = PlanPassage("JHN", "John", 3, startVerse = 16)
        val verseRange = PlanPassage("PSA", "Psalms", 23, startVerse = 1, endVerse = 6)

        assertEquals("Genesis 1", wholeChapter.passageRef)
        assertEquals("John 3:16", singleVerse.passageRef)
        assertEquals("Psalms 23:1–6", verseRange.passageRef)
    }

    @Test
    fun savedStudyTrail_buildsFallbackTitleLabels() {
        val stop1 = TrailStop("GEN", "Genesis", 3, 15)
        val stop2 = TrailStop("ROM", "Romans", 5, 19)

        val custom = SavedStudyTrail("1", "Scarlet Thread", 0L, listOf(stop1, stop2))
        val multi = SavedStudyTrail("2", "", 0L, listOf(stop1, stop2))
        val single = SavedStudyTrail("3", "", 0L, listOf(stop1))
        val empty = SavedStudyTrail("4", "", 0L, emptyList())

        assertEquals("Scarlet Thread", custom.titleLabel)
        assertEquals("${stop1.shortLabel} → ${stop2.shortLabel}", multi.titleLabel)
        assertEquals(stop1.displayLabel, single.titleLabel)
        assertEquals("Untitled Trail", empty.titleLabel)
    }
}
