package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.crossthreads.bible.data.model.CloudSyncMeta
import com.crossthreads.bible.data.model.CommunityTrailReflection
import com.crossthreads.bible.data.model.SavedStudyTrail
import com.crossthreads.bible.data.model.SyncState
import com.crossthreads.bible.data.model.TrailStop
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class CloudSyncRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("crossthreads_cloud_sync", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_IS_CLOUD_SYNC_ENABLED = "cloud_sync_enabled"
        private const val KEY_LAST_SYNC_TIME = "last_sync_time"
        private const val KEY_PENDING_SYNC_COUNT = "pending_sync_count"
    }

    var isCloudSyncEnabled: Boolean
        get() = prefs.getBoolean(KEY_IS_CLOUD_SYNC_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_IS_CLOUD_SYNC_ENABLED, value).apply()

    var lastSyncTimestamp: Long
        get() = prefs.getLong(KEY_LAST_SYNC_TIME, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_SYNC_TIME, value).apply()

    fun getPendingSyncCount(): Int {
        return prefs.getInt(KEY_PENDING_SYNC_COUNT, 0)
    }

    fun markPendingSync(countDelta: Int = 1) {
        val current = getPendingSyncCount()
        prefs.edit().putInt(KEY_PENDING_SYNC_COUNT, (current + countDelta).coerceAtLeast(0)).apply()
    }

    fun clearPendingSync() {
        prefs.edit().putInt(KEY_PENDING_SYNC_COUNT, 0).putLong(KEY_LAST_SYNC_TIME, System.currentTimeMillis()).apply()
    }

    fun getLocalReflections(canonicalKey: String): List<CommunityTrailReflection> {
        val jsonStr = prefs.getString("reflections_$canonicalKey", null) ?: return emptyList()
        val list = mutableListOf<CommunityTrailReflection>()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val stateStr = obj.optString("syncState", SyncState.LOCAL_ONLY.name)
                val syncState = try { SyncState.valueOf(stateStr) } catch (_: Exception) { SyncState.LOCAL_ONLY }

                list.add(
                    CommunityTrailReflection(
                        reflectionId = obj.getString("reflectionId"),
                        trailId = obj.optString("trailId", "active_trail"),
                        canonicalKey = canonicalKey,
                        authorName = obj.optString("authorName", "You"),
                        contentText = obj.getString("contentText"),
                        upvoteCount = obj.optInt("upvoteCount", 1),
                        createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis()),
                        syncMeta = CloudSyncMeta(syncState = syncState, authorDisplayName = "You")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    fun saveLocalReflection(canonicalKey: String, contentText: String, authorName: String = "You"): CommunityTrailReflection {
        val current = getLocalReflections(canonicalKey).toMutableList()
        val newReflection = CommunityTrailReflection(
            reflectionId = UUID.randomUUID().toString(),
            trailId = "active_trail",
            canonicalKey = canonicalKey,
            authorName = authorName,
            contentText = contentText.trim(),
            upvoteCount = 1,
            createdAtEpochMs = System.currentTimeMillis(),
            syncMeta = CloudSyncMeta(syncState = SyncState.PENDING_SYNC, authorDisplayName = authorName)
        )
        current.add(0, newReflection)

        val array = JSONArray()
        current.forEach { item ->
            val obj = JSONObject().apply {
                put("reflectionId", item.reflectionId)
                put("trailId", item.trailId)
                put("canonicalKey", item.canonicalKey)
                put("authorName", item.authorName)
                put("contentText", item.contentText)
                put("upvoteCount", item.upvoteCount)
                put("createdAtEpochMs", item.createdAtEpochMs)
                put("syncState", item.syncMeta.syncState.name)
            }
            array.put(obj)
        }
        prefs.edit().putString("reflections_$canonicalKey", array.toString()).apply()
        markPendingSync(1)
        return newReflection
    }

    fun getSampleCommunityReflections(canonicalKey: String): List<CommunityTrailReflection> {
        return listOf(
            CommunityTrailReflection(
                reflectionId = "ref_gen_3_15",
                trailId = "scarlet_thread_trail",
                canonicalKey = canonicalKey,
                authorName = "Scripture Explorer",
                contentText = "Tracing Genesis 3:15 into Romans 5 reveals how Christ's obedience undoes Adam's fall.",
                upvoteCount = 24,
                syncMeta = CloudSyncMeta(syncState = SyncState.SYNCED, authorDisplayName = "Scripture Explorer")
            )
        )
    }

    fun getAllReflectionsForVerse(canonicalKey: String): List<CommunityTrailReflection> {
        val sample = getSampleCommunityReflections(canonicalKey)
        val local = getLocalReflections(canonicalKey)
        return (local + sample).distinctBy { it.reflectionId }
    }

    fun publishTrailToCommunity(trail: SavedStudyTrail, authorName: String = "You"): String {
        val cleanCode = "TRL-" + UUID.randomUUID().toString().take(4).uppercase()
        val currentJson = prefs.getString("published_community_trails", null) ?: "[]"
        val array = JSONArray(currentJson)

        val stopsArr = JSONArray()
        trail.stops.forEach { stop ->
            stopsArr.put(
                JSONObject().apply {
                    put("bookId", stop.bookId)
                    put("bookName", stop.bookName)
                    put("chapter", stop.chapter)
                    put("verseNumber", stop.verseNumber)
                }
            )
        }

        val obj = JSONObject().apply {
            put("id", trail.id)
            put("title", trail.title)
            put("createdAtEpochMs", trail.createdAtEpochMs)
            put("noteSummary", trail.noteSummary)
            put("authorName", authorName)
            put("shareCode", cleanCode)
            put("syncState", SyncState.PENDING_SYNC.name)
            put("stops", stopsArr)
        }
        array.put(obj)
        prefs.edit().putString("published_community_trails", array.toString()).apply()
        markPendingSync(1)
        return cleanCode
    }

    fun getCommunityTrails(): List<SavedStudyTrail> {
        val list = mutableListOf<SavedStudyTrail>()
        val jsonStr = prefs.getString("published_community_trails", null) ?: "[]"
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val id = obj.getString("id")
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

        // Add curated sample community trail
        if (list.none { it.id == "sample_scarlet_trail" }) {
            list.add(
                SavedStudyTrail(
                    id = "sample_scarlet_trail",
                    title = "The Seed of Promise: Genesis to Revelation",
                    createdAtEpochMs = System.currentTimeMillis() - 86400000L * 3,
                    stops = listOf(
                        TrailStop("GEN", "Genesis", 3, 15),
                        TrailStop("ISA", "Isaiah", 53, 5),
                        TrailStop("ROM", "Romans", 5, 8),
                        TrailStop("REV", "Revelation", 22, 13)
                    ),
                    noteSummary = "Community curated trail tracing the Protoevangelium promise to victory."
                )
            )
        }
        return list
    }

    fun importCommunityTrailByCode(shareCode: String, studyTrailRepo: StudyTrailRepository): SavedStudyTrail? {
        val clean = shareCode.trim().uppercase()
        val allCommunity = getCommunityTrails()
        val match = if (clean == "SAMPLE" || clean == "TRL-SEED") {
            allCommunity.firstOrNull { it.id == "sample_scarlet_trail" }
        } else {
            allCommunity.firstOrNull { trail ->
                val code = "TRL-" + trail.id.take(4).uppercase()
                code.equals(clean, ignoreCase = true) || trail.title.contains(clean, ignoreCase = true)
            }
        }

        if (match != null) {
            studyTrailRepo.saveTrail(match)
            return match
        }
        return null
    }
}
