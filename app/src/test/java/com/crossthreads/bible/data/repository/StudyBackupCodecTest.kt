package com.crossthreads.bible.data.repository

import com.crossthreads.bible.data.model.HighlightColor
import com.crossthreads.bible.data.model.JournalEntry
import com.crossthreads.bible.data.model.JournalType
import com.crossthreads.bible.data.model.ReadingPlanProgressRecord
import com.crossthreads.bible.data.model.SavedStudyTrail
import com.crossthreads.bible.data.model.TrailStop
import com.crossthreads.bible.data.model.VerseAnnotation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyBackupCodecTest {

    @Test
    fun encodeAndDecode_fullBackupRoundTripPreservesAllUserData() {
        val original = StudyBackupPayload(
            version = 1,
            exportedAt = 1_735_000_000_000L,
            bookmarks = linkedSetOf("JHN 3:16", "ROM 8:28"),
            annotations = listOf(
                VerseAnnotation(
                    canonicalKey = "JHN 3:16",
                    highlightColor = HighlightColor.GOLD,
                    noteText = "Line 1: \"For God so loved\"\nLine 2: Cross-ref Gen 22",
                    updatedAt = 1_734_999_000_000L
                ),
                VerseAnnotation(
                    canonicalKey = "PSA 23:1",
                    highlightColor = null,
                    noteText = "Shepherd motif",
                    updatedAt = 1_734_998_000_000L
                )
            ),
            activePlanId = "scarlet_thread",
            legacyPlans = LegacyPlansBackup(
                activePlanId = "scarlet_thread",
                streak = 5,
                lastCompletedTimestamp = 1_734_990_000_000L,
                completedDaysByPlan = mapOf("scarlet_thread" to setOf(1, 2, 3))
            ),
            planProgressRecords = listOf(
                ReadingPlanProgressRecord(
                    planId = "scarlet_thread",
                    currentDay = 4,
                    completedDays = listOf(1, 2, 3),
                    lastUpdatedEpochMs = 1_734_990_000_000L
                )
            ),
            audioPrefs = AudioPreferencesSnapshot(
                selectedVoiceName = "en-us-x-tpf-local",
                speechRate = 1.15f,
                pitch = 0.90f,
                continuousPlayback = true,
                favoriteVoices = setOf("en-us-x-tpf-local", "en-gb-x-rjs-local")
            ),
            journalEntries = listOf(
                JournalEntry(
                    id = "journal-1",
                    entryType = JournalType.PRAYER,
                    title = "Peace for family",
                    body = "Resting in Philippians 4:6-7.",
                    canonicalKey = "PHP 4:6",
                    bookId = "PHP",
                    chapter = 4,
                    verseNumber = 6,
                    referenceLabel = "Philippians 4:6",
                    isAnswered = true,
                    createdAtEpochMs = 1_734_000_000_000L,
                    updatedAtEpochMs = 1_734_500_000_000L
                ),
                JournalEntry(
                    id = "journal-2",
                    entryType = JournalType.REFLECTION,
                    title = "General reflection",
                    body = "Unlinked note without verse reference.",
                    canonicalKey = null,
                    bookId = null,
                    chapter = null,
                    verseNumber = null,
                    referenceLabel = null,
                    isAnswered = false,
                    createdAtEpochMs = 1_734_100_000_000L,
                    updatedAtEpochMs = 1_734_100_000_000L
                )
            ),
            studyTrails = listOf(
                SavedStudyTrail(
                    id = "trail-1",
                    title = "Messianic Promise",
                    createdAtEpochMs = 1_734_200_000_000L,
                    stops = listOf(
                        TrailStop("GEN", "Genesis", 3, 15),
                        TrailStop("ROM", "Romans", 5, 19)
                    ),
                    noteSummary = "From Eden to Christ"
                )
            )
        )

        val encoded = StudyBackupCodec.encode(original)
        val decoded = StudyBackupCodec.decode(encoded)

        assertEquals(original.version, decoded.version)
        assertEquals(original.exportedAt, decoded.exportedAt)
        assertEquals(original.bookmarks, decoded.bookmarks)
        assertEquals(original.annotations, decoded.annotations)
        assertEquals(original.activePlanId, decoded.activePlanId)
        assertEquals(original.planProgressRecords, decoded.planProgressRecords)
        assertEquals(original.audioPrefs, decoded.audioPrefs)
        assertEquals(original.journalEntries, decoded.journalEntries)
        assertEquals(original.studyTrails, decoded.studyTrails)
    }

    @Test
    fun decode_supportsLegacyPlansOnlyBackup() {
        val legacyJson = """
            {
              "version": 1,
              "bookmarks": ["GEN 1:1"],
              "plans": {
                "activePlanId": "echoes_of_eden",
                "streak": 3,
                "lastCompletedTimestamp": 1700000000000,
                "completedDays": {
                  "echoes_of_eden": [1, 2]
                }
              }
            }
        """.trimIndent()

        val decoded = StudyBackupCodec.decode(legacyJson)

        assertEquals(setOf("GEN 1:1"), decoded.bookmarks)
        assertEquals("echoes_of_eden", decoded.activePlanId)
        assertTrue(decoded.planProgressRecords.isEmpty())
        assertNotNull(decoded.legacyPlans)
        assertEquals(setOf(1, 2), decoded.legacyPlans?.completedDaysByPlan?.get("echoes_of_eden"))
        assertNull(decoded.audioPrefs)
    }

    @Test
    fun decode_handlesUnknownEnumValuesAndMissingOptionalFieldsGracefully() {
        val partialJson = """
            {
              "annotations": [
                { "key": "JHN 1:1", "color": "FUTURE_COLOR", "note": "Keep this note", "updatedAt": 12345 }
              ],
              "journalEntries": [
                { "id": "j1", "entryType": "FUTURE_TYPE", "title": "Title", "body": "Body" }
              ]
            }
        """.trimIndent()

        val decoded = StudyBackupCodec.decode(partialJson)

        assertEquals(1, decoded.annotations.size)
        assertNull(decoded.annotations[0].highlightColor)
        assertEquals("Keep this note", decoded.annotations[0].noteText)
        assertEquals(12345L, decoded.annotations[0].updatedAt)

        assertEquals(1, decoded.journalEntries.size)
        assertEquals(JournalType.REFLECTION, decoded.journalEntries[0].entryType)
        assertNull(decoded.journalEntries[0].bookId)
        assertNull(decoded.journalEntries[0].chapter)
    }
}
