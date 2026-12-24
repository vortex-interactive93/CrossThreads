package com.crossthreads.bible

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BibleDictionaryAssetTest {

    @Test
    fun bundledDictionaryJson_isCompleteAndUnique() {
        val candidates = listOf(
            File("src/main/assets/scripture_insights/bible_dictionary.json"),
            File("app/src/main/assets/scripture_insights/bible_dictionary.json")
        )
        val file = candidates.firstOrNull { it.exists() }
        assertNotNull("Expected bible_dictionary.json to exist", file)

        val root = JSONObject(file!!.readText())
        val entries = root.getJSONArray("entries")
        assertTrue("Expected at least 150 entries, got ${entries.length()}", entries.length() >= 150)

        val seenIds = mutableSetOf<String>()
        val seenTerms = mutableSetOf<String>()
        val validCats = setOf("WORD", "CUSTOM", "PERSON", "PLACE")
        val catCounts = mutableMapOf<String, Int>()

        for (i in 0 until entries.length()) {
            val obj = entries.getJSONObject(i)
            val id = obj.getString("id")
            val term = obj.getString("term")
            val cat = obj.getString("category")
            assertTrue("Duplicate id $id", seenIds.add(id))
            assertTrue("Duplicate term $term", seenTerms.add(term.lowercase()))
            assertTrue("Invalid category $cat for $term", cat in validCats)
            assertTrue("Empty simpleMeaning for $term", obj.getString("simpleMeaning").isNotBlank())
            assertTrue("Empty pronunciation for $term", obj.getString("pronunciation").isNotBlank())
            assertTrue("Empty reference for $term", obj.getString("reference").isNotBlank())
            catCounts[cat] = (catCounts[cat] ?: 0) + 1
        }

        assertEquals(4, catCounts.size)
        assertTrue((catCounts["WORD"] ?: 0) >= 60)
        assertTrue((catCounts["CUSTOM"] ?: 0) >= 25)
        assertTrue((catCounts["PERSON"] ?: 0) >= 30)
        assertTrue((catCounts["PLACE"] ?: 0) >= 20)
    }
}
