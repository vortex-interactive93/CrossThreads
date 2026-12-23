package com.crossthreads.bible.data.repository

import java.util.Locale

data class HeartVerseRef(
    val bookId: String,
    val chapter: Int,
    val verseNumber: Int,
    val label: String
)

data class HeartTopic(
    val id: String,
    val title: String,
    val prompt: String,
    val keywords: Set<String>,
    val verses: List<HeartVerseRef>
)

/**
 * 100% offline, zero-hallucination local mood/topic study finder ("Smart Study").
 * Matches emotional states and spiritual questions strictly to curated Scripture passages.
 */
object HeartTopicCatalog {

    val topics: List<HeartTopic> = listOf(
        HeartTopic(
            id = "anxiety",
            title = "Anxious or Overwhelmed",
            prompt = "Bring every heavy thought to the God who guards your peace.",
            keywords = setOf("anxious", "anxiety", "worry", "worried", "stress", "stressed", "overwhelmed", "panic", "nervous", "fear", "afraid"),
            verses = listOf(
                HeartVerseRef("PHP", 4, 6, "Philippians 4:6–7"),
                HeartVerseRef("1PE", 5, 7, "1 Peter 5:7"),
                HeartVerseRef("ISA", 41, 10, "Isaiah 41:10"),
                HeartVerseRef("MAT", 6, 34, "Matthew 6:34")
            )
        ),
        HeartTopic(
            id = "grief",
            title = "Grieving or Hurting",
            prompt = "The Lord stays near to the brokenhearted and holds every sorrow.",
            keywords = setOf("grief", "grieving", "sad", "sorrow", "hurt", "hurting", "pain", "loss", "mourn", "broken", "heartbreak", "cry", "weeping"),
            verses = listOf(
                HeartVerseRef("PSA", 34, 18, "Psalm 34:18"),
                HeartVerseRef("MAT", 5, 4, "Matthew 5:4"),
                HeartVerseRef("2CO", 1, 3, "2 Corinthians 1:3–4"),
                HeartVerseRef("REV", 21, 4, "Revelation 21:4")
            )
        ),
        HeartTopic(
            id = "wisdom",
            title = "Need Wisdom & Direction",
            prompt = "God generously gives wisdom to anyone who asks Him in faith.",
            keywords = setOf("wisdom", "direction", "decision", "confused", "lost", "guidance", "guide", "uncertain", "path", "future", "help"),
            verses = listOf(
                HeartVerseRef("PRO", 3, 5, "Proverbs 3:5–6"),
                HeartVerseRef("JAS", 1, 5, "James 1:5"),
                HeartVerseRef("PSA", 119, 105, "Psalm 119:105"),
                HeartVerseRef("JER", 29, 11, "Jeremiah 29:11")
            )
        ),
        HeartTopic(
            id = "lonely",
            title = "Feeling Lonely",
            prompt = "You are never unseen or abandoned—Christ walks with you always.",
            keywords = setOf("lonely", "alone", "isolated", "abandoned", "unseen", "forgotten", "rejected"),
            verses = listOf(
                HeartVerseRef("DEU", 31, 6, "Deuteronomy 31:6"),
                HeartVerseRef("PSA", 23, 4, "Psalm 23:4"),
                HeartVerseRef("ISA", 49, 16, "Isaiah 49:16"),
                HeartVerseRef("MAT", 28, 20, "Matthew 28:20")
            )
        ),
        HeartTopic(
            id = "forgiveness",
            title = "Forgiveness & Grace",
            prompt = "Mercy triumphs over judgment when we bring our hearts into the light.",
            keywords = setOf("forgive", "forgiveness", "guilt", "guilty", "shame", "regret", "grace", "mercy", "sin", "fail", "failed"),
            verses = listOf(
                HeartVerseRef("1JN", 1, 9, "1 John 1:9"),
                HeartVerseRef("PSA", 103, 12, "Psalm 103:12"),
                HeartVerseRef("ROM", 8, 1, "Romans 8:1"),
                HeartVerseRef("EPH", 4, 32, "Ephesians 4:32")
            )
        ),
        HeartTopic(
            id = "strength",
            title = "Strength & Courage",
            prompt = "When your own strength runs low, His power is made perfect.",
            keywords = setOf("weak", "strength", "strong", "courage", "brave", "tired", "exhausted", "weary", "burnout", "endure"),
            verses = listOf(
                HeartVerseRef("ISA", 40, 31, "Isaiah 40:31"),
                HeartVerseRef("JOS", 1, 9, "Joshua 1:9"),
                HeartVerseRef("2CO", 12, 9, "2 Corinthians 12:9"),
                HeartVerseRef("PHP", 4, 13, "Philippians 4:13")
            )
        ),
        HeartTopic(
            id = "rest",
            title = "Rest & Peace",
            prompt = "Lay down the striving and breathe in the stillness of Christ.",
            keywords = setOf("rest", "sleep", "peace", "calm", "still", "stillness", "quiet", "insomnia", "night"),
            verses = listOf(
                HeartVerseRef("MAT", 11, 28, "Matthew 11:28–30"),
                HeartVerseRef("PSA", 46, 10, "Psalm 46:10"),
                HeartVerseRef("PSA", 4, 8, "Psalm 4:8"),
                HeartVerseRef("JHN", 14, 27, "John 14:27")
            )
        ),
        HeartTopic(
            id = "gratitude",
            title = "Gratitude & Praise",
            prompt = "Anchor your heart in thanksgiving for every good and perfect gift.",
            keywords = setOf("thank", "thankful", "thanks", "gratitude", "grateful", "blessed", "praise", "joy", "happy", "celebrate"),
            verses = listOf(
                HeartVerseRef("1TH", 5, 18, "1 Thessalonians 5:18"),
                HeartVerseRef("PSA", 107, 1, "Psalm 107:1"),
                HeartVerseRef("JAS", 1, 17, "James 1:17"),
                HeartVerseRef("PSA", 100, 4, "Psalm 100:4")
            )
        )
    )

    fun matchTopics(query: String, maxResults: Int = 2): List<HeartTopic> {
        val clean = query.trim().lowercase(Locale.US)
        if (clean.length < 3) return emptyList()
        val tokens = clean.split(Regex("""\s+""")).filter { it.length >= 3 }

        return topics
            .mapNotNull { topic ->
                var score = 0
                if (topic.title.lowercase(Locale.US).contains(clean)) score += 3
                tokens.forEach { tok ->
                    if (topic.keywords.contains(tok)) score += 2
                    else if (topic.keywords.any { it.startsWith(tok) || tok.startsWith(it) }) score += 1
                }
                if (score > 0) topic to score else null
            }
            .sortedByDescending { it.second }
            .take(maxResults)
            .map { it.first }
    }
}
