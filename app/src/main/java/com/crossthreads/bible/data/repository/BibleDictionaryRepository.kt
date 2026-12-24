package com.crossthreads.bible.data.repository

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

enum class DictionaryCategory(val label: String) {
    ALL("All"),
    WORD("Words"),
    CUSTOM("Customs"),
    PERSON("People"),
    PLACE("Places")
}

data class BibleDictionaryEntry(
    val id: String,
    val term: String,
    val category: DictionaryCategory,
    val pronunciation: String,
    val aliases: List<String>,
    val simpleMeaning: String,
    val everydayPicture: String,
    val whyItMatters: String,
    val reference: String,
    val bookId: String,
    val chapter: Int,
    val verseNumber: Int
)

/**
 * 100% offline Plain-English Bible Dictionary, Pronunciation Guide,
 * and People/Places Glossary loaded from `assets/scripture_insights/bible_dictionary.json`.
 */
class BibleDictionaryRepository(private val context: Context) {

    val allEntries: List<BibleDictionaryEntry> by lazy { loadFromAssets() }

    private val matcherPairs: List<Pair<BibleDictionaryEntry, List<Regex>>> by lazy {
        allEntries.map { entry ->
            val keywords = (listOf(entry.term) + entry.aliases)
                .map { it.trim().lowercase(Locale.US) }
                .filter { it.length >= 3 }
                .distinct()
            val regexes = keywords.map { kw ->
                Regex("""\b${Regex.escape(kw)}\b""", RegexOption.IGNORE_CASE)
            }
            entry to regexes
        }
    }

    fun search(
        query: String,
        category: DictionaryCategory = DictionaryCategory.ALL
    ): List<BibleDictionaryEntry> {
        val base = if (category == DictionaryCategory.ALL) {
            allEntries
        } else {
            allEntries.filter { it.category == category }
        }
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) return base

        return base.mapNotNull { entry ->
            val tLower = entry.term.lowercase(Locale.US)
            val aliasHit = entry.aliases.any { it.lowercase(Locale.US).contains(q) }
            val score = when {
                tLower == q -> 100
                tLower.startsWith(q) -> 80
                tLower.contains(q) -> 60
                aliasHit -> 50
                entry.simpleMeaning.lowercase(Locale.US).contains(q) -> 25
                entry.everydayPicture.lowercase(Locale.US).contains(q) -> 15
                else -> 0
            }
            if (score > 0) entry to score else null
        }.sortedWith(
            compareByDescending<Pair<BibleDictionaryEntry, Int>> { it.second }
                .thenBy { it.first.term }
        ).map { it.first }
    }

    fun findTermsInVerseText(plainText: String, maxResults: Int = 6): List<BibleDictionaryEntry> {
        if (plainText.isBlank()) return emptyList()
        val matched = mutableListOf<BibleDictionaryEntry>()
        val seenIds = mutableSetOf<String>()
        for ((entry, regexes) in matcherPairs) {
            if (regexes.any { it.containsMatchIn(plainText) }) {
                if (seenIds.add(entry.id)) {
                    matched.add(entry)
                }
            }
        }
        // Prefer richer/less-common terms first so chips highlight words readers most want explained.
        return matched
            .sortedWith(
                compareByDescending<BibleDictionaryEntry> { it.term.length }
                    .thenBy { it.category.ordinal }
            )
            .take(maxResults)
    }

    fun filterByCategory(category: DictionaryCategory): List<BibleDictionaryEntry> {
        return if (category == DictionaryCategory.ALL) {
            allEntries.sortedBy { it.term }
        } else {
            allEntries.filter { it.category == category }.sortedBy { it.term }
        }
    }

    private fun loadFromAssets(): List<BibleDictionaryEntry> {
        val list = mutableListOf<BibleDictionaryEntry>()
        try {
            val jsonStr = context.assets.open("scripture_insights/bible_dictionary.json")
                .bufferedReader()
                .use { it.readText() }
            val root = JSONObject(jsonStr)
            val arr = root.optJSONArray("entries") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val catStr = obj.optString("category", "WORD")
                val cat = try {
                    DictionaryCategory.valueOf(catStr)
                } catch (_: Exception) {
                    DictionaryCategory.WORD
                }
                val aliasesArr = obj.optJSONArray("aliases") ?: JSONArray()
                val aliases = mutableListOf<String>()
                for (j in 0 until aliasesArr.length()) {
                    aliases.add(aliasesArr.getString(j))
                }
                list.add(
                    BibleDictionaryEntry(
                        id = obj.getString("id"),
                        term = obj.getString("term"),
                        category = cat,
                        pronunciation = obj.optString("pronunciation", ""),
                        aliases = aliases,
                        simpleMeaning = obj.getString("simpleMeaning"),
                        everydayPicture = obj.optString("everydayPicture", ""),
                        whyItMatters = obj.optString("whyItMatters", ""),
                        reference = obj.optString("reference", ""),
                        bookId = obj.optString("bookId", "JHN"),
                        chapter = obj.optInt("chapter", 1),
                        verseNumber = obj.optInt("verseNumber", 1)
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list.sortedBy { it.term }
    }
}
