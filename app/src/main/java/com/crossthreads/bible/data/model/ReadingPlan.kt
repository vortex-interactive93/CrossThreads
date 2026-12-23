package com.crossthreads.bible.data.model

import androidx.annotation.DrawableRes

enum class PlanCategory(val id: String, val title: String) {
    ALL("ALL", "All Plans"),
    THREADS("THREADS", "Scripture Threads"),
    RED_LETTER("RED_LETTER", "Red Letter"),
    FOUNDATIONS("FOUNDATIONS", "Foundations"),
    LIFE("LIFE", "Life & Comfort")
}

data class PlanPassage(
    val bookId: String,
    val bookName: String,
    val chapter: Int,
    val startVerse: Int? = null,
    val endVerse: Int? = null
) {
    val passageRef: String
        get() = when {
            startVerse != null && endVerse != null && startVerse != endVerse -> "$bookName $chapter:$startVerse–$endVerse"
            startVerse != null -> "$bookName $chapter:$startVerse"
            else -> "$bookName $chapter"
        }
}

data class PlanDay(
    val dayNumber: Int,
    val title: String,
    val primaryPassage: PlanPassage,
    val pairedPassages: List<PlanPassage> = emptyList(),
    val bridgeSummary: String,
    val anchorCanonicalKey: String? = null
)

data class ReadingPlan(
    val id: String,
    val title: String,
    val description: String,
    val totalDays: Int,
    val category: PlanCategory,
    val days: List<PlanDay>,
    @get:DrawableRes val imageResId: Int? = null
)

data class ActivePlanProgress(
    val planId: String,
    val completedDayNumbers: Set<Int>,
    val currentDayNumber: Int
)

data class ReadingPlanProgressRecord(
    val planId: String,
    val currentDay: Int,
    val completedDays: List<Int>,
    val lastUpdatedEpochMs: Long
)
