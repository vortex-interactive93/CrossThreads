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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.Book
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.data.repository.BibleTranslation
import com.crossthreads.bible.data.repository.ChapterReference
import com.crossthreads.bible.data.repository.LineSpacingMode
import com.crossthreads.bible.data.repository.StudyLibraryRepository
import com.crossthreads.bible.ui.common.scriptoriumScrollStabilizer
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ChapterFiligreeDivider
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.ThemeMode
import com.crossthreads.bible.ui.theme.UiFontFamily

/**
 * Companion right-hand passage pane for unfolded foldables & tablets ("Open Bible" split view).
 * Allows reading two passages side by side, jumping to any chapter independently, or swapping panes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SplitPassagePane(
    bookId: String,
    chapter: Int,
    targetVerseNumber: Int?,
    currentTheme: ThemeMode,
    fontSizeSp: Float,
    wordsOfChristEnabled: Boolean,
    lineSpacingMode: LineSpacingMode,
    useSerifScripture: Boolean,
    showVerseNumbers: Boolean,
    activeTranslation: BibleTranslation = BibleTranslation.BSB,
    onChangePassage: (String, Int, Int?) -> Unit,
    onSwapWithPrimary: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    var book by remember { mutableStateOf<Book?>(null) }
    var verses by remember { mutableStateOf<List<BibleVerse>>(emptyList()) }
    var prevRef by remember { mutableStateOf<ChapterReference?>(null) }
    var nextRef by remember { mutableStateOf<ChapterReference?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var showPicker by remember { mutableStateOf(false) }

    LaunchedEffect(bookId, chapter, activeTranslation) {
        isLoading = true
        book = BibleRepository.getBookById(bookId)
        val bsbVerses = BibleRepository.getVerses(bookId, chapter)
        verses = if (activeTranslation == BibleTranslation.BSB) {
            bsbVerses
        } else {
            val altMap = StudyLibraryRepository.getChapterTexts(activeTranslation, bookId, chapter)
            bsbVerses.map { v ->
                val altText = altMap[v.verseNumber]
                if (!altText.isNullOrBlank()) {
                    v.copy(text = altText, translation = activeTranslation.code)
                } else {
                    v
                }
            }
        }
        prevRef = BibleRepository.getPreviousChapter(bookId, chapter)
        nextRef = BibleRepository.getNextChapter(bookId, chapter)
        isLoading = false
        if (targetVerseNumber == null) {
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(verses, targetVerseNumber, isLoading) {
        if (!isLoading && targetVerseNumber != null && verses.isNotEmpty()) {
            val idx = verses.indexOfFirst { it.verseNumber == targetVerseNumber }
            if (idx != -1) {
                listState.animateScrollToItem(idx + 1)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Companion Pane Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = { showPicker = true },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "PARALLEL",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold,
                        letterSpacing = 0.8.sp,
                        maxLines = 1
                    )
                    Text(
                        text = "${book?.name ?: bookId} $chapter",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Choose parallel passage",
                        tint = AntiqueGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            IconButton(
                onClick = onSwapWithPrimary,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = "Swap Left and Right Passages",
                    tint = AntiqueGold,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close Split View",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        HorizontalDivider(color = AntiqueGold.copy(alpha = 0.25f), thickness = 1.dp)

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AntiqueGold, modifier = Modifier.size(28.dp))
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .scriptoriumScrollStabilizer(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "split_header_${bookId}_${chapter}") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = book?.name ?: bookId,
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = ScriptureFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "CHAPTER $chapter",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = UiFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            letterSpacing = 1.6.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ChapterFiligreeDivider(
                            modifier = Modifier
                                .width(120.dp)
                                .height(12.dp),
                            tint = AntiqueGold
                        )
                    }
                }

                items(
                    items = verses,
                    key = { verse -> "split_verse_${bookId}_${chapter}_${verse.verseNumber}" }
                ) { verse ->
                    val isHighlighted = targetVerseNumber == verse.verseNumber
                    VerseRow(
                        verse = verse,
                        fontSizeSp = (fontSizeSp * 0.94f).coerceAtLeast(13.5f),
                        currentTheme = currentTheme,
                        wordsOfChristEnabled = wordsOfChristEnabled,
                        hasCrossReferences = false,
                        hasStudyNote = false,
                        cleanReaderMode = true,
                        lineSpacingMode = lineSpacingMode,
                        useSerifScripture = useSerifScripture,
                        showVerseNumbers = showVerseNumbers,
                        dropCapEnabled = false,
                        isSelected = isHighlighted,
                        isPulseTarget = false,
                        pulseAlphaValue = 0f,
                        onClick = { onChangePassage(bookId, chapter, verse.verseNumber) }
                    )
                }

                item(key = "split_footer_${bookId}_${chapter}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (prevRef != null) {
                            OutlinedButton(
                                onClick = { onChangePassage(prevRef!!.bookId, prevRef!!.chapter, null) },
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${prevRef!!.bookName} ${prevRef!!.chapter}", fontSize = 11.sp, maxLines = 1)
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        if (nextRef != null) {
                            Button(
                                onClick = { onChangePassage(nextRef!!.bookId, nextRef!!.chapter, null) },
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold)
                            ) {
                                Text("${nextRef!!.bookName} ${nextRef!!.chapter}", fontSize = 11.sp, maxLines = 1)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPicker) {
        BookPickerModal(
            currentBookId = bookId,
            currentChapter = chapter,
            onChapterSelected = { bId, ch ->
                onChangePassage(bId, ch, null)
                showPicker = false
            },
            onDismissRequest = { showPicker = false }
        )
    }
}
