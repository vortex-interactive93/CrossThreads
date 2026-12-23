package com.crossthreads.bible.data.model

import androidx.annotation.DrawableRes
import com.crossthreads.bible.R

data class ScriptureScene(
    val id: String,
    val canonicalKey: String,
    val bookId: String,
    val chapter: Int,
    val verseNumber: Int,
    val referenceLabel: String,
    val title: String,
    val summary: String,
    val bsbNote: String = "",
    @get:DrawableRes val drawableRes: Int
)

object ScriptureScenesCatalog {
    val allScenes: List<ScriptureScene> = listOf(
        ScriptureScene(
            id = "scene_david_goliath",
            canonicalKey = "1SA 17:40",
            bookId = "1SA",
            chapter = 17,
            verseNumber = 40,
            referenceLabel = "1 Samuel 17:40",
            title = "David & Goliath in the Valley of Elah",
            summary = "David selects five smooth stones from the stream and steps forward in the name of the LORD of Hosts against the Philistine champion.",
            bsbNote = "David said to the Philistine: 'You come against me with sword and spear and javelin, but I come against you in the name of the LORD of Hosts...'",
            drawableRes = R.drawable.scene_david_goliath
        ),
        ScriptureScene(
            id = "scene_mount_moriah",
            canonicalKey = "GEN 22:14",
            bookId = "GEN",
            chapter = 22,
            verseNumber = 14,
            referenceLabel = "Genesis 22:14",
            title = "Yahweh-Jireh on Mount Moriah",
            summary = "Abraham names the place 'The LORD Will Provide' after God provides a ram in the thicket as a substitute sacrifice.",
            bsbNote = "So Abraham called the name of that place 'The LORD Will Provide'; as it is said to this day, 'On the mount of the LORD it shall be provided.'",
            drawableRes = R.drawable.insight_mount_moriah
        ),
        ScriptureScene(
            id = "scene_passover_lamb",
            canonicalKey = "EXO 12:13",
            bookId = "EXO",
            chapter = 12,
            verseNumber = 13,
            referenceLabel = "Exodus 12:13",
            title = "The Passover Blood in Egypt",
            summary = "The blood of the unblemished Passover lamb shields Israel's households, pointing to Christ our true Passover Lamb.",
            bsbNote = "The blood shall be a sign for you on the houses where you are. And when I see the blood, I will pass over you.",
            drawableRes = R.drawable.insight_passover_lamb
        ),
        ScriptureScene(
            id = "scene_bronze_serpent",
            canonicalKey = "NUM 21:9",
            bookId = "NUM",
            chapter = 21,
            verseNumber = 9,
            referenceLabel = "Numbers 21:9",
            title = "The Bronze Serpent Lifted Up",
            summary = "Moses constructs a bronze serpent on a pole; everyone who looks upon it lives, prefiguring Christ's elevation on the cross.",
            bsbNote = "So Moses made a bronze serpent and set it on a pole. And if a serpent bit anyone, when he looked at the bronze serpent, he lived.",
            drawableRes = R.drawable.insight_bronze_serpent
        ),
        ScriptureScene(
            id = "scene_scarlet_cord",
            canonicalKey = "JOS 2:18",
            bookId = "JOS",
            chapter = 2,
            verseNumber = 18,
            referenceLabel = "Joshua 2:18",
            title = "Rahab's Scarlet Cord in Jericho",
            summary = "Rahab binds the scarlet cord in her window as a covenant token of mercy, prefiguring salvation extended to all who trust God.",
            bsbNote = "Unless, when we enter the land, you tie this cord of scarlet thread in the window through which you let us down...",
            drawableRes = R.drawable.insight_scarlet_cord
        ),
        ScriptureScene(
            id = "scene_good_shepherd",
            canonicalKey = "PSA 23:1",
            bookId = "PSA",
            chapter = 23,
            verseNumber = 1,
            referenceLabel = "Psalm 23:1",
            title = "The Good Shepherd in Green Pastures",
            summary = "David praises Yahweh as the faithful Shepherd who leads His sheep beside still waters and restores the soul.",
            bsbNote = "The LORD is my shepherd; I shall not want. He makes me lie down in green pastures; He leads me beside still waters.",
            drawableRes = R.drawable.insight_good_shepherd
        ),
        ScriptureScene(
            id = "scene_sign_of_jonah",
            canonicalKey = "JNH 2:1",
            bookId = "JNH",
            chapter = 2,
            verseNumber = 1,
            referenceLabel = "Jonah 2:1",
            title = "Jonah's Prayer from the Deep",
            summary = "Jonah prays from the belly of the great fish, foretelling Christ's burial and resurrection on the third day.",
            bsbNote = "Then Jonah prayed to the LORD his God from the belly of the fish, saying, 'I called out to the LORD out of my distress...'",
            drawableRes = R.drawable.insight_sign_of_jonah
        ),
        ScriptureScene(
            id = "scene_water_wine",
            canonicalKey = "JHN 2:11",
            bookId = "JHN",
            chapter = 2,
            verseNumber = 11,
            referenceLabel = "John 2:11",
            title = "The First Sign at Cana",
            summary = "Jesus manifests His glory at the wedding feast in Cana, transforming water into new wine.",
            bsbNote = "This, the first of his signs, Jesus did at Cana in Galilee, and manifested his glory. And his disciples believed in him.",
            drawableRes = R.drawable.insight_water_into_wine
        ),
        ScriptureScene(
            id = "scene_washing_feet",
            canonicalKey = "JHN 13:5",
            bookId = "JHN",
            chapter = 13,
            verseNumber = 5,
            referenceLabel = "John 13:5",
            title = "Christ Washes the Disciples' Feet",
            summary = "On the night of the Passover, Jesus pours water into a basin and washes His disciples' feet, demonstrating servant leadership.",
            bsbNote = "Then He poured water into a basin and began to wash the disciples' feet and to wipe them with the towel that was wrapped around Him.",
            drawableRes = R.drawable.insight_washing_feet
        )
    )

    fun findByCanonicalKey(canonicalKey: String): ScriptureScene? {
        val cleanKey = canonicalKey.replace(".", " ").trim().uppercase(java.util.Locale.US)
        return allScenes.firstOrNull {
            it.canonicalKey.replace(".", " ").trim().uppercase(java.util.Locale.US) == cleanKey
        }
    }

    fun findByVerse(bookId: String, chapter: Int, verseNumber: Int): ScriptureScene? {
        return allScenes.firstOrNull {
            it.bookId.equals(bookId, ignoreCase = true) &&
            it.chapter == chapter &&
            it.verseNumber == verseNumber
        }
    }

    fun findByChapter(bookId: String, chapter: Int): ScriptureScene? {
        return allScenes.firstOrNull {
            it.bookId.equals(bookId, ignoreCase = true) &&
            it.chapter == chapter
        }
    }
}
