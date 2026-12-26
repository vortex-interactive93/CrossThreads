package com.crossthreads.bible

import com.crossthreads.bible.data.repository.GuideCategory
import com.crossthreads.bible.data.repository.ScriptureSearchMatcher
import com.crossthreads.bible.data.repository.WhereToTurnGuide
import com.crossthreads.bible.data.repository.WhereToTurnMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScriptureSearchMatcherTest {

    @Test
    fun abba_matchesExactWordAndRejectsSabbath() {
        assertEquals(1, ScriptureSearchMatcher.calculateMatchTier("Abba, Father!", "Abba"))
        assertEquals(1, ScriptureSearchMatcher.calculateMatchTier("And by Him we cry, \"Abba, Father.\"", "abba"))
        assertNull(
            ScriptureSearchMatcher.calculateMatchTier(
                "Tomorrow is to be a day of complete rest, a holy Sabbath to the LORD.",
                "Abba"
            )
        )
    }

    @Test
    fun shortWords_rejectMidWordAndUnrelatedPrefixes() {
        assertEquals(1, ScriptureSearchMatcher.calculateMatchTier("All have sinned? No: the wages of sin is death.", "sin"))
        assertEquals(3, ScriptureSearchMatcher.calculateMatchTier("Confess your sins to one another.", "sin"))
        assertNull(ScriptureSearchMatcher.calculateMatchTier("Mind your own business and sing a song.", "sin"))
        assertNull(ScriptureSearchMatcher.calculateMatchTier("God's blessing will follow you.", "sin"))
    }

    @Test
    fun amen_rejectsLamentAndTestament() {
        assertEquals(1, ScriptureSearchMatcher.calculateMatchTier("Praise be to the LORD! Amen!", "Amen"))
        assertNull(ScriptureSearchMatcher.calculateMatchTier("This is a lament for the nations.", "Amen"))
        assertNull(ScriptureSearchMatcher.calculateMatchTier("The blood of the new testament.", "Amen"))
    }

    @Test
    fun inflections_rankExactAbovePrefix() {
        assertEquals(1, ScriptureSearchMatcher.calculateMatchTier("Pray without ceasing.", "pray"))
        assertEquals(3, ScriptureSearchMatcher.calculateMatchTier("He was praying in a certain place.", "pray"))
        assertNull(ScriptureSearchMatcher.calculateMatchTier("He sprayed water on the ground.", "pray"))
    }

    @Test
    fun phraseQuery_ranksExactPhraseAboveSeparatedWords() {
        assertEquals(
            1,
            ScriptureSearchMatcher.calculateMatchTier(
                "He would have given you living water.",
                "living water"
            )
        )
        assertEquals(
            2,
            ScriptureSearchMatcher.calculateMatchTier(
                "The living God sent rain and water from the sky.",
                "living water"
            )
        )
        assertNull(
            ScriptureSearchMatcher.calculateMatchTier(
                "The living God spoke to Moses.",
                "living water"
            )
        )
    }

    @Test
    fun whereToTurnMatcher_rejectsAbbaInsideSabbath() {
        val exhaustedGuide = WhereToTurnGuide(
            id = "burnout",
            category = GuideCategory.HARDSHIPS,
            title = "When You Feel Exhausted or Burned Out",
            shortLabel = "Burned Out",
            openingReflection = "God designed human bodies and souls with a rhythm of work and Sabbath rest.",
            keywords = setOf("tired", "exhausted", "sabbath", "rest", "burnout"),
            sections = emptyList(),
            closingPrayer = "Lord, grant me rest."
        )

        assertTrue(WhereToTurnMatcher.matchGuides(listOf(exhaustedGuide), "Abba").isEmpty())
        assertEquals(1, WhereToTurnMatcher.matchGuides(listOf(exhaustedGuide), "sabbath").size)
        assertEquals(1, WhereToTurnMatcher.matchGuides(listOf(exhaustedGuide), "burned out").size)
    }
}
