package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.crossthreads.bible.ui.theme.ThemeMode

class ReaderPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("crossthreads_reader_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_LAST_BOOK_ID = "last_book_id"
        private const val KEY_LAST_CHAPTER = "last_chapter"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_FONT_SIZE_SP = "font_size_sp"
        private const val KEY_WORDS_OF_CHRIST = "words_of_christ_enabled"
    }

    var lastBookId: String
        get() = prefs.getString(KEY_LAST_BOOK_ID, "JHN") ?: "JHN"
        set(value) = prefs.edit().putString(KEY_LAST_BOOK_ID, value).apply()

    var lastChapter: Int
        get() = prefs.getInt(KEY_LAST_CHAPTER, 1)
        set(value) = prefs.edit().putInt(KEY_LAST_CHAPTER, value).apply()

    var themeMode: ThemeMode
        get() {
            val name = prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name) ?: ThemeMode.DARK.name
            return try {
                ThemeMode.valueOf(name)
            } catch (e: Exception) {
                ThemeMode.DARK
            }
        }
        set(value) = prefs.edit().putString(KEY_THEME_MODE, value.name).apply()

    var fontSizeSp: Float
        get() = prefs.getFloat(KEY_FONT_SIZE_SP, 18f)
        set(value) = prefs.edit().putFloat(KEY_FONT_SIZE_SP, value).apply()

    var wordsOfChristEnabled: Boolean
        get() = prefs.getBoolean(KEY_WORDS_OF_CHRIST, true)
        set(value) = prefs.edit().putBoolean(KEY_WORDS_OF_CHRIST, value).apply()
}
