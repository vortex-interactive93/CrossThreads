package com.crossthreads.bible.data.repository

import android.content.Context
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.BookOverview
import com.crossthreads.bible.data.model.StudyNote
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class StudyNoteRepository(private val context: Context) {

    companion object {
        fun makeKey(bookId: String, chapter: Int, verseNumber: Int): String {
            return "${bookId.uppercase(Locale.US)} $chapter:$verseNumber"
        }
    }

    val allStudyNotes: Map<String, StudyNote> by lazy { loadNotesFromAssets() }
    val allBookOverviews: Map<String, BookOverview> by lazy { loadOverviewsFromAssets() }
    val chapterVerseMap: Map<String, Set<Int>> by lazy { buildChapterVerseMap() }

    private fun normalizeKey(rawKey: String): String {
        val parts = rawKey.replace(".", " ").trim().split(Regex("""[\s:]+"""))
        if (parts.size >= 3) {
            val bId = parts[0].uppercase(Locale.US)
            val ch = parts[1]
            val v = parts[2]
            return "$bId $ch:$v"
        }
        return rawKey.trim().uppercase(Locale.US)
    }

    private fun loadNotesFromAssets(): Map<String, StudyNote> {
        val map = mutableMapOf<String, StudyNote>()
        try {
            val jsonStr = context.assets.open("scripture_insights/curated_study_notes.json")
                .bufferedReader()
                .use { it.readText() }
            val root = JSONObject(jsonStr)
            val array = root.optJSONArray("studyNotes") ?: JSONArray()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val key = obj.getString("canonicalKey")
                val parts = key.replace(".", " ").trim().split(Regex("""[\s:]+"""))
                val normKey = if (parts.size >= 3) {
                    val bId = parts[0].uppercase(Locale.US)
                    val ch = parts[1].toIntOrNull() ?: 1
                    val v = parts[2].toIntOrNull() ?: 1
                    makeKey(bId, ch, v)
                } else normalizeKey(key)

                val note = StudyNote(
                    canonicalKey = normKey,
                    referenceLabel = obj.getString("referenceLabel"),
                    contextNote = obj.getString("contextNote"),
                    applicationNote = obj.getString("applicationNote")
                )
                map[normKey] = note
                map[key] = note
                val altKey = key.replace(".", " ")
                map[altKey] = note
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return map
    }

    private fun loadOverviewsFromAssets(): Map<String, BookOverview> {
        val map = mutableMapOf<String, BookOverview>()
        try {
            val jsonStr = context.assets.open("scripture_insights/book_overviews.json")
                .bufferedReader()
                .use { it.readText() }

            val trimStr = jsonStr.trim()
            val array = if (trimStr.startsWith("[")) {
                JSONArray(trimStr)
            } else {
                val root = JSONObject(trimStr)
                root.optJSONArray("bookOverviews") ?: JSONArray()
            }

            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val bId = obj.getString("bookId").uppercase(Locale.US)
                val overview = BookOverview(
                    bookId = bId,
                    bookName = obj.getString("bookName"),
                    authorDate = obj.getString("authorDate"),
                    themeSummary = obj.getString("themeSummary"),
                    keyThreads = obj.getString("keyThreads")
                )
                map[bId] = overview
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return map
    }

    private fun buildChapterVerseMap(): Map<String, Set<Int>> {
        val map = mutableMapOf<String, MutableSet<Int>>()
        allStudyNotes.values.forEach { note ->
            val parts = note.canonicalKey.replace(".", " ").split(Regex("""[\s:]+"""))
            if (parts.size >= 3) {
                val bId = parts[0].uppercase(Locale.US)
                val ch = parts[1].toIntOrNull()
                val v = parts[2].toIntOrNull()
                if (ch != null && v != null) {
                    val chKey = "$bId $ch"
                    map.getOrPut(chKey) { mutableSetOf() }.add(v)
                }
            }
        }
        return map
    }

    fun getStudyNoteVerseNumbers(bookId: String, chapter: Int): Set<Int> {
        val chKey = "${bookId.uppercase(Locale.US)} $chapter"
        return chapterVerseMap[chKey] ?: emptySet()
    }

    fun getStudyNoteForVerse(bookId: String, chapter: Int, verseNumber: Int): StudyNote? {
        val key = makeKey(bookId, chapter, verseNumber)
        val direct = allStudyNotes[key]
        if (direct != null) return direct
        return getStudyNote(key)
    }

    fun getStudyNote(verse: BibleVerse): StudyNote? {
        return getStudyNoteForVerse(verse.bookId, verse.chapter, verse.verseNumber)
    }

    fun hasStudyNote(canonicalKey: String): Boolean {
        val normKey = normalizeKey(canonicalKey)
        if (allStudyNotes.containsKey(normKey)) return true
        if (allStudyNotes.containsKey(canonicalKey)) return true
        val altKey = canonicalKey.replace(".", " ")
        return allStudyNotes.containsKey(altKey)
    }

    fun getStudyNote(canonicalKey: String): StudyNote? {
        val normKey = normalizeKey(canonicalKey)
        val directNorm = allStudyNotes[normKey]
        if (directNorm != null) return directNorm
        val directRaw = allStudyNotes[canonicalKey]
        if (directRaw != null) return directRaw
        val altKey = canonicalKey.replace(".", " ")
        return allStudyNotes[altKey]
    }

    fun getBookOverview(bookId: String): BookOverview? {
        return allBookOverviews[bookId.uppercase(Locale.US)]
    }
}
