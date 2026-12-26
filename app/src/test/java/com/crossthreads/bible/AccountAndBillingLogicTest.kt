package com.crossthreads.bible

import com.crossthreads.bible.data.model.HighlightColor
import com.crossthreads.bible.data.model.JournalEntry
import com.crossthreads.bible.data.model.JournalType
import com.crossthreads.bible.data.model.PrayerCategory
import com.crossthreads.bible.data.model.ReadingPlanProgressRecord
import com.crossthreads.bible.data.model.SavedStudyTrail
import com.crossthreads.bible.data.model.TrailStop
import com.crossthreads.bible.data.model.VerseAnnotation
import com.crossthreads.bible.data.repository.AccountValidation
import com.crossthreads.bible.data.repository.ScriptoriumBillingRepository
import com.crossthreads.bible.data.repository.ScriptoriumPlanSku
import com.crossthreads.bible.data.repository.StudyBackupCodec
import com.crossthreads.bible.data.repository.StudyBackupPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountAndBillingLogicTest {

    @Test
    fun accountValidation_normalizesAndChecksHandles() {
        assertEquals("thomas_bible", AccountValidation.normalizeHandle("  @Thomas_Bible "))
        assertTrue(AccountValidation.isValidHandle("@thomas_bible"))
        assertTrue(AccountValidation.isValidHandle("abc"))
        assertTrue(AccountValidation.isValidHandle("a1234567890123456789"))

        assertFalse(AccountValidation.isValidHandle("ab"))
        assertFalse(AccountValidation.isValidHandle("a12345678901234567890"))
        assertFalse(AccountValidation.isValidHandle("john-doe"))
        assertFalse(AccountValidation.isValidHandle("john doe"))
        assertFalse(AccountValidation.isValidHandle("john!"))
    }

    @Test
    fun accountValidation_checksDisplayNamePassphraseAndInviteCode() {
        assertTrue(AccountValidation.isValidDisplayName("Thomas"))
        assertTrue(AccountValidation.isValidDisplayName("A".repeat(32)))
        assertFalse(AccountValidation.isValidDisplayName("   "))
        assertFalse(AccountValidation.isValidDisplayName("A".repeat(33)))

        assertTrue(AccountValidation.isValidPassphrase("grace6"))
        assertFalse(AccountValidation.isValidPassphrase("short"))

        assertTrue(AccountValidation.isValidInviteCode("CT-W5DA"))
        assertTrue(AccountValidation.isValidInviteCode(" ct-9z0a "))
        assertFalse(AccountValidation.isValidInviteCode("CT-123"))
        assertFalse(AccountValidation.isValidInviteCode("XX-1234"))
        assertFalse(AccountValidation.isValidInviteCode("CT-12-4"))

        assertTrue(AccountValidation.isValidEmail("support@crossthreads.app"))
        assertTrue(AccountValidation.isValidEmail("  Thomas+bible@Example.COM "))
        assertFalse(AccountValidation.isValidEmail("not-an-email"))
        assertFalse(AccountValidation.isValidEmail("a@b"))

        assertTrue(AccountValidation.isValidSixDigitCode("482916"))
        assertTrue(AccountValidation.isValidSixDigitCode("482-916"))
        assertFalse(AccountValidation.isValidSixDigitCode("12345"))
        assertFalse(AccountValidation.isValidSixDigitCode("1234567"))
    }

    @Test
    fun billingSkus_matchPlayConsoleIdentifiersAndTypes() {
        assertEquals("scriptorium_plus_yearly", ScriptoriumPlanSku.YEARLY.productId)
        assertTrue(ScriptoriumPlanSku.YEARLY.isSubscription)

        assertEquals("scriptorium_plus_monthly", ScriptoriumPlanSku.MONTHLY.productId)
        assertTrue(ScriptoriumPlanSku.MONTHLY.isSubscription)

        assertEquals("scriptorium_founding_patron", ScriptoriumPlanSku.FOUNDING_PATRON.productId)
        assertFalse(ScriptoriumPlanSku.FOUNDING_PATRON.isSubscription)

        assertEquals(3, ScriptoriumPlanSku.entries.map { it.productId }.toSet().size)
        assertFalse(ScriptoriumBillingRepository.ENFORCE_PLUS_GATES)
    }

    @Test
    fun studyBackupCodec_roundTripsFullPayloadAccurately() {
        val original = StudyBackupPayload(
            exportedAt = 1_766_700_000_000L,
            bookmarks = setOf("JHN 1:1", "PSA 23:1"),
            annotations = listOf(
                VerseAnnotation(
                    canonicalKey = "JHN 1:1",
                    highlightColor = HighlightColor.GOLD,
                    noteText = "Echoes Genesis 1:1 — the eternal Word.",
                    updatedAt = 1_766_700_000_123L
                )
            ),
            activePlanId = "gospel_of_john",
            planProgressRecords = listOf(
                ReadingPlanProgressRecord(
                    planId = "gospel_of_john",
                    currentDay = 4,
                    completedDays = listOf(1, 2, 3),
                    lastUpdatedEpochMs = 1_766_700_000_456L
                )
            ),
            journalEntries = listOf(
                JournalEntry(
                    id = "prayer_1",
                    entryType = JournalType.PRAYER,
                    title = "Wisdom for CrossThreads launch",
                    body = "Lord, use this app to bless readers.",
                    canonicalKey = "PRO 3:5",
                    bookId = "PRO",
                    chapter = 3,
                    verseNumber = 5,
                    referenceLabel = "Proverbs 3:5",
                    isAnswered = true,
                    category = PrayerCategory.GUIDANCE,
                    answeredAtEpochMs = 1_766_700_000_789L,
                    createdAtEpochMs = 1_766_600_000_000L,
                    updatedAtEpochMs = 1_766_700_000_789L
                )
            ),
            studyTrails = listOf(
                SavedStudyTrail(
                    id = "trail_1",
                    title = "Creation to Incarnation",
                    createdAtEpochMs = 1_766_650_000_000L,
                    stops = listOf(
                        TrailStop("GEN", "Genesis", 1, 1),
                        TrailStop("JHN", "John", 1, 1),
                        TrailStop("COL", "Colossians", 1, 17)
                    ),
                    noteSummary = "Tracing the Word from Genesis to Colossians."
                )
            )
        )

        val encoded = StudyBackupCodec.encode(original)
        val decoded = StudyBackupCodec.decode(encoded)

        assertEquals(original.bookmarks, decoded.bookmarks)
        assertEquals(1, decoded.annotations.size)
        assertEquals("JHN 1:1", decoded.annotations[0].canonicalKey)
        assertEquals(HighlightColor.GOLD, decoded.annotations[0].highlightColor)
        assertEquals("Echoes Genesis 1:1 — the eternal Word.", decoded.annotations[0].noteText)

        assertEquals("gospel_of_john", decoded.activePlanId)
        assertEquals(1, decoded.planProgressRecords.size)
        assertEquals(listOf(1, 2, 3), decoded.planProgressRecords[0].completedDays)
        assertEquals(4, decoded.planProgressRecords[0].currentDay)

        assertEquals(1, decoded.journalEntries.size)
        val prayer = decoded.journalEntries[0]
        assertEquals(JournalType.PRAYER, prayer.entryType)
        assertTrue(prayer.isAnswered)
        assertEquals(PrayerCategory.GUIDANCE, prayer.category)
        assertEquals(1_766_700_000_789L, prayer.answeredAtEpochMs)

        assertEquals(1, decoded.studyTrails.size)
        assertEquals(3, decoded.studyTrails[0].stops.size)
        assertEquals("COL", decoded.studyTrails[0].stops[2].bookId)
        assertEquals(17, decoded.studyTrails[0].stops[2].verseNumber)
    }
}
