package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject
import kotlin.math.roundToInt

enum class MemoryGrade(val label: String) {
    AGAIN("Review Again"),
    GOOD("Good"),
    MASTERED("Mastered")
}

data class ClozeToken(
    val index: Int,
    val displayText: String,
    val wordOnly: String,
    val trailingPunctuation: String,
    val leadingPunctuation: String,
    val isMasked: Boolean
)

data class MemoryScheduleResult(
    val intervalDays: Int,
    val easeFactor: Float,
    val masteryStage: Int,
    val nextReviewEpochMs: Long
)

data class MemoryCardProgress(
    val canonicalKey: String,
    val masteryStage: Int = 0,
    val intervalDays: Int = 0,
    val easeFactor: Float = 2.5f,
    val reviewCount: Int = 0,
    val nextReviewEpochMs: Long = 0L,
    val lastReviewedEpochMs: Long = 0L
) {
    val isMastered: Boolean get() = masteryStage >= 3 || intervalDays >= 14
}

/**
 * Pure Kotlin helpers for Scripture Memorization hints, cloze masking, and SM-2 spaced repetition.
 * Fully JVM unit-testable without Android Context.
 */
object MemoryPracticeEngine {
    const val ONE_DAY_MS = 86_400_000L

    fun buildFirstLetterHint(text: String): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return ""
        return trimmed.split(Regex("""\s+""")).joinToString(" ") { token ->
            val parts = splitPunctuation(token)
            val word = parts.second
            if (word.isEmpty()) {
                token
            } else {
                val hint = word.first() + "_".repeat((word.length - 1).coerceAtLeast(0))
                parts.first + hint + parts.third
            }
        }
    }

    fun buildClozeWords(text: String, maskFraction: Float = 0.45f): List<ClozeToken> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()
        val rawTokens = trimmed.split(Regex("""\s+"""))
        val clampedFraction = maskFraction.coerceIn(0.1f, 0.85f)

        val candidateIndices = rawTokens.mapIndexedNotNull { index, token ->
            val word = splitPunctuation(token).second
            if (word.length >= 4) index else null
        }

        val targetMaskCount = if (candidateIndices.isEmpty()) 0 else {
            (candidateIndices.size * clampedFraction).roundToInt().coerceIn(1, candidateIndices.size)
        }

        val maskedSet = mutableSetOf<Int>()
        if (targetMaskCount > 0) {
            val step = candidateIndices.size.toFloat() / targetMaskCount.toFloat()
            for (i in 0 until targetMaskCount) {
                val pos = (i * step).toInt().coerceIn(0, candidateIndices.lastIndex)
                maskedSet.add(candidateIndices[pos])
            }
        }

        return rawTokens.mapIndexed { idx, token ->
            val (leading, word, trailing) = splitPunctuation(token)
            ClozeToken(
                index = idx,
                displayText = token,
                wordOnly = word,
                leadingPunctuation = leading,
                trailingPunctuation = trailing,
                isMasked = maskedSet.contains(idx)
            )
        }
    }

    fun computeNextReview(
        currentIntervalDays: Int,
        easeFactor: Float,
        quality: MemoryGrade,
        nowEpochMs: Long,
        currentMasteryStage: Int = 0
    ): MemoryScheduleResult {
        val safeEase = easeFactor.coerceIn(1.3f, 3.2f)
        val safeInterval = currentIntervalDays.coerceAtLeast(0)

        return when (quality) {
            MemoryGrade.AGAIN -> MemoryScheduleResult(
                intervalDays = 1,
                easeFactor = (safeEase - 0.2f).coerceAtLeast(1.3f),
                masteryStage = 0,
                nextReviewEpochMs = nowEpochMs + ONE_DAY_MS
            )
            MemoryGrade.GOOD -> {
                val nextInterval = when {
                    safeInterval <= 0 -> 1
                    safeInterval == 1 -> 3
                    else -> (safeInterval * safeEase).roundToInt().coerceAtLeast(safeInterval + 1)
                }
                MemoryScheduleResult(
                    intervalDays = nextInterval,
                    easeFactor = safeEase,
                    masteryStage = (currentMasteryStage + 1).coerceAtMost(4),
                    nextReviewEpochMs = nowEpochMs + nextInterval * ONE_DAY_MS
                )
            }
            MemoryGrade.MASTERED -> {
                val nextInterval = when {
                    safeInterval <= 0 -> 4
                    safeInterval < 3 -> 7
                    else -> (safeInterval * safeEase * 1.3f).roundToInt().coerceAtLeast(safeInterval + 3)
                }
                MemoryScheduleResult(
                    intervalDays = nextInterval,
                    easeFactor = (safeEase + 0.15f).coerceAtMost(3.2f),
                    masteryStage = (currentMasteryStage + 2).coerceAtMost(4),
                    nextReviewEpochMs = nowEpochMs + nextInterval * ONE_DAY_MS
                )
            }
        }
    }

    private fun splitPunctuation(token: String): Triple<String, String, String> {
        val startIdx = token.indexOfFirst { it.isLetterOrDigit() }
        if (startIdx == -1) return Triple(token, "", "")
        val endIdx = token.indexOfLast { it.isLetterOrDigit() }
        return Triple(
            token.substring(0, startIdx),
            token.substring(startIdx, endIdx + 1),
            token.substring(endIdx + 1)
        )
    }
}

class MemoryPracticeRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "crossthreads_memory_prefs"
    }

    fun getProgress(canonicalKey: String): MemoryCardProgress? {
        val raw = prefs.getString(canonicalKey, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            MemoryCardProgress(
                canonicalKey = canonicalKey,
                masteryStage = obj.optInt("masteryStage", 0),
                intervalDays = obj.optInt("intervalDays", 0),
                easeFactor = obj.optDouble("easeFactor", 2.5).toFloat(),
                reviewCount = obj.optInt("reviewCount", 0),
                nextReviewEpochMs = obj.optLong("nextReviewEpochMs", 0L),
                lastReviewedEpochMs = obj.optLong("lastReviewedEpochMs", 0L)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun recordReview(
        canonicalKey: String,
        grade: MemoryGrade,
        nowEpochMs: Long = System.currentTimeMillis()
    ): MemoryCardProgress {
        val existing = getProgress(canonicalKey) ?: MemoryCardProgress(canonicalKey = canonicalKey)
        val schedule = MemoryPracticeEngine.computeNextReview(
            currentIntervalDays = existing.intervalDays,
            easeFactor = existing.easeFactor,
            quality = grade,
            nowEpochMs = nowEpochMs,
            currentMasteryStage = existing.masteryStage
        )
        val updated = existing.copy(
            masteryStage = schedule.masteryStage,
            intervalDays = schedule.intervalDays,
            easeFactor = schedule.easeFactor,
            reviewCount = existing.reviewCount + 1,
            nextReviewEpochMs = schedule.nextReviewEpochMs,
            lastReviewedEpochMs = nowEpochMs
        )
        val json = JSONObject().apply {
            put("masteryStage", updated.masteryStage)
            put("intervalDays", updated.intervalDays)
            put("easeFactor", updated.easeFactor.toDouble())
            put("reviewCount", updated.reviewCount)
            put("nextReviewEpochMs", updated.nextReviewEpochMs)
            put("lastReviewedEpochMs", updated.lastReviewedEpochMs)
        }
        prefs.edit().putString(canonicalKey, json.toString()).apply()
        return updated
    }

    fun getAllProgress(): Map<String, MemoryCardProgress> {
        val map = linkedMapOf<String, MemoryCardProgress>()
        prefs.all.keys.forEach { key ->
            getProgress(key)?.let { map[key] = it }
        }
        return map
    }

    fun getNextDueKey(candidateKeys: Collection<String>, nowEpochMs: Long = System.currentTimeMillis()): String? {
        if (candidateKeys.isEmpty()) return null
        val all = getAllProgress()
        val due = candidateKeys
            .map { key -> Pair(key, all[key]) }
            .filter { (_, prog) -> prog == null || prog.nextReviewEpochMs <= nowEpochMs }
        return (due.minByOrNull { it.second?.nextReviewEpochMs ?: 0L }?.first)
            ?: candidateKeys.firstOrNull()
    }
}
