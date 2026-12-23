package com.crossthreads.bible.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScriptureGamesTest {

    @Test
    fun connectTheThreadCatalog_hasValidDistinctOptionsAndIds() {
        val items = ScriptureGamesCatalog.threadMatches
        assertTrue(items.size >= 24)
        assertEquals(items.size, items.map { it.id }.toSet().size)
        items.forEach { item ->
            assertEquals(4, item.options.size)
            assertEquals(4, item.options.toSet().size)
            assertTrue(item.correctIndex in 0..3)
            assertTrue(item.otTitle.isNotBlank())
            assertTrue(item.explanation.isNotBlank())
            assertTrue(item.ntBookId.isNotBlank())
            assertTrue(item.ntChapter >= 1)
            assertTrue(item.ntVerseNumber >= 1)
        }
        assertEquals(5, ScriptureGamesCatalog.generateThreadRound(5).size)
    }

    @Test
    fun whoSaidItCatalog_hasValidDistinctOptionsAndIds() {
        val items = ScriptureGamesCatalog.whoSaidItItems
        assertTrue(items.size >= 30)
        assertEquals(items.size, items.map { it.id }.toSet().size)
        items.forEach { item ->
            assertEquals(4, item.options.size)
            assertEquals(4, item.options.toSet().size)
            assertTrue(item.correctIndex in 0..3)
            assertTrue(item.quote.isNotBlank())
            assertTrue(item.explanation.isNotBlank())
            assertTrue(item.bookId.isNotBlank())
            assertTrue(item.chapter >= 1)
            assertTrue(item.verseNumber >= 1)
        }
        assertEquals(5, ScriptureGamesCatalog.generateWhoSaidItRound(5).size)
    }
}
