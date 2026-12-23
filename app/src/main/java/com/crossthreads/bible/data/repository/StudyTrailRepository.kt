package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.crossthreads.bible.data.model.SavedStudyTrail
import com.crossthreads.bible.data.model.TrailStop
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class StudyTrailRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("crossthreads_study_trails_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_TRAILS_JSON = "saved_study_trails_json"
    }

    fun getAllTrails(): List<SavedStudyTrail> {
        val jsonStr = prefs.getString(KEY_TRAILS_JSON, null) ?: return emptyList()
        val list = mutableListOf<SavedStudyTrail>()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val id = obj.getString("id")
                val title = obj.optString("title", "")
                val createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis())
                val noteSummary = obj.optString("noteSummary", "")

                val stopsList = mutableListOf<TrailStop>()
                if (obj.has("stops")) {
                    val stopsArray = obj.getJSONArray("stops")
                    for (j in 0 until stopsArray.length()) {
                        val sObj = stopsArray.getJSONObject(j)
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

                list.add(
                    SavedStudyTrail(
                        id = id,
                        title = title,
                        createdAtEpochMs = createdAtEpochMs,
                        stops = stopsList,
                        noteSummary = noteSummary
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list.sortedByDescending { it.createdAtEpochMs }
    }

    fun saveTrail(trail: SavedStudyTrail) {
        val current = getAllTrails().toMutableList()
        current.removeAll { it.id == trail.id }
        current.add(0, trail)
        saveList(current)
    }

    fun findMatchingTrail(stops: List<TrailStop>): SavedStudyTrail? {
        if (stops.isEmpty()) return null
        return getAllTrails().firstOrNull { existing ->
            existing.stops.size == stops.size && existing.stops.zip(stops).all { (a, b) ->
                a.bookId.equals(b.bookId, ignoreCase = true) &&
                a.chapter == b.chapter &&
                a.verseNumber == b.verseNumber
            }
        }
    }

    fun isTrailSaved(stops: List<TrailStop>): Boolean {
        return findMatchingTrail(stops) != null
    }

    fun createAndSaveTrail(title: String, stops: List<TrailStop>, noteSummary: String = ""): SavedStudyTrail? {
        if (stops.isEmpty()) return null

        val existing = findMatchingTrail(stops)
        if (existing != null) {
            val updated = existing.copy(
                title = if (title.isNotBlank()) title else existing.title,
                createdAtEpochMs = System.currentTimeMillis(),
                noteSummary = if (noteSummary.isNotBlank()) noteSummary else existing.noteSummary
            )
            saveTrail(updated)
            return updated
        }

        val newTrail = SavedStudyTrail(
            id = UUID.randomUUID().toString(),
            title = title.ifBlank {
                val first = stops.first()
                val last = stops.last()
                if (stops.size == 1) first.displayLabel else "${first.shortLabel} → ${last.shortLabel}"
            },
            createdAtEpochMs = System.currentTimeMillis(),
            stops = stops,
            noteSummary = noteSummary
        )
        saveTrail(newTrail)
        return newTrail
    }

    fun deleteTrail(id: String) {
        val current = getAllTrails().toMutableList()
        current.removeAll { it.id == id }
        saveList(current)
    }

    fun getTrailById(id: String): SavedStudyTrail? {
        return getAllTrails().firstOrNull { it.id == id }
    }

    fun saveList(list: List<SavedStudyTrail>) {
        val array = JSONArray()
        list.forEach { trail ->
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
            array.put(obj)
        }
        prefs.edit().putString(KEY_TRAILS_JSON, array.toString()).apply()
    }
}
