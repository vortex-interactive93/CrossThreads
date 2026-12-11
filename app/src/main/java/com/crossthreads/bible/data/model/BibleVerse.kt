package com.crossthreads.bible.data.model

data class BibleVerse(
    val bookId: String,
    val bookName: String,
    val chapter: Int,
    val verseNumber: Int,
    val text: String,
    val translation: String = "BSB"
) {
    val verseKey: String
        get() = "$bookName $chapter:$verseNumber"

    val canonicalKey: String
        get() = "$bookId $chapter:$verseNumber"

    val plainText: String
        get() = text.replace("<wj>", "").replace("</wj>", "")
}
