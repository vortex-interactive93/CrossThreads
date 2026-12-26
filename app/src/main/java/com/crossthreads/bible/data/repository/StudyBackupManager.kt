package com.crossthreads.bible.data.repository

import android.content.Context
import android.net.Uri
import com.crossthreads.bible.CrossThreadsApplication
import com.crossthreads.bible.di.AppContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

    private fun resolveContainer(context: Context): AppContainer {
        return (context.applicationContext as? CrossThreadsApplication)?.container
            ?: AppContainer(context)
    }

    suspend fun buildBackupJson(
        container: AppContainer
    ): Pair<String, BackupSummary> = withContext(Dispatchers.IO) {
        val bookmarkKeys = container.bookmarkRepository.getBookmarkedVerseKeys()
        val annotations = container.annotationRepository.getAllAnnotations()
        val planRepo = container.readingPlanRepository
        val completedByPlan = planRepo.getCompletedDaysByPlan()
        val progressRecords = planRepo.getAllProgressRecords()
        val audioSnapshot = container.audioPreferences.exportSnapshot()
        val journalEntries = container.journalRepository.getAllEntries()
        val savedTrails = container.studyTrailRepository.getAllTrails()

        val payload = StudyBackupPayload(
            version = StudyBackupCodec.CURRENT_VERSION,
            exportedAt = System.currentTimeMillis(),
            bookmarks = bookmarkKeys,
            annotations = annotations,
            activePlanId = planRepo.activePlanId,
            legacyPlans = LegacyPlansBackup(
                activePlanId = planRepo.activePlanId,
                streak = planRepo.getCurrentStreak(),
                lastCompletedTimestamp = planRepo.getLastCompletedTimestamp(),
                completedDaysByPlan = completedByPlan
            ),
            planProgressRecords = progressRecords,
            audioPrefs = audioSnapshot,
            journalEntries = journalEntries,
            studyTrails = savedTrails
        )

        val encodedJson = StudyBackupCodec.encode(payload)
        val totalCompletedPlanDays = completedByPlan.values.sumOf { it.size }
        val summary = BackupSummary(
            bookmarkCount = bookmarkKeys.size,
            annotationCount = annotations.size,
            planDayCount = totalCompletedPlanDays,
            audioPrefCount = 1,
            journalEntryCount = journalEntries.size,
            studyTrailCount = savedTrails.size
        )
        encodedJson to summary
    }

    suspend fun applyBackupJson(
        jsonText: String,
        container: AppContainer
    ): BackupSummary = withContext(Dispatchers.IO) {
        val payload = StudyBackupCodec.decode(jsonText)

        val restoredBookmarks = container.bookmarkRepository.addBookmarks(payload.bookmarks)

        val annotationRepo = container.annotationRepository
        payload.annotations.forEach { annotationRepo.restoreAnnotation(it) }

        val planRepo = container.readingPlanRepository
        payload.activePlanId?.takeIf { it.isNotEmpty() }?.let { planRepo.activePlanId = it }

        var restoredPlanDays = 0
        if (payload.planProgressRecords.isNotEmpty()) {
            payload.planProgressRecords.forEach { record ->
                planRepo.restoreProgressRecord(record)
                restoredPlanDays += record.completedDays.size
            }
        } else {
            payload.legacyPlans?.completedDaysByPlan?.forEach { (planId, days) ->
                days.forEach { dayNum ->
                    planRepo.markDayCompleted(planId, dayNum, true)
                    restoredPlanDays++
                }
            }
        }

        if (payload.journalEntries.isNotEmpty()) {
            container.journalRepository.saveList(payload.journalEntries)
        }

        if (payload.studyTrails.isNotEmpty()) {
            container.studyTrailRepository.saveList(payload.studyTrails)
        }

        payload.audioPrefs?.let { container.audioPreferences.restoreSnapshot(it) }
        container.notifyStudyDataChanged()

        BackupSummary(
            bookmarkCount = restoredBookmarks,
            annotationCount = payload.annotations.size,
            planDayCount = restoredPlanDays,
            audioPrefCount = if (payload.audioPrefs != null) 1 else 0,
            journalEntryCount = payload.journalEntries.size,
            studyTrailCount = payload.studyTrails.size
        )
    }

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        container: AppContainer = resolveContainer(context)
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        try {
            val (encodedJson, summary) = buildBackupJson(container)

            context.contentResolver.openOutputStream(uri)?.use { os ->
                OutputStreamWriter(os, Charsets.UTF_8).use { writer ->
                    writer.write(encodedJson)
                }
            } ?: return@withContext Result.failure(Exception("Unable to open output stream"))

            Result.success(summary)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        container: AppContainer = resolveContainer(context)
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        try {
            val jsonText = context.contentResolver.openInputStream(uri)?.use { isStream ->
                BufferedReader(InputStreamReader(isStream, Charsets.UTF_8)).use { it.readText() }
            } ?: return@withContext Result.failure(Exception("Unable to open input stream"))

            Result.success(applyBackupJson(jsonText, container))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
