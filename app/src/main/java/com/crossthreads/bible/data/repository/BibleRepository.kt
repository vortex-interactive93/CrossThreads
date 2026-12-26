package com.crossthreads.bible.data.repository

import android.content.Context
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.Book
import com.crossthreads.bible.data.model.CrossReference
import com.crossthreads.bible.data.model.Testament
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class ChapterReference(
    val bookId: String,
    val bookName: String,
    val chapter: Int
)

data class SearchVerseResult(
    val bookId: String,
    val bookName: String,
    val chapter: Int,
    val verseNumber: Int,
    val text: String,
    val canonicalKey: String,
    val threadCount: Int = 0,
    val testament: String = "OT"
)

data class ChapterBookArc(
    val targetBookId: String,
    val targetBookName: String,
    val targetBookOrder: Int,
    val isOldTestament: Boolean,
    val connectionCount: Int,
    val topSourceVerseNumber: Int,
    val topTargetChapter: Int,
    val topTargetVerseNumber: Int,
    val topTargetKey: String,
    val topVotes: Int
)

internal data class RawChapterCrossRefRow(
    val sourceVerseNumber: Int,
    val targetBookId: String,
    val targetBookName: String,
    val targetBookOrder: Int,
    val targetTestament: String,
    val targetChapter: Int,
    val targetVerseNumber: Int,
    val targetCanonicalKey: String,
    val votes: Int
)

internal fun aggregateChapterBookArcs(
    rows: List<RawChapterCrossRefRow>,
    maxBooks: Int = 18
): List<ChapterBookArc> {
    if (rows.isEmpty() || maxBooks <= 0) return emptyList()
    return rows
        .groupBy { it.targetBookId }
        .values
        .map { group ->
            val top = group.maxWith(
                compareBy<RawChapterCrossRefRow> { it.votes }
                    .thenBy { -it.sourceVerseNumber }
            )
            ChapterBookArc(
                targetBookId = top.targetBookId,
                targetBookName = top.targetBookName,
                targetBookOrder = top.targetBookOrder,
                isOldTestament = top.targetTestament.equals("OLD", ignoreCase = true) ||
                    top.targetTestament.equals("OT", ignoreCase = true),
                connectionCount = group.size,
                topSourceVerseNumber = top.sourceVerseNumber,
                topTargetChapter = top.targetChapter,
                topTargetVerseNumber = top.targetVerseNumber,
                topTargetKey = top.targetCanonicalKey,
                topVotes = top.votes
            )
        }
        .sortedWith(compareByDescending<ChapterBookArc> { it.connectionCount }.thenByDescending { it.topVotes })
        .take(maxBooks)
        .sortedBy { it.targetBookOrder }
}

object BibleRepository {

    private var dbHelper: BibleDatabaseHelper? = null

    fun init(context: Context) {
        if (dbHelper == null) {
            dbHelper = BibleDatabaseHelper.getInstance(context)
        }
    }

    private fun helper(): BibleDatabaseHelper {
        return dbHelper ?: throw IllegalStateException("BibleRepository must be initialized with context before use.")
    }

    suspend fun getBooks(): List<Book> = withContext(Dispatchers.IO) {
        val db = helper().getReadableDatabase()
        val books = mutableListOf<Book>()
        val cursor = db.rawQuery(
            "SELECT id, name, testament, total_chapters FROM books ORDER BY book_order",
            null
        )
        cursor.use { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val nameIdx = c.getColumnIndexOrThrow("name")
            val testIdx = c.getColumnIndexOrThrow("testament")
            val totalChIdx = c.getColumnIndexOrThrow("total_chapters")

            while (c.moveToNext()) {
                val id = c.getString(idIdx)
                val name = c.getString(nameIdx)
                val testamentStr = c.getString(testIdx)
                val totalCh = c.getInt(totalChIdx)

                val testament = if (testamentStr.equals("OLD", ignoreCase = true)) Testament.OLD else Testament.NEW
                books.add(Book(id, name, testament, totalCh))
            }
        }
        books
    }

    suspend fun getBookById(bookId: String): Book? = withContext(Dispatchers.IO) {
        val db = helper().getReadableDatabase()
        var book: Book? = null
        val cursor = db.rawQuery(
            "SELECT id, name, testament, total_chapters FROM books WHERE id = ? LIMIT 1",
            arrayOf(bookId)
        )
        cursor.use { c ->
            if (c.moveToFirst()) {
                val id = c.getString(c.getColumnIndexOrThrow("id"))
                val name = c.getString(c.getColumnIndexOrThrow("name"))
                val testamentStr = c.getString(c.getColumnIndexOrThrow("testament"))
                val totalCh = c.getInt(c.getColumnIndexOrThrow("total_chapters"))
                val testament = if (testamentStr.equals("OLD", ignoreCase = true)) Testament.OLD else Testament.NEW
                book = Book(id, name, testament, totalCh)
            }
        }
        book
    }

    suspend fun getVerses(bookId: String, chapter: Int): List<BibleVerse> = withContext(Dispatchers.IO) {
        val db = helper().getReadableDatabase()
        val verses = mutableListOf<BibleVerse>()
        val cursor = db.rawQuery(
            "SELECT book_id, chapter, verse_number, text FROM verses WHERE book_id = ? AND chapter = ? ORDER BY verse_number",
            arrayOf(bookId, chapter.toString())
        )

        val bookName = getBookById(bookId)?.name ?: bookId

        cursor.use { c ->
            val bookIdIdx = c.getColumnIndexOrThrow("book_id")
            val chIdx = c.getColumnIndexOrThrow("chapter")
            val verseNumIdx = c.getColumnIndexOrThrow("verse_number")
            val textIdx = c.getColumnIndexOrThrow("text")

            while (c.moveToNext()) {
                val bId = c.getString(bookIdIdx)
                val ch = c.getInt(chIdx)
                val vNum = c.getInt(verseNumIdx)
                val text = c.getString(textIdx)

                verses.add(
                    BibleVerse(
                        bookId = bId,
                        bookName = bookName,
                        chapter = ch,
                        verseNumber = vNum,
                        text = text
                    )
                )
            }
        }
        verses
    }

    suspend fun getVerseByKey(canonicalKey: String): BibleVerse? = withContext(Dispatchers.IO) {
        val db = helper().getReadableDatabase()
        var verse: BibleVerse? = null
        val cursor = db.rawQuery(
            "SELECT book_id, chapter, verse_number, text FROM verses WHERE canonical_key = ? LIMIT 1",
            arrayOf(canonicalKey)
        )
        cursor.use { c ->
            if (c.moveToFirst()) {
                val bId = c.getString(c.getColumnIndexOrThrow("book_id"))
                val ch = c.getInt(c.getColumnIndexOrThrow("chapter"))
                val vNum = c.getInt(c.getColumnIndexOrThrow("verse_number"))
                val text = c.getString(c.getColumnIndexOrThrow("text"))
                val bookName = getBookById(bId)?.name ?: bId

                verse = BibleVerse(
                    bookId = bId,
                    bookName = bookName,
                    chapter = ch,
                    verseNumber = vNum,
                    text = text
                )
            }
        }
        verse
    }

    suspend fun getVersesWithThreadsInChapter(bookId: String, chapter: Int): Set<String> = withContext(Dispatchers.IO) {
        val db = helper().getReadableDatabase()
        val set = mutableSetOf<String>()
        val cursor = db.rawQuery(
            "SELECT DISTINCT cr.from_key FROM cross_references cr JOIN verses v ON cr.from_key = v.canonical_key WHERE v.book_id = ? AND v.chapter = ?",
            arrayOf(bookId, chapter.toString())
        )
        cursor.use { c ->
            val fromKeyIdx = c.getColumnIndexOrThrow("from_key")
            while (c.moveToNext()) {
                set.add(c.getString(fromKeyIdx))
            }
        }
        set
    }

    suspend fun getCrossReferencesForVerse(canonicalKey: String, limit: Int = 20): List<CrossReference> = withContext(Dispatchers.IO) {
        val db = helper().getReadableDatabase()
        val refs = mutableListOf<CrossReference>()
        val cursor = db.rawQuery(
            "SELECT from_key, to_key, votes FROM cross_references WHERE from_key = ? ORDER BY votes DESC LIMIT ?",
            arrayOf(canonicalKey, limit.toString())
        )
        cursor.use { c ->
            val fromIdx = c.getColumnIndexOrThrow("from_key")
            val toIdx = c.getColumnIndexOrThrow("to_key")
            val votesIdx = c.getColumnIndexOrThrow("votes")

            while (c.moveToNext()) {
                refs.add(
                    CrossReference(
                        fromVerseKey = c.getString(fromIdx),
                        toVerseKey = c.getString(toIdx),
                        votes = c.getInt(votesIdx)
                    )
                )
            }
        }
        refs
    }

    suspend fun getConnectedVerses(canonicalKey: String, limit: Int = 20): List<Pair<CrossReference, BibleVerse>> = withContext(Dispatchers.IO) {
        val refs = getCrossReferencesForVerse(canonicalKey, limit)
        refs.mapNotNull { ref ->
            val targetVerse = getVerseByKey(ref.toVerseKey)
            if (targetVerse != null) {
                Pair(ref, targetVerse)
            } else null
        }
    }

    /**
     * Returns `(sourceBookOrder, arcs)` summarizing how the given chapter connects to other books
     * across Genesis -> Revelation for the full-chapter Golden Arc ribbon.
     */
    suspend fun getChapterBookConnections(bookId: String, chapter: Int): Pair<Int, List<ChapterBookArc>> =
        withContext(Dispatchers.IO) {
            val db = helper().getReadableDatabase()
            var sourceBookOrder = 1
            db.rawQuery(
                "SELECT book_order FROM books WHERE id = ? LIMIT 1",
                arrayOf(bookId)
            ).use { c ->
                if (c.moveToFirst()) {
                    sourceBookOrder = c.getInt(0)
                }
            }

            val rows = mutableListOf<RawChapterCrossRefRow>()
            val query = """
                SELECT v1.verse_number, v2.book_id, b2.name, b2.book_order, b2.testament,
                       v2.chapter, v2.verse_number, v2.canonical_key, cr.votes
                FROM verses v1
                JOIN cross_references cr ON cr.from_key = v1.canonical_key
                JOIN verses v2 ON v2.canonical_key = cr.to_key
                JOIN books b2 ON b2.id = v2.book_id
                WHERE v1.book_id = ? AND v1.chapter = ? AND v2.book_id != ?
                ORDER BY cr.votes DESC
                LIMIT 400
            """.trimIndent()

            db.rawQuery(query, arrayOf(bookId, chapter.toString(), bookId)).use { c ->
                while (c.moveToNext()) {
                    rows.add(
                        RawChapterCrossRefRow(
                            sourceVerseNumber = c.getInt(0),
                            targetBookId = c.getString(1),
                            targetBookName = c.getString(2),
                            targetBookOrder = c.getInt(3),
                            targetTestament = c.getString(4),
                            targetChapter = c.getInt(5),
                            targetVerseNumber = c.getInt(6),
                            targetCanonicalKey = c.getString(7),
                            votes = c.getInt(8)
                        )
                    )
                }
            }

            Pair(sourceBookOrder, aggregateChapterBookArcs(rows))
        }

    suspend fun getPreviousChapter(currentBookId: String, currentChapter: Int): ChapterReference? = withContext(Dispatchers.IO) {
        val books = getBooks()
        val currentIndex = books.indexOfFirst { it.id.equals(currentBookId, ignoreCase = true) }
        if (currentIndex == -1) return@withContext null

        val currentBook = books[currentIndex]
        if (currentChapter > 1) {
            ChapterReference(currentBook.id, currentBook.name, currentChapter - 1)
        } else if (currentIndex > 0) {
            val prevBook = books[currentIndex - 1]
            ChapterReference(prevBook.id, prevBook.name, prevBook.totalChapters)
        } else {
            null
        }
    }

    suspend fun getNextChapter(currentBookId: String, currentChapter: Int): ChapterReference? = withContext(Dispatchers.IO) {
        val books = getBooks()
        val currentIndex = books.indexOfFirst { it.id.equals(currentBookId, ignoreCase = true) }
        if (currentIndex == -1) return@withContext null

        val currentBook = books[currentIndex]
        if (currentChapter < currentBook.totalChapters) {
            ChapterReference(currentBook.id, currentBook.name, currentChapter + 1)
        } else if (currentIndex < books.size - 1) {
            val nextBook = books[currentIndex + 1]
            ChapterReference(nextBook.id, nextBook.name, 1)
        } else {
            null
        }
    }

    suspend fun searchVerses(query: String, limit: Int = 60): List<SearchVerseResult> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return@withContext emptyList()

        val results = mutableListOf<SearchVerseResult>()
        val directKeys = mutableSetOf<String>()

        // 1. Direct Reference Parsing (e.g., "John 3:16", "Rom 8:28", "1 Cor 13:4", "Ps 23")
        val refResult = parseDirectReference(cleanQuery)
        if (refResult.isNotEmpty()) {
            results.addAll(refResult)
            directKeys.addAll(refResult.map { it.canonicalKey })
        }

        // 2. Whole-word-first, word-boundary-filtered full-text search across the entire Bible
        val textResults = searchFullText(cleanQuery, limit)

        for (res in textResults) {
            if (!directKeys.contains(res.canonicalKey) && results.size < limit) {
                results.add(res)
            }
        }

        results.take(limit)
    }

    private suspend fun parseDirectReference(query: String): List<SearchVerseResult> {
        val regex = Regex("""^(?<book>(?:\d\s*)?[A-Za-z]+(?:\s+[A-Za-z]+)?)\s+(?<chapter>\d+)(?::(?<verse>\d+))?$""")
        val match = regex.find(query) ?: return emptyList()

        val bookQuery = match.groups["book"]?.value?.trim() ?: return emptyList()
        val chapterNum = match.groups["chapter"]?.value?.toIntOrNull() ?: return emptyList()
        val verseNum = match.groups["verse"]?.value?.toIntOrNull()

        val books = getBooks()
        val matchedBook = books.firstOrNull { b ->
            b.id.equals(bookQuery, ignoreCase = true) ||
            b.name.equals(bookQuery, ignoreCase = true) ||
            b.name.startsWith(bookQuery, ignoreCase = true) ||
            isAbbreviationMatch(bookQuery, b)
        } ?: return emptyList()

        val db = helper().getReadableDatabase()
        val list = mutableListOf<SearchVerseResult>()

        val sql = if (verseNum != null) {
            "SELECT v.book_id, b.name as book_name, b.testament, v.chapter, v.verse_number, v.text, v.canonical_key, (SELECT COUNT(*) FROM cross_references cr WHERE cr.from_key = v.canonical_key) as thread_count FROM verses v JOIN books b ON v.book_id = b.id WHERE v.book_id = ? AND v.chapter = ? AND v.verse_number = ? LIMIT 1"
        } else {
            "SELECT v.book_id, b.name as book_name, b.testament, v.chapter, v.verse_number, v.text, v.canonical_key, (SELECT COUNT(*) FROM cross_references cr WHERE cr.from_key = v.canonical_key) as thread_count FROM verses v JOIN books b ON v.book_id = b.id WHERE v.book_id = ? AND v.chapter = ? ORDER BY v.verse_number"
        }

        val args = if (verseNum != null) {
            arrayOf(matchedBook.id, chapterNum.toString(), verseNum.toString())
        } else {
            arrayOf(matchedBook.id, chapterNum.toString())
        }

        val cursor = db.rawQuery(sql, args)
        cursor.use { c ->
            val bIdIdx = c.getColumnIndexOrThrow("book_id")
            val bNameIdx = c.getColumnIndexOrThrow("book_name")
            val testIdx = c.getColumnIndexOrThrow("testament")
            val chIdx = c.getColumnIndexOrThrow("chapter")
            val vNumIdx = c.getColumnIndexOrThrow("verse_number")
            val textIdx = c.getColumnIndexOrThrow("text")
            val keyIdx = c.getColumnIndexOrThrow("canonical_key")
            val threadIdx = c.getColumnIndexOrThrow("thread_count")

            while (c.moveToNext()) {
                list.add(
                    SearchVerseResult(
                        bookId = c.getString(bIdIdx),
                        bookName = c.getString(bNameIdx),
                        chapter = c.getInt(chIdx),
                        verseNumber = c.getInt(vNumIdx),
                        text = c.getString(textIdx),
                        canonicalKey = c.getString(keyIdx),
                        threadCount = c.getInt(threadIdx),
                        testament = normalizeTestament(c.getString(testIdx))
                    )
                )
            }
        }
        return list
    }

    private fun isAbbreviationMatch(query: String, book: Book): Boolean {
        val q = query.lowercase(Locale.US).replace(" ", "")
        val bName = book.name.lowercase(Locale.US).replace(" ", "")
        val bId = book.id.lowercase(Locale.US)

        return bName.startsWith(q) || bId.startsWith(q) || when (q) {
            "gen" -> book.id == "GEN"
            "ex", "exo", "exod" -> book.id == "EXO"
            "lev" -> book.id == "LEV"
            "num" -> book.id == "NUM"
            "deut", "dt" -> book.id == "DEU"
            "ps", "psa", "psalm", "psalms" -> book.id == "PSA"
            "prov", "pr" -> book.id == "PRO"
            "mat", "matt" -> book.id == "MAT"
            "rom" -> book.id == "ROM"
            "1cor" -> book.id == "1CO"
            "2cor" -> book.id == "2CO"
            "gal" -> book.id == "GAL"
            "eph" -> book.id == "EPH"
            "phil" -> book.id == "PHP"
            "col" -> book.id == "COL"
            "1tim" -> book.id == "1TI"
            "2tim" -> book.id == "2TI"
            "heb" -> book.id == "HEB"
            "rev" -> book.id == "REV"
            else -> false
        }
    }

    private suspend fun searchFullText(query: String, limit: Int): List<SearchVerseResult> = withContext(Dispatchers.IO) {
        val compiled = ScriptureSearchMatcher.compile(query) ?: return@withContext emptyList()

        val db = helper().getReadableDatabase()
        val conditions = mutableListOf<String>()
        val queryArgs = mutableListOf<String>()

        for (kw in compiled.keywords) {
            val (sqlClause, args) = buildKeywordCondition(kw)
            conditions.add(sqlClause)
            queryArgs.addAll(args)
        }

        val whereSql = conditions.joinToString(" AND ")
        val sql = "SELECT v.book_id, b.name as book_name, b.testament, v.chapter, v.verse_number, v.text, v.canonical_key FROM verses v JOIN books b ON v.book_id = b.id WHERE $whereSql ORDER BY b.book_order, v.chapter, v.verse_number"

        val tier1 = mutableListOf<SearchVerseResult>()
        val tier2 = mutableListOf<SearchVerseResult>()
        val tier3 = mutableListOf<SearchVerseResult>()

        val cursor = db.rawQuery(sql, queryArgs.toTypedArray())
        cursor.use { c ->
            val bIdIdx = c.getColumnIndexOrThrow("book_id")
            val bNameIdx = c.getColumnIndexOrThrow("book_name")
            val testIdx = c.getColumnIndexOrThrow("testament")
            val chIdx = c.getColumnIndexOrThrow("chapter")
            val vNumIdx = c.getColumnIndexOrThrow("verse_number")
            val textIdx = c.getColumnIndexOrThrow("text")
            val keyIdx = c.getColumnIndexOrThrow("canonical_key")

            while (c.moveToNext()) {
                val rawText = c.getString(textIdx)
                val tier = compiled.matchTier(rawText) ?: continue
                val targetBucket = when (tier) {
                    1 -> tier1
                    2 -> tier2
                    else -> tier3
                }
                if (targetBucket.size >= limit) continue

                targetBucket.add(
                    SearchVerseResult(
                        bookId = c.getString(bIdIdx),
                        bookName = c.getString(bNameIdx),
                        chapter = c.getInt(chIdx),
                        verseNumber = c.getInt(vNumIdx),
                        text = rawText,
                        canonicalKey = c.getString(keyIdx),
                        threadCount = 0,
                        testament = normalizeTestament(c.getString(testIdx))
                    )
                )

                if (tier1.size >= limit) break
            }
        }

        val winners = (tier1 + tier2 + tier3).take(limit)
        if (winners.isEmpty()) return@withContext emptyList()

        val placeholders = winners.joinToString(",") { "?" }
        val threadCounts = HashMap<String, Int>(winners.size)
        val countCursor = db.rawQuery(
            "SELECT from_key, COUNT(*) FROM cross_references WHERE from_key IN ($placeholders) GROUP BY from_key",
            winners.map { it.canonicalKey }.toTypedArray()
        )
        countCursor.use { cc ->
            while (cc.moveToNext()) {
                threadCounts[cc.getString(0)] = cc.getInt(1)
            }
        }

        winners.map { res ->
            res.copy(threadCount = threadCounts[res.canonicalKey] ?: 0)
        }
    }

    private fun buildKeywordCondition(kw: String): Pair<String, List<String>> {
        val clean = kw.lowercase(Locale.US)
        val stem = ScriptureSearchMatcher.getStem(clean)
        return if (stem != null && stem != clean && stem.length >= 4) {
            Pair("(v.text LIKE ? OR v.text LIKE ?)", listOf("%$clean%", "%$stem%"))
        } else {
            Pair("v.text LIKE ?", listOf("%$clean%"))
        }
    }

    fun normalizeTestament(raw: String?): String {
        if (raw == null) return "OT"
        val u = raw.trim().uppercase(Locale.US)
        return when {
            u.contains("OLD") || u == "OT" -> "OT"
            u.contains("NEW") || u == "NT" -> "NT"
            else -> "OT"
        }
    }
}

/**
 * Pure-Kotlin whole-word / word-boundary search ranker & filter.
 * Prevents substring false positives such as "Abba" matching "Sabbath", "sin" matching "business",
 * or "amen" matching "lament" while still supporting natural word-start inflections.
 */
object ScriptureSearchMatcher {

    class CompiledQuery internal constructor(
        val keywords: List<String>,
        private val phraseRegex: Regex?,
        private val exactWordRegexes: List<Regex>,
        private val prefixOrStemRegexes: List<List<Regex>>
    ) {
        /**
         * Returns 1 (exact whole-word/phrase), 2 (all exact whole words), 3 (word-start/stem match),
         * or null if any keyword only matched mid-word.
         */
        fun matchTier(rawText: String): Int? {
            val clean = stripVerseTags(rawText)
            if (phraseRegex != null && phraseRegex.containsMatchIn(clean)) {
                return 1
            }
            if (exactWordRegexes.all { it.containsMatchIn(clean) }) {
                return if (keywords.size == 1) 1 else 2
            }
            if (prefixOrStemRegexes.all { options -> options.any { it.containsMatchIn(clean) } }) {
                return 3
            }
            return null
        }
    }

    fun stripVerseTags(raw: String): String = raw.replace("<wj>", "").replace("</wj>", "")

    fun extractKeywords(query: String): List<String> = query
        .split(Regex("""\s+"""))
        .map { it.replace(Regex("""[^\w]"""), "").lowercase(Locale.US) }
        .filter { it.length >= 2 }

    fun getStem(word: String): String? {
        if (word.length < 5) return null
        return when {
            word.endsWith("ing") && word.length > 5 -> word.dropLast(3)
            word.endsWith("tion") && word.length > 6 -> word.dropLast(4)
            word.endsWith("ed") && word.length > 5 -> word.dropLast(2)
            word.endsWith("es") && word.length > 5 -> word.dropLast(2)
            word.endsWith("s") && !word.endsWith("ss") && word.length > 5 -> word.dropLast(1)
            else -> null
        }
    }

    fun compile(query: String): CompiledQuery? {
        val keywords = extractKeywords(query)
        if (keywords.isEmpty()) return null

        val phraseRegex = if (keywords.size > 1) {
            val pattern = keywords.joinToString("""\W+""") { Regex.escape(it) }
            Regex("""\b$pattern\b""", RegexOption.IGNORE_CASE)
        } else {
            null
        }

        val exactWordRegexes = keywords.map { kw ->
            Regex("""\b${Regex.escape(kw)}\b""", RegexOption.IGNORE_CASE)
        }

        val prefixOrStemRegexes = keywords.map { kw ->
            val options = mutableListOf<Regex>()
            if (kw.length < 4) {
                options.add(Regex("""\b${Regex.escape(kw)}s?\b""", RegexOption.IGNORE_CASE))
            } else {
                options.add(Regex("""\b${Regex.escape(kw)}[a-z]*\b""", RegexOption.IGNORE_CASE))
                val stem = getStem(kw)
                if (stem != null && stem != kw && stem.length >= 4) {
                    options.add(Regex("""\b${Regex.escape(stem)}[a-z]*\b""", RegexOption.IGNORE_CASE))
                }
            }
            options
        }

        return CompiledQuery(
            keywords = keywords,
            phraseRegex = phraseRegex,
            exactWordRegexes = exactWordRegexes,
            prefixOrStemRegexes = prefixOrStemRegexes
        )
    }

    fun calculateMatchTier(
        rawText: String,
        query: String,
        keywords: List<String> = extractKeywords(query)
    ): Int? {
        val compiled = if (keywords.isEmpty()) null else compile(keywords.joinToString(" "))
        return compiled?.matchTier(rawText)
    }
}
