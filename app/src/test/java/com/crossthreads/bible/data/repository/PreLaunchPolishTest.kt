package com.crossthreads.bible.data.repository

import com.crossthreads.bible.ui.reader.formatKjvRenderings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreLaunchPolishTest {

    @Test
    fun crisisCareMatcher_detectsCrisisQueriesWithoutFalsePositives() {
        assertTrue(CrisisCareMatcher.isCrisisQuery("suicide"))
        assertTrue(CrisisCareMatcher.isCrisisQuery("I feel suicidal today"))
        assertTrue(CrisisCareMatcher.isCrisisQuery("self-harm"))
        assertTrue(CrisisCareMatcher.isCrisisQuery("want to die"))

        assertFalse(CrisisCareMatcher.isCrisisQuery("grace"))
        assertFalse(CrisisCareMatcher.isCrisisQuery("goliath"))
        assertFalse(CrisisCareMatcher.isCrisisQuery("Psalm 23"))
        assertFalse(CrisisCareMatcher.isCrisisQuery("su"))
    }

    @Test
    fun formatKjvRenderings_stripsStrongsMarkupCleanly() {
        val raw = "((break, build, circumcise)) [idiom] again, (cause to) answer ([phrase] again), +return ×back"
        val cleaned = formatKjvRenderings(raw)
        assertFalse(cleaned.contains("[idiom]"))
        assertFalse(cleaned.contains("[phrase]"))
        assertFalse(cleaned.contains("(("))
        assertFalse(cleaned.contains("))"))
        assertFalse(cleaned.contains("+"))
        assertFalse(cleaned.contains("×"))
        assertTrue(cleaned.contains("break, build, circumcise"))
        assertTrue(cleaned.contains("return back"))
    }

    @Test
    fun scriptoriumAiRepository_buildsCanonicalCacheKeysAndPayloads() {
        val k1 = ScriptoriumAiRepository.buildCacheKey("John 4:14", "bsb", "context")
        val k2 = ScriptoriumAiRepository.buildCacheKey("  john   4:14 ", "BSB", "CONTEXT")
        assertEquals(k1, k2)

        val payload = ScriptoriumAiRepository.buildRequestPayload(
            reference = "John 4:14",
            verseText = "Whoever drinks the water I give him will never thirst.",
            translation = "bsb",
            question = "What does living water mean?",
            mode = "CONTEXT",
            deviceId = "dev123"
        )
        assertEquals("John 4:14", payload.getString("reference"))
        assertEquals("BSB", payload.getString("translation"))
        assertEquals("context", payload.getString("mode"))
        assertEquals("dev123", payload.getString("deviceId"))
    }
}
