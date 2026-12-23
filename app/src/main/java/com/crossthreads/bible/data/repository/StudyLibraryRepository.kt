package com.crossthreads.bible.data.repository

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import java.util.Locale

enum class BibleTranslation(
    val code: String,
    val displayName: String,
    val subtitle: String,
    val year: String
) {
    BSB("BSB", "Berean Standard Bible", "Clear modern study translation with Words of Christ", "2020"),
    KJV("KJV", "King James Version", "Classic literary English · Public Domain", "1769"),
    ASV("ASV", "American Standard Version", "Revered literal formal translation · Public Domain", "1901"),
    YLT("YLT", "Young's Literal Translation", "Preserves original Hebrew & Greek verb tenses", "1898");

    companion object {
        fun fromCode(code: String?): BibleTranslation =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: BSB
    }
}

data class StrongsEntry(
    val code: String,
    val isGreek: Boolean,
    val lemma: String,
    val translit: String,
    val pron: String,
    val kjvDef: String,
    val strongsDef: String,
    val derivation: String
) {
    val languageLabel: String get() = if (isGreek) "Greek" else "Hebrew"
}

/**
 * Pure-Kotlin helper extracting study-worthy words from verses and mapping cornerstone
 * biblical English terms directly to canonical Strong's Hebrew & Greek root codes.
 */
object StrongsMatcher {

    private val STOP_WORDS = setOf(
        "the", "and", "for", "that", "this", "with", "from", "into", "unto", "upon",
        "have", "has", "had", "were", "was", "are", "but", "not", "you", "your", "yours",
        "they", "them", "their", "his", "her", "him", "she", "who", "whom", "whose",
        "what", "when", "where", "which", "will", "would", "shall", "should", "then",
        "than", "there", "here", "all", "also", "been", "being", "over", "under", "about",
        "after", "before", "because", "through", "between", "against", "among", "even",
        "just", "very", "more", "most", "much", "many", "such", "some", "each", "every",
        "other", "only", "own", "out", "off", "now", "yet", "may", "might", "can", "could",
        "did", "does", "done", "our", "ours", "one", "two", "said", "says", "say", "told",
        "came", "come", "went", "goes", "going", "made", "make", "give", "gave", "given",
        "take", "took", "taken", "like", "thus", "those", "these", "neither", "both",
        "himself", "herself", "itself", "themselves", "ourselves", "yourself", "yourselves"
    )

    /** Maps common lowercase English Bible keywords to `(Hebrew, Greek)` Strong's codes. */
    val CURATED_ENGLISH_ROOTS: Map<String, Pair<List<String>, List<String>>> = mapOf(
        "love" to (listOf("H160", "H2617") to listOf("G26", "G25", "G5368")),
        "loved" to (listOf("H157", "H2617") to listOf("G25", "G26")),
        "loving" to (listOf("H2617", "H157") to listOf("G26", "G25")),
        "devotion" to (listOf("H2617") to listOf("G26")),
        "grace" to (listOf("H2580", "H2617") to listOf("G5485")),
        "favor" to (listOf("H2580", "H7522") to listOf("G5485")),
        "peace" to (listOf("H7965") to listOf("G1515")),
        "faith" to (listOf("H530") to listOf("G4102")),
        "faithful" to (listOf("H539", "H529") to listOf("G4103")),
        "believe" to (listOf("H539") to listOf("G4100")),
        "believes" to (listOf("H539") to listOf("G4100")),
        "trust" to (listOf("H982", "H2620") to listOf("G3982", "G1679")),
        "truth" to (listOf("H571") to listOf("G225")),
        "holy" to (listOf("H6918", "H6944") to listOf("G40")),
        "spirit" to (listOf("H7307") to listOf("G4151")),
        "word" to (listOf("H1697", "H561") to listOf("G3056", "G4487")),
        "light" to (listOf("H216") to listOf("G5457")),
        "life" to (listOf("H2416") to listOf("G2222", "G5590")),
        "heart" to (listOf("H3820", "H3824") to listOf("G2588")),
        "soul" to (listOf("H5315") to listOf("G5590")),
        "righteous" to (listOf("H6662") to listOf("G1342")),
        "righteousness" to (listOf("H6664", "H6666") to listOf("G1343")),
        "mercy" to (listOf("H2617", "H7356") to listOf("G1656")),
        "merciful" to (listOf("H7349", "H2587") to listOf("G1655")),
        "kindness" to (listOf("H2617") to listOf("G5544")),
        "covenant" to (listOf("H1285") to listOf("G1242")),
        "salvation" to (listOf("H3444") to listOf("G4991")),
        "save" to (listOf("H3467") to listOf("G4982")),
        "saved" to (listOf("H3467") to listOf("G4982")),
        "forgive" to (listOf("H5545", "H5375") to listOf("G863", "G5483")),
        "forgiveness" to (listOf("H5547") to listOf("G859")),
        "repent" to (listOf("H7725", "H5162") to listOf("G3340")),
        "pray" to (listOf("H6419") to listOf("G4336")),
        "prayer" to (listOf("H8605") to listOf("G4335")),
        "shepherd" to (listOf("H7462") to listOf("G4166")),
        "lamb" to (listOf("H3532", "H7716") to listOf("G721", "G286")),
        "king" to (listOf("H4428") to listOf("G935")),
        "kingdom" to (listOf("H4438") to listOf("G932")),
        "glory" to (listOf("H3519") to listOf("G1391")),
        "joy" to (listOf("H8057") to listOf("G5479")),
        "hope" to (listOf("H8615", "H3176") to listOf("G1680")),
        "wisdom" to (listOf("H2451") to listOf("G4678")),
        "fear" to (listOf("H3374", "H3372") to listOf("G5401", "G5399")),
        "strength" to (listOf("H5797", "H3581") to listOf("G1411", "G2479")),
        "refuge" to (listOf("H4268") to listOf("G2643")),
        "bless" to (listOf("H1288") to listOf("G2127")),
        "blessed" to (listOf("H835", "H1288") to listOf("G3107", "G2128")),
        "praise" to (listOf("H1984", "H8416") to listOf("G134", "G1868")),
        "worship" to (listOf("H7812") to listOf("G4352")),
        "sin" to (listOf("H2403") to listOf("G266")),
        "blood" to (listOf("H1818") to listOf("G129")),
        "redeem" to (listOf("H1350", "H6299") to listOf("G3084")),
        "eternal" to (listOf("H5769") to listOf("G166")),
        "everlasting" to (listOf("H5769") to listOf("G166")),
        "abide" to (listOf("H3427") to listOf("G3306")),
        "rest" to (listOf("H5117", "H7676") to listOf("G372", "G2663")),
        "lord" to (listOf("H3068", "H136") to listOf("G2962")),
        "god" to (listOf("H430", "H410") to listOf("G2316")),
        "world" to (listOf("H8398", "H5769") to listOf("G2889", "G165")),
        "bread" to (listOf("H3899") to listOf("G740")),
        "water" to (listOf("H4325") to listOf("G5204")),
        "temple" to (listOf("H1964") to listOf("G3485", "G2411")),
        "serpent" to (listOf("H5175") to listOf("G3789")),
        "beginning" to (listOf("H7225") to listOf("G746"))
    )

    fun extractStudyTokens(verseText: String, maxTokens: Int = 8): List<String> {
        val cleaned = verseText
            .replace("<wj>", " ")
            .replace("</wj>", " ")
            .replace(Regex("""[^A-Za-z'\s-]"""), " ")
        val words = cleaned.split(Regex("""\s+"""))
            .map { it.trim('\'', '-').lowercase(Locale.US) }
            .filter { it.length >= 3 && !STOP_WORDS.contains(it) }
            .distinct()

        // Prioritize words with known theological roots first, then keep verse order
        val curated = words.filter { CURATED_ENGLISH_ROOTS.containsKey(it) }
        val others = words.filterNot { CURATED_ENGLISH_ROOTS.containsKey(it) }
        return (curated + others).take(maxTokens)
    }

    fun isStrongsCode(query: String): Boolean =
        Regex("""^[HGhg]\d{1,5}$""").matches(query.trim())

    fun normalizeCode(code: String): String = code.trim().uppercase(Locale.US)
}

private class StudyLibraryDatabaseHelper private constructor(private val context: Context) {

    companion object {
        private const val DB_NAME = "study_library.db"
        private const val DB_VERSION = 1
        private const val PREFS_NAME = "crossthreads_study_lib_prefs"
        private const val KEY_VERSION = "pref_study_lib_version"

        @Volatile
        private var INSTANCE: StudyLibraryDatabaseHelper? = null

        fun getInstance(context: Context): StudyLibraryDatabaseHelper =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: StudyLibraryDatabaseHelper(context.applicationContext).also { INSTANCE = it }
            }
    }

    private var database: SQLiteDatabase? = null

    @Synchronized
    fun getReadableDatabase(): SQLiteDatabase {
        if (database == null || database?.isOpen != true) {
            copyIfNeeded()
            val dbFile = context.getDatabasePath(DB_NAME)
            database = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
        }
        return database!!
    }

    private fun copyIfNeeded() {
        val dbFile = context.getDatabasePath(DB_NAME)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedVersion = prefs.getInt(KEY_VERSION, 0)
        if (!dbFile.exists() || savedVersion != DB_VERSION) {
            dbFile.parentFile?.mkdirs()
            context.assets.open(DB_NAME).use { input ->
                FileOutputStream(dbFile).use { output ->
                    input.copyTo(output)
                }
            }
            prefs.edit().putInt(KEY_VERSION, DB_VERSION).apply()
        }
    }
}

/**
 * 100% offline repository serving public-domain KJV, ASV, and YLT translations plus
 * all 14,197 OpenScriptures Strong's Hebrew & Greek lexicon entries.
 */
object StudyLibraryRepository {

    private var dbHelper: StudyLibraryDatabaseHelper? = null

    fun init(context: Context) {
        if (dbHelper == null) {
            dbHelper = StudyLibraryDatabaseHelper.getInstance(context)
        }
    }

    private fun helper(): StudyLibraryDatabaseHelper =
        dbHelper ?: throw IllegalStateException("StudyLibraryRepository must be initialized with context.")

    suspend fun getVerseText(translation: BibleTranslation, canonicalKey: String): String? =
        withContext(Dispatchers.IO) {
            if (translation == BibleTranslation.BSB) return@withContext null
            val db = helper().getReadableDatabase()
            db.rawQuery(
                "SELECT text FROM alt_verses WHERE translation = ? AND canonical_key = ? LIMIT 1",
                arrayOf(translation.code, canonicalKey)
            ).use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }

    suspend fun getChapterTexts(
        translation: BibleTranslation,
        bookId: String,
        chapter: Int
    ): Map<Int, String> = withContext(Dispatchers.IO) {
        if (translation == BibleTranslation.BSB) return@withContext emptyMap()
        val db = helper().getReadableDatabase()
        val prefix = "$bookId $chapter:"
        // ';' is ASCII 59, immediately after ':' (ASCII 58) for fast indexed prefix scan
        val upperBound = "$bookId $chapter;"
        val result = mutableMapOf<Int, String>()
        db.rawQuery(
            "SELECT canonical_key, text FROM alt_verses WHERE translation = ? AND canonical_key >= ? AND canonical_key < ?",
            arrayOf(translation.code, prefix, upperBound)
        ).use { c ->
            while (c.moveToNext()) {
                val key = c.getString(0)
                val text = c.getString(1)
                val verseNum = key.substringAfterLast(':').toIntOrNull()
                if (verseNum != null) {
                    result[verseNum] = text
                }
            }
        }
        result
    }

    suspend fun getComparisonsForVerse(
        canonicalKey: String,
        bsbText: String
    ): List<Pair<BibleTranslation, String>> = withContext(Dispatchers.IO) {
        val db = helper().getReadableDatabase()
        val altMap = mutableMapOf<String, String>()
        db.rawQuery(
            "SELECT translation, text FROM alt_verses WHERE canonical_key = ?",
            arrayOf(canonicalKey)
        ).use { c ->
            while (c.moveToNext()) {
                altMap[c.getString(0)] = c.getString(1)
            }
        }
        buildList {
            add(BibleTranslation.BSB to bsbText.replace("<wj>", "").replace("</wj>", ""))
            for (t in listOf(BibleTranslation.KJV, BibleTranslation.ASV, BibleTranslation.YLT)) {
                altMap[t.code]?.let { add(t to it) }
            }
        }
    }

    suspend fun lookupStrongsByCode(code: String): StrongsEntry? = withContext(Dispatchers.IO) {
        val normalized = StrongsMatcher.normalizeCode(code)
        val db = helper().getReadableDatabase()
        db.rawQuery(
            "SELECT code, lang, lemma, translit, pron, kjv_def, strongs_def, derivation FROM strongs WHERE code = ? LIMIT 1",
            arrayOf(normalized)
        ).use { c ->
            if (c.moveToFirst()) readStrongsRow(c) else null
        }
    }

    suspend fun lookupStrongsForEnglishWord(
        word: String,
        preferGreek: Boolean,
        limit: Int = 8
    ): List<StrongsEntry> = withContext(Dispatchers.IO) {
        val clean = word.trim().lowercase(Locale.US)
        if (clean.isEmpty()) return@withContext emptyList()

        val db = helper().getReadableDatabase()
        val results = mutableListOf<StrongsEntry>()
        val seen = mutableSetOf<String>()

        // 1. Check curated cornerstone theological roots first (ordered by Testament!)
        StrongsMatcher.CURATED_ENGLISH_ROOTS[clean]?.let { (hebCodes, grkCodes) ->
            val orderedCodes = if (preferGreek) grkCodes + hebCodes else hebCodes + grkCodes
            orderedCodes.forEach { code ->
                if (results.size < limit && seen.add(code)) {
                    db.rawQuery(
                        "SELECT code, lang, lemma, translit, pron, kjv_def, strongs_def, derivation FROM strongs WHERE code = ? LIMIT 1",
                        arrayOf(code)
                    ).use { c ->
                        if (c.moveToFirst()) results.add(readStrongsRow(c))
                    }
                }
            }
        }

        // 2. Fallback / supplement via live offline LIKE search across all 14,197 entries
        if (results.size < limit && clean.length >= 3) {
            val langFirst = if (preferGreek) "GRK" else "HEB"
            val pattern = "%$clean%"
            db.rawQuery(
                """
                SELECT code, lang, lemma, translit, pron, kjv_def, strongs_def, derivation
                FROM strongs
                WHERE LOWER(kjv_def) LIKE ? OR LOWER(strongs_def) LIKE ? OR LOWER(translit) LIKE ?
                ORDER BY CASE WHEN lang = ? THEN 0 ELSE 1 END, LENGTH(code), code
                LIMIT ?
                """.trimIndent(),
                arrayOf(pattern, pattern, pattern, langFirst, (limit * 2).toString())
            ).use { c ->
                while (c.moveToNext() && results.size < limit) {
                    val entry = readStrongsRow(c)
                    if (seen.add(entry.code)) {
                        results.add(entry)
                    }
                }
            }
        }

        results
    }

    suspend fun searchStrongs(query: String, limit: Int = 24): List<StrongsEntry> =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            if (q.isEmpty()) return@withContext emptyList()

            if (StrongsMatcher.isStrongsCode(q)) {
                val single = lookupStrongsByCode(q)
                return@withContext if (single != null) listOf(single) else emptyList()
            }

            val lower = q.lowercase(Locale.US)
            val pattern = "%$lower%"
            val results = mutableListOf<StrongsEntry>()
            val seen = mutableSetOf<String>()
            val db = helper().getReadableDatabase()

            // Prioritize curated cornerstone terms
            StrongsMatcher.CURATED_ENGLISH_ROOTS[lower]?.let { (hebCodes, grkCodes) ->
                (grkCodes + hebCodes).forEach { code ->
                    if (seen.add(code)) {
                        db.rawQuery(
                            "SELECT code, lang, lemma, translit, pron, kjv_def, strongs_def, derivation FROM strongs WHERE code = ? LIMIT 1",
                            arrayOf(code)
                        ).use { c ->
                            if (c.moveToFirst()) results.add(readStrongsRow(c))
                        }
                    }
                }
            }

            if (results.size < limit) {
                db.rawQuery(
                    """
                    SELECT code, lang, lemma, translit, pron, kjv_def, strongs_def, derivation
                    FROM strongs
                    WHERE LOWER(translit) LIKE ? OR LOWER(kjv_def) LIKE ? OR LOWER(strongs_def) LIKE ?
                    ORDER BY
                        CASE WHEN LOWER(translit) = ? THEN 0
                             WHEN LOWER(translit) LIKE ? THEN 1
                             ELSE 2 END,
                        LENGTH(code), code
                    LIMIT ?
                    """.trimIndent(),
                    arrayOf(pattern, pattern, pattern, lower, "$lower%", (limit * 2).toString())
                ).use { c ->
                    while (c.moveToNext() && results.size < limit) {
                        val entry = readStrongsRow(c)
                        if (seen.add(entry.code)) results.add(entry)
                    }
                }
            }
            results
        }

    private fun readStrongsRow(c: android.database.Cursor): StrongsEntry = StrongsEntry(
        code = c.getString(0),
        isGreek = c.getString(1).equals("GRK", ignoreCase = true),
        lemma = c.getString(2),
        translit = c.getString(3),
        pron = c.getString(4),
        kjvDef = c.getString(5),
        strongsDef = c.getString(6),
        derivation = c.getString(7)
    )
}
