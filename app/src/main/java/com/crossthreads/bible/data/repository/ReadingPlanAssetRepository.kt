package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.crossthreads.bible.data.model.DailyReading
import com.crossthreads.bible.data.model.GuidedReadingPlan
import com.crossthreads.bible.data.model.PlanCategory
import org.json.JSONObject
import java.util.Locale

data class ParsedScriptureRef(
    val bookId: String,
    val chapter: Int,
    val startVerse: Int? = null
)

/**
 * Loads structured Bible Reading Plans from `app/src/main/assets/reading_plans/guided_plans.json`
 * and persists per-day completion state locally via SharedPreferences.
 */
class ReadingPlanAssetRepository(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val ASSET_FILE_NAME = "reading_plans/guided_plans.json"
        private const val PREFS_NAME = "crossthreads_guided_plans_prefs"
        private const val KEY_ACTIVE_GUIDED_PLAN_ID = "active_guided_plan_id"
        private const val KEY_LAST_MOOD_ID = "last_selected_mood_id"

        private val BSB_BOOK_NAME_TO_ID: Map<String, String> = mapOf(
            "genesis" to "GEN",
            "exodus" to "EXO",
            "leviticus" to "LEV",
            "numbers" to "NUM",
            "deuteronomy" to "DEU",
            "joshua" to "JOS",
            "judges" to "JDG",
            "ruth" to "RUT",
            "1 samuel" to "1SA",
            "2 samuel" to "2SA",
            "1 kings" to "1KI",
            "2 kings" to "2KI",
            "1 chronicles" to "1CH",
            "2 chronicles" to "2CH",
            "ezra" to "EZR",
            "nehemiah" to "NEH",
            "esther" to "EST",
            "job" to "JOB",
            "psalm" to "PSA",
            "psalms" to "PSA",
            "proverbs" to "PRO",
            "ecclesiastes" to "ECC",
            "song of solomon" to "SNG",
            "song of songs" to "SNG",
            "isaiah" to "ISA",
            "jeremiah" to "JER",
            "lamentations" to "LAM",
            "ezekiel" to "EZE",
            "daniel" to "DAN",
            "hosea" to "HOS",
            "joel" to "JOL",
            "amos" to "AMO",
            "obadiah" to "OBA",
            "jonah" to "JNH",
            "micah" to "MIC",
            "nahum" to "NAM",
            "habakkuk" to "HAB",
            "zephaniah" to "ZEP",
            "haggai" to "HAG",
            "zechariah" to "ZEC",
            "malachi" to "MAL",
            "matthew" to "MAT",
            "mark" to "MRK",
            "luke" to "LUK",
            "john" to "JHN",
            "acts" to "ACT",
            "romans" to "ROM",
            "1 corinthians" to "1CO",
            "2 corinthians" to "2CO",
            "galatians" to "GAL",
            "ephesians" to "EPH",
            "philippians" to "PHP",
            "colossians" to "COL",
            "1 thessalonians" to "1TH",
            "2 thessalonians" to "2TH",
            "1 timothy" to "1TI",
            "2 timothy" to "2TI",
            "titus" to "TIT",
            "philemon" to "PHM",
            "hebrews" to "HEB",
            "james" to "JAS",
            "1 peter" to "1PE",
            "2 peter" to "2PE",
            "1 john" to "1JH",
            "2 john" to "2JH",
            "3 john" to "3JH",
            "jude" to "JUD",
            "revelation" to "REV"
        )

        /**
         * Parses a Berean Standard Bible reference string such as:
         * - "Genesis 1:1-31" -> ParsedScriptureRef("GEN", 1, 1)
         * - "1 Peter 5:6-11" -> ParsedScriptureRef("1PE", 5, 6)
         * - "Psalms 23" -> ParsedScriptureRef("PSA", 23, null)
         */
        fun parseBsbReference(reference: String): ParsedScriptureRef? {
            val trimmed = reference.trim()
            val regex = Regex("""^(.+?)\s+(\d+)(?::(\d+)(?:[-–]\d+)?)?$""")
            val match = regex.matchEntire(trimmed) ?: return null
            val rawBook = match.groupValues[1].trim().lowercase(Locale.US)
            val bookId = BSB_BOOK_NAME_TO_ID[rawBook] ?: return null
            val chapter = match.groupValues[2].toIntOrNull() ?: return null
            val startVerse = match.groupValues[3].toIntOrNull()
            return ParsedScriptureRef(bookId = bookId, chapter = chapter, startVerse = startVerse)
        }

        /**
         * Pure JSON parser helper (also unit-testable without Android Context).
         */
        fun parsePlansJson(jsonString: String): List<GuidedReadingPlan> {
            val root = JSONObject(jsonString)
            val plansArray = root.getJSONArray("plans")
            val result = mutableListOf<GuidedReadingPlan>()

            for (i in 0 until plansArray.length()) {
                val planObj = plansArray.getJSONObject(i)
                val id = planObj.getString("id")
                val title = planObj.getString("title")
                val subtitle = planObj.optString("subtitle", "")
                val description = planObj.getString("description")
                val totalDays = planObj.getInt("totalDays")
                val categoryStr = planObj.optString("category", PlanCategory.WHOLE_BIBLE.name)
                val category = try {
                    PlanCategory.valueOf(categoryStr)
                } catch (_: IllegalArgumentException) {
                    PlanCategory.WHOLE_BIBLE
                }
                val estimatedMinutes = planObj.optInt("estimatedMinutesPerDay", 10)
                val structureSummary = if (planObj.has("structureSummary") && !planObj.isNull("structureSummary")) {
                    planObj.getString("structureSummary")
                } else null

                val moodTags = mutableListOf<String>()
                if (planObj.has("moodTags")) {
                    val tagsArray = planObj.getJSONArray("moodTags")
                    for (t in 0 until tagsArray.length()) {
                        moodTags.add(tagsArray.getString(t))
                    }
                }

                val daysList = mutableListOf<DailyReading>()
                val daysArray = planObj.getJSONArray("days")
                for (d in 0 until daysArray.length()) {
                    val dayObj = daysArray.getJSONObject(d)
                    val refsList = mutableListOf<String>()
                    val refsArray = dayObj.getJSONArray("scriptureReferences")
                    for (r in 0 until refsArray.length()) {
                        refsList.add(refsArray.getString(r))
                    }

                    daysList.add(
                        DailyReading(
                            dayNumber = dayObj.getInt("dayNumber"),
                            title = dayObj.getString("title"),
                            contextSummary = dayObj.getString("contextSummary"),
                            scriptureReferences = refsList,
                            reflectionPrompt = dayObj.getString("reflectionPrompt")
                        )
                    )
                }

                result.add(
                    GuidedReadingPlan(
                        id = id,
                        title = title,
                        subtitle = subtitle,
                        description = description,
                        totalDays = totalDays,
                        category = category,
                        estimatedMinutesPerDay = estimatedMinutes,
                        moodTags = moodTags,
                        structureSummary = structureSummary,
                        days = daysList
                    )
                )
            }
            return result
        }
    }

    val plans: List<GuidedReadingPlan> by lazy {
        try {
            val json = context.assets.open(ASSET_FILE_NAME)
                .bufferedReader()
                .use { it.readText() }
            parsePlansJson(json)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    fun getPlanById(planId: String): GuidedReadingPlan? =
        plans.firstOrNull { it.id == planId }

    fun getPlansByCategory(category: PlanCategory): List<GuidedReadingPlan> {
        if (category == PlanCategory.ALL) return plans
        return plans.filter { it.category == category }
    }

    fun getRecommendedPlansForMood(moodTag: String): List<GuidedReadingPlan> {
        return plans.filter { plan ->
            plan.moodTags.any { it.equals(moodTag, ignoreCase = true) }
        }
    }

    var activePlanId: String?
        get() = prefs.getString(KEY_ACTIVE_GUIDED_PLAN_ID, null)
        set(value) = prefs.edit().putString(KEY_ACTIVE_GUIDED_PLAN_ID, value).apply()

    var lastSelectedMoodTag: String?
        get() = prefs.getString(KEY_LAST_MOOD_ID, null)
        set(value) = prefs.edit().putString(KEY_LAST_MOOD_ID, value).apply()

    fun getCompletedDays(planId: String): Set<Int> {
        val raw = prefs.getStringSet(completedKey(planId), emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun isDayCompleted(planId: String, dayNumber: Int): Boolean {
        return getCompletedDays(planId).contains(dayNumber)
    }

    fun setDayCompleted(planId: String, dayNumber: Int, completed: Boolean): Set<Int> {
        val updated = getCompletedDays(planId).toMutableSet()
        if (completed) {
            updated.add(dayNumber)
            activePlanId = planId
        } else {
            updated.remove(dayNumber)
        }
        prefs.edit()
            .putStringSet(completedKey(planId), updated.map { it.toString() }.toSet())
            .apply()
        return updated
    }

    fun getNextIncompleteDayNumber(plan: GuidedReadingPlan): Int {
        val completed = getCompletedDays(plan.id)
        return plan.days.firstOrNull { !completed.contains(it.dayNumber) }?.dayNumber
            ?: plan.days.firstOrNull()?.dayNumber
            ?: 1
    }

    private fun completedKey(planId: String): String = "completed_days_$planId"
}
