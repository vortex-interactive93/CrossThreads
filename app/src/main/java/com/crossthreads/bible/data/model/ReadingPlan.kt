package com.crossthreads.bible.data.model

data class ReadingPlanDay(
    val dayNumber: Int,
    val title: String,
    val bookId: String,
    val chapter: Int,
    val focusNote: String,
    val highlightVerseNumber: Int? = null
)

data class ReadingPlan(
    val id: String,
    val title: String,
    val description: String,
    val totalDays: Int,
    val category: String,
    val days: List<ReadingPlanDay>
)
