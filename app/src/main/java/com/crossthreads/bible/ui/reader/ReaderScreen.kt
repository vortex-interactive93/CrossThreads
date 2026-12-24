package com.crossthreads.bible.ui.reader

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.Book
import com.crossthreads.bible.data.model.ReadingHistoryItem
import com.crossthreads.bible.data.model.ScriptureScenesCatalog
import com.crossthreads.bible.data.model.TrailStop
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.data.repository.BibleTranslation
import com.crossthreads.bible.data.repository.ChapterBookArc
import com.crossthreads.bible.data.repository.ChapterReference
import com.crossthreads.bible.data.repository.LineSpacingMode
import com.crossthreads.bible.data.repository.StudyLibraryRepository
import com.crossthreads.bible.di.rememberAppContainer
import com.crossthreads.bible.ui.common.GuideSection
import com.crossthreads.bible.ui.common.SectionGuideSheet
import com.crossthreads.bible.ui.common.rememberIsWideStudySpread
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.CrossThreadsMark
import com.crossthreads.bible.ui.theme.ThemeMode
import com.crossthreads.bible.ui.theme.scriptoriumBackground
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    currentBookId: String,
    currentChapter: Int,
    audioController: BibleAudioController = rememberBibleAudioController(LocalContext.current),
    soundscapeController: AmbientSoundscapeController? = null,
    targetVerseNumber: Int? = null,
    currentTheme: ThemeMode,
    currentFontSizeSp: Float,
    wordsOfChristEnabled: Boolean = true,
    cleanReaderMode: Boolean = false,
    lineSpacingMode: LineSpacingMode = LineSpacingMode.COMFORTABLE,
    useSerifScripture: Boolean = true,
    showVerseNumbers: Boolean = true,
    dropCapEnabled: Boolean = true,
    activeTranslation: BibleTranslation = BibleTranslation.BSB,
    returnToTriviaLabel: String? = null,
    openBottomSheetOnVerseNumber: Int? = null,
    studyTrail: List<TrailStop> = emptyList(),
    onChapterChanged: (String, Int, Int?) -> Unit,
    onThemeChanged: (ThemeMode) -> Unit,
    onFontSizeChanged: (Float) -> Unit,
    onLineSpacingChanged: (LineSpacingMode) -> Unit = {},
    onUseSerifToggle: (Boolean) -> Unit = {},
    onShowVerseNumbersToggle: (Boolean) -> Unit = {},
    onDropCapToggle: (Boolean) -> Unit = {},
    onTranslationChanged: (BibleTranslation) -> Unit = {},
    onSearchWordInBible: (String) -> Unit = {},
    onWordsOfChristToggle: (Boolean) -> Unit = {},
    onCleanReaderModeToggle: (Boolean) -> Unit = {},
    onReturnToTrivia: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onClearTargetVerse: () -> Unit = {},
    onAddTrailIntersection: (BibleVerse, String, Int, Int, String) -> Unit = { _, _, _, _, _ -> },
    onSelectTrailStop: (Int, TrailStop) -> Unit = { _, _ -> },
    onClearTrail: () -> Unit = {},
    onSaveTrail: (List<TrailStop>) -> Unit = {}
) {
    val appContainer = rememberAppContainer()
    val coroutineScope = rememberCoroutineScope()
    val bookmarkRepo = appContainer.bookmarkRepository
    val annotationRepo = appContainer.annotationRepository
    val planRepo = appContainer.readingPlanRepository
    val historyRepo = appContainer.readingHistoryRepository
    val studyNoteRepo = appContainer.studyNoteRepository
    val studyTrailRepo = appContainer.studyTrailRepository
    var trailSaveTrigger by remember { mutableIntStateOf(0) }
    val isTrailSaved = remember(studyTrail, trailSaveTrigger) {
        studyTrailRepo.isTrailSaved(studyTrail)
    }
    val listState = rememberLazyListState()

    val activePlan = remember { planRepo.getActivePlan() }
    val activeCompletedDaysState = remember(activePlan.id) {
        mutableStateOf(planRepo.getCompletedDayNumbers(activePlan.id))
    }
    val activeCompletedDays = activeCompletedDaysState.value

    // Lock in the specific session day number when opening this chapter
    val sessionDayNumber = remember(currentBookId, currentChapter) {
        planRepo.getSessionDayNumber(activePlan.id)
    }

    var activePlanDay by remember(currentBookId, currentChapter, activeCompletedDays) {
        mutableStateOf(planRepo.getActivePlanDay())
    }

    var isSessionCompletedForPassage by remember(currentBookId, currentChapter) {
        mutableStateOf(false)
    }

    val onMarkDayCompletedLambda: (Int) -> Unit = remember(activePlan.id) {
        { dayNumber ->
            planRepo.markDayCompleted(activePlan.id, dayNumber, true)
            val updatedCompleted = planRepo.getCompletedDayNumbers(activePlan.id)
            activeCompletedDaysState.value = updatedCompleted

            val nextUncompletedDay = activePlan.days.firstOrNull { !updatedCompleted.contains(it.dayNumber) }
            if (nextUncompletedDay != null) {
                planRepo.setSessionDayNumber(activePlan.id, nextUncompletedDay.dayNumber)
            } else {
                planRepo.setSessionDayNumber(activePlan.id, null)
            }
        }
    }

    var hasUserManuallyScrolled by remember(currentBookId, currentChapter) {
        mutableStateOf(false)
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            hasUserManuallyScrolled = true
        }
    }

    val isScrolledToEnd by remember {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount
            totalItems > 1 && !listState.canScrollForward && listState.firstVisibleItemIndex > 0
        }
    }

    LaunchedEffect(isScrolledToEnd, hasUserManuallyScrolled, currentBookId, currentChapter) {
        if (hasUserManuallyScrolled && isScrolledToEnd && !isSessionCompletedForPassage) {
            val dayToMark = sessionDayNumber ?: activePlanDay?.dayNumber
            if (dayToMark != null) {
                val dayObj = activePlan.days.firstOrNull { it.dayNumber == dayToMark }
                val matchesCurrentChapter = dayObj?.let { day ->
                    (day.primaryPassage.bookId.equals(currentBookId, ignoreCase = true) && day.primaryPassage.chapter == currentChapter) ||
                        day.pairedPassages.any { it.bookId.equals(currentBookId, ignoreCase = true) && it.chapter == currentChapter }
                } ?: false

                if (matchesCurrentChapter) {
                    val isAlreadyCompleted = activeCompletedDays.contains(dayToMark)
                    if (!isAlreadyCompleted) {
                        isSessionCompletedForPassage = true
                        onMarkDayCompletedLambda(dayToMark)
                    }
                }
            }
        }
    }

    var isBridgeBannerDismissed by remember(currentBookId, currentChapter) {
        mutableStateOf(false)
    }

    var showBookPicker by remember { mutableStateOf(false) }
    var showFontThemePopover by remember { mutableStateOf(false) }
    var showNarratorSettingsSheet by remember { mutableStateOf(false) }
    var showSoundscapeSheet by remember { mutableStateOf(false) }
    var showReaderGuide by remember { mutableStateOf(false) }
    var readerTipRefreshTrigger by remember { mutableIntStateOf(0) }
    val readerPrefs = appContainer.readerPreferences
    val showReaderQuickTip = remember(readerTipRefreshTrigger) {
        !readerPrefs.isSectionTipDismissed(GuideSection.READER.key)
    }
    var pinnedSplitPassage by remember { mutableStateOf<Triple<String, Int, Int?>?>(null) }
    val isWideSpread = rememberIsWideStudySpread()
    val latestFontSizeSp by rememberUpdatedState(currentFontSizeSp)
    val latestOnFontSizeChanged by rememberUpdatedState(onFontSizeChanged)
    val rawScrollProgress by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            if (total <= 1) {
                0f
            } else {
                val visible = listState.layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
                val maxIndex = (total - visible).coerceAtLeast(1)
                if (!listState.canScrollForward && listState.firstVisibleItemIndex > 0) {
                    1f
                } else {
                    (listState.firstVisibleItemIndex.toFloat() / maxIndex.toFloat()).coerceIn(0f, 1f)
                }
            }
        }
    }
    val smoothScrollProgress by animateFloatAsState(
        targetValue = rawScrollProgress,
        animationSpec = tween(durationMillis = 180),
        label = "ChapterReadProgress"
    )
    var activeVerseForBottomSheet by remember { mutableStateOf<BibleVerse?>(null) }
    var bookmarkRefreshTrigger by remember { mutableIntStateOf(0) }
    var annotationRefreshTrigger by remember { mutableIntStateOf(0) }
    var autoPlayNextChapter by remember { mutableStateOf(false) }
    var lastLoadedChapterKey by remember { mutableStateOf<String?>(null) }

    var currentBook by remember { mutableStateOf<Book?>(null) }
    var verses by remember { mutableStateOf<List<BibleVerse>>(emptyList()) }
    var versesWithThreads by remember { mutableStateOf<Set<String>>(emptySet()) }
    val studyNoteVerseNumbers = remember(currentBookId, currentChapter) {
        studyNoteRepo.getStudyNoteVerseNumbers(currentBookId, currentChapter)
    }
    val bookOverview = remember(currentBookId) { studyNoteRepo.getBookOverview(currentBookId) }
    var chapterAnnotations by remember(currentBookId, currentChapter, annotationRefreshTrigger) {
        mutableStateOf(annotationRepo.getAnnotationsForChapter(currentBookId, currentChapter))
    }
    var prevChapterRef by remember { mutableStateOf<ChapterReference?>(null) }
    var nextChapterRef by remember { mutableStateOf<ChapterReference?>(null) }
    var currentBookOrder by remember { mutableIntStateOf(1) }
    var chapterArcs by remember { mutableStateOf<List<ChapterBookArc>>(emptyList()) }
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

    LaunchedEffect(currentBookId, currentChapter, activeTranslation) {
        val newChapterKey = "$currentBookId $currentChapter"
        val wasAutoPlay = autoPlayNextChapter
        autoPlayNextChapter = false

        if (lastLoadedChapterKey != null && lastLoadedChapterKey != newChapterKey && !wasAutoPlay) {
            audioController.stop()
        }
        lastLoadedChapterKey = newChapterKey

        isLoading = true
        currentBook = BibleRepository.getBookById(currentBookId)
        val bsbVerses = BibleRepository.getVerses(currentBookId, currentChapter)
        verses = if (activeTranslation == BibleTranslation.BSB) {
            bsbVerses
        } else {
            val altMap = StudyLibraryRepository.getChapterTexts(activeTranslation, currentBookId, currentChapter)
            bsbVerses.map { v ->
                val altText = altMap[v.verseNumber]
                if (!altText.isNullOrBlank()) {
                    v.copy(text = altText, translation = activeTranslation.code)
                } else {
                    v
                }
            }
        }
        versesWithThreads = BibleRepository.getVersesWithThreadsInChapter(currentBookId, currentChapter)
        chapterAnnotations = annotationRepo.getAnnotationsForChapter(currentBookId, currentChapter)
        prevChapterRef = BibleRepository.getPreviousChapter(currentBookId, currentChapter)
        nextChapterRef = BibleRepository.getNextChapter(currentBookId, currentChapter)
        val (order, arcs) = BibleRepository.getChapterBookConnections(currentBookId, currentChapter)
        currentBookOrder = order
        chapterArcs = arcs
        isLoading = false

        if (targetVerseNumber == null && !audioController.isPlaying && !audioController.isPaused) {
            listState.scrollToItem(0)
        }

        if (wasAutoPlay && verses.isNotEmpty()) {
            audioController.playChapter(
                bookId = currentBookId,
                chapter = currentChapter,
                verses = verses,
                startVerseIndex = 0,
                translation = activeTranslation,
                bookName = currentBook?.name ?: currentBookId
            )
        }
    }

    LaunchedEffect(currentBookId, currentChapter, verses, isLoading) {
        if (!isLoading && verses.isNotEmpty()) {
            val firstVerse = verses.first()
            historyRepo.recordVisit(
                ReadingHistoryItem(
                    bookId = currentBookId,
                    bookName = currentBook?.name ?: currentBookId,
                    chapter = currentChapter,
                    verseNumber = targetVerseNumber ?: 1,
                    previewSnippet = firstVerse.plainText,
                    visitedAtEpochMs = System.currentTimeMillis()
                )
            )
            appContainer.studyChronicleRepository.recordChapterRead(currentBookId, currentChapter)
            appContainer.notifyStudyDataChanged()
        }
    }

    val hasChapterScene = remember(currentBookId, currentChapter) {
        ScriptureScenesCatalog.findByChapter(currentBookId, currentChapter) != null
    }
    val showThreadBridgeBanner = remember(activePlanDay, currentBookId, currentChapter, cleanReaderMode, isBridgeBannerDismissed) {
        val isDayActive = activePlanDay?.let { day ->
            (day.primaryPassage.bookId == currentBookId && day.primaryPassage.chapter == currentChapter) ||
                day.pairedPassages.any { it.bookId == currentBookId && it.chapter == currentChapter }
        } ?: false
        !cleanReaderMode && isDayActive && !isBridgeBannerDismissed
    }
    val versesStartIndex = computeReaderHeaderItemCount(
        showReaderQuickTip = showReaderQuickTip,
        cleanReaderMode = cleanReaderMode,
        hasBookOverview = bookOverview != null,
        hasChapterArcs = chapterArcs.isNotEmpty(),
        hasVerses = verses.isNotEmpty(),
        hasChapterScene = hasChapterScene,
        showThreadBridgeBanner = showThreadBridgeBanner
    )

    LaunchedEffect(verses, targetVerseNumber, isLoading, versesStartIndex) {
        if (!isLoading && verses.isNotEmpty() && targetVerseNumber != null) {
            val targetIndex = verses.indexOfFirst { it.verseNumber == targetVerseNumber }
            if (targetIndex != -1) {
                val itemIndex = versesStartIndex + targetIndex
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

    // Auto-scroll list when active audio verse advances (Studio Audio or Offline TTS)
    val activeSpokenVerse = audioController.activeVerseNumber
    LaunchedEffect(activeSpokenVerse, versesStartIndex) {
        if (activeSpokenVerse != null && verses.isNotEmpty() && (audioController.isPlaying || audioController.isPaused)) {
            val targetIndex = verses.indexOfFirst { it.verseNumber == activeSpokenVerse }
            if (targetIndex != -1) {
                val listIndex = versesStartIndex + targetIndex
                val layoutInfo = listState.layoutInfo
                val visibleItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == listIndex }
                val isComfortablyVisible = visibleItem != null &&
                    visibleItem.offset >= layoutInfo.viewportStartOffset &&
                    (visibleItem.offset + visibleItem.size) <= (layoutInfo.viewportEndOffset - 80)
                if (!isComfortablyVisible) {
                    listState.animateScrollToItem(index = listIndex, scrollOffset = -120)
                }
            }
        }
    }

    LaunchedEffect(verses, openBottomSheetOnVerseNumber, isLoading) {
        if (!isLoading && verses.isNotEmpty() && openBottomSheetOnVerseNumber != null) {
            val targetVerse = verses.firstOrNull { it.verseNumber == openBottomSheetOnVerseNumber }
            if (targetVerse != null) {
                activeVerseForBottomSheet = targetVerse
            }
        }
    }

    val renderScripturePane: @Composable () -> Unit = {
        ScriptureContent(
            isLoading = isLoading,
            verses = verses,
            currentBook = currentBook,
            currentBookId = currentBookId,
            currentChapter = currentChapter,
            currentTheme = currentTheme,
            wordsOfChristEnabled = wordsOfChristEnabled,
            cleanReaderMode = cleanReaderMode,
            lineSpacingMode = lineSpacingMode,
            useSerifScripture = useSerifScripture,
            showVerseNumbers = showVerseNumbers,
            dropCapEnabled = dropCapEnabled,
            activePlanDay = activePlanDay,
            activeCompletedDays = activeCompletedDays,
            onMarkDayCompleted = { dayNum -> onMarkDayCompletedLambda(dayNum) },
            isBridgeBannerDismissed = isBridgeBannerDismissed,
            showReaderQuickTip = showReaderQuickTip,
            onOpenGuide = { showReaderGuide = true },
            onDismissReaderQuickTip = {
                readerPrefs.dismissSectionTip(GuideSection.READER.key)
                readerTipRefreshTrigger++
            },
            listState = listState,
            currentFontSizeSp = currentFontSizeSp,
            versesWithThreads = versesWithThreads,
            studyNoteVerseNumbers = studyNoteVerseNumbers,
            bookOverview = bookOverview,
            currentBookOrder = currentBookOrder,
            chapterArcs = chapterArcs,
            chapterAnnotations = chapterAnnotations,
            activeVerseForBottomSheet = activeVerseForBottomSheet,
            pulseVerseNumber = pulseVerseNumber,
            pulseAlphaValue = pulseAlpha.value,
            audioController = audioController,
            prevChapterRef = prevChapterRef,
            nextChapterRef = nextChapterRef,
            onExploreAnchorVerse = { anchorVerse ->
                activeVerseForBottomSheet = anchorVerse
            },
            onDismissBridgeBanner = {
                isBridgeBannerDismissed = true
            },
            onAddTrailIntersection = onAddTrailIntersection,
            onVerseClick = { verse ->
                activeVerseForBottomSheet = verse
                val verseIndex = verses.indexOfFirst { it.canonicalKey == verse.canonicalKey }
                if (verseIndex != -1) {
                    val targetIndex = versesStartIndex + verseIndex
                    if (listState.layoutInfo.visibleItemsInfo.none { it.index == targetIndex }) {
                        coroutineScope.launch {
                            listState.animateScrollToItem(targetIndex)
                        }
                    }
                }
            },
            onChapterChanged = onChapterChanged,
            onOpenSideBySide = if (isWideSpread) {
                { bId, ch, vNum ->
                    pinnedSplitPassage = Triple(bId, ch, vNum)
                    activeVerseForBottomSheet = null
                }
            } else {
                null
            },
            onClearTrail = onClearTrail
        )
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        // Book & Chapter & Translation Picker Pill ("John 1 • BSB ▾")
                        // End padding accounts for TopAppBar's 16.dp title inset so long book
                        // names (e.g. Song of Solomon) never collide with the Reader/Study chip.
                        Surface(
                            onClick = { showBookPicker = true },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            tonalElevation = 2.dp,
                            modifier = Modifier.padding(end = 22.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = currentBook?.name ?: currentBookId,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Text(
                                    text = "$currentChapter",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = activeTranslation.code,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Select Book or Chapter",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    actions = {
                        Row(
                            modifier = Modifier.padding(end = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Reader vs. Study Mode Toggle Chip
                            val chipBgColor by animateColorAsState(
                                targetValue = if (cleanReaderMode) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                animationSpec = tween(250),
                                label = "ReaderModeChipBg"
                            )
                            val chipBorderColor by animateColorAsState(
                                targetValue = if (cleanReaderMode) AntiqueGold.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                animationSpec = tween(250),
                                label = "ReaderModeChipBorder"
                            )
                            val chipTextColor by animateColorAsState(
                                targetValue = if (cleanReaderMode) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                animationSpec = tween(250),
                                label = "ReaderModeChipText"
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = chipBgColor,
                                border = BorderStroke(1.dp, chipBorderColor),
                                modifier = Modifier.clickable { onCleanReaderModeToggle(!cleanReaderMode) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (cleanReaderMode) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                            contentDescription = "Reader Mode",
                                            tint = chipTextColor,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    } else {
                                        CrossThreadsMark(
                                            modifier = Modifier.size(13.dp),
                                            tint = chipTextColor
                                        )
                                    }
                                    Text(
                                        text = if (cleanReaderMode) "Reader" else "Study",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = chipTextColor,
                                        maxLines = 1
                                    )
                                }
                            }

                            // Open Bible Split View Toggle (Wide screens / unfolded foldables only)
                            if (isWideSpread) {
                                IconButton(
                                    onClick = {
                                        if (pinnedSplitPassage == null) {
                                            pinnedSplitPassage = Triple(currentBookId, currentChapter, null)
                                            activeVerseForBottomSheet = null
                                        } else {
                                            pinnedSplitPassage = null
                                        }
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ViewColumn,
                                        contentDescription = "Open Bible Split View",
                                        tint = if (pinnedSplitPassage != null) AntiqueGold else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            // Read Aloud Headphones Button
                            IconButton(
                                onClick = {
                                    if (audioController.isPlaying) {
                                        audioController.pause()
                                    } else if (audioController.isPaused) {
                                        audioController.resume()
                                    } else if (audioController.isBuffering) {
                                        audioController.stop()
                                    } else {
                                        audioController.playChapter(
                                            bookId = currentBookId,
                                            chapter = currentChapter,
                                            verses = verses,
                                            startVerseIndex = 0,
                                            translation = activeTranslation,
                                            bookName = currentBook?.name ?: currentBookId
                                        )
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Headphones,
                                    contentDescription = "Read Aloud",
                                    tint = if (audioController.isPlaying || audioController.isPaused || audioController.isBuffering) AntiqueGold else MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // "Aa" Font & Theme Popover Button
                            IconButton(
                                onClick = { showFontThemePopover = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TextFields,
                                    contentDescription = "Text Settings",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )

                // Return to Trivia Pill (Shown when navigating from trivia "Read in Context")
                if (returnToTriviaLabel != null) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = AntiqueGold.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, AntiqueGold),
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clickable { onReturnToTrivia() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = returnToTriviaLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // Study Trail Bar (Shown in Study Mode when user has jumped across 2 or more verses)
                if (!cleanReaderMode && studyTrail.size >= 2) {
                    StudyTrailBar(
                        studyTrail = studyTrail,
                        isTrailSaved = isTrailSaved,
                        onSelectTrailStop = onSelectTrailStop,
                        onClearTrail = onClearTrail,
                        onSaveTrail = { stops ->
                            onSaveTrail(stops)
                            trailSaveTrigger++
                        }
                    )
                }

                // Antique Gold Reading Progress Hairline
                if (!isLoading && verses.isNotEmpty()) {
                    LinearProgressIndicator(
                        progress = { smoothScrollProgress },
                        color = AntiqueGold,
                        trackColor = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                    )
                }
            }
        },
        bottomBar = {
            if (audioController.isPlaying || audioController.isPaused || audioController.isBuffering) {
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
                    onClose = { audioController.stop() },
                    isBuffering = audioController.isBuffering,
                    narratorLabel = audioController.narratorLabel,
                    currentPositionMs = audioController.currentPositionMs,
                    durationMs = audioController.durationMs,
                    onSeekTo = { audioController.seekTo(it) }
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .scriptoriumBackground(currentTheme)
                .pointerInput(Unit) {
                    // Only intercept two-finger pinch-to-zoom so 1-finger scrolling stays native
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount >= 2) {
                                val zoomChange = event.calculateZoom()
                                if (zoomChange != 1f) {
                                    val updatedSize = (latestFontSizeSp * zoomChange).coerceIn(14f, 28f)
                                    latestOnFontSizeChanged(updatedSize)
                                    event.changes.forEach { change ->
                                        if (change.pressed) change.consume()
                                    }
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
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
                        renderScripturePane()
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
                                activeTranslation = activeTranslation,
                                onSelectTranslation = onTranslationChanged,
                                onSearchWordInBible = onSearchWordInBible,
                                studyTrail = studyTrail,
                                onSelectTrailStop = { index, stop ->
                                    onSelectTrailStop(index, stop)
                                },
                                onToggleBookmark = {
                                    bookmarkRepo.toggleBookmark(verse.canonicalKey)
                                    bookmarkRefreshTrigger++
                                    appContainer.notifyStudyDataChanged()
                                },
                                onJumpToVerse = { targetBookId, ch, verseNum, targetBookName ->
                                    onAddTrailIntersection(verse, targetBookId, ch, verseNum, targetBookName)
                                },
                                onOpenSideBySide = { targetBookId, ch, verseNum ->
                                    pinnedSplitPassage = Triple(targetBookId, ch, verseNum)
                                    activeVerseForBottomSheet = null
                                },
                                onListenFromHere = {
                                    val startIndex = verses.indexOfFirst { it.verseNumber == verse.verseNumber }
                                    if (startIndex != -1) {
                                        audioController.playChapter(currentBookId, currentChapter, verses, startIndex, forceTts = true, translation = activeTranslation)
                                    }
                                },
                                onAnnotationChanged = {
                                    annotationRefreshTrigger++
                                    appContainer.notifyStudyDataChanged()
                                },
                                onClose = {
                                    activeVerseForBottomSheet = null
                                }
                            )
                        }
                    }
                }
            } else if (isWideScreen && pinnedSplitPassage != null) {
                val (splitBookId, splitChapter, splitVerseNum) = pinnedSplitPassage!!
                // Open Bible Dual-Passage Split View (50 / 50)
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(0.5f)
                            .fillMaxHeight()
                    ) {
                        renderScripturePane()
                    }

                    VerticalDivider(
                        color = AntiqueGold.copy(alpha = 0.35f),
                        thickness = 1.dp
                    )

                    SplitPassagePane(
                        bookId = splitBookId,
                        chapter = splitChapter,
                        targetVerseNumber = splitVerseNum,
                        currentTheme = currentTheme,
                        fontSizeSp = currentFontSizeSp,
                        wordsOfChristEnabled = wordsOfChristEnabled,
                        lineSpacingMode = lineSpacingMode,
                        useSerifScripture = useSerifScripture,
                        showVerseNumbers = showVerseNumbers,
                        activeTranslation = activeTranslation,
                        onChangePassage = { newBookId, newCh, newV ->
                            pinnedSplitPassage = Triple(newBookId, newCh, newV)
                        },
                        onSwapWithPrimary = {
                            val oldPrimaryBook = currentBookId
                            val oldPrimaryChapter = currentChapter
                            pinnedSplitPassage = Triple(oldPrimaryBook, oldPrimaryChapter, null)
                            onChapterChanged(splitBookId, splitChapter, splitVerseNum)
                        },
                        onClose = { pinnedSplitPassage = null },
                        modifier = Modifier
                            .weight(0.5f)
                            .fillMaxHeight()
                    )
                }
            } else {
                // Single-Pane Content (Compact Mobile Layout)
                Box(modifier = Modifier.fillMaxSize()) {
                    renderScripturePane()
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
                            activeTranslation = activeTranslation,
                            onSelectTranslation = onTranslationChanged,
                            onSearchWordInBible = onSearchWordInBible,
                            studyTrail = studyTrail,
                            onSelectTrailStop = { index, stop ->
                                onSelectTrailStop(index, stop)
                            },
                            onToggleBookmark = {
                                bookmarkRepo.toggleBookmark(verse.canonicalKey)
                                bookmarkRefreshTrigger++
                                appContainer.notifyStudyDataChanged()
                            },
                            onJumpToVerse = { targetBookId, ch, verseNum, targetBookName ->
                                onAddTrailIntersection(verse, targetBookId, ch, verseNum, targetBookName)
                                activeVerseForBottomSheet = null
                            },
                            onListenFromHere = {
                                val startIndex = verses.indexOfFirst { it.verseNumber == verse.verseNumber }
                                if (startIndex != -1) {
                                    audioController.playChapter(currentBookId, currentChapter, verses, startIndex, forceTts = true, translation = activeTranslation)
                                }
                            },
                            onAnnotationChanged = {
                                annotationRefreshTrigger++
                                appContainer.notifyStudyDataChanged()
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
            lineSpacingMode = lineSpacingMode,
            useSerifScripture = useSerifScripture,
            showVerseNumbers = showVerseNumbers,
            dropCapEnabled = dropCapEnabled,
            activeTranslation = activeTranslation,
            availableVoices = audioController.availableVoices,
            selectedVoiceName = audioController.selectedVoiceName,
            activeSoundscapeLabel = soundscapeController?.let {
                if (it.isPlaying) it.selectedSoundscape.title else "Off"
            },
            onThemeSelected = onThemeChanged,
            onFontSizeChanged = onFontSizeChanged,
            onLineSpacingSelected = onLineSpacingChanged,
            onUseSerifToggle = onUseSerifToggle,
            onShowVerseNumbersToggle = onShowVerseNumbersToggle,
            onDropCapToggle = onDropCapToggle,
            onTranslationSelected = onTranslationChanged,
            onWordsOfChristToggle = onWordsOfChristToggle,
            onVoiceSelected = { voiceName -> audioController.selectVoice(voiceName) },
            onOpenNarratorSettings = { showNarratorSettingsSheet = true },
            onOpenSoundscape = if (soundscapeController != null) {
                { showSoundscapeSheet = true }
            } else {
                null
            },
            onDismissRequest = { showFontThemePopover = false }
        )
    }

    if (showNarratorSettingsSheet) {
        NarratorSettingsSheet(
            audioController = audioController,
            soundscapeController = soundscapeController,
            onOpenSoundscape = if (soundscapeController != null) {
                { showSoundscapeSheet = true }
            } else {
                null
            },
            currentBookId = currentBookId,
            currentBookName = currentBook?.name ?: currentBookId,
            currentBookChapters = currentBook?.totalChapters ?: 0,
            onDismissRequest = { showNarratorSettingsSheet = false }
        )
    }

    if (showSoundscapeSheet && soundscapeController != null) {
        SoundscapeSheet(
            soundscapeController = soundscapeController,
            onDismissRequest = { showSoundscapeSheet = false }
        )
    }

    if (showReaderGuide) {
        SectionGuideSheet(
            initialSection = GuideSection.READER,
            primaryActionLabel = if (verses.isNotEmpty()) "Try Tapping Verse 1 Now" else null,
            onPrimaryAction = {
                verses.firstOrNull()?.let { activeVerseForBottomSheet = it }
            },
            onResetTips = {
                readerPrefs.resetAllSectionTips()
                readerTipRefreshTrigger++
            },
            onDismissRequest = { showReaderGuide = false }
        )
    }
}
