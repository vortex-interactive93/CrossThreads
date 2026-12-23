package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.crossthreads.bible.R
import com.crossthreads.bible.data.model.DidYouKnowCard
import com.crossthreads.bible.data.model.InsightCategory
import com.crossthreads.bible.data.model.ScriptureTriviaQuestion
import org.json.JSONArray
import org.json.JSONObject

class ScriptureInsightsRepository(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("crossthreads_insights_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_READ_INSIGHTS = "read_insights_set"
        private const val KEY_COMPLETED_TRIVIA_COUNT = "completed_trivia_count"
        private const val KEY_CORRECT_TRIVIA_COUNT = "correct_trivia_count"
        private const val KEY_SEEN_TRIVIA_IDS = "seen_trivia_question_ids"
    }

    val allInsights: List<DidYouKnowCard> by lazy { loadInsightsFromAssets() }
    val allTrivia: List<ScriptureTriviaQuestion> by lazy { loadTriviaFromAssets() }

    private fun mapInsightImage(id: String, title: String): Int? {
        return when {
            id == "insight_1" || title.contains("Passover Lamb", ignoreCase = true) -> R.drawable.insight_passover_lamb
            id == "insight_2" || title.contains("Water into Wine", ignoreCase = true) -> R.drawable.insight_water_into_wine
            id == "insight_3" || title.contains("Bronze Serpent", ignoreCase = true) -> R.drawable.insight_bronze_serpent
            id == "insight_4" || title.contains("Good Shepherd", ignoreCase = true) -> R.drawable.insight_good_shepherd
            id == "insight_5" || title.contains("Mount Moriah", ignoreCase = true) -> R.drawable.insight_mount_moriah
            id == "insight_6" || title.contains("Washing of Feet", ignoreCase = true) -> R.drawable.insight_washing_feet
            id == "insight_7" || title.contains("Melchizedek", ignoreCase = true) -> R.drawable.insight_melchizedek
            id == "insight_8" || title.contains("Trusting God", ignoreCase = true) -> R.drawable.insight_trusting_god
            id == "insight_9" || title.contains("Scarlet Cord", ignoreCase = true) -> R.drawable.insight_scarlet_cord
            id == "insight_10" || title.contains("True Bread", ignoreCase = true) -> R.drawable.insight_true_bread
            id == "insight_11" || title.contains("Suffering Servant", ignoreCase = true) -> R.drawable.insight_suffering_servant
            id == "insight_12" || title.contains("Heavens Declare", ignoreCase = true) -> R.drawable.insight_heavens_declare
            id == "insight_13" || title.contains("New Covenant", ignoreCase = true) -> R.drawable.insight_new_covenant
            id == "insight_14" || title.contains("Sign of Jonah", ignoreCase = true) -> R.drawable.insight_sign_of_jonah
            id == "insight_15" || title.contains("New Heart", ignoreCase = true) -> R.drawable.insight_new_heart
            id == "insight_16" || title.contains("Fear of the Lord", ignoreCase = true) -> R.drawable.insight_fear_of_the_lord
            id == "insight_17" -> R.drawable.insight_rock_horeb
            id == "insight_18" -> R.drawable.insight_torn_curtain
            id == "insight_19" -> R.drawable.insight_joseph_coat
            id == "insight_20" -> R.drawable.insight_true_tabernacle
            id == "insight_21" -> R.drawable.insight_jacob_ladder
            id == "insight_22" -> R.drawable.insight_ruth_redeemer
            id == "insight_23" -> R.drawable.insight_jesse_branch
            id == "insight_24" -> R.drawable.insight_tree_river_life
            id == "insight_25" -> R.drawable.insight_bethany_tears
            id == "insight_26" -> R.drawable.insight_tetelestai
            id == "insight_27" -> R.drawable.insight_nazareth_sermon
            id == "insight_28" -> R.drawable.insight_folded_cloth
            id == "insight_29" -> R.drawable.insight_noon_well
            id == "insight_30" -> R.drawable.insight_two_mites
            id == "insight_31" -> R.drawable.insight_siloam_clay
            id == "insight_32" -> R.drawable.insight_emmaus_road
            id == "insight_33" -> R.drawable.insight_el_roi
            id == "insight_34" -> R.drawable.insight_gideon_300
            id == "insight_35" -> R.drawable.insight_still_whisper
            id == "insight_36" -> R.drawable.insight_priestly_blessing
            id == "insight_37" -> R.drawable.insight_year_jubilee
            id == "insight_38" -> R.drawable.insight_josiah_scroll
            id == "insight_39" -> R.drawable.insight_nehemiah_wall
            id == "insight_40" -> R.drawable.insight_cyrus_decree
            id == "insight_41" -> R.drawable.insight_alphabet_psalm
            id == "insight_42" -> R.drawable.insight_psalm23_center
            id == "insight_43" -> R.drawable.insight_master_builder
            id == "insight_44" -> R.drawable.insight_psalm22_hands
            id == "insight_45" -> R.drawable.insight_job_astronomy
            id == "insight_46" -> R.drawable.insight_selah_pause
            id == "insight_47" -> R.drawable.insight_three_cord
            id == "insight_48" -> R.drawable.insight_songs_ascent
            else -> null
        }
    }

    private fun loadInsightsFromAssets(): List<DidYouKnowCard> {
        val list = mutableListOf<DidYouKnowCard>()
        try {
            val jsonStr = context.assets.open("scripture_insights/did_you_know_trivia.json")
                .bufferedReader()
                .use { it.readText() }
            val root = JSONObject(jsonStr)
            val array = root.optJSONArray("insights") ?: JSONArray()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val catStr = obj.optString("category", "THREADS")
                val category = try { InsightCategory.valueOf(catStr) } catch (_: Exception) { InsightCategory.THREADS }
                val id = obj.getString("id")
                val title = obj.getString("title")

                list.add(
                    DidYouKnowCard(
                        id = id,
                        category = category,
                        title = title,
                        factSummary = obj.getString("factSummary"),
                        scriptureReference = obj.getString("scriptureReference"),
                        bookId = obj.getString("bookId"),
                        chapter = obj.getInt("chapter"),
                        verseNumber = obj.getInt("verseNumber"),
                        anchorCanonicalKey = obj.optString("anchorCanonicalKey", "${obj.getString("bookId")} ${obj.getInt("chapter")}:${obj.getInt("verseNumber")}"),
                        imageResId = mapInsightImage(id, title)
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    private fun loadTriviaFromAssets(): List<ScriptureTriviaQuestion> {
        val list = mutableListOf<ScriptureTriviaQuestion>()
        try {
            val jsonStr = context.assets.open("scripture_insights/did_you_know_trivia.json")
                .bufferedReader()
                .use { it.readText() }
            val root = JSONObject(jsonStr)
            val array = root.optJSONArray("trivia") ?: JSONArray()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val catStr = obj.optString("category", "ALL")
                val category = try { InsightCategory.valueOf(catStr) } catch (_: Exception) { InsightCategory.ALL }

                val optsArray = obj.getJSONArray("options")
                val options = mutableListOf<String>()
                for (j in 0 until optsArray.length()) {
                    options.add(optsArray.getString(j))
                }

                list.add(
                    ScriptureTriviaQuestion(
                        id = obj.getString("id"),
                        category = category,
                        question = obj.getString("question"),
                        options = options,
                        correctIndex = obj.getInt("correctIndex"),
                        explanation = obj.getString("explanation"),
                        scriptureReference = obj.getString("scriptureReference"),
                        bookId = obj.getString("bookId"),
                        chapter = obj.getInt("chapter"),
                        verseNumber = obj.getInt("verseNumber"),
                        anchorCanonicalKey = obj.optString("anchorCanonicalKey", "${obj.getString("bookId")} ${obj.getInt("chapter")}:${obj.getInt("verseNumber")}")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    fun getDidYouKnowCards(category: InsightCategory = InsightCategory.ALL): List<DidYouKnowCard> {
        return if (category == InsightCategory.ALL) {
            allInsights
        } else {
            allInsights.filter { it.category == category }
        }
    }

    fun getTriviaQuestions(category: InsightCategory = InsightCategory.ALL): List<ScriptureTriviaQuestion> {
        return if (category == InsightCategory.ALL) {
            allTrivia
        } else {
            allTrivia.filter { it.category == category || it.category == InsightCategory.ALL }
        }
    }

    fun getTotalTriviaCount(category: InsightCategory = InsightCategory.ALL): Int {
        return getTriviaQuestions(category).distinctBy { it.id }.size
    }

    fun generateTriviaRound(category: InsightCategory = InsightCategory.ALL, count: Int = 5): List<ScriptureTriviaQuestion> {
        val pool = getTriviaQuestions(category).distinctBy { it.id }
        if (pool.isEmpty()) return emptyList()

        val seenSet = prefs.getStringSet(KEY_SEEN_TRIVIA_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        val unseenPool = pool.filter { !seenSet.contains(it.id) }

        val selectedQuestions = if (unseenPool.size >= count) {
            unseenPool.shuffled().take(count)
        } else {
            val fromUnseen = unseenPool.shuffled()
            val remainingCount = count - fromUnseen.size
            val seenPool = pool.filter { seenSet.contains(it.id) }.shuffled()
            (fromUnseen + seenPool.take(remainingCount)).take(count)
        }

        selectedQuestions.forEach { seenSet.add(it.id) }
        if (seenSet.size >= pool.size) {
            seenSet.clear()
            selectedQuestions.forEach { seenSet.add(it.id) }
        }
        prefs.edit().putStringSet(KEY_SEEN_TRIVIA_IDS, seenSet).apply()

        return selectedQuestions
    }

    fun isInsightRead(id: String): Boolean {
        val set = prefs.getStringSet(KEY_READ_INSIGHTS, emptySet()) ?: emptySet()
        return set.contains(id)
    }

    fun markInsightRead(id: String) {
        val set = prefs.getStringSet(KEY_READ_INSIGHTS, emptySet())?.toMutableSet() ?: mutableSetOf()
        set.add(id)
        prefs.edit().putStringSet(KEY_READ_INSIGHTS, set).apply()
    }

    fun getReadInsightsCount(): Int {
        val set = prefs.getStringSet(KEY_READ_INSIGHTS, emptySet()) ?: emptySet()
        return set.size
    }

    fun recordTriviaAnswer(questionId: String, isCorrect: Boolean) {
        val total = prefs.getInt(KEY_COMPLETED_TRIVIA_COUNT, 0) + 1
        val correct = prefs.getInt(KEY_CORRECT_TRIVIA_COUNT, 0) + (if (isCorrect) 1 else 0)
        prefs.edit()
            .putInt(KEY_COMPLETED_TRIVIA_COUNT, total)
            .putInt(KEY_CORRECT_TRIVIA_COUNT, correct)
            .apply()
    }

    fun getCompletedTriviaCount(): Int {
        return prefs.getInt(KEY_COMPLETED_TRIVIA_COUNT, 0)
    }

    fun getCorrectTriviaCount(): Int {
        return prefs.getInt(KEY_CORRECT_TRIVIA_COUNT, 0)
    }
}
