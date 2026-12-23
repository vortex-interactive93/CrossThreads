package com.crossthreads.bible.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeepLinkParserTest {

    @Test
    fun parseUri_verseWithBookChapterAndVerse() {
        val result = DeepLinkParser.parseUri("crossthreads://verse/jhn/3/16")
        assertEquals(
            ParsedDeepLink(bookId = "JHN", chapter = 3, verseNumber = 16, openThreads = false),
            result
        )
    }

    @Test
    fun parseUri_threadHostSetsOpenThreadsTrue() {
        val result = DeepLinkParser.parseUri("crossthreads://thread/rom/8/28")
        assertEquals("ROM", result?.bookId)
        assertEquals(8, result?.chapter)
        assertEquals(28, result?.verseNumber)
        assertTrue(result?.openThreads == true)
    }

    @Test
    fun parseUri_queryParamSetsOpenThreadsTrue() {
        val result = DeepLinkParser.parseUri("crossthreads://verse/GEN/1/1?openThreads=true")
        assertEquals("GEN", result?.bookId)
        assertEquals(1, result?.chapter)
        assertEquals(1, result?.verseNumber)
        assertTrue(result?.openThreads == true)
    }

    @Test
    fun parseUri_chapterWithoutVerseNumber() {
        val result = DeepLinkParser.parseUri("crossthreads://verse/psa/23")
        assertEquals("PSA", result?.bookId)
        assertEquals(23, result?.chapter)
        assertNull(result?.verseNumber)
        assertFalse(result?.openThreads == true)
    }

    @Test
    fun parseUri_rejectsNonCrossThreadsScheme() {
        assertNull(DeepLinkParser.parseUri("https://crossthreads.app/verse/JHN/3/16"))
    }

    @Test
    fun parseUri_rejectsMissingOrInvalidChapter() {
        assertNull(DeepLinkParser.parseUri("crossthreads://verse/JHN"))
        assertNull(DeepLinkParser.parseUri("crossthreads://verse/JHN/abc"))
        assertNull(DeepLinkParser.parseUri("crossthreads://verse/JHN/0"))
        assertNull(DeepLinkParser.parseUri(""))
        assertNull(DeepLinkParser.parseUri(null))
    }

    @Test
    fun parseUri_quietTimeOpensDailyScriptorium() {
        val result = DeepLinkParser.parseUri("crossthreads://quiet-time")
        assertTrue(result?.openDailyScriptorium == true)
        assertNull(result?.bookId)

        val alt = DeepLinkParser.parseUri("crossthreads://daily-scriptorium")
        assertTrue(alt?.openDailyScriptorium == true)
    }
}
