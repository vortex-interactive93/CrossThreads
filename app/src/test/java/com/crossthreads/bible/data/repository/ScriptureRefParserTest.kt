package com.crossthreads.bible.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScriptureRefParserTest {

    @Test
    fun parseBsbReference_singleChapterAndVerseRange() {
        assertEquals(
            ParsedScriptureRef(bookId = "GEN", chapter = 1, startVerse = 1),
            ReadingPlanAssetRepository.parseBsbReference("Genesis 1:1-31")
        )
    }

    @Test
    fun parseBsbReference_supportsEnDashRanges() {
        assertEquals(
            ParsedScriptureRef(bookId = "ROM", chapter = 8, startVerse = 28),
            ReadingPlanAssetRepository.parseBsbReference("Romans 8:28–39")
        )
    }

    @Test
    fun parseBsbReference_numberedBooksAndAliases() {
        assertEquals(
            ParsedScriptureRef(bookId = "1PE", chapter = 5, startVerse = 6),
            ReadingPlanAssetRepository.parseBsbReference("1 Peter 5:6-11")
        )
        assertEquals(
            ParsedScriptureRef(bookId = "PSA", chapter = 23, startVerse = null),
            ReadingPlanAssetRepository.parseBsbReference("Psalms 23")
        )
        assertEquals(
            ParsedScriptureRef(bookId = "PSA", chapter = 23, startVerse = 1),
            ReadingPlanAssetRepository.parseBsbReference("Psalm 23:1")
        )
        assertEquals(
            ParsedScriptureRef(bookId = "SNG", chapter = 2, startVerse = 1),
            ReadingPlanAssetRepository.parseBsbReference("Song of Songs 2:1")
        )
    }

    @Test
    fun parseBsbReference_invalidInputsReturnNull() {
        assertNull(ReadingPlanAssetRepository.parseBsbReference(""))
        assertNull(ReadingPlanAssetRepository.parseBsbReference("UnknownBook 1:1"))
        assertNull(ReadingPlanAssetRepository.parseBsbReference("John"))
    }
}
