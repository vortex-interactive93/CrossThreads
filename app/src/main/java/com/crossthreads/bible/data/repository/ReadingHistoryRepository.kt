package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.crossthreads.bible.data.model.ReadingHistoryItem
import org.json.JSONArray
import org.json.JSONObject

class ReadingHistoryRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("crossthreads_history_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_HISTORY_JSON = "reading_history_json"
        private const val MAX_HISTORY_ITEMS = 25
    }

    fun getHistory(): List<ReadingHistoryItem> {
        val jsonStr = prefs.getString(KEY_HISTORY_JSON, null) ?: return emptyList()
        val list = mutableListOf<ReadingHistoryItem>()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    ReadingHistoryItem(
                        bookId = obj.getString("bookId"),
                        bookName = obj.optString("bookName", obj.getString("bookId")),
                        chapter = obj.getInt("chapter"),
                        verseNumber = obj.optInt("verseNumber", 1),
                        previewSnippet = obj.optString("previewSnippet", ""),
                        visitedAtEpochMs = obj.optLong("visitedAtEpochMs", System.currentTimeMillis())
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    fun recordVisit(item: ReadingHistoryItem) {
        val current = getHistory().toMutableList()
        current.removeAll { it.bookId == item.bookId && it.chapter == item.chapter }
        current.add(0, item)

        val trimmed = if (current.size > MAX_HISTORY_ITEMS) current.take(MAX_HISTORY_ITEMS) else current
        saveHistoryList(trimmed)
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY_JSON).apply()
    }

    fun saveHistoryList(list: List<ReadingHistoryItem>) {
        val array = JSONArray()
        list.forEach { item ->
            val obj = JSONObject().apply {
                put("bookId", item.bookId)
                put("bookName", item.bookName)
                put("chapter", item.chapter)
                put("verseNumber", item.verseNumber)
                put("previewSnippet", item.previewSnippet)
                put("visitedAtEpochMs", item.visitedAtEpochMs)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_HISTORY_JSON, array.toString()).apply()
    }
}
