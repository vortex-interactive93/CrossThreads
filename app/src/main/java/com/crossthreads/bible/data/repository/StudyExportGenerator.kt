package com.crossthreads.bible.data.repository

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.crossthreads.bible.data.model.JournalEntry
import com.crossthreads.bible.data.model.JournalType
import com.crossthreads.bible.data.model.PrayerCategory
import com.crossthreads.bible.data.model.SavedStudyTrail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StudyExportVerseNote(
    val reference: String,
    val verseText: String,
    val isBookmarked: Boolean,
    val highlightLabel: String?,
    val noteText: String?
)

data class StudyExportBundle(
    val exportedDateLabel: String,
    val savedItems: List<StudyExportVerseNote>,
    val journalEntries: List<JournalEntry>,
    val studyTrails: List<SavedStudyTrail>
) {
    val isEmpty: Boolean
        get() = savedItems.isEmpty() && journalEntries.isEmpty() && studyTrails.isEmpty()
}

/**
 * Pure-Kotlin Markdown study notebook formatter (zero Android deps for JVM unit testing).
 */
object StudyExportFormatter {

    fun formatShortDate(epochMs: Long): String =
        SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(epochMs))

    fun toMarkdown(bundle: StudyExportBundle): String {
        val sb = StringBuilder()
        sb.appendLine("# CrossThreads Study Notebook")
        sb.appendLine("_Exported ${bundle.exportedDateLabel} · Berean Standard Bible (BSB)_")
        sb.appendLine()

        if (bundle.isEmpty) {
            sb.appendLine("No bookmarks, notes, prayers, or study trails have been saved yet.")
            return sb.toString()
        }

        if (bundle.savedItems.isNotEmpty()) {
            sb.appendLine("## Bookmarks, Highlights & Study Notes (${bundle.savedItems.size})")
            sb.appendLine()
            bundle.savedItems.forEach { item ->
                val tags = buildList {
                    if (item.isBookmarked) add("Bookmarked")
                    if (!item.highlightLabel.isNullOrBlank()) add("Highlight: ${item.highlightLabel}")
                }
                sb.appendLine("### ${item.reference}")
                if (tags.isNotEmpty()) {
                    sb.appendLine("_${tags.joinToString(" · ")}_")
                }
                sb.appendLine("> \"${item.verseText.trim()}\"")
                if (!item.noteText.isNullOrBlank()) {
                    sb.appendLine()
                    sb.appendLine("**Note:** ${item.noteText.trim()}")
                }
                sb.appendLine()
            }
        }

        if (bundle.journalEntries.isNotEmpty()) {
            sb.appendLine("## Prayer Journal & Reflections (${bundle.journalEntries.size})")
            sb.appendLine()
            bundle.journalEntries.forEach { entry ->
                val typeTag = if (entry.entryType == JournalType.PRAYER) {
                    val cat = if (entry.category != PrayerCategory.GENERAL) " · ${entry.category.label}" else ""
                    val ans = if (entry.isAnswered) {
                        val dateStr = formatShortDate(entry.answeredAtEpochMs ?: entry.updatedAtEpochMs)
                        " · Answered ($dateStr)"
                    } else ""
                    "Prayer$cat$ans"
                } else {
                    "Reflection"
                }
                val heading = entry.title.ifBlank { entry.entryType.label }
                sb.appendLine("### $heading")
                sb.appendLine("_${typeTag}_" + (entry.referenceLabel?.let { " · **$it**" } ?: ""))
                sb.appendLine()
                sb.appendLine(entry.body.trim())
                sb.appendLine()
            }
        }

        if (bundle.studyTrails.isNotEmpty()) {
            sb.appendLine("## Saved Study Trails (${bundle.studyTrails.size})")
            sb.appendLine()
            bundle.studyTrails.forEach { trail ->
                val stopsPath = trail.stops.joinToString(" → ") { it.displayLabel }
                sb.appendLine("- **${trail.titleLabel}:** $stopsPath")
            }
            sb.appendLine()
        }

        return sb.toString().trimEnd() + "\n"
    }
}

/**
 * Generates a crisp, printable US-Letter PDF study notebook using Android's built-in [PdfDocument]
 * API ($0 cost, 100% offline). Always executes off the main thread on [Dispatchers.IO].
 */
object StudyPdfExporter {

    private const val PAGE_WIDTH = 612
    private const val PAGE_HEIGHT = 792
    private const val MARGIN_X = 48f
    private const val MARGIN_TOP = 54f
    private const val MARGIN_BOTTOM = 54f
    private const val MAX_TEXT_WIDTH = PAGE_WIDTH - MARGIN_X * 2

    suspend fun exportToShareUri(context: Context, bundle: StudyExportBundle): Uri =
        withContext(Dispatchers.IO) {
            val pdf = PdfDocument()
            try {
                val goldColor = Color.parseColor("#9E7E1E")
                val inkColor = Color.parseColor("#1D2028")
                val mutedColor = Color.parseColor("#5C6170")

                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = inkColor
                    textSize = 20f
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                }
                val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = mutedColor
                    textSize = 10f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                }
                val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = goldColor
                    textSize = 11.5f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val refPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = inkColor
                    textSize = 11f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = inkColor
                    textSize = 10.5f
                    typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
                }
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = inkColor
                    textSize = 10.5f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                }
                val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = goldColor
                    strokeWidth = 1.4f
                }
                val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = mutedColor
                    textSize = 8.5f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                }

                var pageNumber = 1
                var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                var canvas = page.canvas
                var y = MARGIN_TOP

                fun finishCurrentPage() {
                    canvas.drawText(
                        "CrossThreads · Study Notebook · Page $pageNumber",
                        MARGIN_X,
                        PAGE_HEIGHT - 28f,
                        footerPaint
                    )
                    pdf.finishPage(page)
                }

                fun ensureSpace(neededHeight: Float) {
                    if (y + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                        finishCurrentPage()
                        pageNumber++
                        page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                        canvas = page.canvas
                        y = MARGIN_TOP
                    }
                }

                fun drawWrapped(text: String, paint: Paint, lineHeight: Float, indent: Float = 0f) {
                    val widthLimit = (MAX_TEXT_WIDTH - indent).coerceAtLeast(120f)
                    val paragraphs = text.split('\n')
                    paragraphs.forEach { para ->
                        if (para.isBlank()) {
                            y += lineHeight * 0.55f
                            return@forEach
                        }
                        val words = para.trim().split(Regex("""\s+"""))
                        var line = StringBuilder()
                        words.forEach { word ->
                            val candidate = if (line.isEmpty()) word else "$line $word"
                            if (paint.measureText(candidate) > widthLimit && line.isNotEmpty()) {
                                ensureSpace(lineHeight)
                                canvas.drawText(line.toString(), MARGIN_X + indent, y, paint)
                                y += lineHeight
                                line = StringBuilder(word)
                            } else {
                                line = StringBuilder(candidate)
                            }
                        }
                        if (line.isNotEmpty()) {
                            ensureSpace(lineHeight)
                            canvas.drawText(line.toString(), MARGIN_X + indent, y, paint)
                            y += lineHeight
                        }
                    }
                }

                // Header Banner
                canvas.drawText("CrossThreads Study Notebook", MARGIN_X, y, titlePaint)
                y += 16f
                canvas.drawText("Exported ${bundle.exportedDateLabel} · Berean Standard Bible (BSB)", MARGIN_X, y, subtitlePaint)
                y += 10f
                canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, rulePaint)
                y += 22f

                if (bundle.savedItems.isNotEmpty()) {
                    ensureSpace(28f)
                    canvas.drawText("BOOKMARKS, HIGHLIGHTS & STUDY NOTES (${bundle.savedItems.size})", MARGIN_X, y, sectionPaint)
                    y += 18f
                    bundle.savedItems.forEach { item ->
                        ensureSpace(44f)
                        val meta = buildList {
                            if (item.isBookmarked) add("Bookmarked")
                            if (!item.highlightLabel.isNullOrBlank()) add(item.highlightLabel)
                        }.joinToString(" · ")
                        val header = if (meta.isNotEmpty()) "${item.reference}  ($meta)" else item.reference
                        canvas.drawText(header, MARGIN_X, y, refPaint)
                        y += 14f
                        drawWrapped("“${item.verseText.trim()}”", quotePaint, 14f, indent = 10f)
                        if (!item.noteText.isNullOrBlank()) {
                            y += 2f
                            drawWrapped("Note: ${item.noteText.trim()}", bodyPaint, 14f, indent = 10f)
                        }
                        y += 12f
                    }
                    y += 8f
                }

                if (bundle.journalEntries.isNotEmpty()) {
                    ensureSpace(28f)
                    canvas.drawText("PRAYER JOURNAL & REFLECTIONS (${bundle.journalEntries.size})", MARGIN_X, y, sectionPaint)
                    y += 18f
                    bundle.journalEntries.forEach { entry ->
                        ensureSpace(44f)
                        val heading = entry.title.ifBlank { entry.entryType.label }
                        val tag = if (entry.entryType == JournalType.PRAYER) {
                            val cat = if (entry.category != PrayerCategory.GENERAL) " · ${entry.category.label}" else ""
                            val ans = if (entry.isAnswered) {
                                " · Answered ${StudyExportFormatter.formatShortDate(entry.answeredAtEpochMs ?: entry.updatedAtEpochMs)}"
                            } else ""
                            "Prayer$cat$ans"
                        } else "Reflection"
                        val refSuffix = entry.referenceLabel?.let { " · $it" }.orEmpty()
                        canvas.drawText(heading, MARGIN_X, y, refPaint)
                        y += 13f
                        canvas.drawText("$tag$refSuffix", MARGIN_X, y, subtitlePaint)
                        y += 14f
                        drawWrapped(entry.body.trim(), bodyPaint, 14f, indent = 8f)
                        y += 12f
                    }
                    y += 8f
                }

                if (bundle.studyTrails.isNotEmpty()) {
                    ensureSpace(28f)
                    canvas.drawText("SAVED STUDY TRAILS (${bundle.studyTrails.size})", MARGIN_X, y, sectionPaint)
                    y += 18f
                    bundle.studyTrails.forEach { trail ->
                        ensureSpace(28f)
                        val stops = trail.stops.joinToString(" → ") { it.displayLabel }
                        drawWrapped("${trail.titleLabel}: $stops", bodyPaint, 14f)
                        y += 8f
                    }
                }

                finishCurrentPage()

                val exportDir = File(context.cacheDir, "study_exports").apply { mkdirs() }
                val pdfFile = File(exportDir, "CrossThreads_Study_Notebook_${System.currentTimeMillis()}.pdf")
                FileOutputStream(pdfFile).use { out ->
                    pdf.writeTo(out)
                }

                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    pdfFile
                )
            } finally {
                pdf.close()
            }
        }
}
