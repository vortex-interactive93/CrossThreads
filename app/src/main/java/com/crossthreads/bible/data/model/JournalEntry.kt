package com.crossthreads.bible.data.model

import java.util.UUID

enum class JournalType(val label: String) {
    PRAYER("Prayer"),
    REFLECTION("Reflection")
}

enum class PrayerCategory(val label: String) {
    GENERAL("General"),
    FAMILY("Family"),
    GUIDANCE("Guidance"),
    HEALING("Healing"),
    GRATITUDE("Gratitude"),
    PRAISE("Praise");

    companion object {
        fun fromName(name: String?): PrayerCategory =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: GENERAL
    }
}

data class JournalEntry(
    val id: String = UUID.randomUUID().toString(),
    val entryType: JournalType = JournalType.REFLECTION,
    val title: String = "",
    val body: String = "",
    val canonicalKey: String? = null,
    val bookId: String? = null,
    val chapter: Int? = null,
    val verseNumber: Int? = null,
    val referenceLabel: String? = null,
    val isAnswered: Boolean = false,
    val category: PrayerCategory = PrayerCategory.GENERAL,
    val answeredAtEpochMs: Long? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)
