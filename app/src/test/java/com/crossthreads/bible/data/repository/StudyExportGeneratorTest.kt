package com.crossthreads.bible.data.repository

import com.crossthreads.bible.data.model.JournalEntry
import com.crossthreads.bible.data.model.JournalType
import com.crossthreads.bible.data.model.PrayerCategory
import com.crossthreads.bible.data.model.SavedStudyTrail
import com.crossthreads.bible.data.model.TrailStop
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyExportGeneratorTest {

    @Test
    fun toMarkdownHandlesEmptyBundleGracefully() {
        val empty = StudyExportBundle(
            exportedDateLabel = "Dec 22, 2026",
            savedItems = emptyList(),
            journalEntries = emptyList(),
            studyTrails = emptyList()
        )
        val md = StudyExportFormatter.toMarkdown(empty)
        assertTrue(md.contains("# CrossThreads Study Notebook"))
        assertTrue(md.contains("No bookmarks, notes, prayers, or study trails"))
    }

    @Test
    fun toMarkdownIncludesNotesPrayerCategoryAnsweredDateAndTrails() {
        val answeredTs = 1797984000000L // Dec 2026
        val bundle = StudyExportBundle(
            exportedDateLabel = "Dec 22, 2026",
            savedItems = listOf(
                StudyExportVerseNote(
                    reference = "John 1:1",
                    verseText = "In the beginning was the Word.",
                    isBookmarked = true,
                    highlightLabel = "GOLD",
                    noteText = "Echoes Genesis 1:1 directly."
                )
            ),
            journalEntries = listOf(
                JournalEntry(
                    entryType = JournalType.PRAYER,
                    title = "Peace for family",
                    body = "Lord, guard their hearts today.",
                    referenceLabel = "Philippians 4:7",
                    category = PrayerCategory.FAMILY,
                    isAnswered = true,
                    answeredAtEpochMs = answeredTs
                )
            ),
            studyTrails = listOf(
                SavedStudyTrail(
                    id = "trail-1",
                    title = "Creation Thread",
                    stops = listOf(
                        TrailStop("GEN", "Genesis", 1, 1),
                        TrailStop("JHN", "John", 1, 1)
                    ),
                    createdAtEpochMs = answeredTs
                )
            )
        )

        val md = StudyExportFormatter.toMarkdown(bundle)
        assertTrue(md.contains("## Bookmarks, Highlights & Study Notes (1)"))
        assertTrue(md.contains("### John 1:1"))
        assertTrue(md.contains("Echoes Genesis 1:1 directly."))
        assertTrue(md.contains("Prayer · Family · Answered"))
        assertTrue(md.contains("Creation Thread"))
        assertTrue(md.contains("Genesis 1:1 → John 1:1"))
    }
}
