package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.crossthreads.bible.ui.theme.ThemeMode

enum class LineSpacingMode(val title: String, val multiplier: Float) {
    COMPACT("Compact", 1.35f),
    COMFORTABLE("Comfortable", 1.55f),
    SPACIOUS("Spacious", 1.75f)
}

class ReaderPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("crossthreads_reader_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_LAST_BOOK_ID = "last_book_id"
        private const val KEY_LAST_CHAPTER = "last_chapter"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_FONT_SIZE_SP = "font_size_sp"
        private const val KEY_WORDS_OF_CHRIST = "words_of_christ_enabled"
        private const val KEY_CLEAN_READER_MODE = "clean_reader_mode"
        private const val KEY_LINE_SPACING_MODE = "line_spacing_mode"
        private const val KEY_USE_SERIF_SCRIPTURE = "use_serif_scripture"
        private const val KEY_SHOW_VERSE_NUMBERS = "show_verse_numbers"
        private const val KEY_DROP_CAP_ENABLED = "drop_cap_enabled"
        private const val KEY_TRANSLATION_CODE = "active_translation_code"
        private const val KEY_HAS_COMPLETED_ONBOARDING = "has_completed_onboarding"
        private const val KEY_DISMISSED_TIPS = "dismissed_section_tips"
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

    var cleanReaderMode: Boolean
        get() = prefs.getBoolean(KEY_CLEAN_READER_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_CLEAN_READER_MODE, value).apply()

    var lineSpacingMode: LineSpacingMode
        get() {
            val name = prefs.getString(KEY_LINE_SPACING_MODE, LineSpacingMode.COMFORTABLE.name) ?: LineSpacingMode.COMFORTABLE.name
            return try {
                LineSpacingMode.valueOf(name)
            } catch (e: Exception) {
                LineSpacingMode.COMFORTABLE
            }
        }
        set(value) = prefs.edit().putString(KEY_LINE_SPACING_MODE, value.name).apply()

    var useSerifScripture: Boolean
        get() = prefs.getBoolean(KEY_USE_SERIF_SCRIPTURE, true)
        set(value) = prefs.edit().putBoolean(KEY_USE_SERIF_SCRIPTURE, value).apply()

    var showVerseNumbers: Boolean
        get() = prefs.getBoolean(KEY_SHOW_VERSE_NUMBERS, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_VERSE_NUMBERS, value).apply()

    var dropCapEnabled: Boolean
        get() = prefs.getBoolean(KEY_DROP_CAP_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_DROP_CAP_ENABLED, value).apply()

    var activeTranslationCode: String
        get() = prefs.getString(KEY_TRANSLATION_CODE, BibleTranslation.BSB.code) ?: BibleTranslation.BSB.code
        set(value) = prefs.edit().putString(KEY_TRANSLATION_CODE, value).apply()

    var hasCompletedOnboarding: Boolean
        get() = prefs.getBoolean(KEY_HAS_COMPLETED_ONBOARDING, false)
        set(value) = prefs.edit().putBoolean(KEY_HAS_COMPLETED_ONBOARDING, value).apply()

    fun isSectionTipDismissed(sectionKey: String): Boolean {
        val dismissed = prefs.getStringSet(KEY_DISMISSED_TIPS, emptySet()) ?: emptySet()
        return dismissed.contains(sectionKey)
    }

    fun dismissSectionTip(sectionKey: String) {
        val updated = (prefs.getStringSet(KEY_DISMISSED_TIPS, emptySet()) ?: emptySet()).toMutableSet()
        updated.add(sectionKey)
        prefs.edit().putStringSet(KEY_DISMISSED_TIPS, updated).apply()
    }

    fun resetAllSectionTips() {
        prefs.edit().remove(KEY_DISMISSED_TIPS).apply()
    }
}
