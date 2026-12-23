package com.crossthreads.bible.data.model

data class ReadingHistoryItem(
    val bookId: String,
    val bookName: String,
    val chapter: Int,
    val verseNumber: Int = 1,
    val previewSnippet: String = "",
    val visitedAtEpochMs: Long = System.currentTimeMillis()
)
