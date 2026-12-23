package com.crossthreads.bible.data.model

import java.util.UUID

enum class JournalType(val label: String) {
    PRAYER("Prayer"),
    REFLECTION("Reflection")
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
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)
