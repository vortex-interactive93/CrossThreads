package com.crossthreads.bible.data.model

data class TrailStop(
    val bookId: String,
    val bookName: String,
    val chapter: Int,
    val verseNumber: Int
) {
    val displayLabel: String
        get() = "$bookName $chapter:$verseNumber"

    val shortLabel: String
        get() = "$bookId $chapter:$verseNumber"
}
