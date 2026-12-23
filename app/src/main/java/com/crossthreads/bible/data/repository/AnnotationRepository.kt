package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.HighlightColor
import com.crossthreads.bible.data.model.VerseAnnotation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class AnnotationRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("crossthreads_annotations", Context.MODE_PRIVATE)

    fun getAnnotation(canonicalKey: String): VerseAnnotation? {
        val raw = prefs.getString(canonicalKey, null) ?: return null
        return try {
            val json = JSONObject(raw)
            val colorStr = json.optString("color", "")
            val color = if (colorStr.isNotEmpty()) {
                try { HighlightColor.valueOf(colorStr) } catch (e: Exception) {
                    Log.e("CrossThreadsAnnotate", "Failed to parse HighlightColor: '$colorStr' for key: '$canonicalKey'", e)
                    null
                }
            } else null
            val note = json.optString("note", "")
            val updatedAt = json.optLong("updatedAt", System.currentTimeMillis())

            if (color == null && note.isEmpty()) {
                null
            } else {
                VerseAnnotation(canonicalKey, color, note, updatedAt)
            }
        } catch (e: Exception) {
            Log.e("CrossThreadsAnnotate", "Failed to parse JSON for key: '$canonicalKey'", e)
            null
        }
    }

    fun setHighlight(canonicalKey: String, color: HighlightColor?) {
        Log.d("CrossThreadsAnnotate", "setHighlight called: key='$canonicalKey', color=${color?.name}")
        val existing = getAnnotation(canonicalKey)
        val noteText = existing?.noteText ?: ""
        saveAnnotation(canonicalKey, color, noteText)
    }

    fun saveNote(canonicalKey: String, noteText: String) {
        Log.d("CrossThreadsAnnotate", "saveNote called: key='$canonicalKey', length=${noteText.length}")
        val existing = getAnnotation(canonicalKey)
        val color = existing?.highlightColor
        saveAnnotation(canonicalKey, color, noteText.trim())
    }

    fun deleteNote(canonicalKey: String) {
        Log.d("CrossThreadsAnnotate", "deleteNote called: key='$canonicalKey'")
        val existing = getAnnotation(canonicalKey)
        if (existing != null) {
            saveAnnotation(canonicalKey, existing.highlightColor, "")
        }
    }

    private fun saveAnnotation(
        canonicalKey: String,
        color: HighlightColor?,
        noteText: String,
        updatedAt: Long = System.currentTimeMillis()
    ) {
        if (color == null && noteText.isEmpty()) {
            prefs.edit().remove(canonicalKey).apply()
            Log.d("CrossThreadsAnnotate", "Removed annotation for key='$canonicalKey'")
            return
        }

        try {
            val json = JSONObject().apply {
                put("color", color?.name ?: "")
                put("note", noteText)
                put("updatedAt", updatedAt)
            }
            prefs.edit().putString(canonicalKey, json.toString()).apply()
            Log.d("CrossThreadsAnnotate", "Saved annotation for key='$canonicalKey', json=$json")
        } catch (e: Exception) {
            Log.e("CrossThreadsAnnotate", "Failed to save annotation for key='$canonicalKey'", e)
        }
    }

    fun getAllAnnotations(): List<VerseAnnotation> {
        val result = mutableListOf<VerseAnnotation>()
        for ((key, value) in prefs.all) {
            if (value is String) {
                getAnnotation(key)?.let { result.add(it) }
            }
        }
        return result.sortedByDescending { it.updatedAt }
    }

    fun restoreAnnotation(annotation: VerseAnnotation) {
        if (annotation.canonicalKey.isBlank()) return
        if (annotation.highlightColor == null && annotation.noteText.isEmpty()) return
        saveAnnotation(
            canonicalKey = annotation.canonicalKey,
            color = annotation.highlightColor,
            noteText = annotation.noteText,
            updatedAt = annotation.updatedAt
        )
    }

    fun getAnnotationsForChapter(bookId: String, chapter: Int): Map<String, VerseAnnotation> {
        val prefix = "$bookId $chapter:"
        val map = mutableMapOf<String, VerseAnnotation>()
        val all = prefs.all
        Log.d("CrossThreadsAnnotate", "getAnnotationsForChapter: bookId='$bookId', chapter=$chapter, prefix='$prefix', totalPrefsKeys=${all.size}")
        for ((key, value) in all) {
            if (key.startsWith(prefix, ignoreCase = true) && value is String) {
                val ann = getAnnotation(key)
                if (ann != null) {
                    map[key] = ann
                    Log.d("CrossThreadsAnnotate", "Found matching chapter annotation: key='$key', color=${ann.highlightColor?.name}")
                }
            }
        }
        Log.d("CrossThreadsAnnotate", "getAnnotationsForChapter returned ${map.size} annotations")
        return map
    }

    suspend fun getAllAnnotatedVerses(): List<Pair<VerseAnnotation, BibleVerse>> = withContext(Dispatchers.IO) {
        val list = mutableListOf<Pair<VerseAnnotation, BibleVerse>>()
        val allKeys = prefs.all.keys
        for (key in allKeys) {
            val ann = getAnnotation(key)
            if (ann != null) {
                val verse = BibleRepository.getVerseByKey(key)
                if (verse != null) {
                    list.add(Pair(ann, verse))
                }
            }
        }
        list.sortedByDescending { it.first.updatedAt }
    }
}
