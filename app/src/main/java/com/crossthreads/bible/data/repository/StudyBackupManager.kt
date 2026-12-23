package com.crossthreads.bible.data.repository

import android.content.Context
import android.net.Uri
import com.crossthreads.bible.data.model.HighlightColor
import com.crossthreads.bible.data.model.JournalEntry
import com.crossthreads.bible.data.model.JournalType
import com.crossthreads.bible.data.model.SavedStudyTrail
import com.crossthreads.bible.data.model.TrailStop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupSummary(
    val bookmarkCount: Int,
    val annotationCount: Int,
    val planDayCount: Int,
    val audioPrefCount: Int,
    val journalEntryCount: Int = 0,
    val studyTrailCount: Int = 0
)

object StudyBackupManager {

    fun generateBackupFilename(): String {
        val dateStr = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "crossthreads_backup_$dateStr.json"
    }

    suspend fun exportToUri(context: Context, uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        try {
            val bookmarkRepo = BookmarkRepository(context)
            val annotationRepo = AnnotationRepository(context)
            val planRepo = ReadingPlanRepository(context)
            val audioPrefs = context.getSharedPreferences("crossthreads_audio_prefs", Context.MODE_PRIVATE)

            // Bookmarks
            val bookmarkKeys = bookmarkRepo.getBookmarkedVerseKeys()
            val bookmarksArray = JSONArray()
            bookmarkKeys.forEach { bookmarksArray.put(it) }

            // Annotations
            val annotationsArray = JSONArray()
            var annotationCount = 0
            val annotationPrefs = context.getSharedPreferences("crossthreads_annotations", Context.MODE_PRIVATE)
            for ((key, value) in annotationPrefs.all) {
                if (value is String) {
                    val ann = annotationRepo.getAnnotation(key)
                    if (ann != null) {
                        annotationCount++
                        val annObj = JSONObject().apply {
                            put("key", key)
                            put("color", ann.highlightColor?.name ?: "")
                            put("note", ann.noteText)
                            put("updatedAt", ann.updatedAt)
                        }
                        annotationsArray.put(annObj)
                    }
                }
            }

            // Reading Plans
            val plansObj = JSONObject().apply {
                put("activePlanId", planRepo.activePlanId)
                put("streak", planRepo.getCurrentStreak())
                put("lastCompletedTimestamp", context.getSharedPreferences("crossthreads_plans_prefs", Context.MODE_PRIVATE).getLong("last_completed_timestamp", 0L))

                val completedDaysObj = JSONObject()
                var totalPlanDays = 0
                planRepo.allPlans.forEach { plan ->
                    val daysSet = planRepo.getCompletedDayNumbers(plan.id)
                    totalPlanDays += daysSet.size
                    val daysArr = JSONArray()
                    daysSet.forEach { daysArr.put(it) }
                    completedDaysObj.put(plan.id, daysArr)
                }
                put("completedDays", completedDaysObj)
            }

            // Extended Reading Plans ("readingPlans")
            val readingPlansObj = JSONObject().apply {
                put("activePlanId", planRepo.activePlanId)
                val progressArray = JSONArray()
                planRepo.getAllProgressRecords().forEach { rec ->
                    val recObj = JSONObject().apply {
                        put("planId", rec.planId)
                        put("currentDay", rec.currentDay)
                        val daysArr = JSONArray()
                        rec.completedDays.sorted().forEach { daysArr.put(it) }
                        put("completedDays", daysArr)
                        put("lastUpdatedEpochMs", rec.lastUpdatedEpochMs)
                    }
                    progressArray.put(recObj)
                }
                put("progressByPlan", progressArray)
            }

            // Audio Prefs
            val audioObj = JSONObject().apply {
                put("selectedVoiceName", audioPrefs.getString("selected_voice_name", ""))
                put("speechRate", audioPrefs.getFloat("speech_rate", 1.0f).toDouble())
                put("pitch", audioPrefs.getFloat("pitch", 0.95f).toDouble())
                put("continuousPlayback", audioPrefs.getBoolean("continuous_playback", false))

                val favSet = audioPrefs.getStringSet("favorite_voice_names", emptySet()) ?: emptySet()
                val favArr = JSONArray()
                favSet.forEach { favArr.put(it) }
                put("favoriteVoices", favArr)
            }

            // Export Journal Entries ("journalEntries")
            val journalRepo = JournalRepository(context)
            val journalEntries = journalRepo.getAllEntries()
            val journalArray = JSONArray()
            journalEntries.forEach { entry ->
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
                    put("createdAtEpochMs", entry.createdAtEpochMs)
                    put("updatedAtEpochMs", entry.updatedAtEpochMs)
                }
                journalArray.put(obj)
            }

            // Export Saved Study Trails ("studyTrails")
            val studyTrailRepo = StudyTrailRepository(context)
            val savedTrails = studyTrailRepo.getAllTrails()
            val trailsArray = JSONArray()
            savedTrails.forEach { trail ->
                val obj = JSONObject().apply {
                    put("id", trail.id)
                    put("title", trail.title)
                    put("createdAtEpochMs", trail.createdAtEpochMs)
                    put("noteSummary", trail.noteSummary)

                    val stopsArray = JSONArray()
                    trail.stops.forEach { stop ->
                        val sObj = JSONObject().apply {
                            put("bookId", stop.bookId)
                            put("bookName", stop.bookName)
                            put("chapter", stop.chapter)
                            put("verseNumber", stop.verseNumber)
                        }
                        stopsArray.put(sObj)
                    }
                    put("stops", stopsArray)
                }
                trailsArray.put(obj)
            }

            val root = JSONObject().apply {
                put("version", 1)
                put("app", "CrossThreads")
                put("exportedAt", System.currentTimeMillis())
                put("bookmarks", bookmarksArray)
                put("annotations", annotationsArray)
                put("plans", plansObj)
                put("readingPlans", readingPlansObj)
                put("audioPrefs", audioObj)
                put("journalEntries", journalArray)
                put("studyTrails", trailsArray)
            }

            context.contentResolver.openOutputStream(uri)?.use { os ->
                OutputStreamWriter(os, Charsets.UTF_8).use { writer ->
                    writer.write(root.toString(2))
                }
            } ?: return@withContext Result.failure(Exception("Unable to open output stream"))

            val summary = BackupSummary(
                bookmarkCount = bookmarkKeys.size,
                annotationCount = annotationCount,
                planDayCount = plansObj.optJSONObject("completedDays")?.length() ?: 0,
                audioPrefCount = if (audioObj.length() > 0) 1 else 0,
                journalEntryCount = journalEntries.size,
                studyTrailCount = savedTrails.size
            )

            Result.success(summary)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importFromUri(context: Context, uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        try {
            val jsonText = StringBuilder()
            context.contentResolver.openInputStream(uri)?.use { isStream ->
                BufferedReader(InputStreamReader(isStream, Charsets.UTF_8)).use { reader ->
                    var line: String? = reader.readLine()
                    while (line != null) {
                        jsonText.append(line)
                        line = reader.readLine()
                    }
                }
            } ?: return@withContext Result.failure(Exception("Unable to open input stream"))

            val root = JSONObject(jsonText.toString())

            // Restore Bookmarks
            val bookmarkPrefs = context.getSharedPreferences("crossthreads_bookmarks", Context.MODE_PRIVATE)
            val currentBookmarks = bookmarkPrefs.getStringSet("bookmarked_verse_keys", emptySet())?.toMutableSet() ?: mutableSetOf()
            val bookmarksArray = root.optJSONArray("bookmarks")
            var restoredBookmarks = 0
            if (bookmarksArray != null) {
                for (i in 0 until bookmarksArray.length()) {
                    val key = bookmarksArray.optString(i)
                    if (key.isNotEmpty()) {
                        currentBookmarks.add(key)
                        restoredBookmarks++
                    }
                }
                bookmarkPrefs.edit().putStringSet("bookmarked_verse_keys", currentBookmarks).apply()
            }

            // Restore Annotations
            val annotationPrefs = context.getSharedPreferences("crossthreads_annotations", Context.MODE_PRIVATE)
            val annotationRepo = AnnotationRepository(context)
            val annotationsArray = root.optJSONArray("annotations")
            var restoredAnnotations = 0
            if (annotationsArray != null) {
                for (i in 0 until annotationsArray.length()) {
                    val obj = annotationsArray.optJSONObject(i) ?: continue
                    val key = obj.optString("key")
                    if (key.isNotEmpty()) {
                        val colorStr = obj.optString("color")
                        val color = if (colorStr.isNotEmpty()) {
                            try { HighlightColor.valueOf(colorStr) } catch (_: Exception) { null }
                        } else null
                        val note = obj.optString("note")

                        if (color != null) annotationRepo.setHighlight(key, color)
                        if (note.isNotEmpty()) annotationRepo.saveNote(key, note)
                        restoredAnnotations++
                    }
                }
            }

            // Restore Reading Plans (Supports both extended "readingPlans" and legacy "plans")
            val readingPlansObj = root.optJSONObject("readingPlans")
            var restoredPlanDays = 0

            if (readingPlansObj != null) {
                val planRepo = ReadingPlanRepository(context)
                val activeId = readingPlansObj.optString("activePlanId")
                if (activeId.isNotEmpty()) {
                    planRepo.activePlanId = activeId
                }

                val progressArray = readingPlansObj.optJSONArray("progressByPlan")
                if (progressArray != null) {
                    for (i in 0 until progressArray.length()) {
                        val recObj = progressArray.optJSONObject(i) ?: continue
                        val planId = recObj.optString("planId")
                        if (planId.isNotEmpty()) {
                            val currentDay = recObj.optInt("currentDay", 1)
                            val lastUpdated = recObj.optLong("lastUpdatedEpochMs", System.currentTimeMillis())
                            val completedArr = recObj.optJSONArray("completedDays")
                            val completedList = mutableListOf<Int>()
                            if (completedArr != null) {
                                for (j in 0 until completedArr.length()) {
                                    val dNum = completedArr.optInt(j)
                                    if (dNum > 0) {
                                        completedList.add(dNum)
                                        restoredPlanDays++
                                    }
                                }
                            }
                            planRepo.restoreProgressRecord(
                                com.crossthreads.bible.data.model.ReadingPlanProgressRecord(
                                    planId = planId,
                                    currentDay = currentDay,
                                    completedDays = completedList,
                                    lastUpdatedEpochMs = lastUpdated
                                )
                            )
                        }
                    }
                }
            } else {
                // Fallback for older backup files
                val plansObj = root.optJSONObject("plans")
                if (plansObj != null) {
                    val planRepo = ReadingPlanRepository(context)
                    val activeId = plansObj.optString("activePlanId")
                    if (activeId.isNotEmpty()) {
                        planRepo.activePlanId = activeId
                    }

                    val completedDaysObj = plansObj.optJSONObject("completedDays")
                    if (completedDaysObj != null) {
                        val keys = completedDaysObj.keys()
                        while (keys.hasNext()) {
                            val pId = keys.next()
                            val arr = completedDaysObj.optJSONArray(pId)
                            if (arr != null) {
                                for (i in 0 until arr.length()) {
                                    val dayNum = arr.optInt(i)
                                    if (dayNum > 0) {
                                        planRepo.markDayCompleted(pId, dayNum, true)
                                        restoredPlanDays++
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Restore Journal Entries if present ("journalEntries")
            val journalArray = root.optJSONArray("journalEntries")
            var restoredJournalEntries = 0
            if (journalArray != null) {
                val journalRepo = JournalRepository(context)
                val restoredJournal = mutableListOf<JournalEntry>()
                for (i in 0 until journalArray.length()) {
                    val obj = journalArray.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    if (id.isNotEmpty()) {
                        val typeStr = obj.optString("entryType", JournalType.REFLECTION.name)
                        val type = try { JournalType.valueOf(typeStr) } catch (_: Exception) { JournalType.REFLECTION }

                        restoredJournal.add(
                            JournalEntry(
                                id = id,
                                entryType = type,
                                title = obj.optString("title", ""),
                                body = obj.optString("body", ""),
                                canonicalKey = if (obj.has("canonicalKey") && !obj.isNull("canonicalKey")) obj.getString("canonicalKey") else null,
                                bookId = if (obj.has("bookId") && !obj.isNull("bookId")) obj.getString("bookId") else null,
                                chapter = if (obj.has("chapter") && !obj.isNull("chapter")) obj.getInt("chapter") else null,
                                verseNumber = if (obj.has("verseNumber") && !obj.isNull("verseNumber")) obj.getInt("verseNumber") else null,
                                referenceLabel = if (obj.has("referenceLabel") && !obj.isNull("referenceLabel")) obj.getString("referenceLabel") else null,
                                isAnswered = obj.optBoolean("isAnswered", false),
                                createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis()),
                                updatedAtEpochMs = obj.optLong("updatedAtEpochMs", System.currentTimeMillis())
                            )
                        )
                        restoredJournalEntries++
                    }
                }
                if (restoredJournal.isNotEmpty()) {
                    journalRepo.saveList(restoredJournal)
                }
            }

            // Restore Study Trails if present ("studyTrails")
            val trailsArray = root.optJSONArray("studyTrails")
            var restoredTrailsCount = 0
            if (trailsArray != null) {
                val studyTrailRepo = StudyTrailRepository(context)
                val restoredTrails = mutableListOf<SavedStudyTrail>()
                for (i in 0 until trailsArray.length()) {
                    val obj = trailsArray.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    if (id.isNotEmpty()) {
                        val title = obj.optString("title", "")
                        val createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis())
                        val noteSummary = obj.optString("noteSummary", "")

                        val stopsList = mutableListOf<TrailStop>()
                        val stopsArr = obj.optJSONArray("stops")
                        if (stopsArr != null) {
                            for (j in 0 until stopsArr.length()) {
                                val sObj = stopsArr.optJSONObject(j) ?: continue
                                stopsList.add(
                                    TrailStop(
                                        bookId = sObj.getString("bookId"),
                                        bookName = sObj.optString("bookName", sObj.getString("bookId")),
                                        chapter = sObj.getInt("chapter"),
                                        verseNumber = sObj.getInt("verseNumber")
                                    )
                                )
                            }
                        }

                        restoredTrails.add(
                            SavedStudyTrail(
                                id = id,
                                title = title,
                                createdAtEpochMs = createdAtEpochMs,
                                stops = stopsList,
                                noteSummary = noteSummary
                            )
                        )
                        restoredTrailsCount++
                    }
                }
                if (restoredTrails.isNotEmpty()) {
                    studyTrailRepo.saveList(restoredTrails)
                }
            }

            // Restore Audio Prefs
            val audioObj = root.optJSONObject("audioPrefs")
            if (audioObj != null) {
                val audioPrefs = context.getSharedPreferences("crossthreads_audio_prefs", Context.MODE_PRIVATE)
                val editor = audioPrefs.edit()

                val voice = audioObj.optString("selectedVoiceName")
                if (voice.isNotEmpty()) editor.putString("selected_voice_name", voice)

                if (audioObj.has("speechRate")) editor.putFloat("speech_rate", audioObj.optDouble("speechRate").toFloat())
                if (audioObj.has("pitch")) editor.putFloat("pitch", audioObj.optDouble("pitch").toFloat())
                if (audioObj.has("continuousPlayback")) editor.putBoolean("continuous_playback", audioObj.optBoolean("continuousPlayback"))

                val favArr = audioObj.optJSONArray("favoriteVoices")
                if (favArr != null) {
                    val favSet = mutableSetOf<String>()
                    for (i in 0 until favArr.length()) {
                        val fv = favArr.optString(i)
                        if (fv.isNotEmpty()) favSet.add(fv)
                    }
                    editor.putStringSet("favorite_voice_names", favSet)
                }
                editor.apply()
            }

            val summary = BackupSummary(
                bookmarkCount = restoredBookmarks,
                annotationCount = restoredAnnotations,
                planDayCount = restoredPlanDays,
                audioPrefCount = if (audioObj != null) 1 else 0,
                journalEntryCount = restoredJournalEntries,
                studyTrailCount = restoredTrailsCount
            )

            Result.success(summary)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
