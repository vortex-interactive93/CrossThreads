package com.crossthreads.bible.ui.reader

import android.util.Log
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.Book
import com.crossthreads.bible.data.model.TrailStop
import com.crossthreads.bible.data.model.VerseAnnotation
import com.crossthreads.bible.data.repository.AnnotationRepository
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.data.repository.BookmarkRepository
import com.crossthreads.bible.data.repository.ChapterReference
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.ThemeMode
import com.crossthreads.bible.ui.theme.UiFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    currentBookId: String,
    currentChapter: Int,
    audioController: BibleAudioController = rememberBibleAudioController(LocalContext.current),
    targetVerseNumber: Int? = null,
    currentTheme: ThemeMode,
    currentFontSizeSp: Float,
    wordsOfChristEnabled: Boolean = true,
    studyTrail: List<TrailStop> = emptyList(),
    onChapterChanged: (String, Int, Int?) -> Unit,
    onThemeChanged: (ThemeMode) -> Unit,
    onFontSizeChanged: (Float) -> Unit,
    onWordsOfChristToggle: (Boolean) -> Unit = {},
    onClearTargetVerse: () -> Unit = {},
    onAddTrailIntersection: (BibleVerse, String, Int, Int, String) -> Unit = { _, _, _, _, _ -> },
    onSelectTrailStop: (Int, TrailStop) -> Unit = { _, _ -> },
    onClearTrail: () -> Unit = {}
) {
    val context = LocalContext.current
    val bookmarkRepo = remember { BookmarkRepository(context) }
    val annotationRepo = remember { AnnotationRepository(context) }
    val listState = rememberLazyListState()

    var showBookPicker by remember { mutableStateOf(false) }
    var showFontThemePopover by remember { mutableStateOf(false) }
    var showNarratorSettingsSheet by remember { mutableStateOf(false) }
    var activeVerseForBottomSheet by remember { mutableStateOf<BibleVerse?>(null) }
    var bookmarkRefreshTrigger by remember { mutableIntStateOf(0) }
    var annotationRefreshTrigger by remember { mutableIntStateOf(0) }
    var autoPlayNextChapter by remember { mutableStateOf(false) }
    var lastLoadedChapterKey by remember { mutableStateOf<String?>(null) }

    var currentBook by remember { mutableStateOf<Book?>(null) }
    var verses by remember { mutableStateOf<List<BibleVerse>>(emptyList()) }
    var versesWithThreads by remember { mutableStateOf<Set<String>>(emptySet()) }
    var chapterAnnotations by remember(currentBookId, currentChapter, annotationRefreshTrigger) {
        mutableStateOf(annotationRepo.getAnnotationsForChapter(currentBookId, currentChapter))
    }
    var prevChapterRef by remember { mutableStateOf<ChapterReference?>(null) }
    var nextChapterRef by remember { mutableStateOf<ChapterReference?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    var pulseVerseNumber by remember { mutableStateOf<Int?>(null) }
    val pulseAlpha = remember { Animatable(0f) }

    LaunchedEffect(nextChapterRef) {
        audioController.onRequestNextChapter = {
            val nextRef = nextChapterRef
            if (nextRef != null) {
                autoPlayNextChapter = true
                onChapterChanged(nextRef.bookId, nextRef.chapter, null)
                onClearTrail()
            } else {
                audioController.stop()
            }
        }
    }

    LaunchedEffect(currentBookId, currentChapter) {
        val newChapterKey = "$currentBookId $currentChapter"
        val wasAutoPlay = autoPlayNextChapter
        autoPlayNextChapter = false

        if (lastLoadedChapterKey != null && lastLoadedChapterKey != newChapterKey && !wasAutoPlay) {
            audioController.stop()
        }
        lastLoadedChapterKey = newChapterKey

        isLoading = true
        currentBook = BibleRepository.getBookById(currentBookId)
        verses = BibleRepository.getVerses(currentBookId, currentChapter)
        versesWithThreads = BibleRepository.getVersesWithThreadsInChapter(currentBookId, currentChapter)
        chapterAnnotations = annotationRepo.getAnnotationsForChapter(currentBookId, currentChapter)
        prevChapterRef = BibleRepository.getPreviousChapter(currentBookId, currentChapter)
        nextChapterRef = BibleRepository.getNextChapter(currentBookId, currentChapter)
        isLoading = false

        if (targetVerseNumber == null && !audioController.isPlaying && !audioController.isPaused) {
            listState.scrollToItem(0)
        }

        if (wasAutoPlay && verses.isNotEmpty()) {
            audioController.playChapter(currentBookId, currentChapter, verses, 0, forceTts = true)
        }
    }

    LaunchedEffect(verses, targetVerseNumber, isLoading) {
        if (!isLoading && verses.isNotEmpty() && targetVerseNumber != null) {
            val targetIndex = verses.indexOfFirst { it.verseNumber == targetVerseNumber }
            if (targetIndex != -1) {
                val itemIndex = targetIndex + 1 // Account for Chapter Header item at index 0
                pulseVerseNumber = targetVerseNumber
                listState.animateScrollToItem(itemIndex)
                repeat(2) {
                    pulseAlpha.animateTo(0.35f, animationSpec = tween(400, easing = LinearOutSlowInEasing))
                    pulseAlpha.animateTo(0.08f, animationSpec = tween(400, easing = FastOutLinearInEasing))
                }
                pulseAlpha.animateTo(0f, animationSpec = tween(300))
                pulseVerseNumber = null
                onClearTargetVerse()
            }
        }
    }

    // Auto-scroll list when active TTS verse advances
    val activeSpokenVerse = audioController.activeVerseNumber
    LaunchedEffect(activeSpokenVerse) {
        if (activeSpokenVerse != null && verses.isNotEmpty() && !audioController.isRecordedAudio) {
            val targetIndex = verses.indexOfFirst { it.verseNumber == activeSpokenVerse }
            if (targetIndex != -1) {
                listState.animateScrollToItem(targetIndex + 1)
            }
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        // Book & Chapter Picker Pill ("John 1 ▾")
                        Surface(
                            onClick = { showBookPicker = true },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            tonalElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${currentBook?.name ?: currentBookId} $currentChapter",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Select Book or Chapter",
                                    tint = AntiqueGold
                                )
                            }
                        }
                    },
                    actions = {
                        // Translation Pill
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AntiqueGold.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.3f)),
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Text(
                                text = "BSB",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        // Read Aloud Headphones Button
                        IconButton(onClick = {
                            if (audioController.isPlaying) {
                                audioController.pause()
                            } else if (audioController.isPaused) {
                                audioController.resume()
                            } else {
                                audioController.playChapter(currentBookId, currentChapter, verses, 0)
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Default.Headphones,
                                contentDescription = "Read Aloud",
                                tint = if (audioController.isPlaying || audioController.isPaused) AntiqueGold else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // "Aa" Font & Theme Popover Button
                        IconButton(onClick = { showFontThemePopover = true }) {
                            Icon(
                                imageVector = Icons.Default.TextFields,
                                contentDescription = "Text Settings",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )

                // Study Trail Bar (Shown when user has jumped across 2 or more verses)
                if (studyTrail.size >= 2) {
                    StudyTrailBar(
                        studyTrail = studyTrail,
                        onSelectTrailStop = onSelectTrailStop,
                        onClearTrail = onClearTrail
                    )
                }
            }
        },
        bottomBar = {
            if (audioController.isPlaying || audioController.isPaused) {
                AudioControlBar(
                    bookName = currentBook?.name ?: currentBookId,
                    chapter = currentChapter,
                    activeVerseNumber = audioController.activeVerseNumber,
                    isPlaying = audioController.isPlaying,
                    isPaused = audioController.isPaused,
                    isRecordedAudio = audioController.isRecordedAudio,
                    speechRate = audioController.speechRate,
                    sleepTimerOption = audioController.sleepTimerOption,
                    sleepTimerRemainingSeconds = audioController.sleepTimerRemainingSeconds,
                    formatRemainingTime = { audioController.formatRemainingTime(it) },
                    onPlayPause = {
                        if (audioController.isPlaying) audioController.pause() else audioController.resume()
                    },
                    onSkipPrevious = { audioController.skipPrevious() },
                    onSkipNext = { audioController.skipNext() },
                    onCycleSpeed = { audioController.cycleSpeed() },
                    onOpenSettings = { showNarratorSettingsSheet = true },
                    onClose = { audioController.stop() }
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWideScreen = maxWidth >= 600.dp

            if (isWideScreen && activeVerseForBottomSheet != null) {
                // Dual-Pane Layout for Unfolded Foldable / Tablet Landscape
                Row(modifier = Modifier.fillMaxSize()) {
                    // Left Pane: Scripture Reader (54%)
                    Box(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                    ) {
                        ScriptureContent(
                            isLoading = isLoading,
                            verses = verses,
                            currentBook = currentBook,
                            currentBookId = currentBookId,
                            currentChapter = currentChapter,
                            currentTheme = currentTheme,
                            wordsOfChristEnabled = wordsOfChristEnabled,
                            listState = listState,
                            currentFontSizeSp = currentFontSizeSp,
                            versesWithThreads = versesWithThreads,
                            chapterAnnotations = chapterAnnotations,
                            activeVerseForBottomSheet = activeVerseForBottomSheet,
                            pulseVerseNumber = pulseVerseNumber,
                            pulseAlphaValue = pulseAlpha.value,
                            audioController = audioController,
                            prevChapterRef = prevChapterRef,
                            nextChapterRef = nextChapterRef,
                            onVerseClick = { verse -> activeVerseForBottomSheet = verse },
                            onChapterChanged = onChapterChanged,
                            onClearTrail = onClearTrail
                        )
                    }

                    VerticalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        thickness = 1.dp
                    )

                    // Right Pane: Scripture Intersections & Study Notes (46%)
                    Box(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                            .padding(16.dp)
                    ) {
                        activeVerseForBottomSheet?.let { verse ->
                            val isBookmarked = remember(verse.canonicalKey, bookmarkRefreshTrigger) {
                                bookmarkRepo.isBookmarked(verse.canonicalKey)
                            }

                            IntersectionsPaneContent(
                                verse = verse,
                                isBookmarked = isBookmarked,
                                currentTheme = currentTheme,
                                wordsOfChristEnabled = wordsOfChristEnabled,
                                onToggleBookmark = {
                                    bookmarkRepo.toggleBookmark(verse.canonicalKey)
                                    bookmarkRefreshTrigger++
                                },
                                onJumpToVerse = { targetBookId, ch, verseNum, targetBookName ->
                                    onAddTrailIntersection(verse, targetBookId, ch, verseNum, targetBookName)
                                },
                                onListenFromHere = {
                                    val startIndex = verses.indexOfFirst { it.verseNumber == verse.verseNumber }
                                    if (startIndex != -1) {
                                        audioController.playChapter(currentBookId, currentChapter, verses, startIndex, forceTts = true)
                                    }
                                },
                                onAnnotationChanged = {
                                    annotationRefreshTrigger++
                                },
                                onClose = {
                                    activeVerseForBottomSheet = null
                                }
                            )
                        }
                    }
                }
            } else {
                // Single-Pane Content (Compact Mobile Layout)
                Box(modifier = Modifier.fillMaxSize()) {
                    ScriptureContent(
                        isLoading = isLoading,
                        verses = verses,
                        currentBook = currentBook,
                        currentBookId = currentBookId,
                        currentChapter = currentChapter,
                        currentTheme = currentTheme,
                        wordsOfChristEnabled = wordsOfChristEnabled,
                        listState = listState,
                        currentFontSizeSp = currentFontSizeSp,
                        versesWithThreads = versesWithThreads,
                        chapterAnnotations = chapterAnnotations,
                        activeVerseForBottomSheet = activeVerseForBottomSheet,
                        pulseVerseNumber = pulseVerseNumber,
                        pulseAlphaValue = pulseAlpha.value,
                        audioController = audioController,
                        prevChapterRef = prevChapterRef,
                        nextChapterRef = nextChapterRef,
                        onVerseClick = { verse -> activeVerseForBottomSheet = verse },
                        onChapterChanged = onChapterChanged,
                        onClearTrail = onClearTrail
                    )
                }

                // Show ModalBottomSheet only on compact screens
                if (!isWideScreen) {
                    activeVerseForBottomSheet?.let { verse ->
                        val isBookmarked = remember(verse.canonicalKey, bookmarkRefreshTrigger) {
                            bookmarkRepo.isBookmarked(verse.canonicalKey)
                        }

                        IntersectionsBottomSheet(
                            verse = verse,
                            isBookmarked = isBookmarked,
                            currentTheme = currentTheme,
                            wordsOfChristEnabled = wordsOfChristEnabled,
                            onToggleBookmark = {
                                bookmarkRepo.toggleBookmark(verse.canonicalKey)
                                bookmarkRefreshTrigger++
                            },
                            onJumpToVerse = { targetBookId, ch, verseNum, targetBookName ->
                                onAddTrailIntersection(verse, targetBookId, ch, verseNum, targetBookName)
                                activeVerseForBottomSheet = null
                            },
                            onListenFromHere = {
                                val startIndex = verses.indexOfFirst { it.verseNumber == verse.verseNumber }
                                if (startIndex != -1) {
                                    audioController.playChapter(currentBookId, currentChapter, verses, startIndex, forceTts = true)
                                }
                            },
                            onAnnotationChanged = {
                                annotationRefreshTrigger++
                            },
                            onDismissRequest = { activeVerseForBottomSheet = null }
                        )
                    }
                }
            }
        }
    }

    // Modal Dialogs
    if (showBookPicker) {
        BookPickerModal(
            currentBookId = currentBookId,
            currentChapter = currentChapter,
            onChapterSelected = { bId, ch ->
                onChapterChanged(bId, ch, null)
                onClearTrail()
                showBookPicker = false
            },
            onDismissRequest = { showBookPicker = false }
        )
    }

    if (showFontThemePopover) {
        FontThemePopover(
            currentTheme = currentTheme,
            currentFontSizeSp = currentFontSizeSp,
            wordsOfChristEnabled = wordsOfChristEnabled,
            availableVoices = audioController.availableVoices,
            selectedVoiceName = audioController.selectedVoiceName,
            onThemeSelected = onThemeChanged,
            onFontSizeChanged = onFontSizeChanged,
            onWordsOfChristToggle = onWordsOfChristToggle,
            onVoiceSelected = { voiceName -> audioController.selectVoice(voiceName) },
            onOpenNarratorSettings = { showNarratorSettingsSheet = true },
            onDismissRequest = { showFontThemePopover = false }
        )
    }

    if (showNarratorSettingsSheet) {
        NarratorSettingsSheet(
            audioController = audioController,
            onDismissRequest = { showNarratorSettingsSheet = false }
        )
    }
}

@Composable
private fun ScriptureContent(
    isLoading: Boolean,
    verses: List<BibleVerse>,
    currentBook: Book?,
    currentBookId: String,
    currentChapter: Int,
    currentTheme: ThemeMode,
    wordsOfChristEnabled: Boolean,
    listState: LazyListState,
    currentFontSizeSp: Float,
    versesWithThreads: Set<String>,
    chapterAnnotations: Map<String, VerseAnnotation>,
    activeVerseForBottomSheet: BibleVerse?,
    pulseVerseNumber: Int?,
    pulseAlphaValue: Float,
    audioController: BibleAudioController,
    prevChapterRef: ChapterReference?,
    nextChapterRef: ChapterReference?,
    onVerseClick: (BibleVerse) -> Unit,
    onChapterChanged: (String, Int, Int?) -> Unit,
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
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Chapter Header
            item {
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
                }
            }

            // Verses List
            items(verses) { verse ->
                val hasThreads = versesWithThreads.contains(verse.canonicalKey)
                val annotation = chapterAnnotations[verse.canonicalKey]
                val isSelected = activeVerseForBottomSheet?.canonicalKey == verse.canonicalKey
                val isPulseTarget = pulseVerseNumber == verse.verseNumber
                val isSpokenTarget = audioController.activeVerseNumber == verse.verseNumber && !audioController.isRecordedAudio && (audioController.isPlaying || audioController.isPaused)

                VerseRow(
                    verse = verse,
                    fontSizeSp = currentFontSizeSp,
                    currentTheme = currentTheme,
                    wordsOfChristEnabled = wordsOfChristEnabled,
                    hasCrossReferences = hasThreads,
                    annotation = annotation,
                    isSelected = isSelected,
                    isPulseTarget = isPulseTarget,
                    pulseAlphaValue = pulseAlphaValue,
                    isSpokenTarget = isSpokenTarget,
                    onClick = { onVerseClick(verse) }
                )
            }

            // Chapter Navigation Footer (Prev / Next Chapter)
            item {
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
    }
}

private fun getWordsOfChristColor(themeMode: ThemeMode): Color {
    return when (themeMode) {
        ThemeMode.DARK -> Color(0xFFE06C65) // Warm coral-crimson for Midnight & Gold
        ThemeMode.LIGHT -> Color(0xFF9E1B1B) // Deep rubric crimson for Parchment
        ThemeMode.SEPIA -> Color(0xFF8F321E) // Warm oxblood / burnt rust for Sepia
    }
}

@Composable
private fun AudioControlBar(
    bookName: String,
    chapter: Int,
    activeVerseNumber: Int?,
    isPlaying: Boolean,
    isPaused: Boolean,
    isRecordedAudio: Boolean,
    speechRate: Float,
    sleepTimerOption: SleepTimerOption,
    sleepTimerRemainingSeconds: Int?,
    formatRemainingTime: (Int) -> String,
    onPlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onCycleSpeed: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 8.dp,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Verse Label
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Headphones,
                    contentDescription = "Audio Playing",
                    tint = AntiqueGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isRecordedAudio || activeVerseNumber == null) "$bookName $chapter" else "$bookName $chapter:$activeVerseNumber",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }

            // Playback Controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onSkipPrevious,
                    enabled = !isRecordedAudio
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous Verse",
                        tint = if (!isRecordedAudio) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    )
                }

                FilledIconButton(
                    onClick = onPlayPause,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = AntiqueGold
                    )
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = MaterialTheme.colorScheme.surface
                    )
                }

                IconButton(
                    onClick = onSkipNext,
                    enabled = !isRecordedAudio
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next Verse",
                        tint = if (!isRecordedAudio) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Speed Pill, Sleep Timer Pill, Settings & Dismiss Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (sleepTimerOption != SleepTimerOption.OFF) {
                    Surface(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(12.dp),
                        color = AntiqueGold.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = "Sleep Timer",
                                tint = AntiqueGold,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (sleepTimerOption == SleepTimerOption.END_OF_CHAPTER) "End of Ch." else (sleepTimerRemainingSeconds?.let { formatRemainingTime(it) } ?: "Timer"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold
                            )
                        }
                    }
                }

                Surface(
                    onClick = onCycleSpeed,
                    shape = RoundedCornerShape(12.dp),
                    color = AntiqueGold.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = "${speechRate}x",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Open Voice Settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Audio Bar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudyTrailBar(
    studyTrail: List<TrailStop>,
    onSelectTrailStop: (Int, TrailStop) -> Unit,
    onClearTrail: () -> Unit
) {
    val scrollState = rememberScrollState()

    LaunchedEffect(studyTrail.size) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onClearTrail,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear Trail",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(scrollState),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                studyTrail.forEachIndexed { index, stop ->
                    val isLast = index == studyTrail.size - 1

                    Surface(
                        onClick = { onSelectTrailStop(index, stop) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isLast) AntiqueGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (isLast) AntiqueGold else MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = stop.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal,
                            color = if (isLast) AntiqueGold else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    if (!isLast) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "to",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerseRow(
    verse: BibleVerse,
    fontSizeSp: Float,
    currentTheme: ThemeMode,
    wordsOfChristEnabled: Boolean,
    hasCrossReferences: Boolean,
    isSelected: Boolean,
    isPulseTarget: Boolean,
    pulseAlphaValue: Float,
    isSpokenTarget: Boolean = false,
    annotation: VerseAnnotation? = null,
    onClick: () -> Unit
) {
    val highlightColor = annotation?.highlightColor

    if (highlightColor != null) {
        Log.d("CrossThreadsAnnotate", "VerseRow rendering highlighted verse: key='${verse.canonicalKey}', color=${highlightColor.name}")
    }

    val backgroundColor = when {
        isPulseTarget -> AntiqueGold.copy(alpha = pulseAlphaValue)
        isSpokenTarget -> AntiqueGold.copy(alpha = 0.22f)
        isSelected -> AntiqueGold.copy(alpha = 0.15f)
        highlightColor != null -> highlightColor.composeColor.copy(alpha = 0.18f)
        else -> Color.Transparent
    }

    val borderStroke = when {
        isPulseTarget -> BorderStroke(1.dp, AntiqueGold.copy(alpha = (pulseAlphaValue * 2f).coerceAtMost(0.7f)))
        isSpokenTarget -> BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f))
        isSelected -> BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f))
        highlightColor != null -> BorderStroke(1.dp, highlightColor.composeColor.copy(alpha = 0.55f))
        else -> null
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = backgroundColor,
        border = borderStroke,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.Top
        ) {
            val wordsOfChristColor = getWordsOfChristColor(currentTheme)

            val annotatedText = buildAnnotatedString {
                withStyle(
                    style = SpanStyle(
                        color = AntiqueGold,
                        fontWeight = FontWeight.Bold,
                        fontFamily = UiFontFamily,
                        fontSize = (fontSizeSp * 0.85f).sp
                    )
                ) {
                    append("${verse.verseNumber}  ")
                }

                if (wordsOfChristEnabled && verse.text.contains("<wj>")) {
                    val regex = Regex("""<wj>(.*?)</wj>""")
                    var lastEnd = 0
                    for (match in regex.findAll(verse.text)) {
                        val start = match.range.first
                        val end = match.range.last + 1
                        val spokenText = match.groupValues[1]

                        if (start > lastEnd) {
                            val normalText = verse.text.substring(lastEnd, start)
                            withStyle(
                                style = SpanStyle(
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontFamily = ScriptureFontFamily,
                                    fontSize = fontSizeSp.sp
                                )
                            ) {
                                append(normalText)
                            }
                        }

                        withStyle(
                            style = SpanStyle(
                                color = wordsOfChristColor,
                                fontFamily = ScriptureFontFamily,
                                fontSize = fontSizeSp.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        ) {
                            append(spokenText)
                        }
                        lastEnd = end
                    }

                    if (lastEnd < verse.text.length) {
                        val normalText = verse.text.substring(lastEnd)
                        withStyle(
                            style = SpanStyle(
                                color = MaterialTheme.colorScheme.onBackground,
                                fontFamily = ScriptureFontFamily,
                                fontSize = fontSizeSp.sp
                            )
                        ) {
                            append(normalText)
                        }
                    }
                } else {
                    val cleanText = verse.plainText
                    withStyle(
                        style = SpanStyle(
                            color = MaterialTheme.colorScheme.onBackground,
                            fontFamily = ScriptureFontFamily,
                            fontSize = fontSizeSp.sp
                        )
                    ) {
                        append(cleanText)
                    }
                }
            }

            Text(
                text = annotatedText,
                style = TextStyle(
                    lineHeight = (fontSizeSp * 1.55f).sp
                ),
                modifier = Modifier.weight(1f)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!annotation?.noteText.isNullOrEmpty()) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(AntiqueGold.copy(alpha = 0.18f))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = "Personal Study Note",
                            tint = AntiqueGold,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                if (hasCrossReferences) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(AntiqueGold.copy(alpha = 0.18f))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Hub,
                            contentDescription = "Scripture Thread",
                            tint = AntiqueGold,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}
