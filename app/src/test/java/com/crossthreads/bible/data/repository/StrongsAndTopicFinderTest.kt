package com.crossthreads.bible.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StrongsAndTopicFinderTest {

    @Test
    fun bibleTranslationFromCodeFallsBackToBsb() {
        assertEquals(BibleTranslation.KJV, BibleTranslation.fromCode("kjv"))
        assertEquals(BibleTranslation.ASV, BibleTranslation.fromCode("ASV"))
        assertEquals(BibleTranslation.YLT, BibleTranslation.fromCode("ylt"))
        assertEquals(BibleTranslation.BSB, BibleTranslation.fromCode(null))
        assertEquals(BibleTranslation.BSB, BibleTranslation.fromCode("UNKNOWN"))
    }

    @Test
    fun strongsMatcherExtractsCuratedWordsFirstAndValidatesCodes() {
        val tokens = StrongsMatcher.extractStudyTokens(
            "<wj>For God so loved the world, that He gave His only Son, that whoever believes shall have eternal life.</wj>"
        )
        assertTrue(tokens.isNotEmpty())
        assertTrue(tokens.contains("loved"))
        assertTrue(tokens.contains("eternal"))
        assertTrue(tokens.contains("life"))
        assertFalse(tokens.contains("the"))
        assertFalse(tokens.contains("that"))

        assertTrue(StrongsMatcher.isStrongsCode("G26"))
        assertTrue(StrongsMatcher.isStrongsCode("h2617"))
        assertFalse(StrongsMatcher.isStrongsCode("grace"))
        assertEquals("H2617", StrongsMatcher.normalizeCode(" h2617 "))

        val yltTokens = StrongsMatcher.extractStudyTokens("may not thirst--to the age; springing up to life age-during.")
        assertTrue(yltTokens.contains("thirst"))
        assertTrue(yltTokens.contains("age"))
        assertTrue(yltTokens.contains("life"))
        assertFalse(yltTokens.any { it.contains("--") || it.contains("-") })
    }

    @Test
    fun heartTopicCatalogMatchesSynonymsAndFeelingsOffline() {
        val anxious = HeartTopicCatalog.matchTopics("feeling so stressed and worried")
        assertTrue(anxious.isNotEmpty())
        assertEquals("anxiety", anxious.first().id)

        val lonely = HeartTopicCatalog.matchTopics("alone")
        assertEquals("lonely", lonely.first().id)

        val thankful = HeartTopicCatalog.matchTopics("grateful")
        assertEquals("gratitude", thankful.first().id)

        assertTrue(HeartTopicCatalog.matchTopics("ab").isEmpty())
    }
}
