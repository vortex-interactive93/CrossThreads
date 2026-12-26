package com.crossthreads.bible.data.repository

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

enum class GuideCategory(val id: String, val title: String, val shortTitle: String) {
    ALL("ALL", "All Guides", "All"),
    EMOTIONS("EMOTIONS", "Heavy Hearts & Emotions", "Emotions"),
    HARDSHIPS("HARDSHIPS", "Hardships & Battles", "Hardships"),
    RELATIONSHIPS("RELATIONSHIPS", "Marriage, Family & Friends", "Relationships"),
    DECISIONS("DECISIONS", "Wisdom & Direction", "Wisdom"),
    GROWTH("GROWTH", "Spiritual Growth", "Growth"),
    WORSHIP("WORSHIP", "Praise, Hope & Promises", "Hope & Praise");

    companion object {
        fun fromId(raw: String?): GuideCategory {
            val normalized = raw?.trim()?.uppercase(Locale.US)
            if (normalized == "HOPE") return WORSHIP
            return entries.firstOrNull { it.id == normalized } ?: EMOTIONS
        }
    }
}

data class GuideVerseRef(
    val bookId: String,
    val chapter: Int,
    val verseNumber: Int,
    val label: String
) {
    val canonicalKey: String
        get() = "${bookId.uppercase(Locale.US)} $chapter:$verseNumber"
}

data class GuideSection(
    val heading: String,
    val summary: String,
    val verses: List<GuideVerseRef>
)

data class WhereToTurnGuide(
    val id: String,
    val category: GuideCategory,
    val title: String,
    val shortLabel: String,
    val openingReflection: String,
    val keywords: Set<String>,
    val sections: List<GuideSection>,
    val closingPrayer: String
) {
    val totalVerses: Int
        get() = sections.sumOf { it.verses.size }

    fun formatShareText(): String {
        val sb = StringBuilder()
        sb.appendLine(title)
        sb.appendLine()
        sb.appendLine(openingReflection)
        sb.appendLine()
        sections.forEachIndexed { idx, section ->
            sb.appendLine("${idx + 1}. ${section.heading}")
            sb.appendLine(section.summary)
            sb.appendLine(section.verses.joinToString(" · ") { it.label })
            sb.appendLine()
        }
        sb.appendLine("Prayer: $closingPrayer")
        sb.appendLine("— CrossThreads Bible")
        return sb.toString().trim()
    }
}

/**
 * Pure Kotlin offline matcher for "Where to Turn" topical life guides.
 * Testable directly on the JVM without Android dependencies.
 */
object WhereToTurnMatcher {

    private fun containsWord(text: String, term: String): Boolean {
        val cleanTerm = term.trim()
        if (cleanTerm.isEmpty()) return false
        val pattern = if (cleanTerm.length < 4) {
            """\b${Regex.escape(cleanTerm)}s?\b"""
        } else {
            """\b${Regex.escape(cleanTerm)}"""
        }
        return Regex(pattern, RegexOption.IGNORE_CASE).containsMatchIn(text)
    }

    fun matchGuides(
        guides: List<WhereToTurnGuide>,
        query: String,
        maxResults: Int = 4
    ): List<WhereToTurnGuide> {
        val clean = query.trim().lowercase(Locale.US)
        if (clean.length < 3 || guides.isEmpty()) return emptyList()
        val tokens = clean.split(Regex("""\s+""")).filter { it.length >= 3 }

        return guides
            .mapNotNull { guide ->
                var score = 0
                val titleLower = guide.title.lowercase(Locale.US)
                val shortLower = guide.shortLabel.lowercase(Locale.US)
                if (shortLower == clean || containsWord(titleLower, clean)) score += 6
                if (guide.keywords.contains(clean)) score += 6
                if (containsWord(guide.openingReflection, clean)) score += 2

                tokens.forEach { tok ->
                    if (guide.keywords.contains(tok)) {
                        score += 4
                    } else if (guide.keywords.any { kw -> containsWord(kw, tok) || (kw.length >= 4 && tok.startsWith(kw)) }) {
                        score += 2
                    }
                    if (containsWord(shortLower, tok) || containsWord(titleLower, tok)) {
                        score += 2
                    }
                    if (guide.sections.any { containsWord(it.heading, tok) }) {
                        score += 1
                    }
                }
                if (score > 0) guide to score else null
            }
            .sortedWith(compareByDescending<Pair<WhereToTurnGuide, Int>> { it.second }.thenBy { it.first.shortLabel })
            .take(maxResults)
            .map { it.first }
    }

    fun filterByCategory(
        guides: List<WhereToTurnGuide>,
        category: GuideCategory
    ): List<WhereToTurnGuide> {
        return if (category == GuideCategory.ALL) guides else guides.filter { it.category == category }
    }
}

/**
 * 100% offline topical devotional guide library ("Where to Turn When...").
 * Loaded lazily from `assets/scripture_insights/where_to_turn_guides.json`.
 */
class WhereToTurnRepository(private val context: Context) {

    val allGuides: List<WhereToTurnGuide> by lazy { loadGuidesFromAssets() }

    private fun loadGuidesFromAssets(): List<WhereToTurnGuide> {
        val result = mutableListOf<WhereToTurnGuide>()
        try {
            val jsonStr = context.assets.open("scripture_insights/where_to_turn_guides.json")
                .bufferedReader()
                .use { it.readText() }
            val root = JSONObject(jsonStr)
            val guidesArray = root.optJSONArray("guides") ?: JSONArray()
            for (i in 0 until guidesArray.length()) {
                val obj = guidesArray.getJSONObject(i)
                val kwArray = obj.optJSONArray("keywords") ?: JSONArray()
                val keywords = mutableSetOf<String>()
                for (k in 0 until kwArray.length()) {
                    keywords.add(kwArray.getString(k).lowercase(Locale.US))
                }

                val secArray = obj.optJSONArray("sections") ?: JSONArray()
                val sections = mutableListOf<GuideSection>()
                for (s in 0 until secArray.length()) {
                    val sObj = secArray.getJSONObject(s)
                    val vArray = sObj.optJSONArray("verses") ?: JSONArray()
                    val verses = mutableListOf<GuideVerseRef>()
                    for (vi in 0 until vArray.length()) {
                        val vObj = vArray.getJSONObject(vi)
                        verses.add(
                            GuideVerseRef(
                                bookId = vObj.getString("bookId").uppercase(Locale.US),
                                chapter = vObj.getInt("chapter"),
                                verseNumber = vObj.getInt("verseNumber"),
                                label = vObj.getString("label")
                            )
                        )
                    }
                    sections.add(
                        GuideSection(
                            heading = sObj.getString("heading"),
                            summary = sObj.getString("summary"),
                            verses = verses
                        )
                    )
                }

                result.add(
                    WhereToTurnGuide(
                        id = obj.getString("id"),
                        category = GuideCategory.fromId(obj.optString("category")),
                        title = obj.getString("title"),
                        shortLabel = obj.getString("shortLabel"),
                        openingReflection = obj.getString("openingReflection"),
                        keywords = keywords,
                        sections = sections,
                        closingPrayer = obj.getString("closingPrayer")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return result
    }

    fun getGuideById(id: String): WhereToTurnGuide? = allGuides.firstOrNull { it.id == id }

    fun getGuidesByCategory(category: GuideCategory): List<WhereToTurnGuide> =
        WhereToTurnMatcher.filterByCategory(allGuides, category)

    fun matchGuides(query: String, maxResults: Int = 4): List<WhereToTurnGuide> =
        WhereToTurnMatcher.matchGuides(allGuides, query, maxResults)
}
