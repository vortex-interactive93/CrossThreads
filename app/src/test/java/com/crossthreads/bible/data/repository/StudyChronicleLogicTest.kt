package com.crossthreads.bible.data.repository

import com.crossthreads.bible.data.model.Book
import com.crossthreads.bible.data.model.Testament
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StudyChronicleLogicTest {

    @Test
    fun buildHeatmapCellsCreatesExactWindowEndingToday() {
        val today = LocalDate.of(2026, 12, 22)
        val counts = mapOf(
            "2026-12-22" to 6,
            "2026-12-21" to 4,
            "2026-12-20" to 2,
            "2026-12-19" to 1,
            "2026-12-18" to 0
        )

        val cells = StudyChronicleLogic.buildHeatmapCells(counts, today = today, weeks = 12)
        assertEquals(84, cells.size)

        val last = cells.last()
        assertEquals("2026-12-22", last.dayKey)
        assertTrue(last.isToday)
        assertEquals(4, last.level)

        assertEquals(3, cells[82].level)
        assertEquals(2, cells[81].level)
        assertEquals(1, cells[80].level)
        assertEquals(0, cells[79].level)
        assertFalse(cells[82].isToday)
    }

    @Test
    fun summarizeAtlasTracksCompletionAndFirstUnreadChapter() {
        val books = listOf(
            Book(id = "GEN", name = "Genesis", testament = Testament.OLD, totalChapters = 3),
            Book(id = "JUD", name = "Jude", testament = Testament.NEW, totalChapters = 1),
            Book(id = "JHN", name = "John", testament = Testament.NEW, totalChapters = 2)
        )
        val readChapters = setOf("GEN:1", "JUD:1")
        val dailyCounts = mapOf("2026-12-21" to 2, "2026-12-22" to 1, "2026-12-20" to 0)

        val summary = StudyChronicleLogic.summarizeAtlas(books, readChapters, dailyCounts)
        assertEquals(2, summary.totalChaptersRead)
        assertEquals(6, summary.totalBibleChapters)
        assertEquals(2, summary.booksStarted)
        assertEquals(1, summary.booksCompleted)
        assertEquals(1, summary.otBooksStarted)
        assertEquals(1, summary.ntBooksStarted)
        assertEquals(2, summary.activeDaysCount)

        val gen = summary.bookProgress.first { it.book.id == "GEN" }
        assertEquals(2, gen.firstUnreadChapter)
        assertFalse(gen.isCompleted)

        val jude = summary.bookProgress.first { it.book.id == "JUD" }
        assertEquals(1, jude.firstUnreadChapter)
        assertTrue(jude.isCompleted)
    }
}
