package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.crossthreads.bible.data.model.DownloadableContentPack
import com.crossthreads.bible.data.model.PackType

class ContentPackRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("crossthreads_content_packs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_DOWNLOADED_PACKS = "downloaded_pack_ids"
    }

    fun getAvailablePacks(): List<DownloadableContentPack> {
        val downloaded = getDownloadedPackIds()
        return listOf(
            DownloadableContentPack(
                packId = "archaeology_insights_pack",
                title = "Biblical Archaeology & Manuscripts",
                description = "Historical, artifact, and manuscript discoveries paired with scripture.",
                packType = PackType.STUDY_INSIGHT_PACK,
                category = "HISTORICAL",
                sizeBytes = 1_800_000L,
                isDownloaded = downloaded.contains("archaeology_insights_pack")
            ),
            DownloadableContentPack(
                packId = "patristic_commentary_pack",
                title = "Early Church Fathers Commentary",
                description = "Historical theological commentary from early church scholars.",
                packType = PackType.THEOLOGICAL_THREAD_PACK,
                category = "COMMENTARY",
                sizeBytes = 3_200_000L,
                isDownloaded = downloaded.contains("patristic_commentary_pack")
            ),
            DownloadableContentPack(
                packId = "theological_cross_references_pack",
                title = "Expanded Theological Threads",
                description = "Advanced cross-testament connection maps across Old & New Testaments.",
                packType = PackType.THEOLOGICAL_THREAD_PACK,
                category = "THREADS",
                sizeBytes = 2_100_000L,
                isDownloaded = downloaded.contains("theological_cross_references_pack")
            ),
            DownloadableContentPack(
                packId = "community_trails_pack",
                title = "Curated Community Trails",
                description = "Offline collection of top-rated community study pathways.",
                packType = PackType.STUDY_INSIGHT_PACK,
                category = "COMMUNITY",
                sizeBytes = 1_400_000L,
                isDownloaded = downloaded.contains("community_trails_pack")
            )
        )
    }

    fun getDownloadedPackIds(): Set<String> {
        return prefs.getStringSet(KEY_DOWNLOADED_PACKS, emptySet()) ?: emptySet()
    }

    fun setPackDownloaded(packId: String, downloaded: Boolean) {
        val current = getDownloadedPackIds().toMutableSet()
        if (downloaded) {
            current.add(packId)
        } else {
            current.remove(packId)
        }
        prefs.edit().putStringSet(KEY_DOWNLOADED_PACKS, current).commit()
    }

    fun isPackDownloaded(packId: String): Boolean {
        return getDownloadedPackIds().contains(packId)
    }
}
