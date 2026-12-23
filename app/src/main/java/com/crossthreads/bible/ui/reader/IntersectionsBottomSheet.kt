package com.crossthreads.bible.ui.reader

import android.widget.Toast
import java.util.Locale
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.CloudSyncMeta
import com.crossthreads.bible.data.model.CommunityTrailReflection
import com.crossthreads.bible.data.model.CrossReference
import com.crossthreads.bible.data.model.HighlightColor
import com.crossthreads.bible.data.model.PerspectiveLens
import com.crossthreads.bible.data.model.ScriptureScene
import com.crossthreads.bible.data.model.ScriptureScenesCatalog
import com.crossthreads.bible.data.model.SyncState
import com.crossthreads.bible.data.model.TrailStop
import com.crossthreads.bible.ui.common.SceneDetailDialog
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import com.crossthreads.bible.data.repository.AnnotationRepository
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.data.repository.CloudSyncRepository
import com.crossthreads.bible.data.repository.GuidedPerspectivesRepository
import com.crossthreads.bible.data.repository.JournalRepository
import com.crossthreads.bible.data.repository.StudyNoteRepository
import com.crossthreads.bible.di.rememberAppContainer
import com.crossthreads.bible.ui.common.JournalEntryDialog
import com.crossthreads.bible.ui.common.scriptoriumScrollStabilizer
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.ThemeMode
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntersectionsBottomSheet(
    verse: BibleVerse,
    isBookmarked: Boolean,
    currentTheme: ThemeMode = ThemeMode.DARK,
    wordsOfChristEnabled: Boolean = true,
    onToggleBookmark: () -> Unit,
    onJumpToVerse: (String, Int, Int, String) -> Unit,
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
                onToggleBookmark = onToggleBookmark,
                onJumpToVerse = onJumpToVerse,
                onListenFromHere = onListenFromHere,
                onAnnotationChanged = onAnnotationChanged,
                onClose = onDismissRequest,
                lazyListState = lazyListState,
                studyTrail = studyTrail,
                onSelectTrailStop = onSelectTrailStop,
                onExpandSheet = {
                    coroutineScope.launch {
                        sheetState.expand()
                    }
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
    onToggleBookmark: () -> Unit,
    onJumpToVerse: (String, Int, Int, String) -> Unit,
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
    var selectedThreadTestament by remember { mutableStateOf("ALL") } // "ALL", "OT", "NT"
    var isLoading by remember { mutableStateOf(true) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showJournalDialog by remember { mutableStateOf(false) }

    val filteredThreads = remember(connectedVerses, selectedThreadTestament) {
        when (selectedThreadTestament) {
            "OT" -> connectedVerses.filter { isOldTestament(it.second.bookId) }
            "NT" -> connectedVerses.filter { !isOldTestament(it.second.bookId) }
            else -> connectedVerses
        }
    }

    val studyNoteRepo = appContainer.studyNoteRepository
    val curatedStudyNote = remember(verse.canonicalKey, verse.bookId, verse.chapter, verse.verseNumber) { studyNoteRepo.getStudyNote(verse) }
    val cloudSyncRepo = appContainer.cloudSyncRepository
    var reflectionRefreshTrigger by remember { mutableIntStateOf(0) }
    val communityReflections = remember(verse.canonicalKey, reflectionRefreshTrigger) { cloudSyncRepo.getAllReflectionsForVerse(verse.canonicalKey) }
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
        // Sticky Header Item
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Hub,
                                contentDescription = "Scripture Thread",
                                tint = AntiqueGold
                            )
                            Text(
                                text = "Scripture Intersections",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (connectedVerses.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AntiqueGold.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "🔗 ${connectedVerses.size} Threads",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        IconButton(onClick = onClose) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    HorizontalDivider()
                }
            }
        }

        // Illuminated Scene Card Item (if selected verse is illustrated)
        if (matchingScene != null) {
            item(key = "illuminated_scene_card_${verse.canonicalKey}") {
                Surface(
                    onClick = { showSceneDetailInSheet = true },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f)),
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(matchingScene.drawableRes),
                            contentDescription = matchingScene.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                        )

                        HorizontalDivider(color = AntiqueGold.copy(alpha = 0.35f), thickness = 1.dp)

                        Column(
                            modifier = Modifier
                                .padding(14.dp)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = AntiqueGold.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "ILLUMINATED SCENE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        color = AntiqueGold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }

                                Text(
                                    text = matchingScene.referenceLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = matchingScene.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = matchingScene.summary,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = ScriptureFontFamily),
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Selected Verse Card Item
        item(key = "verse_card_${verse.canonicalKey}") {
            val selectedCardBgColor by animateColorAsState(
                targetValue = currentAnnotation?.highlightColor?.composeColor?.copy(alpha = 0.24f)
                    ?: MaterialTheme.colorScheme.surfaceVariant,
                animationSpec = tween(280, easing = LinearOutSlowInEasing),
                label = "SelectedCardBg"
            )

            val selectedCardBorderColor by animateColorAsState(
                targetValue = currentAnnotation?.highlightColor?.composeColor?.copy(alpha = 0.65f)
                    ?: MaterialTheme.colorScheme.outline,
                animationSpec = tween(280, easing = LinearOutSlowInEasing),
                label = "SelectedCardBorder"
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = selectedCardBgColor,
                border = BorderStroke(1.dp, selectedCardBorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = verse.verseKey,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(onClick = { showJournalDialog = true }) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = "Add Journal Entry",
                                    tint = AntiqueGold
                                )
                            }

                            IconButton(onClick = { showShareDialog = true }) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share Verse Card",
                                    tint = AntiqueGold
                                )
                            }

                            IconButton(onClick = {
                                onListenFromHere()
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Headphones,
                                    contentDescription = "Listen from here",
                                    tint = AntiqueGold
                                )
                            }

                            IconButton(onClick = onToggleBookmark) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "Bookmark",
                                    tint = if (isBookmarked) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    val selectedVerseAnnotatedText = buildWordsOfChristAnnotatedText(
                        rawText = verse.text,
                        wordsOfChristEnabled = wordsOfChristEnabled,
                        wordsOfChristColor = wordsOfChristColor,
                        normalColor = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = selectedVerseAnnotatedText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    HorizontalDivider()

                    // Highlight Swatches & Live Preview Pill Row
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "HIGHLIGHT VERSE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            val activeColor = currentAnnotation?.highlightColor
                            val targetBg = activeColor?.composeColor?.copy(alpha = 0.22f) ?: Color.Transparent
                            val targetBorder = activeColor?.composeColor?.copy(alpha = 0.65f) ?: Color.Transparent
                            val targetText = activeColor?.composeColor ?: MaterialTheme.colorScheme.onSurfaceVariant

                            val animBg by animateColorAsState(
                                targetValue = targetBg,
                                animationSpec = tween(280, easing = LinearOutSlowInEasing),
                                label = "SheetPreviewBg"
                            )
                            val animBorder by animateColorAsState(
                                targetValue = targetBorder,
                                animationSpec = tween(280, easing = LinearOutSlowInEasing),
                                label = "SheetPreviewBorder"
                            )
                            val animText by animateColorAsState(
                                targetValue = targetText,
                                animationSpec = tween(280, easing = LinearOutSlowInEasing),
                                label = "SheetPreviewText"
                            )

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = animBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (animBorder != Color.Transparent) animBorder
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(activeColor?.composeColor ?: Color.Gray.copy(alpha = 0.4f))
                                    )
                                    Text(
                                        text = activeColor?.label?.let { "$it Highlight" } ?: "No Highlight",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = animText
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HighlightColor.entries.forEach { colorEnum ->
                                val isSelected = currentAnnotation?.highlightColor == colorEnum
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(colorEnum.composeColor)
                                        .border(
                                            width = if (isSelected) 2.dp else 0.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            val newColor = if (isSelected) null else colorEnum
                                            annotationRepo.setHighlight(verse.canonicalKey, newColor)
                                            annotationRefreshTrigger++
                                            onAnnotationChanged()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            if (currentAnnotation?.highlightColor != null) {
                                IconButton(
                                    onClick = {
                                        annotationRepo.setHighlight(verse.canonicalKey, null)
                                        annotationRefreshTrigger++
                                        onAnnotationChanged()
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear Highlight",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    // Collapsible Personal Study Note Box
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isNoteExpanded = !isNoteExpanded }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "PERSONAL STUDY NOTE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (!currentAnnotation?.noteText.isNullOrEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = AntiqueGold.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = "Note Added",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            Icon(
                                imageVector = if (isNoteExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (isNoteExpanded) "Collapse Note" else "Expand Note",
                                tint = AntiqueGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (isNoteExpanded) {
                            OutlinedTextField(
                                value = noteInputText,
                                onValueChange = { noteInputText = it },
                                placeholder = { Text("Add a study note or prayer reflection...", fontSize = 13.sp) },
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = ScriptureFontFamily),
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = AntiqueGold,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!currentAnnotation?.noteText.isNullOrEmpty() || noteInputText.isNotEmpty()) {
                                    TextButton(onClick = {
                                        annotationRepo.deleteNote(verse.canonicalKey)
                                        noteInputText = ""
                                        isNoteExpanded = false
                                        annotationRefreshTrigger++
                                        onAnnotationChanged()
                                    }) {
                                        Text("Delete Note", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                }

                                Button(
                                    onClick = {
                                        annotationRepo.saveNote(verse.canonicalKey, noteInputText)
                                        annotationRefreshTrigger++
                                        onAnnotationChanged()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                    enabled = noteInputText.trim() != (currentAnnotation?.noteText ?: "")
                                ) {
                                    Text("Save Note", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Curated Study & Application Note Item
        if (curatedStudyNote != null) {
            item(key = "curated_study_note_${verse.canonicalKey}") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = "Study Note",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${curatedStudyNote.referenceLabel} · Study & Application",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold
                                )
                            }
                        }

                        // Meaning & Context Section
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "MEANING & CONTEXT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = curatedStudyNote.contextNote,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 21.sp
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                        // Life Application Section
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "LIFE APPLICATION",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = curatedStudyNote.applicationNote,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 21.sp
                            )
                        }
                    }
                }
            }
        }

        // Community & Trail Reflections Section Item
        item(key = "community_reflections_${verse.canonicalKey}") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cloud,
                                contentDescription = "Community Reflections",
                                tint = AntiqueGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "COMMUNITY REFLECTIONS (${communityReflections.size})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold,
                                letterSpacing = 1.sp
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AntiqueGold.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = if (cloudSyncRepo.isCloudSyncEnabled) "ONLINE SYNC" else "OFFLINE HYBRID",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    communityReflections.forEach { refl ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = refl.authorName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = when (refl.syncMeta.syncState) {
                                            SyncState.SYNCED -> AntiqueGold.copy(alpha = 0.18f)
                                            SyncState.PENDING_SYNC -> MaterialTheme.colorScheme.surfaceVariant
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    ) {
                                        Text(
                                            text = when (refl.syncMeta.syncState) {
                                                SyncState.SYNCED -> "Synced ✓"
                                                SyncState.PENDING_SYNC -> "Pending Sync ⏳"
                                                else -> "Local"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = refl.contentText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = ScriptureFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = reflectionInputText,
                        onValueChange = { reflectionInputText = it },
                        placeholder = { Text("Add a reflection for this verse...", fontSize = 12.sp) },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = ScriptureFontFamily),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AntiqueGold,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = {
                                if (reflectionInputText.isNotBlank()) {
                                    cloudSyncRepo.saveLocalReflection(verse.canonicalKey, reflectionInputText)
                                    reflectionInputText = ""
                                    reflectionRefreshTrigger++
                                }
                            },
                            enabled = reflectionInputText.isNotBlank(),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Add Reflection", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Interactive Session Study Trail Item
        if (studyTrail.size >= 2) {
            item(key = "sheet_study_trail_strip") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Explore,
                                    contentDescription = "Session Trail",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "SESSION STUDY TRAIL (${studyTrail.size} STOPS)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold,
                                    letterSpacing = 1.sp
                                )
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(studyTrail) { idx, stop ->
                                val isLast = idx == studyTrail.size - 1
                                Surface(
                                    onClick = { onSelectTrailStop(idx, stop) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isLast) AntiqueGold.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (isLast) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = stop.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isLast) AntiqueGold else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                if (!isLast) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = "to",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Guided Perspectives Lens Strip
        item(key = "guided_perspectives_strip_${verse.canonicalKey}") {
            val guidedRepo = remember { GuidedPerspectivesRepository(context) }
            var activeLens by remember { mutableStateOf<PerspectiveLens?>(null) }
            val activeLensNotes = remember(activeLens) {
                if (activeLens != null) guidedRepo.getNotesForLens(activeLens!!) else emptyList()
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = "Guided Lenses",
                        tint = AntiqueGold,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "GUIDED PERSPECTIVES",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold,
                        letterSpacing = 1.sp
                    )
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(PerspectiveLens.entries.toTypedArray(), key = { it.id }) { lens ->
                        val isSelected = activeLens == lens
                        val chipBg by animateColorAsState(
                            targetValue = if (isSelected) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            label = "LensBg"
                        )
                        val chipBorder by animateColorAsState(
                            targetValue = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            label = "LensBorder"
                        )

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = chipBg,
                            border = BorderStroke(1.dp, chipBorder),
                            modifier = Modifier.clickable {
                                activeLens = if (isSelected) null else lens
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Image(
                                    painter = painterResource(lens.drawableRes),
                                    contentDescription = lens.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .border(0.5.dp, AntiqueGold.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
                                )
                                Text(
                                    text = lens.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (activeLens != null && activeLensNotes.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = activeLens!!.description,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = ScriptureFontFamily),
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(activeLensNotes, key = { it.canonicalKey }) { note ->
                                    Surface(
                                        onClick = {
                                            val parts = note.canonicalKey.replace(".", " ").split(Regex("""[\s:]+"""))
                                            if (parts.size >= 3) {
                                                val bId = parts[0]
                                                val ch = parts[1].toIntOrNull() ?: 1
                                                val v = parts[2].toIntOrNull() ?: 1
                                                onJumpToVerse(bId, ch, v, note.referenceLabel)
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = AntiqueGold.copy(alpha = 0.15f),
                                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = note.referenceLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold,
                                            fontSize = 10.5.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section Title Item
        item(key = "section_title_${verse.canonicalKey}") {
            Text(
                text = "CONNECTED THREADS (${connectedVerses.size})",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onExpandSheet() }
                    .padding(vertical = 4.dp)
            )
        }

        // Testament Filter Pills Row
        if (connectedVerses.isNotEmpty()) {
            item(key = "thread_testament_filter_${verse.canonicalKey}") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val otCount = remember(connectedVerses) { connectedVerses.count { isOldTestament(it.second.bookId) } }
                    val ntCount = remember(connectedVerses) { connectedVerses.count { !isOldTestament(it.second.bookId) } }

                    val testaments = listOf(
                        Triple("ALL", "All", connectedVerses.size),
                        Triple("OT", "Old Testament", otCount),
                        Triple("NT", "New Testament", ntCount)
                    )

                    testaments.forEach { (code, label, count) ->
                        val isSelected = selectedThreadTestament == code
                        val chipBg by animateColorAsState(
                            targetValue = if (isSelected) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                            label = "ThChipBg"
                        )
                        val chipBorder by animateColorAsState(
                            targetValue = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            label = "ThChipBorder"
                        )

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = chipBg,
                            border = BorderStroke(1.dp, chipBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedThreadTestament = code }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$label ($count)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 10.5.sp,
                                    color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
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
                    onJumpToVerse = {
                        onJumpToVerse(
                            targetVerse.bookId,
                            targetVerse.chapter,
                            targetVerse.verseNumber,
                            targetVerse.bookName
                        )
                    }
                )
            }
        }
    }

    if (showShareDialog) {
        VerseShareCardDialog(
            verse = verse,
            initialTheme = currentTheme,
            wordsOfChristEnabled = wordsOfChristEnabled,
            onDismissRequest = { showShareDialog = false }
        )
    }

    if (showJournalDialog) {
        JournalEntryDialog(
            anchorVerse = verse,
            onSaveEntry = { entry ->
                val journalRepo = JournalRepository(context)
                journalRepo.saveEntry(entry)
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
                onJumpToVerse(bId, ch, vNum, "${bId.uppercase(java.util.Locale.US)} $ch:$vNum")
            },
            onDismissRequest = { showSceneDetailInSheet = false }
        )
    }
}

@Composable
private fun CrossReferenceCard(
    originBookId: String,
    ref: CrossReference,
    targetVerse: BibleVerse,
    currentTheme: ThemeMode,
    wordsOfChristEnabled: Boolean,
    onJumpToVerse: () -> Unit
) {
    val wordsOfChristColor = getWordsOfChristColor(currentTheme)
    val (badgeLabel, isKeyThread) = getThreadRelationshipBadge(originBookId, targetVerse.bookId, ref.votes)

    val badgeBgColor = if (isKeyThread) {
        AntiqueGold.copy(alpha = 0.22f)
    } else {
        AntiqueGold.copy(alpha = 0.12f)
    }

    val badgeBorderColor = if (isKeyThread) {
        AntiqueGold.copy(alpha = 0.6f)
    } else {
        AntiqueGold.copy(alpha = 0.35f)
    }

    val badgeTextColor = if (isKeyThread) {
        AntiqueGold
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = targetVerse.verseKey,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold
                )

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = badgeBgColor,
                    border = BorderStroke(1.dp, badgeBorderColor)
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isKeyThread) FontWeight.Bold else FontWeight.SemiBold,
                        color = badgeTextColor,
                        fontSize = 10.5.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp)
                    )
                }
            }

            Text(
                text = buildWordsOfChristAnnotatedText(
                    rawText = targetVerse.text,
                    wordsOfChristEnabled = wordsOfChristEnabled,
                    wordsOfChristColor = wordsOfChristColor,
                    normalColor = MaterialTheme.colorScheme.onSurface
                ),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = onJumpToVerse,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = AntiqueGold
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = "Jump to Verse",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Jump to Verse")
                }
            }
        }
    }
}

private val otBookIds = setOf(
    "GEN", "EXO", "LEV", "NUM", "DEU", "JOS", "JDG", "RUT", "1SA", "2SA",
    "1KI", "2KI", "1CH", "2CH", "EZR", "NEH", "EST", "JOB", "PSA", "PRO",
    "ECC", "SNG", "ISA", "JER", "LAM", "EZK", "DAN", "HOS", "JOL", "AMO",
    "OBA", "JON", "MIC", "NAM", "HAB", "ZEP", "HAG", "ZEC", "MAL"
)

private fun isOldTestament(bookId: String): Boolean {
    return otBookIds.contains(bookId.uppercase(Locale.US))
}

private fun getThreadRelationshipBadge(originBookId: String, targetBookId: String, votes: Int): Pair<String, Boolean> {
    val originOt = isOldTestament(originBookId)
    val targetOt = isOldTestament(targetBookId)

    val label = when {
        originOt && !targetOt -> "NT Fulfillment"
        !originOt && targetOt -> "OT Shadow"
        originOt && targetOt -> "OT Parallel"
        else -> "NT Parallel"
    }

    val isKeyThread = votes >= 100
    val fullLabel = if (isKeyThread) "$label · Key Thread" else label
    return Pair(fullLabel, isKeyThread)
}

private fun buildWordsOfChristAnnotatedText(
    rawText: String,
    wordsOfChristEnabled: Boolean,
    wordsOfChristColor: Color,
    normalColor: Color
) = buildAnnotatedString {
    val cleanRaw = rawText.trim()

    if (wordsOfChristEnabled && cleanRaw.contains("<wj>")) {
        val regex = Regex("""<wj>(.*?)</wj>""")
        var lastEnd = 0
        for (match in regex.findAll(cleanRaw)) {
            val start = match.range.first
            val end = match.range.last + 1
            val spokenText = match.groupValues[1]

            if (start > lastEnd) {
                val normalText = cleanRaw.substring(lastEnd, start)
                withStyle(
                    style = SpanStyle(
                        color = normalColor,
                        fontFamily = ScriptureFontFamily
                    )
                ) {
                    append(normalText)
                }
            }

            withStyle(
                style = SpanStyle(
                    color = wordsOfChristColor,
                    fontFamily = ScriptureFontFamily,
                    fontWeight = FontWeight.SemiBold
                )
            ) {
                append(spokenText)
            }
            lastEnd = end
        }

        if (lastEnd < cleanRaw.length) {
            val normalText = cleanRaw.substring(lastEnd)
            withStyle(
                style = SpanStyle(
                    color = normalColor,
                    fontFamily = ScriptureFontFamily
                )
            ) {
                append(normalText)
            }
        }
    } else {
        val cleanText = cleanRaw.replace("<wj>", "").replace("</wj>", "")
        withStyle(
            style = SpanStyle(
                color = normalColor,
                fontFamily = ScriptureFontFamily
            )
        ) {
            append(cleanText)
        }
    }
}