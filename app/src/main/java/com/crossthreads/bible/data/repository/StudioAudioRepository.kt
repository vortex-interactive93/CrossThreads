package com.crossthreads.bible.data.repository

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.coroutineContext

/**
 * Manages streaming and automatic on-device offline caching for the CC0 public-domain
 * Barry Hays Berean Standard Bible (BSB) studio audio hosted on Cloudflare R2.
 */
class StudioAudioRepository(context: Context) {

    private val cacheDir: File = File(context.applicationContext.filesDir, "audio_cache/$BSB_HAYS_PREFIX")

    companion object {
        const val STUDIO_AUDIO_BASE_URL = "https://pub-a74df8e6f94c4fba819a4703112d37bf.r2.dev"
        const val BSB_HAYS_PREFIX = "bsb_hays"
        const val NARRATOR_LABEL_STUDIO = "Barry Hays · BSB Studio"
        const val NARRATOR_LABEL_OFFLINE_TTS = "Offline Voice"
        private const val MIN_VALID_AUDIO_BYTES = 1024L
        private const val CONNECT_TIMEOUT_MS = 8_000
        private const val READ_TIMEOUT_MS = 20_000
        private const val USER_AGENT = "CrossThreads-Android"
        private const val TAG = "StudioAudioRepository"

        fun buildChapterUrl(bookId: String, chapter: Int): String {
            val normalizedBook = bookId.trim().uppercase(Locale.US)
            return "$STUDIO_AUDIO_BASE_URL/$BSB_HAYS_PREFIX/$normalizedBook/$chapter.m4a"
        }

        fun cacheFileName(bookId: String, chapter: Int): String {
            val normalizedBook = bookId.trim().uppercase(Locale.US)
            return "${normalizedBook}_${chapter}.m4a"
        }

        fun formatDurationMs(ms: Int): String {
            if (ms <= 0) return "0:00"
            val totalSeconds = ms / 1000
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return String.format(Locale.US, "%d:%02d", minutes, seconds)
        }

        fun formatCacheSize(bytes: Long): String {
            if (bytes <= 0L) return "0 MB"
            val kb = bytes / 1024.0
            if (kb < 1024.0) {
                return if (kb < 10.0) {
                    String.format(Locale.US, "%.1f KB", kb)
                } else {
                    String.format(Locale.US, "%.0f KB", kb)
                }
            }
            val mb = kb / 1024.0
            return if (mb < 100.0) {
                String.format(Locale.US, "%.1f MB", mb)
            } else {
                String.format(Locale.US, "%.0f MB", mb)
            }
        }
    }

    private fun chapterFile(bookId: String, chapter: Int): File {
        return File(cacheDir, cacheFileName(bookId, chapter))
    }

    fun getCachedChapterFile(bookId: String, chapter: Int): File? {
        val file = chapterFile(bookId, chapter)
        return if (file.exists() && file.length() > MIN_VALID_AUDIO_BYTES) file else null
    }

    fun isChapterCached(bookId: String, chapter: Int): Boolean {
        return getCachedChapterFile(bookId, chapter) != null
    }

    suspend fun getOrDownloadChapter(bookId: String, chapter: Int): File? = withContext(Dispatchers.IO) {
        getCachedChapterFile(bookId, chapter)?.let { return@withContext it }

        if (!cacheDir.exists() && !cacheDir.mkdirs()) {
            Log.w(TAG, "Unable to create studio audio cache directory: ${cacheDir.absolutePath}")
            return@withContext null
        }

        val targetFile = chapterFile(bookId, chapter)
        val tempFile = File(cacheDir, "${targetFile.name}.tmp")
        var connection: HttpURLConnection? = null

        try {
            val url = URL(buildChapterUrl(bookId, chapter))
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
            }

            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                Log.w(TAG, "Studio audio HTTP $code for $bookId $chapter")
                return@withContext null
            }

            var totalBytes = 0L
            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        totalBytes += read
                    }
                    output.flush()
                }
            }

            if (totalBytes <= MIN_VALID_AUDIO_BYTES) {
                tempFile.delete()
                return@withContext null
            }

            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            targetFile
        } catch (ce: CancellationException) {
            tempFile.delete()
            throw ce
        } catch (e: Exception) {
            tempFile.delete()
            Log.w(TAG, "Failed to download studio audio for $bookId $chapter: ${e.message}")
            null
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun downloadBookOffline(
        bookId: String,
        chapterCount: Int,
        onProgress: (completed: Int, total: Int) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        if (chapterCount <= 0) return@withContext 0
        var cachedCount = 0
        for (chapter in 1..chapterCount) {
            coroutineContext.ensureActive()
            val file = getOrDownloadChapter(bookId, chapter)
            if (file != null) {
                cachedCount++
            }
            withContext(Dispatchers.Main) {
                onProgress(chapter, chapterCount)
            }
        }
        cachedCount
    }

    fun getCachedChapterCount(): Int {
        if (!cacheDir.exists()) return 0
        return cacheDir.listFiles { file ->
            file.isFile && file.name.endsWith(".m4a") && file.length() > MIN_VALID_AUDIO_BYTES
        }?.size ?: 0
    }

    fun getCacheSizeBytes(): Long {
        if (!cacheDir.exists()) return 0L
        return cacheDir.listFiles { file ->
            file.isFile && file.name.endsWith(".m4a") && file.length() > MIN_VALID_AUDIO_BYTES
        }?.sumOf { it.length() } ?: 0L
    }

    fun clearCache() {
        if (!cacheDir.exists()) return
        cacheDir.listFiles()?.forEach { file ->
            if (file.isFile && (file.name.endsWith(".m4a") || file.name.endsWith(".tmp"))) {
                file.delete()
            }
        }
    }
}
