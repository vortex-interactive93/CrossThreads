package com.crossthreads.bible.ui.atlas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crossthreads.bible.data.model.Testament
import com.crossthreads.bible.data.repository.BibleAtlasSummary
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.data.repository.BookAtlasProgress
import com.crossthreads.bible.data.repository.ChronicleDayCell
import com.crossthreads.bible.data.repository.StudyChronicleLogic
import com.crossthreads.bible.di.rememberAppContainer
import com.crossthreads.bible.ui.common.rememberIsWideStudySpread
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.UiFontFamily
import com.crossthreads.bible.ui.theme.goldLeafFoilBorder
import java.time.LocalDate
import java.util.Locale

/**
 * Non-bouncing Scriptorium dialog displaying the 66-book Golden Bible Atlas progress grid
 * and guilt-free 12-week Study Chronicle activity heatmap (100% offline).
 */
@Composable
fun BibleAtlasDialog(
    onOpenBookChapter: (String, Int) -> Unit,
    onDismissRequest: () -> Unit
) {
    val appContainer = rememberAppContainer()
    val chronicleRepo = appContainer.studyChronicleRepository
    val historyRepo = appContainer.readingHistoryRepository
    val journalRepo = appContainer.journalRepository
    val haptic = LocalHapticFeedback.current
    val isWideSpread = rememberIsWideStudySpread()

    var summary by remember { mutableStateOf<BibleAtlasSummary?>(null) }
    var heatmapCells by remember { mutableStateOf<List<ChronicleDayCell>>(emptyList()) }

    LaunchedEffect(Unit) {
        chronicleRepo.seedFromExistingDataIfNeeded(
            history = historyRepo.getHistory(),
            journalTimestamps = journalRepo.getAllEntries().map { it.createdAtEpochMs }
        )
        val books = BibleRepository.getBooks()
        val readKeys = chronicleRepo.getReadChapterKeys()
        val dailyCounts = chronicleRepo.getDailyActivityCounts()
        summary = StudyChronicleLogic.summarizeAtlas(books, readKeys, dailyCounts)
        heatmapCells = StudyChronicleLogic.buildHeatmapCells(dailyCounts, LocalDate.now(), weeks = 12)
    }

    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.58f))
                .clickable { onDismissRequest() }
        ) {
            Surface(
                shape = sheetShape,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(
                        if (isWideSpread) {
                            Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth()
                                .fillMaxHeight(0.88f)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.91f)
                        }
                    )
                    .goldLeafFoilBorder(shape = sheetShape, borderWidth = 1.dp, alpha = 0.55f, animated = false)
                    .clickable(enabled = false) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(AntiqueGold.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoStories,
                                    contentDescription = "Bible Atlas",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Bible Atlas & Chronicle",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "66 Books · Guilt-Free Study Progress",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AntiqueGold
                                )
                            }
                        }

                        IconButton(onClick = onDismissRequest) {
                            Icon(Icons.Default.Close, contentDescription = "Close Bible Atlas")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                    val currentSummary = summary
                    if (currentSummary == null) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = AntiqueGold)
                        }
                    } else {
                        val otBooks = remember(currentSummary) {
                            currentSummary.bookProgress.filter { it.book.testament == Testament.OLD }
                        }
                        val ntBooks = remember(currentSummary) {
                            currentSummary.bookProgress.filter { it.book.testament == Testament.NEW }
                        }
                        val columns = if (isWideSpread) 10 else 6

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Summary Stats Strip
                            item(key = "atlas_stats") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AtlasMetricPill(
                                        label = "CHAPTERS",
                                        value = "${currentSummary.totalChaptersRead}",
                                        subLabel = "of ${currentSummary.totalBibleChapters}",
                                        modifier = Modifier.weight(1f)
                                    )
                                    AtlasMetricPill(
                                        label = "BOOKS LIT",
                                        value = "${currentSummary.booksStarted}",
                                        subLabel = "of ${currentSummary.totalBooks}",
                                        modifier = Modifier.weight(1f)
                                    )
                                    AtlasMetricPill(
                                        label = "DAYS IN WORD",
                                        value = "${currentSummary.activeDaysCount}",
                                        subLabel = "recorded",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // 12-Week Study Chronicle Heatmap
                            item(key = "atlas_heatmap") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "STUDY CHRONICLE · LAST 12 WEEKS",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.9.sp,
                                                color = AntiqueGold
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = "Less",
                                                    fontSize = 9.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                (0..4).forEach { lvl ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(RoundedCornerShape(2.dp))
                                                            .background(heatmapColor(lvl))
                                                            .border(
                                                                width = 0.5.dp,
                                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                                                shape = RoundedCornerShape(2.dp)
                                                            )
                                                    )
                                                }
                                                Text(
                                                    text = "More",
                                                    fontSize = 9.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        val weekColumns = heatmapCells.chunked(7)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            weekColumns.forEach { week ->
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    week.forEach { cell ->
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(14.dp)
                                                                .clip(RoundedCornerShape(3.dp))
                                                                .background(heatmapColor(cell.level))
                                                                .border(
                                                                    width = if (cell.isToday) 1.2.dp else 0.5.dp,
                                                                    color = if (cell.isToday) {
                                                                        Color(0xFFF6E39A)
                                                                    } else {
                                                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                                                    },
                                                                    shape = RoundedCornerShape(3.dp)
                                                                )
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Text(
                                            text = "Every chapter, quiet time & memory session illuminates your chronicle.",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = ScriptureFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }

                            // Old Testament Grid
                            item(key = "atlas_ot_grid") {
                                TestamentAtlasGrid(
                                    title = "OLD TESTAMENT · ${currentSummary.otBooksStarted}/${otBooks.size} BOOKS",
                                    books = otBooks,
                                    columns = columns,
                                    onBookClick = { progress ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onDismissRequest()
                                        onOpenBookChapter(progress.book.id, progress.firstUnreadChapter)
                                    }
                                )
                            }

                            // New Testament Grid
                            item(key = "atlas_nt_grid") {
                                TestamentAtlasGrid(
                                    title = "NEW TESTAMENT · ${currentSummary.ntBooksStarted}/${ntBooks.size} BOOKS",
                                    books = ntBooks,
                                    columns = columns,
                                    onBookClick = { progress ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onDismissRequest()
                                        onOpenBookChapter(progress.book.id, progress.firstUnreadChapter)
                                    }
                                )
                            }

                            item(key = "atlas_footer_space") {
                                Text(
                                    text = "Tap any book to jump straight to your next unread chapter.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp, bottom = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AtlasMetricPill(
    label: String,
    value: String,
    subLabel: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = UiFontFamily),
                fontWeight = FontWeight.Bold,
                color = AntiqueGold
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TestamentAtlasGrid(
    title: String,
    books: List<BookAtlasProgress>,
    columns: Int,
    onBookClick: (BookAtlasProgress) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
            color = AntiqueGold
        )

        val rows = books.chunked(columns)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { rowBooks ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowBooks.forEach { progress ->
                        AtlasBookTile(
                            progress = progress,
                            onClick = { onBookClick(progress) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowBooks.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun AtlasBookTile(
    progress: BookAtlasProgress,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val started = progress.chaptersRead > 0
    val bgColor = when {
        progress.isCompleted -> AntiqueGold.copy(alpha = 0.30f)
        started -> AntiqueGold.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
    }
    val borderColor = when {
        progress.isCompleted -> AntiqueGold
        started -> AntiqueGold.copy(alpha = 0.58f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(if (progress.isCompleted) 1.2.dp else 0.8.dp, borderColor),
        modifier = modifier.height(50.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = progress.book.id.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = UiFontFamily),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (started) AntiqueGold else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )

            Text(
                text = "${progress.chaptersRead}/${progress.book.totalChapters}",
                fontSize = 8.sp,
                color = if (started) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                },
                maxLines = 1
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                if (progress.fraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.fraction)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(AntiqueGold)
                    )
                }
            }
        }
    }
}

@Composable
private fun heatmapColor(level: Int): Color = when (level) {
    0 -> MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
    1 -> AntiqueGold.copy(alpha = 0.24f)
    2 -> AntiqueGold.copy(alpha = 0.48f)
    3 -> AntiqueGold.copy(alpha = 0.74f)
    else -> AntiqueGold
}
