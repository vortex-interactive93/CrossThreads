package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.crossthreads.bible.data.model.BibleVerse

class BookmarkRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("crossthreads_bookmarks", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_BOOKMARKS = "bookmarked_verse_keys"
    }

    fun getBookmarkedVerseKeys(): Set<String> {
        return prefs.getStringSet(KEY_BOOKMARKS, emptySet()) ?: emptySet()
    }

    fun isBookmarked(canonicalKey: String): Boolean {
        return getBookmarkedVerseKeys().contains(canonicalKey)
    }

    fun toggleBookmark(canonicalKey: String): Boolean {
        val current = getBookmarkedVerseKeys().toMutableSet()
        val isNowBookmarked = if (current.contains(canonicalKey)) {
            current.remove(canonicalKey)
            false
        } else {
            current.add(canonicalKey)
            true
        }
        prefs.edit().putStringSet(KEY_BOOKMARKS, current).apply()
        return isNowBookmarked
    }

    fun addBookmarks(keys: Collection<String>): Int {
        val validKeys = keys.filter { it.isNotBlank() }
        if (validKeys.isEmpty()) return 0
        val current = getBookmarkedVerseKeys().toMutableSet()
        current.addAll(validKeys)
        prefs.edit().putStringSet(KEY_BOOKMARKS, current).apply()
        return validKeys.size
    }

    suspend fun getBookmarkedVerses(): List<BibleVerse> {
        val keys = getBookmarkedVerseKeys()
        return keys.mapNotNull { key -> BibleRepository.getVerseByKey(key) }
    }
}
