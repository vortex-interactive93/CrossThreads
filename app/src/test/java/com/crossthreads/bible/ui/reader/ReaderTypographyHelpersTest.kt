package com.crossthreads.bible.ui.reader

import com.crossthreads.bible.data.model.BibleVerse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderTypographyHelpersTest {

    @Test
    fun extractDropCapHandlesPlainText() {
        val parts = extractDropCap("In the beginning God created the heavens and the earth.")
        assertNotNull(parts)
        assertEquals("", parts!!.leadingPrefix)
        assertEquals('I', parts.initialChar)
        assertEquals("n the beginning God created the heavens and the earth.", parts.remainderText)
        assertFalse(parts.isWordsOfChrist)
    }

    @Test
    fun extractDropCapHandlesLeadingQuote() {
        val parts = extractDropCap("“Blessed are the poor in spirit.”")
        assertNotNull(parts)
        assertEquals("“", parts!!.leadingPrefix)
        assertEquals('B', parts.initialChar)
        assertEquals("lessed are the poor in spirit.”", parts.remainderText)
        assertFalse(parts.isWordsOfChrist)
    }

    @Test
    fun extractDropCapPreservesWordsOfChristTags() {
        val parts = extractDropCap("<wj>Truly I tell you</wj>, the kingdom is near.")
        assertNotNull(parts)
        assertEquals('T', parts!!.initialChar)
        assertTrue(parts.isWordsOfChrist)
        assertEquals("<wj>ruly I tell you</wj>, the kingdom is near.", parts.remainderText)
    }

    @Test
    fun extractDropCapReturnsNullForBlank() {
        assertNull(extractDropCap("   "))
    }

    @Test
    fun estimateReadingMinutesHasMinimumOneAndScales() {
        assertEquals(1, estimateReadingMinutes(emptyList()))

        val shortChapter = listOf(
            BibleVerse(bookId = "PSA", bookName = "Psalms", chapter = 117, verseNumber = 1, text = "Praise the Lord, all nations.")
        )
        assertEquals(1, estimateReadingMinutes(shortChapter))

        val longText = List(450) { "word" }.joinToString(" ")
        val longChapter = listOf(
            BibleVerse(bookId = "PSA", bookName = "Psalms", chapter = 119, verseNumber = 1, text = longText)
        )
        assertEquals(3, estimateReadingMinutes(longChapter))
    }
}
