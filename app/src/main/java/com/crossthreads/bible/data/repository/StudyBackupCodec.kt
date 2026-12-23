package com.crossthreads.bible.data.repository

import com.crossthreads.bible.data.model.HighlightColor
import com.crossthreads.bible.data.model.JournalEntry
import com.crossthreads.bible.data.model.JournalType
import com.crossthreads.bible.data.model.PrayerCategory
import com.crossthreads.bible.data.model.ReadingPlanProgressRecord
import com.crossthreads.bible.data.model.SavedStudyTrail
import com.crossthreads.bible.data.model.TrailStop
import com.crossthreads.bible.data.model.VerseAnnotation
import org.json.JSONArray
import org.json.JSONObject

data class LegacyPlansBackup(
    val activePlanId: String = "",
    val streak: Int = 1,
    val lastCompletedTimestamp: Long = 0L,
    val completedDaysByPlan: Map<String, Set<Int>> = emptyMap()
)

data class StudyBackupPayload(
    val version: Int = StudyBackupCodec.CURRENT_VERSION,
    val exportedAt: Long = System.currentTimeMillis(),
    val bookmarks: Set<String> = emptySet(),
    val annotations: List<VerseAnnotation> = emptyList(),
    val activePlanId: String? = null,
    val legacyPlans: LegacyPlansBackup? = null,
    val planProgressRecords: List<ReadingPlanProgressRecord> = emptyList(),
    val audioPrefs: AudioPreferencesSnapshot? = null,
    val journalEntries: List<JournalEntry> = emptyList(),
    val studyTrails: List<SavedStudyTrail> = emptyList()
)

/**
 * Pure JSON encoder/decoder for CrossThreads user study backups.
 * Keeps serialization decoupled from Android Context / SharedPreferences and 100% backward-compatible
 * with both v1 extended `"readingPlans"` and legacy `"plans"` backup files.
 */
object StudyBackupCodec {

    const val CURRENT_VERSION = 1
    private const val APP_NAME = "CrossThreads"

    fun encode(payload: StudyBackupPayload, indentSpaces: Int = 2): String {
        val bookmarksArray = JSONArray()
        payload.bookmarks.forEach { bookmarksArray.put(it) }

        val annotationsArray = JSONArray()
        payload.annotations.forEach { ann ->
            annotationsArray.put(
                JSONObject().apply {
                    put("key", ann.canonicalKey)
                    put("color", ann.highlightColor?.name ?: "")
                    put("note", ann.noteText)
                    put("updatedAt", ann.updatedAt)
                }
            )
        }

        val plansObj = JSONObject().apply {
            val legacy = payload.legacyPlans
            put("activePlanId", payload.activePlanId ?: legacy?.activePlanId.orEmpty())
            put("streak", legacy?.streak ?: 1)
            put("lastCompletedTimestamp", legacy?.lastCompletedTimestamp ?: 0L)

            val completedDaysObj = JSONObject()
            legacy?.completedDaysByPlan?.forEach { (planId, daysSet) ->
                val daysArr = JSONArray()
                daysSet.sorted().forEach { daysArr.put(it) }
                completedDaysObj.put(planId, daysArr)
            }
            put("completedDays", completedDaysObj)
        }

        val readingPlansObj = JSONObject().apply {
            put("activePlanId", payload.activePlanId.orEmpty())
            val progressArray = JSONArray()
            payload.planProgressRecords.forEach { rec ->
                progressArray.put(
                    JSONObject().apply {
                        put("planId", rec.planId)
                        put("currentDay", rec.currentDay)
                        val daysArr = JSONArray()
                        rec.completedDays.sorted().forEach { daysArr.put(it) }
                        put("completedDays", daysArr)
                        put("lastUpdatedEpochMs", rec.lastUpdatedEpochMs)
                    }
                )
            }
            put("progressByPlan", progressArray)
        }

        val journalArray = JSONArray()
        payload.journalEntries.forEach { entry ->
            journalArray.put(
                JSONObject().apply {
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
            )
        }

        val trailsArray = JSONArray()
        payload.studyTrails.forEach { trail ->
            val stopsArray = JSONArray()
            trail.stops.forEach { stop ->
                stopsArray.put(
                    JSONObject().apply {
                        put("bookId", stop.bookId)
                        put("bookName", stop.bookName)
                        put("chapter", stop.chapter)
                        put("verseNumber", stop.verseNumber)
                    }
                )
            }
            trailsArray.put(
                JSONObject().apply {
                    put("id", trail.id)
                    put("title", trail.title)
                    put("createdAtEpochMs", trail.createdAtEpochMs)
                    put("noteSummary", trail.noteSummary)
                    put("stops", stopsArray)
                }
            )
        }

        val root = JSONObject().apply {
            put("version", payload.version)
            put("app", APP_NAME)
            put("exportedAt", payload.exportedAt)
            put("bookmarks", bookmarksArray)
            put("annotations", annotationsArray)
            put("plans", plansObj)
            put("readingPlans", readingPlansObj)
            payload.audioPrefs?.let { audio ->
                put(
                    "audioPrefs",
                    JSONObject().apply {
                        put("selectedVoiceName", audio.selectedVoiceName)
                        put("speechRate", audio.speechRate.toDouble())
                        put("pitch", audio.pitch.toDouble())
                        put("continuousPlayback", audio.continuousPlayback)
                        val favArr = JSONArray()
                        audio.favoriteVoices.sorted().forEach { favArr.put(it) }
                        put("favoriteVoices", favArr)
                    }
                )
            }
            put("journalEntries", journalArray)
            put("studyTrails", trailsArray)
        }

        return root.toString(indentSpaces)
    }

    fun decode(jsonText: String): StudyBackupPayload {
        val root = JSONObject(jsonText)
        val now = System.currentTimeMillis()

        val bookmarks = linkedSetOf<String>()
        root.optJSONArray("bookmarks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val key = arr.optString(i)
                if (key.isNotEmpty()) bookmarks.add(key)
            }
        }

        val annotations = mutableListOf<VerseAnnotation>()
        root.optJSONArray("annotations")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val key = obj.optString("key")
                if (key.isEmpty()) continue
                val colorStr = obj.optString("color")
                val color = if (colorStr.isNotEmpty()) {
                    try { HighlightColor.valueOf(colorStr) } catch (_: Exception) { null }
                } else null
                val note = obj.optString("note")
                val updatedAt = obj.optLong("updatedAt", now)
                annotations.add(
                    VerseAnnotation(
                        canonicalKey = key,
                        highlightColor = color,
                        noteText = note,
                        updatedAt = updatedAt
                    )
                )
            }
        }

        var activePlanId: String? = null
        val progressRecords = mutableListOf<ReadingPlanProgressRecord>()
        var legacyPlans: LegacyPlansBackup? = null

        val readingPlansObj = root.optJSONObject("readingPlans")
        if (readingPlansObj != null) {
            val activeId = readingPlansObj.optString("activePlanId")
            if (activeId.isNotEmpty()) activePlanId = activeId

            readingPlansObj.optJSONArray("progressByPlan")?.let { progressArray ->
                for (i in 0 until progressArray.length()) {
                    val recObj = progressArray.optJSONObject(i) ?: continue
                    val planId = recObj.optString("planId")
                    if (planId.isEmpty()) continue
                    val currentDay = recObj.optInt("currentDay", 1)
                    val lastUpdated = recObj.optLong("lastUpdatedEpochMs", now)
                    val completedList = mutableListOf<Int>()
                    recObj.optJSONArray("completedDays")?.let { completedArr ->
                        for (j in 0 until completedArr.length()) {
                            val dayNum = completedArr.optInt(j)
                            if (dayNum > 0) completedList.add(dayNum)
                        }
                    }
                    progressRecords.add(
                        ReadingPlanProgressRecord(
                            planId = planId,
                            currentDay = currentDay,
                            completedDays = completedList,
                            lastUpdatedEpochMs = lastUpdated
                        )
                    )
                }
            }
        } else {
            root.optJSONObject("plans")?.let { plansObj ->
                val activeId = plansObj.optString("activePlanId")
                if (activeId.isNotEmpty()) activePlanId = activeId

                val completedByPlan = linkedMapOf<String, Set<Int>>()
                plansObj.optJSONObject("completedDays")?.let { completedDaysObj ->
                    val keys = completedDaysObj.keys()
                    while (keys.hasNext()) {
                        val planId = keys.next()
                        val arr = completedDaysObj.optJSONArray(planId) ?: continue
                        val days = linkedSetOf<Int>()
                        for (i in 0 until arr.length()) {
                            val dayNum = arr.optInt(i)
                            if (dayNum > 0) days.add(dayNum)
                        }
                        if (days.isNotEmpty()) {
                            completedByPlan[planId] = days
                        }
                    }
                }
                legacyPlans = LegacyPlansBackup(
                    activePlanId = activeId,
                    streak = plansObj.optInt("streak", 1),
                    lastCompletedTimestamp = plansObj.optLong("lastCompletedTimestamp", 0L),
                    completedDaysByPlan = completedByPlan
                )
            }
        }

        val journalEntries = mutableListOf<JournalEntry>()
        root.optJSONArray("journalEntries")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                if (id.isEmpty()) continue
                val typeStr = obj.optString("entryType", JournalType.REFLECTION.name)
                val type = try { JournalType.valueOf(typeStr) } catch (_: Exception) { JournalType.REFLECTION }

                journalEntries.add(
                    JournalEntry(
                        id = id,
                        entryType = type,
                        title = obj.optString("title", ""),
                        body = obj.optString("body", ""),
                        canonicalKey = obj.optNullableString("canonicalKey"),
                        bookId = obj.optNullableString("bookId"),
                        chapter = obj.optNullableInt("chapter"),
                        verseNumber = obj.optNullableInt("verseNumber"),
                        referenceLabel = obj.optNullableString("referenceLabel"),
                        isAnswered = obj.optBoolean("isAnswered", false),
                        category = PrayerCategory.fromName(obj.optString("category", PrayerCategory.GENERAL.name)),
                        answeredAtEpochMs = if (obj.has("answeredAtEpochMs") && !obj.isNull("answeredAtEpochMs")) {
                            obj.optLong("answeredAtEpochMs")
                        } else null,
                        createdAtEpochMs = obj.optLong("createdAtEpochMs", now),
                        updatedAtEpochMs = obj.optLong("updatedAtEpochMs", now)
                    )
                )
            }
        }

        val studyTrails = mutableListOf<SavedStudyTrail>()
        root.optJSONArray("studyTrails")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                if (id.isEmpty()) continue

                val stopsList = mutableListOf<TrailStop>()
                obj.optJSONArray("stops")?.let { stopsArr ->
                    for (j in 0 until stopsArr.length()) {
                        val sObj = stopsArr.optJSONObject(j) ?: continue
                        val bookId = sObj.optString("bookId")
                        if (bookId.isEmpty()) continue
                        stopsList.add(
                            TrailStop(
                                bookId = bookId,
                                bookName = sObj.optString("bookName", bookId),
                                chapter = sObj.optInt("chapter", 1),
                                verseNumber = sObj.optInt("verseNumber", 1)
                            )
                        )
                    }
                }

                studyTrails.add(
                    SavedStudyTrail(
                        id = id,
                        title = obj.optString("title", ""),
                        createdAtEpochMs = obj.optLong("createdAtEpochMs", now),
                        stops = stopsList,
                        noteSummary = obj.optString("noteSummary", "")
                    )
                )
            }
        }

        val audioPrefs = root.optJSONObject("audioPrefs")?.let { audioObj ->
            val favorites = linkedSetOf<String>()
            audioObj.optJSONArray("favoriteVoices")?.let { favArr ->
                for (i in 0 until favArr.length()) {
                    val fv = favArr.optString(i)
                    if (fv.isNotEmpty()) favorites.add(fv)
                }
            }
            AudioPreferencesSnapshot(
                selectedVoiceName = audioObj.optString("selectedVoiceName", ""),
                speechRate = if (audioObj.has("speechRate")) audioObj.optDouble("speechRate", 1.0).toFloat() else 1.0f,
                pitch = if (audioObj.has("pitch")) audioObj.optDouble("pitch", 0.95).toFloat() else 0.95f,
                continuousPlayback = audioObj.optBoolean("continuousPlayback", false),
                favoriteVoices = favorites
            )
        }

        return StudyBackupPayload(
            version = root.optInt("version", CURRENT_VERSION),
            exportedAt = root.optLong("exportedAt", now),
            bookmarks = bookmarks,
            annotations = annotations,
            activePlanId = activePlanId,
            legacyPlans = legacyPlans,
            planProgressRecords = progressRecords,
            audioPrefs = audioPrefs,
            journalEntries = journalEntries,
            studyTrails = studyTrails
        )
    }

    private fun JSONObject.optNullableString(key: String): String? {
        return if (has(key) && !isNull(key)) optString(key) else null
    }

    private fun JSONObject.optNullableInt(key: String): Int? {
        return if (has(key) && !isNull(key)) optInt(key) else null
    }
}
