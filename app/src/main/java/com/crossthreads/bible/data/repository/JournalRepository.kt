package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.crossthreads.bible.data.model.JournalEntry
import com.crossthreads.bible.data.model.JournalType
import com.crossthreads.bible.data.model.PrayerCategory
import org.json.JSONArray
import org.json.JSONObject

class JournalRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("crossthreads_journal_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_JOURNAL_JSON = "journal_entries_json"
    }

    fun getAllEntries(): List<JournalEntry> {
        val jsonStr = prefs.getString(KEY_JOURNAL_JSON, null) ?: return emptyList()
        val list = mutableListOf<JournalEntry>()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val typeStr = obj.optString("entryType", JournalType.REFLECTION.name)
                val type = try { JournalType.valueOf(typeStr) } catch (_: Exception) { JournalType.REFLECTION }

                list.add(
                    JournalEntry(
                        id = obj.getString("id"),
                        entryType = type,
                        title = obj.optString("title", ""),
                        body = obj.optString("body", ""),
                        canonicalKey = if (obj.has("canonicalKey") && !obj.isNull("canonicalKey")) obj.getString("canonicalKey") else null,
                        bookId = if (obj.has("bookId") && !obj.isNull("bookId")) obj.getString("bookId") else null,
                        chapter = if (obj.has("chapter") && !obj.isNull("chapter")) obj.getInt("chapter") else null,
                        verseNumber = if (obj.has("verseNumber") && !obj.isNull("verseNumber")) obj.getInt("verseNumber") else null,
                        referenceLabel = if (obj.has("referenceLabel") && !obj.isNull("referenceLabel")) obj.getString("referenceLabel") else null,
                        isAnswered = obj.optBoolean("isAnswered", false),
                        category = PrayerCategory.fromName(obj.optString("category", PrayerCategory.GENERAL.name)),
                        answeredAtEpochMs = if (obj.has("answeredAtEpochMs") && !obj.isNull("answeredAtEpochMs")) {
                            obj.optLong("answeredAtEpochMs")
                        } else null,
                        createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis()),
                        updatedAtEpochMs = obj.optLong("updatedAtEpochMs", System.currentTimeMillis())
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list.sortedByDescending { it.updatedAtEpochMs }
    }

    fun saveEntry(entry: JournalEntry) {
        val current = getAllEntries().toMutableList()
        current.removeAll { it.id == entry.id }
        current.add(0, entry.copy(updatedAtEpochMs = System.currentTimeMillis()))
        saveList(current)
    }

    fun deleteEntry(id: String) {
        val current = getAllEntries().toMutableList()
        current.removeAll { it.id == id }
        saveList(current)
    }

    fun toggleAnswered(id: String) {
        val current = getAllEntries().toMutableList()
        val index = current.indexOfFirst { it.id == id }
        if (index != -1) {
            val old = current[index]
            val nowAnswered = !old.isAnswered
            current[index] = old.copy(
                isAnswered = nowAnswered,
                answeredAtEpochMs = if (nowAnswered) System.currentTimeMillis() else null,
                updatedAtEpochMs = System.currentTimeMillis()
            )
            saveList(current)
        }
    }

    fun getEntriesForVerse(canonicalKey: String): List<JournalEntry> {
        return getAllEntries().filter { it.canonicalKey == canonicalKey }
    }

    fun saveList(list: List<JournalEntry>) {
        val array = JSONArray()
        list.forEach { entry ->
            val obj = JSONObject().apply {
                put("id", entry.id)
                put("entryType", entry.entryType.name)
                put("title", entry.title)
                put("body", entry.body)
                if (entry.canonicalKey != null) put("canonicalKey", entry.canonicalKey)
                if (entry.bookId != null) put("bookId", entry.bookId)
                if (entry.chapter != null) put("chapter", entry.chapter)
                if (entry.verseNumber != null) put("verseNumber", entry.verseNumber)
                if (entry.referenceLabel != null) put("referenceLabel", entry.referenceLabel)
                put("isAnswered", entry.isAnswered)
                put("category", entry.category.name)
                if (entry.answeredAtEpochMs != null) put("answeredAtEpochMs", entry.answeredAtEpochMs)
                put("createdAtEpochMs", entry.createdAtEpochMs)
                put("updatedAtEpochMs", entry.updatedAtEpochMs)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_JOURNAL_JSON, array.toString()).apply()
    }
}
