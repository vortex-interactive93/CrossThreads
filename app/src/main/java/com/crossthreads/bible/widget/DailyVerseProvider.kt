package com.crossthreads.bible.widget

import android.content.Context
import android.content.SharedPreferences
import com.crossthreads.bible.data.repository.BibleRepository
import java.util.Calendar

data class DailyVerseData(
    val bookId: String,
    val bookName: String,
    val chapter: Int,
    val verseNumber: Int,
    val canonicalKey: String,
    val verseText: String,
    val pairedRefLabel: String?,
    val pairedBookId: String?,
    val pairedChapter: Int?,
    val pairedVerseNumber: Int?,
    val threadCount: Int = 0
)

object DailyVerseProvider {

    private const val PREFS_NAME = "crossthreads_widget_prefs"
    private const val KEY_OFFSET = "daily_verse_cycle_offset"

    private val curatedAnchorVerses = listOf(
        Triple("JHN", 1, 29),
        Triple("JHN", 3, 16),
        Triple("PSA", 23, 1),
        Triple("PRO", 3, 5),
        Triple("ISA", 53, 5),
        Triple("ROM", 8, 28),
        Triple("JHN", 14, 6),
        Triple("GEN", 1, 1),
        Triple("MAT", 11, 28),
        Triple("PSA", 119, 105),
        Triple("JER", 29, 11),
        Triple("PHP", 4, 6),
        Triple("2TI", 1, 7),
        Triple("ISA", 40, 31),
        Triple("GAL", 2, 20),
        Triple("JHN", 8, 12),
        Triple("PSA", 46, 10),
        Triple("EPH", 2, 8),
        Triple("HEB", 11, 1),
        Triple("PRO", 4, 23),
        Triple("JHN", 10, 11),
        Triple("ROM", 12, 2),
        Triple("1CO", 13, 4),
        Triple("MAT", 5, 14),
        Triple("PSA", 19, 1),
        Triple("ISA", 9, 6),
        Triple("JHN", 15, 5),
        Triple("2CO", 5, 17),
        Triple("MIC", 6, 8),
        Triple("PSA", 103, 1),
        Triple("COL", 3, 12),
        Triple("REV", 22, 13)
    )

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getCycleOffset(context: Context): Int {
        return getPrefs(context).getInt(KEY_OFFSET, 0)
    }

    fun cycleNextVerse(context: Context) {
        val current = getCycleOffset(context)
        getPrefs(context).edit().putInt(KEY_OFFSET, current + 1).apply()
    }

    suspend fun getDailyVerse(context: Context): DailyVerseData {
        BibleRepository.init(context)
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val offset = getCycleOffset(context)
        val index = (dayOfYear + offset) % curatedAnchorVerses.size
        val (bId, ch, vNum) = curatedAnchorVerses[index]

        val verses = BibleRepository.getVerses(bId, ch)
        val targetVerse = verses.firstOrNull { it.verseNumber == vNum } ?: verses.firstOrNull()

        val cleanText = (targetVerse?.plainText ?: "").replace(Regex("""\s+"""), " ").trim()
        val canonicalKey = targetVerse?.canonicalKey ?: "$bId $ch:$vNum"

        val connected = BibleRepository.getConnectedVerses(canonicalKey)
        val topThread = connected.firstOrNull()

        val pairedRefLabel = if (topThread != null) {
            "${topThread.second.bookName} ${topThread.second.chapter}:${topThread.second.verseNumber}"
        } else null

        val pairedBookId = topThread?.second?.bookId
        val pairedChapter = topThread?.second?.chapter
        val pairedVerseNumber = topThread?.second?.verseNumber

        return DailyVerseData(
            bookId = bId,
            bookName = targetVerse?.bookName ?: bId,
            chapter = ch,
            verseNumber = vNum,
            canonicalKey = canonicalKey,
            verseText = cleanText,
            pairedRefLabel = pairedRefLabel,
            pairedBookId = pairedBookId,
            pairedChapter = pairedChapter,
            pairedVerseNumber = pairedVerseNumber,
            threadCount = connected.size
        )
    }
}
