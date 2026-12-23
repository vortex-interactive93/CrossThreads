package com.crossthreads.bible.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChapterBookArcTest {

    @Test
    fun aggregateChapterBookArcsGroupsCountsPicksTopVoteAndSortsByOrder() {
        val rows = listOf(
            RawChapterCrossRefRow(1, "PSA", "Psalms", 19, "OLD", 23, 1, "PSA 23:1", votes = 40),
            RawChapterCrossRefRow(3, "PSA", "Psalms", 19, "OLD", 118, 22, "PSA 118:22", votes = 180),
            RawChapterCrossRefRow(5, "ISA", "Isaiah", 23, "OLD", 53, 5, "ISA 53:5", votes = 220),
            RawChapterCrossRefRow(2, "GEN", "Genesis", 1, "OLD", 3, 15, "GEN 3:15", votes = 95)
        )

        val arcs = aggregateChapterBookArcs(rows, maxBooks = 18)
        assertEquals(3, arcs.size)
        assertEquals(listOf("GEN", "PSA", "ISA"), arcs.map { it.targetBookId })

        val psa = arcs[1]
        assertEquals(2, psa.connectionCount)
        assertEquals("PSA 118:22", psa.topTargetKey)
        assertEquals(180, psa.topVotes)
        assertEquals(3, psa.topSourceVerseNumber)
        assertTrue(psa.isOldTestament)
    }

    @Test
    fun aggregateChapterBookArcsRespectsMaxBooksAndEmptyInput() {
        assertTrue(aggregateChapterBookArcs(emptyList()).isEmpty())

        val rows = (1..5).map { idx ->
            RawChapterCrossRefRow(idx, "B$idx", "Book $idx", idx, "NEW", 1, 1, "B$idx 1:1", votes = idx * 10)
        }
        val limited = aggregateChapterBookArcs(rows, maxBooks = 2)
        assertEquals(2, limited.size)
        assertEquals(listOf("B4", "B5"), limited.map { it.targetBookId })
    }
}
