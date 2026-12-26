package com.crossthreads.bible.data.repository

import java.util.Locale

enum class ThreadConnectionType(val badgeAccent: Boolean) {
    DIRECT_QUOTE(true),
    ALLUSION_ECHO(true),
    GOSPEL_PARALLEL(true),
    TESTAMENT_PARALLEL(false),
    THEMATIC(false)
}

data class ThreadClassification(
    val type: ThreadConnectionType,
    val label: String,
    val isProminent: Boolean
)

/**
 * Pure-Kotlin classifier that transparently labels Scripture cross-references as
 * Direct OT Quotations, Cross-Testament Allusions/Echoes, Gospel Parallels,
 * Same-Testament Parallels, or Broader Thematic Links.
 */
object ThreadConnectionClassifier {

    private val OT_BOOK_IDS = setOf(
        "GEN", "EXO", "LEV", "NUM", "DEU", "JOS", "JDG", "RUT", "1SA", "2SA",
        "1KI", "2KI", "1CH", "2CH", "EZR", "NEH", "EST", "JOB", "PSA", "PRO",
        "ECC", "SNG", "ISA", "JER", "LAM", "EZK", "DAN", "HOS", "JOL", "AMO",
        "OBA", "JON", "MIC", "NAM", "HAB", "ZEP", "HAG", "ZEC", "MAL"
    )

    private val GOSPEL_BOOK_IDS = setOf("MAT", "MRK", "LUK", "JHN")

    private val STOP_WORDS = setOf(
        "the", "and", "of", "to", "in", "a", "that", "for", "is", "it", "he",
        "his", "with", "as", "on", "be", "at", "by", "this", "not", "or", "from",
        "but", "are", "was", "were", "will", "who", "you", "your", "all", "they",
        "their", "them", "we", "our", "us", "my", "me", "i", "shall", "have", "has",
        "had", "unto", "into", "out", "up", "so", "if", "when", "then"
    )

    // Curated canonical OT <-> NT explicit direct quotations (normalized book IDs).
    private val EXPLICIT_OT_NT_QUOTES: Set<Pair<String, String>> = setOf(
        "DEU 8:3" to "MAT 4:4",
        "ISA 7:14" to "MAT 1:23",
        "MIC 5:2" to "MAT 2:6",
        "ISA 40:3" to "MAT 3:3",
        "ISA 40:3" to "JHN 1:23",
        "ISA 40:3" to "MRK 1:3",
        "ISA 40:3" to "LUK 3:4",
        "ZEC 9:9" to "MAT 21:5",
        "ZEC 9:9" to "JHN 12:15",
        "PSA 118:22" to "MAT 21:42",
        "DEU 6:5" to "MAT 22:37",
        "LEV 19:18" to "MAT 22:39",
        "PSA 110:1" to "MAT 22:44",
        "PSA 110:1" to "ACT 2:34",
        "PSA 22:1" to "MAT 27:46",
        "PSA 22:18" to "JHN 19:24",
        "ISA 61:1" to "LUK 4:18",
        "PSA 69:9" to "JHN 2:17",
        "PSA 69:9" to "ROM 15:3",
        "EXO 12:46" to "JHN 19:36",
        "ZEC 12:10" to "JHN 19:37",
        "JOL 2:28" to "ACT 2:17",
        "PSA 16:8" to "ACT 2:25",
        "ISA 53:7" to "ACT 8:32",
        "ISA 53:5" to "1PE 2:24",
        "HAB 2:4" to "ROM 1:17",
        "HAB 2:4" to "GAL 3:11",
        "GEN 15:6" to "ROM 4:3",
        "GEN 15:6" to "GAL 3:6",
        "GEN 15:6" to "JAS 2:23",
        "GEN 12:3" to "GAL 3:8",
        "JOL 2:32" to "ROM 10:13",
        "ISA 52:7" to "ROM 10:15",
        "ISA 25:8" to "1CO 15:54",
        "HOS 13:14" to "1CO 15:55",
        "PSA 68:18" to "EPH 4:8",
        "GEN 2:24" to "EPH 5:31",
        "GEN 2:24" to "MAT 19:5",
        "EXO 20:12" to "EPH 6:2",
        "PSA 2:7" to "HEB 1:5",
        "PSA 2:7" to "ACT 13:33",
        "PSA 45:6" to "HEB 1:8",
        "PSA 95:7" to "HEB 3:7",
        "JER 31:31" to "HEB 8:8",
        "PSA 40:6" to "HEB 10:5",
        "DEU 31:6" to "HEB 13:5",
        "LEV 11:44" to "1PE 1:16",
        "ISA 40:6" to "1PE 1:24",
        "ISA 28:16" to "1PE 2:6",
        "ISA 28:16" to "ROM 9:33",
        "PRO 3:34" to "JAS 4:6",
        "ISA 56:7" to "MAT 21:13",
        "DEU 6:16" to "MAT 4:7",
        "DEU 6:13" to "MAT 4:10",
        "PSA 91:11" to "MAT 4:6",
        "HOS 11:1" to "MAT 2:15",
        "JER 31:15" to "MAT 2:18",
        "ISA 9:1" to "MAT 4:15",
        "ISA 53:4" to "MAT 8:17",
        "HOS 6:6" to "MAT 9:13",
        "MAL 3:1" to "MAT 11:10",
        "ISA 42:1" to "MAT 12:18",
        "ISA 6:9" to "MAT 13:14",
        "PSA 78:2" to "MAT 13:35",
        "ISA 29:13" to "MAT 15:8",
        "GEN 1:27" to "MAT 19:4",
        "EXO 20:13" to "MAT 19:18",
        "PSA 8:2" to "MAT 21:16",
        "EXO 3:6" to "MAT 22:32",
        "ZEC 13:7" to "MAT 26:31",
        "ZEC 11:12" to "MAT 27:9",
        "PSA 31:5" to "LUK 23:46",
        "ISA 54:13" to "JHN 6:45",
        "PSA 82:6" to "JHN 10:34",
        "ISA 53:1" to "JHN 12:38",
        "ISA 53:1" to "ROM 10:16",
        "ISA 6:10" to "JHN 12:40",
        "PSA 41:9" to "JHN 13:18",
        "PSA 35:19" to "JHN 15:25",
        "DEU 18:15" to "ACT 3:22",
        "PSA 2:1" to "ACT 4:25",
        "ISA 66:1" to "ACT 7:49",
        "ISA 49:6" to "ACT 13:47",
        "AMO 9:11" to "ACT 15:16",
        "PSA 14:1" to "ROM 3:10",
        "PSA 32:1" to "ROM 4:7",
        "GEN 17:5" to "ROM 4:17",
        "PSA 44:22" to "ROM 8:36",
        "MAL 1:2" to "ROM 9:13",
        "EXO 33:19" to "ROM 9:15",
        "HOS 2:23" to "ROM 9:25",
        "DEU 30:14" to "ROM 10:8",
        "PSA 19:4" to "ROM 10:18",
        "DEU 32:35" to "ROM 12:19",
        "PRO 25:21" to "ROM 12:20",
        "ISA 45:23" to "ROM 14:11",
        "ISA 11:10" to "ROM 15:12",
        "ISA 29:14" to "1CO 1:19",
        "JER 9:24" to "1CO 1:31",
        "ISA 64:4" to "1CO 2:9",
        "ISA 40:13" to "1CO 2:16",
        "DEU 25:4" to "1CO 9:9",
        "PSA 24:1" to "1CO 10:26",
        "GEN 2:7" to "1CO 15:45",
        "PSA 116:10" to "2CO 4:13",
        "ISA 49:8" to "2CO 6:2",
        "LEV 26:12" to "2CO 6:16",
        "EXO 16:18" to "2CO 8:15",
        "DEU 21:23" to "GAL 3:13",
        "ISA 54:1" to "GAL 4:27",
        "PSA 4:4" to "EPH 4:26",
        "PSA 104:4" to "HEB 1:7",
        "PSA 102:25" to "HEB 1:10",
        "PSA 8:4" to "HEB 2:6",
        "GEN 2:2" to "HEB 4:4",
        "PSA 110:4" to "HEB 5:6",
        "EXO 25:40" to "HEB 8:5",
        "EXO 24:8" to "HEB 9:20",
        "HAB 2:3" to "HEB 10:37",
        "PRO 3:11" to "HEB 12:5",
        "HAG 2:6" to "HEB 12:26",
        "PSA 118:6" to "HEB 13:6",
        "ISA 53:9" to "1PE 2:22",
        "PSA 34:12" to "1PE 3:10"
    )

    private val NORMALIZED_QUOTE_KEYS: Set<Pair<String, String>> = buildSet {
        for ((a, b) in EXPLICIT_OT_NT_QUOTES) {
            val na = normalizeCanonicalKey(a)
            val nb = normalizeCanonicalKey(b)
            add(na to nb)
            add(nb to na)
        }
    }

    fun normalizeBookId(bookId: String): String {
        val upper = bookId.trim().uppercase(Locale.US)
        return when (upper) {
            "EZE" -> "EZK"
            "JNH" -> "JON"
            else -> upper
        }
    }

    fun normalizeCanonicalKey(key: String): String {
        val trimmed = key.trim()
        val spaceIdx = trimmed.indexOf(' ')
        if (spaceIdx <= 0) return normalizeBookId(trimmed)
        val book = normalizeBookId(trimmed.substring(0, spaceIdx))
        val ref = trimmed.substring(spaceIdx + 1).trim()
        return "$book $ref"
    }

    private fun extractBookId(canonicalKey: String): String {
        val trimmed = canonicalKey.trim()
        val spaceIdx = trimmed.indexOf(' ')
        val rawBook = if (spaceIdx > 0) trimmed.substring(0, spaceIdx) else trimmed
        return normalizeBookId(rawBook)
    }

    fun isOldTestamentBook(bookId: String): Boolean =
        OT_BOOK_IDS.contains(normalizeBookId(bookId))

    internal fun hasVerbatimOverlap(originText: String, targetText: String): Boolean {
        if (originText.isBlank() || targetText.isBlank()) return false
        val originWords = tokenize(originText)
        val targetWords = tokenize(targetText)
        if (originWords.size < 5 || targetWords.size < 5) return false

        val window = 5
        val targetNgrams = HashSet<String>(targetWords.size)
        for (i in 0..(targetWords.size - window)) {
            val slice = targetWords.subList(i, i + window)
            if (slice.any { it !in STOP_WORDS }) {
                targetNgrams.add(slice.joinToString(" "))
            }
        }
        if (targetNgrams.isEmpty()) return false

        for (i in 0..(originWords.size - window)) {
            val candidate = originWords.subList(i, i + window).joinToString(" ")
            if (candidate in targetNgrams) {
                return true
            }
        }
        return false
    }

    private fun tokenize(raw: String): List<String> =
        raw.replace("<wj>", "")
            .replace("</wj>", "")
            .lowercase(Locale.US)
            .split(Regex("""[^a-z0-9]+"""))
            .filter { it.isNotEmpty() }

    fun classify(
        originCanonicalKey: String,
        targetCanonicalKey: String,
        votes: Int,
        originText: String = "",
        targetText: String = ""
    ): ThreadClassification {
        val normOrigin = normalizeCanonicalKey(originCanonicalKey)
        val normTarget = normalizeCanonicalKey(targetCanonicalKey)
        val originBook = extractBookId(normOrigin)
        val targetBook = extractBookId(normTarget)
        val originOt = isOldTestamentBook(originBook)
        val targetOt = isOldTestamentBook(targetBook)
        val isCrossTestament = originOt != targetOt

        if (isCrossTestament && (
                (normOrigin to normTarget) in NORMALIZED_QUOTE_KEYS ||
                    hasVerbatimOverlap(originText, targetText)
                )
        ) {
            val label = if (originOt) "Quoted in NT" else "Direct OT Quote"
            return ThreadClassification(ThreadConnectionType.DIRECT_QUOTE, label, isProminent = true)
        }

        if (isCrossTestament && votes >= 40) {
            val label = if (originOt) "NT Echo" else "OT Allusion"
            return ThreadClassification(ThreadConnectionType.ALLUSION_ECHO, label, isProminent = true)
        }

        if (originBook in GOSPEL_BOOK_IDS && targetBook in GOSPEL_BOOK_IDS && votes >= 25) {
            return ThreadClassification(ThreadConnectionType.GOSPEL_PARALLEL, "Gospel Parallel", isProminent = true)
        }

        if (!isCrossTestament && votes >= 40) {
            val label = if (originOt) "OT Parallel" else "NT Parallel"
            return ThreadClassification(
                type = ThreadConnectionType.TESTAMENT_PARALLEL,
                label = label,
                isProminent = votes >= 100
            )
        }

        return ThreadClassification(ThreadConnectionType.THEMATIC, "Thematic Link", isProminent = false)
    }
}
