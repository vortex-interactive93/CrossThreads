package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.crossthreads.bible.data.model.Book
import com.crossthreads.bible.data.model.ReadingHistoryItem
import com.crossthreads.bible.data.model.Testament
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

data class ChronicleDayCell(
    val dayKey: String,
    val count: Int,
    val level: Int,
    val isToday: Boolean
)

data class BookAtlasProgress(
    val book: Book,
    val chaptersRead: Int,
    val firstUnreadChapter: Int,
    val fraction: Float,
    val isCompleted: Boolean
)

data class BibleAtlasSummary(
    val totalChaptersRead: Int,
    val totalBibleChapters: Int,
    val booksStarted: Int,
    val booksCompleted: Int,
    val totalBooks: Int,
    val activeDaysCount: Int,
    val otBooksStarted: Int,
    val ntBooksStarted: Int,
    val bookProgress: List<BookAtlasProgress>
)

/**
 * Pure-Kotlin aggregation logic for the 66-book Bible Atlas & Study Chronicle heatmap.
 * Zero Android dependencies so it can be thoroughly unit-tested on the JVM.
 */
object StudyChronicleLogic {

    fun chapterKey(bookId: String, chapter: Int): String =
        "${bookId.trim().uppercase(Locale.US)}:$chapter"

    fun dayKeyFromEpoch(epochMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate().toString()

    fun activityLevel(count: Int): Int = when {
        count <= 0 -> 0
        count == 1 -> 1
        count <= 3 -> 2
        count <= 5 -> 3
        else -> 4
    }

    /**
     * Generates [weeks] * 7 day cells in chronological order ending on [today].
     */
    fun buildHeatmapCells(
        dailyCounts: Map<String, Int>,
        today: LocalDate = LocalDate.now(),
        weeks: Int = 12
    ): List<ChronicleDayCell> {
        val totalDays = weeks.coerceAtLeast(1) * 7
        val start = today.minusDays((totalDays - 1).toLong())
        val todayKey = today.toString()
        return (0 until totalDays).map { offset ->
            val date = start.plusDays(offset.toLong())
            val key = date.toString()
            val count = (dailyCounts[key] ?: 0).coerceAtLeast(0)
            ChronicleDayCell(
                dayKey = key,
                count = count,
                level = activityLevel(count),
                isToday = key == todayKey
            )
        }
    }

    fun summarizeAtlas(
        books: List<Book>,
        readChapters: Set<String>,
        dailyCounts: Map<String, Int>
    ): BibleAtlasSummary {
        var totalChaptersRead = 0
        var totalBibleChapters = 0
        var booksStarted = 0
        var booksCompleted = 0
        var otStarted = 0
        var ntStarted = 0

        val progressList = books.map { book ->
            val totalCh = book.totalChapters.coerceAtLeast(1)
            totalBibleChapters += totalCh

            var readCount = 0
            var firstUnread: Int? = null
            for (ch in 1..totalCh) {
                val key = chapterKey(book.id, ch)
                if (readChapters.contains(key)) {
                    readCount++
                } else if (firstUnread == null) {
                    firstUnread = ch
                }
            }

            totalChaptersRead += readCount
            val started = readCount > 0
            val completed = readCount >= totalCh
            if (started) {
                booksStarted++
                if (book.testament == Testament.OLD) otStarted++ else ntStarted++
            }
            if (completed) {
                booksCompleted++
            }

            BookAtlasProgress(
                book = book,
                chaptersRead = readCount,
                firstUnreadChapter = firstUnread ?: 1,
                fraction = (readCount.toFloat() / totalCh.toFloat()).coerceIn(0f, 1f),
                isCompleted = completed
            )
        }

        val activeDaysCount = dailyCounts.values.count { it > 0 }

        return BibleAtlasSummary(
            totalChaptersRead = totalChaptersRead,
            totalBibleChapters = totalBibleChapters,
            booksStarted = booksStarted,
            booksCompleted = booksCompleted,
            totalBooks = books.size,
            activeDaysCount = activeDaysCount,
            otBooksStarted = otStarted,
            ntBooksStarted = ntStarted,
            bookProgress = progressList
        )
    }
}

/**
 * Offline local repository tracking illuminated chapters read across all 66 books and
 * daily study activity counts for the guilt-free Study Chronicle heatmap.
 */
class StudyChronicleRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "crossthreads_chronicle_prefs"
        private const val KEY_READ_CHAPTERS = "read_chapter_keys"
        private const val KEY_DAILY_COUNTS_JSON = "daily_activity_counts_json"
        private const val KEY_DAILY_CHAPTER_DEDUPE = "daily_chapter_dedupe_keys"
        private const val KEY_SEEDED_V1 = "seeded_from_history_v1"
        private const val MAX_DEDUPE_ENTRIES = 120
    }

    fun getReadChapterKeys(): Set<String> =
        prefs.getStringSet(KEY_READ_CHAPTERS, emptySet())?.toSet() ?: emptySet()

    fun getDailyActivityCounts(): Map<String, Int> {
        val raw = prefs.getString(KEY_DAILY_COUNTS_JSON, null) ?: return emptyMap()
        val result = mutableMapOf<String, Int>()
        try {
            val json = JSONObject(raw)
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                result[key] = json.optInt(key, 0)
            }
        } catch (_: Exception) {
        }
        return result
    }

    fun recordChapterRead(
        bookId: String,
        chapter: Int,
        epochMs: Long = System.currentTimeMillis()
    ) {
        if (bookId.isBlank() || chapter <= 0) return
        val chapterKey = StudyChronicleLogic.chapterKey(bookId, chapter)
        val dayKey = StudyChronicleLogic.dayKeyFromEpoch(epochMs)
        val dedupeKey = "$dayKey|$chapterKey"

        val readSet = getReadChapterKeys().toMutableSet()
        readSet.add(chapterKey)

        val dedupeSet = (prefs.getStringSet(KEY_DAILY_CHAPTER_DEDUPE, emptySet()) ?: emptySet()).toMutableSet()
        val editor = prefs.edit().putStringSet(KEY_READ_CHAPTERS, readSet)

        if (dedupeSet.add(dedupeKey)) {
            val counts = getDailyActivityCounts().toMutableMap()
            counts[dayKey] = (counts[dayKey] ?: 0) + 1
            editor.putString(KEY_DAILY_COUNTS_JSON, serializeCounts(counts))
            // Keep dedupe set compact (only recent days matter)
            val trimmedDedupe = if (dedupeSet.size > MAX_DEDUPE_ENTRIES) {
                dedupeSet.sortedDescending().take(MAX_DEDUPE_ENTRIES).toSet()
            } else {
                dedupeSet
            }
            editor.putStringSet(KEY_DAILY_CHAPTER_DEDUPE, trimmedDedupe)
        }
        editor.apply()
    }

    fun recordStudyActivity(epochMs: Long = System.currentTimeMillis()) {
        val dayKey = StudyChronicleLogic.dayKeyFromEpoch(epochMs)
        val counts = getDailyActivityCounts().toMutableMap()
        counts[dayKey] = (counts[dayKey] ?: 0) + 1
        prefs.edit()
            .putString(KEY_DAILY_COUNTS_JSON, serializeCounts(counts))
            .apply()
    }

    fun seedFromExistingDataIfNeeded(
        history: List<ReadingHistoryItem>,
        journalTimestamps: List<Long>
    ) {
        if (prefs.getBoolean(KEY_SEEDED_V1, false)) return

        val readSet = getReadChapterKeys().toMutableSet()
        val counts = getDailyActivityCounts().toMutableMap()

        history.forEach { item ->
            readSet.add(StudyChronicleLogic.chapterKey(item.bookId, item.chapter))
            val dayKey = StudyChronicleLogic.dayKeyFromEpoch(item.visitedAtEpochMs)
            counts[dayKey] = (counts[dayKey] ?: 0) + 1
        }
        journalTimestamps.forEach { ts ->
            val dayKey = StudyChronicleLogic.dayKeyFromEpoch(ts)
            counts[dayKey] = (counts[dayKey] ?: 0) + 1
        }

        prefs.edit()
            .putStringSet(KEY_READ_CHAPTERS, readSet)
            .putString(KEY_DAILY_COUNTS_JSON, serializeCounts(counts))
            .putBoolean(KEY_SEEDED_V1, true)
            .apply()
    }

    private fun serializeCounts(counts: Map<String, Int>): String {
        val obj = JSONObject()
        counts.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }
}
