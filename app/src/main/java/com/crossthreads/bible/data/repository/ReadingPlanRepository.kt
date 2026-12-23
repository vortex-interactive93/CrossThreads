package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.crossthreads.bible.R
import com.crossthreads.bible.data.model.ActivePlanProgress
import com.crossthreads.bible.data.model.PlanCategory
import com.crossthreads.bible.data.model.PlanDay
import com.crossthreads.bible.data.model.PlanPassage
import com.crossthreads.bible.data.model.ReadingPlan
import org.json.JSONArray
import org.json.JSONObject

class ReadingPlanRepository(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("crossthreads_plans_prefs", Context.MODE_PRIVATE)

    companion object {
        const val DEFAULT_PLAN_ID = "scarlet_thread"
        private const val KEY_ACTIVE_PLAN_ID = "active_plan_id"
    }

    val allPlans: List<ReadingPlan> by lazy {
        loadPlansFromAssets(context)
    }

    private fun mapPlanImage(id: String, title: String): Int {
        return when {
            id.contains("scarlet", ignoreCase = true) || title.contains("Scarlet Thread", ignoreCase = true) -> R.drawable.plan_scarlet_thread
            id.contains("eden", ignoreCase = true) || title.contains("Echoes of Eden", ignoreCase = true) -> R.drawable.plan_echoes_of_eden
            id.contains("quotes", ignoreCase = true) || title.contains("NT Quotes", ignoreCase = true) -> R.drawable.plan_nt_quotes_ot
            id.contains("i_am", ignoreCase = true) || title.contains("I AM", ignoreCase = true) -> R.drawable.plan_seven_i_am
            id.contains("upper_room", ignoreCase = true) || title.contains("Upper Room", ignoreCase = true) -> R.drawable.plan_upper_room
            id.contains("anxiety", ignoreCase = true) || title.contains("Anxiety", ignoreCase = true) || title.contains("Worry", ignoreCase = true) -> R.drawable.plan_overcoming_anxiety
            id.contains("grief", ignoreCase = true) || title.contains("Grief", ignoreCase = true) || title.contains("Comfort", ignoreCase = true) -> R.drawable.plan_grief_comfort
            id.contains("grace", ignoreCase = true) || title.contains("Grace", ignoreCase = true) || title.contains("Rebuilding", ignoreCase = true) -> R.drawable.plan_five_day_grace
            id.contains("90", ignoreCase = true) || title.contains("90 Days", ignoreCase = true) || title.contains("Chronological", ignoreCase = true) -> R.drawable.plan_nt_90_days
            id.contains("sermon", ignoreCase = true) || title.contains("Sermon", ignoreCase = true) -> R.drawable.plan_sermon_mount
            id.contains("parables", ignoreCase = true) || title.contains("Parables", ignoreCase = true) -> R.drawable.plan_parables_kingdom
            id.contains("heroes", ignoreCase = true) || title.contains("Hebrews 11", ignoreCase = true) -> R.drawable.plan_heroes_faith
            id.contains("armor", ignoreCase = true) || title.contains("Armor", ignoreCase = true) -> R.drawable.plan_armor_of_god
            id.contains("john_21", ignoreCase = true) || title.contains("Gospel of John", ignoreCase = true) -> R.drawable.plan_gospel_of_john
            id.contains("psalm", ignoreCase = true) || title.contains("Psalms", ignoreCase = true) || title.contains("Mood", ignoreCase = true) -> R.drawable.plan_psalms_seasons
            else -> R.drawable.plan_scarlet_thread
        }
    }

    private fun loadPlansFromAssets(context: Context): List<ReadingPlan> {
        val plans = mutableListOf<ReadingPlan>()
        try {
            val jsonString = context.assets.open("reading_plans/plans_catalog.json")
                .bufferedReader()
                .use { it.readText() }
            val jsonArray = JSONArray(jsonString)

            for (i in 0 until jsonArray.length()) {
                val planObj = jsonArray.getJSONObject(i)
                val id = planObj.getString("id")
                val title = planObj.getString("title")
                val description = planObj.getString("description")
                val totalDays = planObj.getInt("totalDays")
                val categoryStr = planObj.getString("category")
                val category = try {
                    PlanCategory.valueOf(categoryStr)
                } catch (e: Exception) {
                    PlanCategory.THREADS
                }

                val daysArray = planObj.getJSONArray("days")
                val daysList = mutableListOf<PlanDay>()

                for (j in 0 until daysArray.length()) {
                    val dayObj = daysArray.getJSONObject(j)
                    val dayNumber = dayObj.getInt("dayNumber")
                    val dayTitle = dayObj.getString("title")
                    val primaryObj = dayObj.getJSONObject("primaryPassage")
                    val primaryPassage = parsePassage(primaryObj)

                    val pairedList = mutableListOf<PlanPassage>()
                    if (dayObj.has("pairedPassages")) {
                        val pairedArray = dayObj.getJSONArray("pairedPassages")
                        for (k in 0 until pairedArray.length()) {
                            pairedList.add(parsePassage(pairedArray.getJSONObject(k)))
                        }
                    }

                    val bridgeSummary = dayObj.optString("bridgeSummary", "")
                    val anchorKey = if (dayObj.has("anchorCanonicalKey") && !dayObj.isNull("anchorCanonicalKey")) {
                        dayObj.getString("anchorCanonicalKey")
                    } else null

                    daysList.add(
                        PlanDay(
                            dayNumber = dayNumber,
                            title = dayTitle,
                            primaryPassage = primaryPassage,
                            pairedPassages = pairedList,
                            bridgeSummary = bridgeSummary,
                            anchorCanonicalKey = anchorKey
                        )
                    )
                }

                val finalDaysList = when {
                    id == "nt_90_days" && daysList.size < 90 -> generateNT90Days()
                    id == "grace_bible_plan" && daysList.size < 365 -> generateGrace365Days()
                    else -> daysList
                }

                plans.add(
                    ReadingPlan(
                        id = id,
                        title = title,
                        description = description,
                        totalDays = totalDays,
                        category = category,
                        days = finalDaysList,
                        imageResId = mapPlanImage(id, title)
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return plans
    }

    private fun generateNT90Days(): List<PlanDay> {
        val ntBooks = listOf(
            Pair("MAT", "Matthew" to 28), Pair("MRK", "Mark" to 16), Pair("LUK", "Luke" to 24), Pair("JHN", "John" to 21),
            Pair("ACT", "Acts" to 28), Pair("ROM", "Romans" to 16), Pair("1CO", "1 Corinthians" to 16), Pair("2CO", "2 Corinthians" to 13),
            Pair("GAL", "Galatians" to 6), Pair("EPH", "Ephesians" to 6), Pair("PHP", "Philippians" to 4), Pair("COL", "Colossians" to 4),
            Pair("1TH", "1 Thessalonians" to 5), Pair("2TH", "2 Thessalonians" to 3), Pair("1TI", "1 Timothy" to 6), Pair("2TI", "2 Timothy" to 4),
            Pair("TIT", "Titus" to 3), Pair("PHM", "Philemon" to 1), Pair("HEB", "Hebrews" to 13), Pair("JAS", "James" to 5),
            Pair("1PE", "1 Peter" to 5), Pair("2PE", "2 Peter" to 3), Pair("1JH", "1 John" to 5), Pair("2JH", "2 John" to 1),
            Pair("3JH", "3 John" to 1), Pair("JUD", "Jude" to 1), Pair("REV", "Revelation" to 22)
        )

        val allChapters = mutableListOf<Triple<String, String, Int>>()
        for ((id, info) in ntBooks) {
            val (name, chCount) = info
            for (ch in 1..chCount) {
                allChapters.add(Triple(id, name, ch))
            }
        }

        val days = mutableListOf<PlanDay>()
        val totalChapters = allChapters.size
        var currentChapterIndex = 0

        for (dayNum in 1..90) {
            val chaptersForToday = if (dayNum == 90) {
                totalChapters - currentChapterIndex
            } else {
                ((totalChapters - currentChapterIndex) / (91 - dayNum)).coerceAtLeast(1)
            }

            val todayChapters = mutableListOf<Triple<String, String, Int>>()
            for (k in 0 until chaptersForToday) {
                if (currentChapterIndex < totalChapters) {
                    todayChapters.add(allChapters[currentChapterIndex])
                    currentChapterIndex++
                }
            }

            if (todayChapters.isNotEmpty()) {
                val first = todayChapters.first()
                val primaryPassage = PlanPassage(first.first, first.second, first.third, 1)

                val pairedPassages = todayChapters.drop(1).map { (bId, bName, ch) ->
                    PlanPassage(bId, bName, ch, 1)
                }

                val titleStr = if (todayChapters.size == 1) {
                    "${first.second} ${first.third}"
                } else if (todayChapters.all { it.first == first.first }) {
                    "${first.second} ${first.third}–${todayChapters.last().third}"
                } else {
                    "${first.second} ${first.third} – ${todayChapters.last().second} ${todayChapters.last().third}"
                }

                days.add(
                    PlanDay(
                        dayNumber = dayNum,
                        title = titleStr,
                        primaryPassage = primaryPassage,
                        pairedPassages = pairedPassages,
                        bridgeSummary = "Day $dayNum of 90: Reading $titleStr through the New Testament.",
                        anchorCanonicalKey = "${primaryPassage.bookId} ${primaryPassage.chapter}:1"
                    )
                )
            }
        }
        return days
    }

    private fun generateGrace365Days(): List<PlanDay> {
        val otBooks = listOf(
            Pair("GEN", "Genesis"), Pair("EXO", "Exodus"), Pair("LEV", "Leviticus"), Pair("NUM", "Numbers"), Pair("DEU", "Deuteronomy"),
            Pair("JOS", "Joshua"), Pair("JDG", "Judges"), Pair("RUT", "Ruth"), Pair("1SA", "1 Samuel"), Pair("2SA", "2 Samuel"),
            Pair("1KI", "1 Kings"), Pair("2KI", "2 Kings"), Pair("1CH", "1 Chronicles"), Pair("2CH", "2 Chronicles"), Pair("EZR", "Ezra"),
            Pair("NEH", "Nehemiah"), Pair("EST", "Esther"), Pair("JOB", "Job"), Pair("PSA", "Psalms"), Pair("PRO", "Proverbs"),
            Pair("ECC", "Ecclesiastes"), Pair("SNG", "Song of Solomon"), Pair("ISA", "Isaiah"), Pair("JER", "Jeremiah"), Pair("LAM", "Lamentations"),
            Pair("EZE", "Ezekiel"), Pair("DAN", "Daniel"), Pair("HOS", "Hosea"), Pair("JOL", "Joel"), Pair("AMO", "Amos"),
            Pair("OBA", "Obadiah"), Pair("JNH", "Jonah"), Pair("MIC", "Micah"), Pair("NAM", "Nahum"), Pair("HAB", "Habakkuk"),
            Pair("ZEP", "Zephaniah"), Pair("HAG", "Haggai"), Pair("ZEC", "Zechariah"), Pair("MAL", "Malachi")
        )

        val days = mutableListOf<PlanDay>()
        var otIndex = 0
        var chNum = 1

        for (dayNum in 1..365) {
            val isReflectionDay = (dayNum % 7 == 0)
            if (isReflectionDay) {
                val psalmCh = ((dayNum / 7) % 150) + 1
                days.add(
                    PlanDay(
                        dayNumber = dayNum,
                        title = "Grace Reflection & Psalms Prayer",
                        primaryPassage = PlanPassage("PSA", "Psalms", psalmCh, 1),
                        pairedPassages = emptyList(),
                        bridgeSummary = "Day $dayNum: Rest, reflect, and pray through Psalms $psalmCh with zero streak guilt.",
                        anchorCanonicalKey = "PSA $psalmCh:1"
                    )
                )
            } else {
                val book = otBooks[otIndex % otBooks.size]
                val primary = PlanPassage(book.first, book.second, chNum, 1)
                val nextCh = chNum + 1
                val paired = listOf(PlanPassage(book.first, book.second, nextCh, 1))

                days.add(
                    PlanDay(
                        dayNumber = dayNum,
                        title = "${book.second} $chNum–$nextCh",
                        primaryPassage = primary,
                        pairedPassages = paired,
                        bridgeSummary = "Day $dayNum of 365: Daily Grace reading in ${book.second}.",
                        anchorCanonicalKey = "${book.first} $chNum:1"
                    )
                )

                chNum += 2
                if (chNum > 20) {
                    chNum = 1
                    otIndex++
                }
            }
        }
        return days
    }

    private fun parsePassage(obj: JSONObject): PlanPassage {
        val bookId = obj.getString("bookId")
        val bookName = obj.optString("bookName", bookId)
        val chapter = obj.getInt("chapter")
        val startVerse = if (obj.has("startVerse") && !obj.isNull("startVerse")) obj.getInt("startVerse") else null
        val endVerse = if (obj.has("endVerse") && !obj.isNull("endVerse")) obj.getInt("endVerse") else null
        return PlanPassage(
            bookId = bookId,
            bookName = bookName,
            chapter = chapter,
            startVerse = startVerse,
            endVerse = endVerse
        )
    }

    var activePlanId: String
        get() = prefs.getString(KEY_ACTIVE_PLAN_ID, DEFAULT_PLAN_ID) ?: DEFAULT_PLAN_ID
        set(value) = prefs.edit().putString(KEY_ACTIVE_PLAN_ID, value).apply()

    fun getPlanById(id: String): ReadingPlan? {
        return allPlans.firstOrNull { it.id == id } ?: allPlans.firstOrNull()
    }

    fun getActivePlan(): ReadingPlan {
        return getPlanById(activePlanId) ?: allPlans.first()
    }

    fun getCompletedDayNumbers(planId: String): Set<Int> {
        val raw = prefs.getStringSet("completed_days_$planId", emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun markDayCompleted(planId: String, dayNumber: Int, completed: Boolean) {
        val current = getCompletedDayNumbers(planId).toMutableSet()
        if (completed) {
            current.add(dayNumber)
            updateStreakOnCompletion()
        } else {
            current.remove(dayNumber)
        }
        val rawSet = current.map { it.toString() }.toSet()
        prefs.edit().putStringSet("completed_days_$planId", rawSet).apply()
    }

    private fun updateStreakOnCompletion() {
        val lastTimestamp = prefs.getLong("last_completed_timestamp", 0L)
        val now = System.currentTimeMillis()
        val oneDayMillis = 86400000L

        var streak = prefs.getInt("current_streak", 1)
        if (lastTimestamp == 0L) {
            streak = 1
        } else if (now - lastTimestamp in oneDayMillis..(oneDayMillis * 2)) {
            streak += 1
        } else if (now - lastTimestamp > (oneDayMillis * 2)) {
            streak = 1
        }
        prefs.edit().putInt("current_streak", streak).putLong("last_completed_timestamp", now).apply()
    }

    fun getCurrentStreak(): Int {
        return prefs.getInt("current_streak", 1)
    }

    fun getLastCompletedTimestamp(): Long {
        return prefs.getLong("last_completed_timestamp", 0L)
    }

    fun getCompletedDaysByPlan(): Map<String, Set<Int>> {
        val result = linkedMapOf<String, Set<Int>>()
        allPlans.forEach { plan ->
            result[plan.id] = getCompletedDayNumbers(plan.id)
        }
        return result
    }

    fun getSessionDayNumber(planId: String): Int? {
        val valNum = prefs.getInt("session_day_$planId", -1)
        return if (valNum != -1) valNum else null
    }

    fun setSessionDayNumber(planId: String, dayNumber: Int?) {
        if (dayNumber == null) {
            prefs.edit().remove("session_day_$planId").apply()
        } else {
            prefs.edit().putInt("session_day_$planId", dayNumber).apply()
        }
    }

    fun getActivePlanProgress(): ActivePlanProgress {
        val plan = getActivePlan()
        val completed = getCompletedDayNumbers(plan.id)
        val sessionDay = getSessionDayNumber(plan.id)

        val currentDay = when {
            sessionDay != null && plan.days.any { it.dayNumber == sessionDay } -> sessionDay
            else -> plan.days.firstOrNull { !completed.contains(it.dayNumber) }?.dayNumber
                ?: plan.days.firstOrNull()?.dayNumber ?: 1
        }

        return ActivePlanProgress(
            planId = plan.id,
            completedDayNumbers = completed,
            currentDayNumber = currentDay
        )
    }

    fun getActivePlanDay(): PlanDay? {
        val plan = getActivePlan()
        val progress = getActivePlanProgress()
        return plan.days.firstOrNull { it.dayNumber == progress.currentDayNumber }
            ?: plan.days.firstOrNull()
    }

    fun getAllProgressRecords(): List<com.crossthreads.bible.data.model.ReadingPlanProgressRecord> {
        val result = mutableListOf<com.crossthreads.bible.data.model.ReadingPlanProgressRecord>()
        val now = System.currentTimeMillis()
        allPlans.forEach { plan ->
            val completed = getCompletedDayNumbers(plan.id).toList().sorted()
            val sessionDay = getSessionDayNumber(plan.id)
            val currentDay = sessionDay ?: (plan.days.firstOrNull { !completed.contains(it.dayNumber) }?.dayNumber ?: 1)
            val lastUpdated = prefs.getLong("last_updated_${plan.id}", prefs.getLong("last_completed_timestamp", now))

            if (completed.isNotEmpty() || sessionDay != null || plan.id == activePlanId) {
                result.add(
                    com.crossthreads.bible.data.model.ReadingPlanProgressRecord(
                        planId = plan.id,
                        currentDay = currentDay,
                        completedDays = completed,
                        lastUpdatedEpochMs = lastUpdated
                    )
                )
            }
        }
        return result
    }

    fun restoreProgressRecord(record: com.crossthreads.bible.data.model.ReadingPlanProgressRecord) {
        val planId = record.planId
        val rawSet = record.completedDays.map { it.toString() }.toSet()
        prefs.edit().putStringSet("completed_days_$planId", rawSet).apply()
        if (record.currentDay > 0) {
            setSessionDayNumber(planId, record.currentDay)
        }
        prefs.edit().putLong("last_updated_$planId", record.lastUpdatedEpochMs).apply()
    }

    var isReminderEnabled: Boolean
        get() = prefs.getBoolean("reminder_enabled", false)
        set(value) = prefs.edit().putBoolean("reminder_enabled", value).apply()

    var reminderHour: Int
        get() = prefs.getInt("reminder_hour", 8)
        set(value) = prefs.edit().putInt("reminder_hour", value).apply()

    var reminderMinute: Int
        get() = prefs.getInt("reminder_minute", 0)
        set(value) = prefs.edit().putInt("reminder_minute", value).apply()
}
