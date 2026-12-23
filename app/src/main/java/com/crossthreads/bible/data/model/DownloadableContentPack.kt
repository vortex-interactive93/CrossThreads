package com.crossthreads.bible.data.model

import java.util.Locale

enum class PackType {
    READING_PLAN_PACK,
    STUDY_INSIGHT_PACK,
    THEOLOGICAL_THREAD_PACK,
    AUDIO_NARRATION_PACK
}

data class DownloadableContentPack(
    val packId: String,
    val title: String,
    val description: String,
    val packType: PackType,
    val category: String,
    val sizeBytes: Long,
    val isDownloaded: Boolean = true,
    val isUpdateAvailable: Boolean = false,
    val version: Int = 1,
    val remoteUrl: String? = null
) {
    val formattedSize: String
        get() = when {
            sizeBytes >= 1024 * 1024 -> "${String.format(Locale.US, "%.1f", sizeBytes / (1024.0 * 1024.0))} MB"
            sizeBytes >= 1024 -> "${sizeBytes / 1024} KB"
            else -> "$sizeBytes B"
        }
}
