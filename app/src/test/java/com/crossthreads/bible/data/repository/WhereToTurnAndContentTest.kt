package com.crossthreads.bible.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WhereToTurnAndContentTest {

    private val sampleGuides = listOf(
        WhereToTurnGuide(
            id = "worthless",
            category = GuideCategory.EMOTIONS,
            title = "When You Feel Worthless",
            shortLabel = "Feeling Worthless",
            openingReflection = "Your worth is anchored in God's craftsmanship and the cross.",
            keywords = setOf("worthless", "unworthy", "value", "inadequate"),
            sections = listOf(
                GuideSection(
                    heading = "You Were Intentionally Crafted",
                    summary = "God formed you with purpose.",
                    verses = listOf(
                        GuideVerseRef("PSA", 139, 13, "Psalm 139:13–14"),
                        GuideVerseRef("EPH", 2, 10, "Ephesians 2:10")
                    )
                )
            ),
            closingPrayer = "Remind me I am beloved. Amen."
        ),
        WhereToTurnGuide(
            id = "finances",
            category = GuideCategory.HARDSHIPS,
            title = "When You Worry About Money or Needs",
            shortLabel = "Financial Worry",
            openingReflection = "Your Father knows every need before you ask.",
            keywords = setOf("money", "finances", "bills", "debt", "provision"),
            sections = listOf(
                GuideSection(
                    heading = "Your Father Knows What You Need",
                    summary = "Seek God's kingdom first.",
                    verses = listOf(GuideVerseRef("MAT", 6, 31, "Matthew 6:31–33"))
                )
            ),
            closingPrayer = "Provide peace and wisdom today. Amen."
        )
    )

    @Test
    fun matchGuides_matchesExactAndFuzzyKeywordsOffline() {
        val worthless = WhereToTurnMatcher.matchGuides(sampleGuides, "feeling worthless today")
        assertTrue(worthless.isNotEmpty())
        assertEquals("worthless", worthless.first().id)

        val money = WhereToTurnMatcher.matchGuides(sampleGuides, "worried about bills")
        assertTrue(money.isNotEmpty())
        assertEquals("finances", money.first().id)

        assertTrue(WhereToTurnMatcher.matchGuides(sampleGuides, "hi").isEmpty())
    }

    @Test
    fun filterByCategory_returnsMatchingSubset() {
        val emotions = WhereToTurnMatcher.filterByCategory(sampleGuides, GuideCategory.EMOTIONS)
        assertEquals(1, emotions.size)
        assertEquals("worthless", emotions.first().id)

        val all = WhereToTurnMatcher.filterByCategory(sampleGuides, GuideCategory.ALL)
        assertEquals(2, all.size)
    }

    @Test
    fun formatShareText_includesTitleSectionsVersesAndPrayer() {
        val text = sampleGuides.first().formatShareText()
        assertTrue(text.contains("When You Feel Worthless"))
        assertTrue(text.contains("1. You Were Intentionally Crafted"))
        assertTrue(text.contains("Psalm 139:13–14 · Ephesians 2:10"))
        assertTrue(text.contains("Prayer: Remind me I am beloved. Amen."))
    }

    @Test
    fun guideCategory_fromIdFallsBackGracefully() {
        assertEquals(GuideCategory.WORSHIP, GuideCategory.fromId("hope"))
        assertEquals(GuideCategory.WORSHIP, GuideCategory.fromId("WORSHIP"))
        assertEquals(GuideCategory.RELATIONSHIPS, GuideCategory.fromId("relationships"))
        assertEquals(GuideCategory.DECISIONS, GuideCategory.fromId("DECISIONS"))
        assertEquals(GuideCategory.GROWTH, GuideCategory.fromId("GROWTH"))
        assertEquals(GuideCategory.EMOTIONS, GuideCategory.fromId("UNKNOWN"))
    }
}
