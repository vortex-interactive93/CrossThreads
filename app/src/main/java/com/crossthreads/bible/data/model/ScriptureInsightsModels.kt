package com.crossthreads.bible.data.model

import androidx.annotation.DrawableRes

enum class InsightCategory(val id: String, val title: String) {
    ALL("ALL", "All Topics"),
    VISUAL_SCENES("VISUAL_SCENES", "Visual Scenes"),
    THREADS("THREADS", "Scripture Threads"),
    GOSPELS("GOSPELS", "Gospels & Red Letter"),
    OLD_TESTAMENT("OLD_TESTAMENT", "Old Testament"),
    WISDOM("WISDOM", "Wisdom & Psalms")
}

data class DidYouKnowCard(
    val id: String,
    val category: InsightCategory,
    val title: String,
    val factSummary: String,
    val scriptureReference: String,
    val bookId: String,
    val chapter: Int,
    val verseNumber: Int,
    val anchorCanonicalKey: String,
    @get:DrawableRes val imageResId: Int? = null
)

data class ScriptureTriviaQuestion(
    val id: String,
    val category: InsightCategory,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val scriptureReference: String,
    val bookId: String,
    val chapter: Int,
    val verseNumber: Int,
    val anchorCanonicalKey: String
)

data class TriviaRoundResult(
    val category: InsightCategory,
    val totalQuestions: Int,
    val correctCount: Int,
    val questions: List<ScriptureTriviaQuestion>
)

data class TriviaSessionState(
    val category: InsightCategory = InsightCategory.ALL,
    val roundQuestions: List<ScriptureTriviaQuestion> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val isAnswerSubmitted: Boolean = false,
    val roundCorrectCount: Int = 0,
    val isRoundComplete: Boolean = false
)
