package com.crossthreads.bible.data.model

enum class Testament {
    OLD, NEW
}

data class Book(
    val id: String,
    val name: String,
    val testament: Testament,
    val totalChapters: Int
)
