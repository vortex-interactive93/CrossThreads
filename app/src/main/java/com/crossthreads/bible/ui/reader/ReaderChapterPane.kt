package com.crossthreads.bible.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.Book
import com.crossthreads.bible.data.model.BookOverview
import com.crossthreads.bible.data.model.PlanDay
import com.crossthreads.bible.data.model.ScriptureScenesCatalog
import com.crossthreads.bible.data.model.VerseAnnotation
import com.crossthreads.bible.data.repository.ChapterBookArc
import com.crossthreads.bible.data.repository.ChapterReference
import com.crossthreads.bible.data.repository.LineSpacingMode
import com.crossthreads.bible.data.repository.ScriptoriumAiRepository
import com.crossthreads.bible.ui.common.GuideSection
import com.crossthreads.bible.ui.common.SceneDetailDialog
import com.crossthreads.bible.ui.common.SectionQuickTipBanner
import com.crossthreads.bible.ui.common.scriptoriumScrollStabilizer
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ChapterFiligreeDivider
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.ThemeMode
import com.crossthreads.bible.ui.theme.UiFontFamily
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.ceil

internal fun estimateReadingMinutes(verses: List<BibleVerse>): Int {
    if (verses.isEmpty()) return 1
    var words = 0
    verses.forEach { verse ->
        val trimmed = verse.plainText.trim()
        if (trimmed.isNotEmpty()) {
            words += trimmed.split(Regex("""\s+""")).size
        }
    }
    return ceil(words / 200.0).toInt().coerceAtLeast(1)
}

internal fun computeReaderHeaderItemCount(
    showReaderQuickTip: Boolean,
    cleanReaderMode: Boolean,
    hasBookOverview: Boolean,
    hasChapterArcs: Boolean,
    hasVerses: Boolean,
    hasChapterScene: Boolean,
    showThreadBridgeBanner: Boolean
): Int {
    var count = 1 // chapter_header
    if (showReaderQuickTip) count++
    if (!cleanReaderMode && hasBookOverview) count++
    if (!cleanReaderMode && hasChapterArcs) count++
    if (!cleanReaderMode && hasVerses) count++ // AI chapter outline
    if (!cleanReaderMode && hasChapterScene) count++
    if (showThreadBridgeBanner) count++
    return count
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScriptureContent(
    isLoading: Boolean,
    verses: List<BibleVerse>,
    currentBook: Book?,
    currentBookId: String,
    currentChapter: Int,
    currentTheme: ThemeMode,
    wordsOfChristEnabled: Boolean,
    cleanReaderMode: Boolean = false,
    lineSpacingMode: LineSpacingMode = LineSpacingMode.COMFORTABLE,
    useSerifScripture: Boolean = true,
    showVerseNumbers: Boolean = true,
    dropCapEnabled: Boolean = true,
    activePlanDay: PlanDay? = null,
    activeCompletedDays: Set<Int> = emptySet(),
    onMarkDayCompleted: (Int) -> Unit = {},
    isBridgeBannerDismissed: Boolean = false,
    showReaderQuickTip: Boolean = false,
    onOpenGuide: () -> Unit = {},
    onDismissReaderQuickTip: () -> Unit = {},
    listState: LazyListState,
    currentFontSizeSp: Float,
    versesWithThreads: Set<String>,
    studyNoteVerseNumbers: Set<Int> = emptySet(),
    bookOverview: BookOverview? = null,
    currentBookOrder: Int = 1,
    chapterArcs: List<ChapterBookArc> = emptyList(),
    chapterAnnotations: Map<String, VerseAnnotation>,
    activeVerseForBottomSheet: BibleVerse?,
    pulseVerseNumber: Int?,
    pulseAlphaValue: Float,
    audioController: BibleAudioController,
    prevChapterRef: ChapterReference?,
    nextChapterRef: ChapterReference?,
    onExploreAnchorVerse: (BibleVerse) -> Unit = {},
    onDismissBridgeBanner: () -> Unit = {},
    onAddTrailIntersection: (BibleVerse, String, Int, Int, String) -> Unit = { _, _, _, _, _ -> },
    onVerseClick: (BibleVerse) -> Unit,
    onChapterChanged: (String, Int, Int?) -> Unit,
    onOpenSideBySide: ((String, Int, Int) -> Unit)? = null,
    onClearTrail: () -> Unit
) {
    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = AntiqueGold)
        }
    } else if (verses.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No verses loaded for ${currentBook?.name ?: currentBookId} $currentChapter",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        val isDayActiveForCurrentChapter = activePlanDay?.let { day ->
            (day.primaryPassage.bookId == currentBookId && day.primaryPassage.chapter == currentChapter) ||
                day.pairedPassages.any { it.bookId == currentBookId && it.chapter == currentChapter }
        } ?: false
        val currentBridgeDay = activePlanDay
        val isBridgeDayCompleted = currentBridgeDay?.let { activeCompletedDays.contains(it.dayNumber) } ?: false

        val chapterScene = remember(currentBookId, currentChapter) {
            ScriptureScenesCatalog.findByChapter(currentBookId, currentChapter)
        }
        var showChapterSceneDetail by remember { mutableStateOf(false) }

        val estimatedMinutes = remember(verses) { estimateReadingMinutes(verses) }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .scriptoriumScrollStabilizer(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Chapter Header
            item(key = "chapter_header_${currentBookId}_${currentChapter}") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = currentBook?.name ?: currentBookId,
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = ScriptureFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "CHAPTER $currentChapter",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = UiFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold,
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    ChapterFiligreeDivider(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .width(160.dp)
                            .height(14.dp),
                        tint = AntiqueGold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${verses.size} VERSES · ~$estimatedMinutes MIN READ",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = UiFontFamily),
                            fontSize = 10.sp,
                            letterSpacing = 1.1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                        )
                        Surface(
                            onClick = onOpenGuide,
                            shape = RoundedCornerShape(999.dp),
                            color = AntiqueGold.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                    contentDescription = "Reader Guide",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Guide",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = UiFontFamily),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold
                                )
                            }
                        }
                    }
                }
            }

            if (showReaderQuickTip) {
                item(key = "reader_quick_tip_${currentBookId}_${currentChapter}") {
                    SectionQuickTipBanner(
                        title = "New to the Reader?",
                        message = "Tap any verse for Cross-Threads, Word Study & AI help. Tap headphones for studio audio with live verse highlighting.",
                        onOpenGuide = onOpenGuide,
                        onDismiss = onDismissReaderQuickTip
                    )
                }
            }

            // Book Study Overview Card (Shown in Study Mode)
            if (!cleanReaderMode && bookOverview != null) {
                item(key = "book_overview_${currentBookId}") {
                    BookOverviewCard(overview = bookOverview)
                }
            }

            // Full-Chapter Golden Arc Cross-Reference Ribbon (Study Mode)
            if (!cleanReaderMode && chapterArcs.isNotEmpty()) {
                item(key = "chapter_golden_arc_${currentBookId}_${currentChapter}") {
                    ChapterGoldenArcCard(
                        currentBookName = currentBook?.name ?: currentBookId,
                        currentChapter = currentChapter,
                        sourceBookOrder = currentBookOrder,
                        arcs = chapterArcs,
                        onJumpToVerse = { bId, ch, vNum ->
                            onChapterChanged(bId, ch, vNum)
                        },
                        onOpenSideBySide = onOpenSideBySide
                    )
                }
            }

            // 1-Tap Collapsible AI Chapter Outline & Key Themes (Study Mode, Edge + Local Cached)
            if (!cleanReaderMode && verses.isNotEmpty()) {
                item(key = "chapter_ai_outline_${currentBookId}_${currentChapter}") {
                    ChapterAiSummaryCard(
                        bookName = currentBook?.name ?: currentBookId,
                        chapter = currentChapter,
                        verses = verses
                    )
                }
            }

            // Subtle Chapter-Level Illuminated Plate Strip (Shown in Study Mode for chapters with scenes)
            if (!cleanReaderMode && chapterScene != null) {
                item(key = "chapter_scene_plate_${currentBookId}_${currentChapter}_${chapterScene.id}") {
                    Surface(
                        onClick = { showChapterSceneDetail = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = "Illuminated Plate",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column {
                                    Text(
                                        text = "ILLUMINATED PLATE • ${chapterScene.referenceLabel.uppercase(Locale.US)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold,
                                        letterSpacing = 1.sp,
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        text = chapterScene.title,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = ScriptureFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Open Scene Detail",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Interactive Thread Bridge Banner
            if (!cleanReaderMode && isDayActiveForCurrentChapter && !isBridgeBannerDismissed) {
                val bridgeDay = currentBridgeDay!!
                item(key = "thread_bridge_banner_${bridgeDay.dayNumber}_${isBridgeDayCompleted}") {
                    ThreadBridgeBanner(
                        day = bridgeDay,
                        isDayCompleted = isBridgeDayCompleted,
                        currentBookId = currentBookId,
                        currentChapter = currentChapter,
                        currentBookName = currentBook?.name ?: currentBookId,
                        verses = verses,
                        onExploreAnchorVerse = onExploreAnchorVerse,
                        onAddTrailIntersection = onAddTrailIntersection,
                        onMarkDayCompleted = { onMarkDayCompleted(bridgeDay.dayNumber) },
                        onDismiss = onDismissBridgeBanner
                    )
                }
            }

            // Verses List
            items(verses, key = { "verse_${it.canonicalKey}" }) { verse ->
                val hasThreads = versesWithThreads.contains(verse.canonicalKey)
                val hasStudyNote = studyNoteVerseNumbers.contains(verse.verseNumber)
                val annotation = chapterAnnotations[verse.canonicalKey]
                val isSelected = activeVerseForBottomSheet?.canonicalKey == verse.canonicalKey
                val isPulseTarget = pulseVerseNumber == verse.verseNumber
                val isSpokenTarget = audioController.activeVerseNumber == verse.verseNumber &&
                    (audioController.isPlaying || audioController.isPaused)

                VerseRow(
                    verse = verse,
                    fontSizeSp = currentFontSizeSp,
                    currentTheme = currentTheme,
                    wordsOfChristEnabled = wordsOfChristEnabled,
                    hasCrossReferences = hasThreads,
                    hasStudyNote = hasStudyNote,
                    cleanReaderMode = cleanReaderMode,
                    lineSpacingMode = lineSpacingMode,
                    useSerifScripture = useSerifScripture,
                    showVerseNumbers = showVerseNumbers,
                    dropCapEnabled = dropCapEnabled,
                    annotation = annotation,
                    isSelected = isSelected,
                    isPulseTarget = isPulseTarget,
                    pulseAlphaValue = pulseAlphaValue,
                    isSpokenTarget = isSpokenTarget,
                    onClick = { onVerseClick(verse) }
                )
            }

            // Chapter Navigation Footer (Prev / Next Chapter)
            item(key = "chapter_footer_${currentBookId}_${currentChapter}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp, bottom = 32.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (prevChapterRef != null) {
                        OutlinedButton(
                            onClick = {
                                onChapterChanged(prevChapterRef.bookId, prevChapterRef.chapter, null)
                                onClearTrail()
                            },
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous Chapter",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${prevChapterRef.bookName} ${prevChapterRef.chapter}")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    if (nextChapterRef != null) {
                        Button(
                            onClick = {
                                onChapterChanged(nextChapterRef.bookId, nextChapterRef.chapter, null)
                                onClearTrail()
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold)
                        ) {
                            Text("${nextChapterRef.bookName} ${nextChapterRef.chapter}")
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Next Chapter",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showChapterSceneDetail && chapterScene != null) {
            SceneDetailDialog(
                scene = chapterScene,
                onNavigateToVerse = { bId, ch, vNum ->
                    showChapterSceneDetail = false
                    onChapterChanged(bId, ch, vNum)
                },
                onDismissRequest = { showChapterSceneDetail = false }
            )
        }
    }
}

@Composable
private fun ChapterAiSummaryCard(
    bookName: String,
    chapter: Int,
    verses: List<BibleVerse>
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val aiRepo = remember(context) { ScriptoriumAiRepository(context) }

    var isExpanded by remember(bookName, chapter) { mutableStateOf(false) }
    var isLoading by remember(bookName, chapter) { mutableStateOf(false) }
    var summaryText by remember(bookName, chapter) {
        mutableStateOf(aiRepo.getCachedAnswer("$bookName $chapter", "BSB", "chapter_summary"))
    }
    var errorText by remember(bookName, chapter) { mutableStateOf<String?>(null) }

    fun loadSummaryIfNeeded() {
        if (summaryText != null || isLoading) return
        isLoading = true
        errorText = null
        val snippet = verses.take(8).joinToString(" ") { "${it.verseNumber}. ${it.plainText}" }
        coroutineScope.launch {
            val res = aiRepo.getChapterSummary(
                bookName = bookName,
                chapter = chapter,
                chapterSnippet = snippet,
                translation = verses.firstOrNull()?.translation ?: "BSB"
            )
            isLoading = false
            res.onSuccess { result ->
                summaryText = result.answer
            }.onFailure { err ->
                errorText = err.message ?: "Unable to load chapter outline right now."
            }
        }
    }

    Surface(
        onClick = {
            isExpanded = !isExpanded
            if (isExpanded) loadSummaryIfNeeded()
        },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = AntiqueGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Column {
                        Text(
                            text = "$bookName $chapter · Chapter Outline",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (summaryText != null) "Cached outline · Theme & Christ-connection" else "Tap to explore main theme & key movements",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = AntiqueGold,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (isExpanded) {
                HorizontalDivider(color = AntiqueGold.copy(alpha = 0.2f))
                when {
                    isLoading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            CircularProgressIndicator(
                                color = AntiqueGold,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Preparing outline for $bookName $chapter...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    errorText != null -> {
                        Text(
                            text = errorText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    summaryText != null -> {
                        Text(
                            text = summaryText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = ScriptureFontFamily,
                                lineHeight = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "AI Study Aid · Saved offline · Always verify with Scripture",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}
