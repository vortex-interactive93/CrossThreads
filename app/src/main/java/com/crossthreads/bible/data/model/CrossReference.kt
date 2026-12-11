package com.crossthreads.bible.data.model

data class CrossReference(
    val fromVerseKey: String,
    val toVerseKey: String,
    val votes: Int = 1
)
