package com.crossthreads.bible.ui.reader

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.crossthreads.bible.data.model.CrossReference
import com.crossthreads.bible.data.model.ScriptureScenesCatalog
import com.crossthreads.bible.data.model.TrailStop
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.data.repository.BibleTranslation
import com.crossthreads.bible.di.rememberAppContainer
import com.crossthreads.bible.ui.common.JournalEntryDialog
import com.crossthreads.bible.ui.common.SceneDetailDialog
import com.crossthreads.bible.ui.common.scriptoriumScrollStabilizer
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.CrossThreadsMark
import com.crossthreads.bible.ui.theme.ThemeMode
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntersectionsBottomSheet(
    verse: BibleVerse,
    isBookmarked: Boolean,
    currentTheme: ThemeMode = ThemeMode.DARK,
    wordsOfChristEnabled: Boolean = true,
    activeTranslation: BibleTranslation = BibleTranslation.BSB,
    onSelectTranslation: (BibleTranslation) -> Unit = {},
    onSearchWordInBible: ((String) -> Unit)? = null,
    onToggleBookmark: () -> Unit,
    onJumpToVerse: (String, Int, Int, String) -> Unit,
    onOpenSideBySide: ((String, Int, Int) -> Unit)? = null,
    onListenFromHere: () -> Unit = {},
    onAnnotationChanged: () -> Unit = {},
    studyTrail: List<TrailStop> = emptyList(),
    onSelectTrailStop: (Int, TrailStop) -> Unit = { _, _ -> },
    onDismissRequest: () -> Unit
) {
    val lazyListState = rememberLazyListState()
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = false,
        confirmValueChange = { targetValue ->
            if (targetValue == SheetValue.PartiallyExpanded) {
                lazyListState.firstVisibleItemIndex == 0 &&
                    lazyListState.firstVisibleItemScrollOffset == 0 &&
                    !lazyListState.isScrollInProgress
            } else {
                true
            }
        }
    )
    val coroutineScope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight(0.92f)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .scriptoriumScrollStabilizer(sheetState = sheetState, coroutineScope = coroutineScope)
        ) {
            IntersectionsPaneContent(
                verse = verse,
                isBookmarked = isBookmarked,
                currentTheme = currentTheme,
                wordsOfChristEnabled = wordsOfChristEnabled,
                activeTranslation = activeTranslation,
                onSelectTranslation = onSelectTranslation,
                onSearchWordInBible = onSearchWordInBible,
                onToggleBookmark = onToggleBookmark,
                onJumpToVerse = onJumpToVerse,
                onListenFromHere = onListenFromHere,
                onAnnotationChanged = onAnnotationChanged,
                onClose = onDismissRequest,
                lazyListState = lazyListState,
                studyTrail = studyTrail,
                onSelectTrailStop = onSelectTrailStop,
                onExpandSheet = {
                    coroutineScope.launch { sheetState.expand() }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntersectionsPaneContent(
    verse: BibleVerse,
    isBookmarked: Boolean,
    currentTheme: ThemeMode = ThemeMode.DARK,
    wordsOfChristEnabled: Boolean = true,
    activeTranslation: BibleTranslation = BibleTranslation.BSB,
    onSelectTranslation: (BibleTranslation) -> Unit = {},
    onSearchWordInBible: ((String) -> Unit)? = null,
    onToggleBookmark: () -> Unit,
    onJumpToVerse: (String, Int, Int, String) -> Unit,
    onOpenSideBySide: ((String, Int, Int) -> Unit)? = null,
    onListenFromHere: () -> Unit = {},
    onAnnotationChanged: () -> Unit = {},
    onClose: () -> Unit = {},
    lazyListState: LazyListState = rememberLazyListState(),
    onExpandSheet: () -> Unit = {},
    studyTrail: List<TrailStop> = emptyList(),
    onSelectTrailStop: (Int, TrailStop) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContainer = rememberAppContainer()
    val annotationRepo = appContainer.annotationRepository
    val studyNoteRepo = appContainer.studyNoteRepository
    val cloudSyncRepo = appContainer.cloudSyncRepository
    val guidedRepo = appContainer.guidedPerspectivesRepository
    val journalRepo = appContainer.journalRepository
    val dictRepo = appContainer.bibleDictionaryRepository
    val sheetScope = rememberCoroutineScope()
    val dictionaryMatches = remember(verse.canonicalKey) {
        dictRepo.findTermsInVerseText(verse.plainText, maxResults = 6)
    }

    var annotationRefreshTrigger by remember { mutableIntStateOf(0) }
    val currentAnnotation = remember(verse.canonicalKey, annotationRefreshTrigger) {
        annotationRepo.getAnnotation(verse.canonicalKey)
    }

    var noteInputText by remember(verse.canonicalKey, currentAnnotation) {
        mutableStateOf(currentAnnotation?.noteText ?: "")
    }
    var isNoteExpanded by remember(verse.canonicalKey, currentAnnotation) {
        mutableStateOf(!currentAnnotation?.noteText.isNullOrEmpty())
    }

    var connectedVerses by remember { mutableStateOf<List<Pair<CrossReference, BibleVerse>>>(emptyList()) }
    var selectedThreadTestament by remember { mutableStateOf("ALL") }
    var showThreadMap by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(true) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showCompareDialog by remember { mutableStateOf(false) }
    var showWordStudyDialog by remember { mutableStateOf(false) }
    var wordStudyInitialDictQuery by remember { mutableStateOf("") }
    var showJournalDialog by remember { mutableStateOf(false) }
    var showAskDialog by remember { mutableStateOf(false) }
    var showThreadLegend by remember { mutableStateOf(false) }

    val filteredThreads = remember(connectedVerses, selectedThreadTestament) {
        when (selectedThreadTestament) {
            "OT" -> connectedVerses.filter { isOldTestament(it.second.bookId) }
            "NT" -> connectedVerses.filter { !isOldTestament(it.second.bookId) }
            else -> connectedVerses
        }
    }

    val curatedStudyNote = remember(verse.canonicalKey, verse.bookId, verse.chapter, verse.verseNumber) {
        studyNoteRepo.getStudyNote(verse)
    }
    var reflectionRefreshTrigger by remember { mutableIntStateOf(0) }
    val communityReflections = remember(verse.canonicalKey, reflectionRefreshTrigger) {
        cloudSyncRepo.getAllReflectionsForVerse(verse.canonicalKey)
    }
    var reflectionInputText by remember(verse.canonicalKey) { mutableStateOf("") }

    val matchingScene = remember(verse.canonicalKey) {
        ScriptureScenesCatalog.findByCanonicalKey(verse.canonicalKey)
            ?: ScriptureScenesCatalog.findByVerse(verse.bookId, verse.chapter, verse.verseNumber)
    }
    var showSceneDetailInSheet by remember { mutableStateOf(false) }
    val wordsOfChristColor = getWordsOfChristColor(currentTheme)

    LaunchedEffect(verse.canonicalKey) {
        isLoading = true
        connectedVerses = BibleRepository.getConnectedVerses(verse.canonicalKey)
        isLoading = false
    }

    LazyColumn(
        state = lazyListState,
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        stickyHeader(key = "header_${verse.canonicalKey}") {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            CrossThreadsMark(
                                modifier = Modifier.size(20.dp),
                                tint = AntiqueGold
                            )
                            Text(
                                text = "Scripture Intersections",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            if (connectedVerses.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AntiqueGold.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "${connectedVerses.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    HorizontalDivider()
                }
            }
        }

        if (matchingScene != null) {
            item(key = "illuminated_scene_card_${verse.canonicalKey}") {
                IlluminatedSceneBannerCard(
                    scene = matchingScene,
                    onClick = { showSceneDetailInSheet = true }
                )
            }
        }

        item(key = "verse_card_${verse.canonicalKey}") {
            SelectedVerseAnnotationCard(
                verse = verse,
                isBookmarked = isBookmarked,
                wordsOfChristEnabled = wordsOfChristEnabled,
                wordsOfChristColor = wordsOfChristColor,
                currentAnnotation = currentAnnotation,
                noteInputText = noteInputText,
                isNoteExpanded = isNoteExpanded,
                onNoteInputChange = { noteInputText = it },
                onToggleNoteExpanded = { isNoteExpanded = !isNoteExpanded },
                onSelectHighlight = { newColor ->
                    annotationRepo.setHighlight(verse.canonicalKey, newColor)
                    annotationRefreshTrigger++
                    appContainer.notifyStudyDataChanged()
                    onAnnotationChanged()
                },
                onSaveNote = {
                    annotationRepo.saveNote(verse.canonicalKey, noteInputText)
                    annotationRefreshTrigger++
                    appContainer.notifyStudyDataChanged()
                    onAnnotationChanged()
                },
                onDeleteNote = {
                    annotationRepo.deleteNote(verse.canonicalKey)
                    noteInputText = ""
                    isNoteExpanded = false
                    annotationRefreshTrigger++
                    appContainer.notifyStudyDataChanged()
                    onAnnotationChanged()
                },
                onOpenJournalDialog = { showJournalDialog = true },
                onOpenShareDialog = { showShareDialog = true },
                onOpenCompareDialog = { showCompareDialog = true },
                onOpenWordStudyDialog = {
                    wordStudyInitialDictQuery = ""
                    showWordStudyDialog = true
                },
                onOpenAskDialog = { showAskDialog = true },
                dictionaryMatches = dictionaryMatches,
                onOpenDictionaryTerm = { term ->
                    wordStudyInitialDictQuery = term
                    showWordStudyDialog = true
                },
                onListenFromHere = onListenFromHere,
                onToggleBookmark = onToggleBookmark
            )
        }

        if (curatedStudyNote != null) {
            item(key = "curated_study_note_${verse.canonicalKey}") {
                CuratedStudyNoteCard(studyNote = curatedStudyNote)
            }
        }

        item(key = "community_reflections_${verse.canonicalKey}") {
            CommunityReflectionsCard(
                reflections = communityReflections,
                isCloudSyncEnabled = cloudSyncRepo.isCloudSyncEnabled,
                reflectionInputText = reflectionInputText,
                onReflectionInputChange = { reflectionInputText = it },
                onAddReflection = {
                    if (reflectionInputText.isNotBlank()) {
                        cloudSyncRepo.saveLocalReflection(verse.canonicalKey, reflectionInputText)
                        reflectionInputText = ""
                        reflectionRefreshTrigger++
                    }
                }
            )
        }

        if (studyTrail.size >= 2) {
            item(key = "sheet_study_trail_strip") {
                SessionStudyTrailStrip(
                    studyTrail = studyTrail,
                    onSelectTrailStop = onSelectTrailStop
                )
            }
        }

        item(key = "guided_perspectives_strip_${verse.canonicalKey}") {
            GuidedPerspectivesStrip(
                guidedRepo = guidedRepo,
                onJumpToVerse = onJumpToVerse
            )
        }

        item(key = "section_title_${verse.canonicalKey}") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onExpandSheet() }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "CONNECTED THREADS (${connectedVerses.size})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "How Threads Are Classified",
                        tint = AntiqueGold.copy(alpha = 0.8f),
                        modifier = Modifier
                            .size(15.dp)
                            .clickable { showThreadLegend = true }
                    )
                }

                if (connectedVerses.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            onClick = { showThreadMap = true },
                            shape = RoundedCornerShape(8.dp),
                            color = if (showThreadMap) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (showThreadMap) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "Map",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (showThreadMap) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            onClick = { showThreadMap = false },
                            shape = RoundedCornerShape(8.dp),
                            color = if (!showThreadMap) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (!showThreadMap) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "List",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (!showThreadMap) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        if (connectedVerses.isNotEmpty() && showThreadMap) {
            item(key = "thread_constellation_map_${verse.canonicalKey}") {
                CrossThreadGraphCard(
                    anchorVerse = verse,
                    connectedVerses = connectedVerses,
                    onJumpToVerse = onJumpToVerse,
                    onOpenSideBySide = onOpenSideBySide
                )
            }
        }

        if (connectedVerses.isNotEmpty()) {
            item(key = "thread_testament_filter_${verse.canonicalKey}") {
                ThreadTestamentFilterRow(
                    connectedVerses = connectedVerses,
                    selectedThreadTestament = selectedThreadTestament,
                    onSelectTestament = { selectedThreadTestament = it }
                )
            }
        }

        if (isLoading) {
            item(key = "loading_indicator") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AntiqueGold)
                }
            }
        } else if (filteredThreads.isEmpty()) {
            item(key = "empty_threads") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No cross-references match the selected filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            itemsIndexed(
                items = filteredThreads,
                key = { index, (ref, targetVerse) -> "${index}_${ref.fromVerseKey}_${ref.toVerseKey}_${targetVerse.verseKey}" }
            ) { _, (ref, targetVerse) ->
                CrossReferenceCard(
                    originBookId = verse.bookId,
                    ref = ref,
                    targetVerse = targetVerse,
                    currentTheme = currentTheme,
                    wordsOfChristEnabled = wordsOfChristEnabled,
                    originCanonicalKey = verse.canonicalKey,
                    originPlainText = verse.plainText,
                    onJumpToVerse = {
                        onJumpToVerse(
                            targetVerse.bookId,
                            targetVerse.chapter,
                            targetVerse.verseNumber,
                            targetVerse.bookName
                        )
                    },
                    onOpenSideBySide = onOpenSideBySide?.let { openSplit ->
                        {
                            openSplit(
                                targetVerse.bookId,
                                targetVerse.chapter,
                                targetVerse.verseNumber
                            )
                        }
                    }
                )
            }
        }
    }

    if (showShareDialog) {
        VerseShareCardDialog(
            verse = verse,
            connectedVerses = connectedVerses,
            initialTheme = currentTheme,
            wordsOfChristEnabled = wordsOfChristEnabled,
            onNavigateToVerse = { bId, ch, vNum ->
                showShareDialog = false
                sheetScope.launch {
                    val targetName = BibleRepository.getBooks()
                        .firstOrNull { it.id.equals(bId, ignoreCase = true) }?.name ?: bId
                    onJumpToVerse(bId, ch, vNum, targetName)
                }
            },
            onDismissRequest = { showShareDialog = false }
        )
    }

    if (showCompareDialog) {
        TranslationCompareSheet(
            verse = verse,
            activeTranslation = activeTranslation,
            currentTheme = currentTheme,
            wordsOfChristEnabled = wordsOfChristEnabled,
            onSelectTranslation = onSelectTranslation,
            onDismissRequest = { showCompareDialog = false }
        )
    }

    if (showWordStudyDialog) {
        WordStudySheet(
            anchorVerse = verse,
            initialTab = 0,
            initialDictionaryQuery = wordStudyInitialDictQuery,
            onJumpToVerse = onJumpToVerse,
            onSearchWordInBible = onSearchWordInBible,
            onDismissRequest = {
                showWordStudyDialog = false
                wordStudyInitialDictQuery = ""
            }
        )
    }

    if (showAskDialog) {
        AskScriptoriumSheet(
            verse = verse,
            activeTranslation = activeTranslation,
            onDismissRequest = { showAskDialog = false }
        )
    }

    if (showJournalDialog) {
        JournalEntryDialog(
            anchorVerse = verse,
            onSaveEntry = { entry ->
                journalRepo.saveEntry(entry)
                appContainer.notifyStudyDataChanged()
                Toast.makeText(context, "Journal entry saved to Saved Hub!", Toast.LENGTH_SHORT).show()
            },
            onDismissRequest = { showJournalDialog = false }
        )
    }

    if (showSceneDetailInSheet && matchingScene != null) {
        SceneDetailDialog(
            scene = matchingScene,
            onNavigateToVerse = { bId, ch, vNum ->
                showSceneDetailInSheet = false
                onJumpToVerse(bId, ch, vNum, "${bId.uppercase(Locale.US)} $ch:$vNum")
            },
            onDismissRequest = { showSceneDetailInSheet = false }
        )
    }

    if (showThreadLegend) {
        AlertDialog(
            onDismissRequest = { showThreadLegend = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "How Threads Are Classified",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "CrossThreads distinguishes verbatim quotations from echoes, parallels, and thematic connections:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(
                        "Direct OT Quote / Quoted in NT" to "Verbatim multi-word wording shared across Old and New Testaments (5+ matching words in sequence).",
                        "OT Allusion / NT Echo" to "Strong cross-testament verbal echo or shared phrase pointing back or forward.",
                        "Gospel / OT / NT Parallel" to "Same event, law, prophecy, or teaching recounted in parallel passages.",
                        "Thematic Link" to "Shared biblical motif, doctrine, or spiritual theme illuminating the verse."
                    ).forEach { (badge, explanation) ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold
                            )
                            Text(
                                text = explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThreadLegend = false }) {
                    Text("Got It", color = AntiqueGold, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
