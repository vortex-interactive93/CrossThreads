package com.crossthreads.bible.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryPracticeEngineTest {

    @Test
    fun buildFirstLetterHint_preservesPunctuationAndCase() {
        val hint = MemoryPracticeEngine.buildFirstLetterHint("Trust in the LORD, and lean not!")
        assertEquals("T____ i_ t__ L___, a__ l___ n__!", hint)
    }

    @Test
    fun buildFirstLetterHint_handlesEmptyAndSingleLetterWords() {
        assertEquals("", MemoryPracticeEngine.buildFirstLetterHint("   "))
        assertEquals("I a_.", MemoryPracticeEngine.buildFirstLetterHint("I am."))
    }

    @Test
    fun buildClozeWords_deterministicallyMasksContentWords() {
        val verse = "For God so loved the world that He gave His one and only Son"
        val firstRun = MemoryPracticeEngine.buildClozeWords(verse, maskFraction = 0.5f)
        val secondRun = MemoryPracticeEngine.buildClozeWords(verse, maskFraction = 0.5f)

        assertEquals(firstRun, secondRun)
        val masked = firstRun.filter { it.isMasked }
        assertTrue("Expected at least 1 masked word", masked.isNotEmpty())
        assertTrue("All masked words should be >= 4 chars", masked.all { it.wordOnly.length >= 4 })
    }

    @Test
    fun computeNextReview_progressesSm2IntervalsProperly() {
        val now = 1_700_000_000_000L

        val firstGood = MemoryPracticeEngine.computeNextReview(0, 2.5f, MemoryGrade.GOOD, now, 0)
        assertEquals(1, firstGood.intervalDays)
        assertEquals(1, firstGood.masteryStage)
        assertEquals(now + MemoryPracticeEngine.ONE_DAY_MS, firstGood.nextReviewEpochMs)

        val secondGood = MemoryPracticeEngine.computeNextReview(firstGood.intervalDays, firstGood.easeFactor, MemoryGrade.GOOD, now, firstGood.masteryStage)
        assertEquals(3, secondGood.intervalDays)
        assertEquals(2, secondGood.masteryStage)

        val mastered = MemoryPracticeEngine.computeNextReview(secondGood.intervalDays, secondGood.easeFactor, MemoryGrade.MASTERED, now, secondGood.masteryStage)
        assertTrue("Mastered should advance interval past 3 days", mastered.intervalDays > 3)
        assertTrue("Mastered should boost ease factor", mastered.easeFactor > 2.5f)

        val again = MemoryPracticeEngine.computeNextReview(mastered.intervalDays, mastered.easeFactor, MemoryGrade.AGAIN, now, mastered.masteryStage)
        assertEquals(1, again.intervalDays)
        assertEquals(0, again.masteryStage)
        assertTrue("Again should reduce ease factor", again.easeFactor < mastered.easeFactor)
    }
}
