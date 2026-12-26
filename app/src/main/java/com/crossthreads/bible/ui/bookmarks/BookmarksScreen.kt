package com.crossthreads.bible.ui.bookmarks

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.HighlightColor
import com.crossthreads.bible.data.model.JournalEntry
import com.crossthreads.bible.data.model.JournalType
import com.crossthreads.bible.data.model.ReadingHistoryItem
import com.crossthreads.bible.data.model.SavedStudyTrail
import com.crossthreads.bible.data.model.VerseAnnotation
import com.crossthreads.bible.data.repository.StudyBackupManager
import com.crossthreads.bible.data.repository.StudyExportBundle
import com.crossthreads.bible.data.repository.StudyExportFormatter
import com.crossthreads.bible.data.repository.StudyExportVerseNote
import com.crossthreads.bible.data.repository.StudyPdfExporter
import com.crossthreads.bible.di.rememberAppContainer
import com.crossthreads.bible.ui.account.AccountAndFriendsSheet
import com.crossthreads.bible.ui.account.ScriptoriumPlusSheet
import com.crossthreads.bible.ui.atlas.BibleAtlasDialog
import com.crossthreads.bible.ui.common.GuideSection
import com.crossthreads.bible.ui.common.JournalEntryDialog
import com.crossthreads.bible.ui.common.SectionGuideSheet
import com.crossthreads.bible.ui.common.SectionQuickTipBanner
import com.crossthreads.bible.ui.common.scriptoriumScrollStabilizer
import com.crossthreads.bible.ui.memory.MemoryStudioDialog
import com.crossthreads.bible.ui.theme.AntiqueGold
import kotlinx.coroutines.launch
import java.util.Locale

data class SavedHubItem(
    val verse: BibleVerse,
    val isBookmarked: Boolean,
    val annotation: VerseAnnotation?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksScreen(
    onNavigateToVerse: (String, Int, Int) -> Unit,
    onResumeTrail: (SavedStudyTrail) -> Unit = {}
) {
    val context = LocalContext.current
    val appContainer = rememberAppContainer()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val bookmarkRepo = appContainer.bookmarkRepository
    val annotationRepo = appContainer.annotationRepository
    val historyRepo = appContainer.readingHistoryRepository
    val journalRepo = appContainer.journalRepository
    val studyTrailRepo = appContainer.studyTrailRepository
    val cloudSyncRepo = appContainer.cloudSyncRepository
    val memoryRepo = appContainer.memoryPracticeRepository

    var selectedFilter by remember { mutableStateOf("All") }
    var selectedColorFilter by remember { mutableStateOf<HighlightColor?>(null) }
    var selectedJournalFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

    var savedItems by remember { mutableStateOf<List<SavedHubItem>>(emptyList()) }
    var historyItems by remember { mutableStateOf<List<ReadingHistoryItem>>(emptyList()) }
    var journalEntries by remember { mutableStateOf<List<JournalEntry>>(emptyList()) }
    var savedTrails by remember { mutableStateOf<List<SavedStudyTrail>>(emptyList()) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    val studyDataVersion by appContainer.studyDataVersion.collectAsState()
    var isLoading by remember { mutableStateOf(true) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTrigger++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var showNewJournalDialog by remember { mutableStateOf(false) }
    var editingJournalEntry by remember { mutableStateOf<JournalEntry?>(null) }
    var showImportTrailDialog by remember { mutableStateOf(false) }
    var showBibleAtlas by remember { mutableStateOf(false) }
    var showSavedGuide by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showScriptoriumPlusSheet by remember { mutableStateOf(false) }
    val readerPrefs = appContainer.readerPreferences
    var tipRefreshTrigger by remember { mutableIntStateOf(0) }
    val showSavedQuickTip = remember(tipRefreshTrigger) {
        !readerPrefs.isSectionTipDismissed(GuideSection.SAVED.key)
    }
    var shareCodeInput by remember { mutableStateOf("") }
    var memorizeVerseTarget by remember { mutableStateOf<BibleVerse?>(null) }
    val memoryProgressMap = remember(refreshTrigger, studyDataVersion) { memoryRepo.getAllProgress() }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                StudyBackupManager.exportToUri(context, uri, appContainer)
                    .onSuccess { summary ->
                        snackbarHostState.showSnackbar(
                            "Backup exported successfully! (${summary.bookmarkCount} bookmarks, ${summary.annotationCount} notes, ${summary.journalEntryCount} journal entries)"
                        )
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar("Export failed: ${err.localizedMessage}")
                    }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                StudyBackupManager.importFromUri(context, uri, appContainer)
                    .onSuccess { summary ->
                        refreshTrigger++
                        snackbarHostState.showSnackbar(
                            "Backup restored! (${summary.bookmarkCount} bookmarks, ${summary.journalEntryCount} journal entries)"
                        )
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar("Restore failed: ${err.localizedMessage}")
                    }
            }
        }
    }

    LaunchedEffect(refreshTrigger, studyDataVersion) {
        isLoading = true
        val bookmarked = bookmarkRepo.getBookmarkedVerses()
        val annotated = annotationRepo.getAllAnnotatedVerses()

        val map = mutableMapOf<String, SavedHubItem>()
        for (v in bookmarked) {
            val ann = annotationRepo.getAnnotation(v.canonicalKey)
            map[v.canonicalKey] = SavedHubItem(v, isBookmarked = true, annotation = ann)
        }
        for ((ann, v) in annotated) {
            val existing = map[v.canonicalKey]
            if (existing != null) {
                map[v.canonicalKey] = existing.copy(annotation = ann)
            } else {
                val isBmk = bookmarkRepo.isBookmarked(v.canonicalKey)
                map[v.canonicalKey] = SavedHubItem(v, isBookmarked = isBmk, annotation = ann)
            }
        }

        savedItems = map.values.toList()
        historyItems = historyRepo.getHistory()
        journalEntries = journalRepo.getAllEntries()
        savedTrails = studyTrailRepo.getAllTrails()
        isLoading = false
    }

    val normalizedQuery = searchQuery.trim().lowercase(Locale.getDefault())

    val filteredItems = remember(savedItems, selectedFilter, selectedColorFilter, normalizedQuery) {
        val base = when (selectedFilter) {
            "Bookmarks" -> savedItems.filter { it.isBookmarked }
            "Highlights" -> savedItems.filter { it.annotation?.highlightColor != null }
            "Notes" -> savedItems.filter { !it.annotation?.noteText.isNullOrEmpty() }
            else -> savedItems
        }
        val colorFiltered = if (selectedColorFilter != null) {
            base.filter { it.annotation?.highlightColor == selectedColorFilter }
        } else base

        if (normalizedQuery.isEmpty()) colorFiltered else {
            colorFiltered.filter { item ->
                item.verse.verseKey.lowercase(Locale.getDefault()).contains(normalizedQuery) ||
                    item.verse.plainText.lowercase(Locale.getDefault()).contains(normalizedQuery) ||
                    (item.annotation?.noteText?.lowercase(Locale.getDefault())?.contains(normalizedQuery) == true)
            }
        }
    }

    val filteredHistory = remember(historyItems, normalizedQuery) {
        if (normalizedQuery.isEmpty()) historyItems else {
            historyItems.filter { item ->
                "${item.bookName} ${item.chapter}".lowercase(Locale.getDefault()).contains(normalizedQuery) ||
                    item.previewSnippet.lowercase(Locale.getDefault()).contains(normalizedQuery)
            }
        }
    }

    val filteredJournal = remember(journalEntries, selectedJournalFilter, normalizedQuery) {
        val base = when (selectedJournalFilter) {
            "Prayers" -> journalEntries.filter { it.entryType == JournalType.PRAYER }
            "Reflections" -> journalEntries.filter { it.entryType == JournalType.REFLECTION }
            "Answered" -> journalEntries.filter { it.entryType == JournalType.PRAYER && it.isAnswered }
            else -> journalEntries
        }
        if (normalizedQuery.isEmpty()) base else {
            base.filter { entry ->
                entry.title.lowercase(Locale.getDefault()).contains(normalizedQuery) ||
                    entry.body.lowercase(Locale.getDefault()).contains(normalizedQuery) ||
                    (entry.referenceLabel?.lowercase(Locale.getDefault())?.contains(normalizedQuery) == true)
            }
        }
    }

    val filteredTrails = remember(savedTrails, normalizedQuery) {
        if (normalizedQuery.isEmpty()) savedTrails else {
            savedTrails.filter { trail ->
                trail.titleLabel.lowercase(Locale.getDefault()).contains(normalizedQuery) ||
                    trail.stops.any { it.displayLabel.lowercase(Locale.getDefault()).contains(normalizedQuery) }
            }
        }
    }

    val filterCounts = remember(savedItems, savedTrails, journalEntries, historyItems) {
        mapOf(
            "All" to (savedItems.size + savedTrails.size),
            "Bookmarks" to savedItems.count { it.isBookmarked },
            "Highlights" to savedItems.count { it.annotation?.highlightColor != null },
            "Notes" to savedItems.count { !it.annotation?.noteText.isNullOrEmpty() },
            "Trails" to savedTrails.size,
            "Journal" to journalEntries.size,
            "History" to historyItems.size
        )
    }

    fun removeSavedItem(item: SavedHubItem) {
        if (item.isBookmarked) bookmarkRepo.toggleBookmark(item.verse.canonicalKey)
        if (item.annotation?.highlightColor != null) annotationRepo.setHighlight(item.verse.canonicalKey, null)
        if (!item.annotation?.noteText.isNullOrEmpty()) annotationRepo.deleteNote(item.verse.canonicalKey)
        refreshTrigger++
        appContainer.notifyStudyDataChanged()
    }

    fun shareTrail(trail: SavedStudyTrail) {
        val code = cloudSyncRepo.publishTrailToCommunity(trail)
        scope.launch { snackbarHostState.showSnackbar("Trail published! Share code: $code") }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = "Saved Hub",
                            tint = AntiqueGold
                        )
                        Text(
                            text = "Saved Hub",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showSavedGuide = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "Saved Hub Guide",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showBibleAtlas = true }) {
                        Icon(
                            imageVector = Icons.Default.AutoStories,
                            contentDescription = "Bible Atlas & Chronicle",
                            tint = AntiqueGold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showSavedQuickTip) {
                SectionQuickTipBanner(
                    title = "Your Private Study Notebook",
                    message = "All bookmarks, highlights, notes, prayers & trails stay offline here. Use Export Backup or PDF anytime.",
                    onOpenGuide = { showSavedGuide = true },
                    onDismiss = {
                        readerPrefs.dismissSectionTip(GuideSection.SAVED.key)
                        tipRefreshTrigger++
                    }
                )
            }

            OfflineBackupCard(
                onExportClick = { exportLauncher.launch(StudyBackupManager.generateBackupFilename()) },
                onRestoreClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                onExportPdfClick = {
                    val bundle = StudyExportBundle(
                        exportedDateLabel = StudyExportFormatter.formatShortDate(System.currentTimeMillis()),
                        savedItems = savedItems.map { item ->
                            StudyExportVerseNote(
                                reference = item.verse.verseKey,
                                verseText = item.verse.plainText,
                                isBookmarked = item.isBookmarked,
                                highlightLabel = item.annotation?.highlightColor?.name,
                                noteText = item.annotation?.noteText
                            )
                        },
                        journalEntries = journalEntries,
                        studyTrails = savedTrails
                    )
                    if (bundle.isEmpty) {
                        scope.launch { snackbarHostState.showSnackbar("Nothing saved to export yet.") }
                    } else {
                        scope.launch {
                            try {
                                val uri = StudyPdfExporter.exportToShareUri(context, bundle)
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/pdf"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "Export Study Notebook (PDF)"))
                            } catch (e: Exception) {
                                snackbarHostState.showSnackbar("PDF export failed: ${e.localizedMessage}")
                            }
                        }
                    }
                },
                onShareMarkdownClick = {
                    val bundle = StudyExportBundle(
                        exportedDateLabel = StudyExportFormatter.formatShortDate(System.currentTimeMillis()),
                        savedItems = savedItems.map { item ->
                            StudyExportVerseNote(
                                reference = item.verse.verseKey,
                                verseText = item.verse.plainText,
                                isBookmarked = item.isBookmarked,
                                highlightLabel = item.annotation?.highlightColor?.name,
                                noteText = item.annotation?.noteText
                            )
                        },
                        journalEntries = journalEntries,
                        studyTrails = savedTrails
                    )
                    if (bundle.isEmpty) {
                        scope.launch { snackbarHostState.showSnackbar("Nothing saved to export yet.") }
                    } else {
                        val md = StudyExportFormatter.toMarkdown(bundle)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "CrossThreads Study Notebook")
                            putExtra(Intent.EXTRA_TEXT, md)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Study Notebook (Markdown)"))
                    }
                },
                onOpenCloudSyncClick = { showAccountSheet = true }
            )

            BookmarksSearchBar(
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it }
            )

            BookmarksFilterBars(
                selectedFilter = selectedFilter,
                onSelectFilter = { selectedFilter = it },
                selectedColorFilter = selectedColorFilter,
                onSelectColorFilter = { selectedColorFilter = it },
                selectedJournalFilter = selectedJournalFilter,
                onSelectJournalFilter = { selectedJournalFilter = it },
                filterCounts = filterCounts
            )

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = AntiqueGold)
                    }
                }

                selectedFilter == "Journal" -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "PRAYER & REFLECTION JOURNAL (${filteredJournal.size})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Button(
                                onClick = { showNewJournalDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Entry",
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Entry", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (filteredJournal.isEmpty()) {
                            HubEmptyState(
                                icon = Icons.Default.VolunteerActivism,
                                title = "No journal entries found",
                                subtitle = "Tap 'New Entry' above or tap 'Add Journal Entry' in the reader to anchor a prayer or reflection to a verse."
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .scriptoriumScrollStabilizer(),
                                contentPadding = PaddingValues(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filteredJournal, key = { "journal_${it.id}" }) { entry ->
                                    JournalEntryCard(
                                        entry = entry,
                                        onToggleAnswered = {
                                            journalRepo.toggleAnswered(entry.id)
                                            refreshTrigger++
                                            appContainer.notifyStudyDataChanged()
                                        },
                                        onEdit = { editingJournalEntry = entry },
                                        onDelete = {
                                            journalRepo.deleteEntry(entry.id)
                                            refreshTrigger++
                                            appContainer.notifyStudyDataChanged()
                                        },
                                        onNavigateToVerse = onNavigateToVerse
                                    )
                                }
                            }
                        }
                    }
                }

                selectedFilter == "History" -> {
                    if (filteredHistory.isEmpty()) {
                        HubEmptyState(
                            icon = Icons.Default.History,
                            title = "No recent reading history"
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .scriptoriumScrollStabilizer(),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item(key = "history_header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "RECENT CHAPTER VISITS (${filteredHistory.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    TextButton(onClick = {
                                        historyRepo.clearHistory()
                                        refreshTrigger++
                                        appContainer.notifyStudyDataChanged()
                                    }) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteSweep,
                                            contentDescription = "Clear History",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Clear History",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }

                            items(filteredHistory, key = { "history_${it.bookId}_${it.chapter}_${it.visitedAtEpochMs}" }) { item ->
                                HistoryItemCard(
                                    item = item,
                                    onReadChapter = { onNavigateToVerse(item.bookId, item.chapter, item.verseNumber) }
                                )
                            }
                        }
                    }
                }

                selectedFilter == "Trails" -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SAVED STUDY TRAILS (${filteredTrails.size})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            TextButton(
                                onClick = { showImportTrailDialog = true },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Import Trail",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Import Trail",
                                    color = AntiqueGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (filteredTrails.isEmpty()) {
                            HubEmptyState(
                                icon = Icons.Default.Explore,
                                title = "No saved study trails found",
                                subtitle = "When exploring scripture intersections, tap 'Save Trail' on active study trail bars or cards to save your multi-stop study pathways offline."
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .scriptoriumScrollStabilizer(),
                                contentPadding = PaddingValues(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filteredTrails, key = { "trail_${it.id}" }) { trail ->
                                    SavedStudyTrailCard(
                                        trail = trail,
                                        onResumeTrail = { onResumeTrail(trail) },
                                        onShareTrail = { shareTrail(trail) },
                                        onDelete = {
                                            studyTrailRepo.deleteTrail(trail.id)
                                            refreshTrigger++
                                            appContainer.notifyStudyDataChanged()
                                        },
                                        onNavigateToVerse = onNavigateToVerse
                                    )
                                }
                            }
                        }
                    }
                }

                selectedFilter == "All" -> {
                    if (filteredItems.isEmpty() && filteredTrails.isEmpty()) {
                        HubEmptyState(
                            icon = Icons.Default.BookmarkRemove,
                            title = "No saved items found",
                            subtitle = "Tap any verse in the reader to bookmark, highlight in multi-color, or add personal study notes—or save active study trails."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .scriptoriumScrollStabilizer(),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (filteredTrails.isNotEmpty()) {
                                item(key = "all_trails_header") {
                                    Text(
                                        text = "SAVED STUDY TRAILS (${filteredTrails.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                items(filteredTrails, key = { "all_trail_${it.id}" }) { trail ->
                                    SavedStudyTrailCard(
                                        trail = trail,
                                        onResumeTrail = { onResumeTrail(trail) },
                                        onShareTrail = { shareTrail(trail) },
                                        onDelete = {
                                            studyTrailRepo.deleteTrail(trail.id)
                                            refreshTrigger++
                                            appContainer.notifyStudyDataChanged()
                                        },
                                        onNavigateToVerse = onNavigateToVerse
                                    )
                                }

                                if (filteredItems.isNotEmpty()) {
                                    item(key = "all_items_header") {
                                        Text(
                                            text = "SAVED VERSES & NOTES (${filteredItems.size})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 8.dp)
                                        )
                                    }
                                }
                            }

                            if (filteredItems.isNotEmpty()) {
                                items(filteredItems, key = { "all_item_${it.verse.canonicalKey}" }) { item ->
                                    SavedItemCard(
                                        item = item,
                                        masteryStage = memoryProgressMap[item.verse.canonicalKey]?.masteryStage,
                                        onReadVerse = {
                                            onNavigateToVerse(item.verse.bookId, item.verse.chapter, item.verse.verseNumber)
                                        },
                                        onMemorizeVerse = { memorizeVerseTarget = item.verse },
                                        onRemoveBookmark = { removeSavedItem(item) }
                                    )
                                }
                            }
                        }
                    }
                }

                filteredItems.isEmpty() -> {
                    HubEmptyState(
                        icon = Icons.Default.BookmarkRemove,
                        title = "No saved items found",
                        subtitle = "Tap any verse in the reader to bookmark, highlight in multi-color, or add personal study notes."
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .scriptoriumScrollStabilizer(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredItems, key = { "saved_item_${it.verse.canonicalKey}" }) { item ->
                            SavedItemCard(
                                item = item,
                                masteryStage = memoryProgressMap[item.verse.canonicalKey]?.masteryStage,
                                onReadVerse = {
                                    onNavigateToVerse(item.verse.bookId, item.verse.chapter, item.verse.verseNumber)
                                },
                                onMemorizeVerse = { memorizeVerseTarget = item.verse },
                                onRemoveBookmark = { removeSavedItem(item) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewJournalDialog) {
        JournalEntryDialog(
            onSaveEntry = { entry ->
                journalRepo.saveEntry(entry)
                refreshTrigger++
                appContainer.notifyStudyDataChanged()
            },
            onDismissRequest = { showNewJournalDialog = false }
        )
    }

    if (editingJournalEntry != null) {
        JournalEntryDialog(
            initialEntry = editingJournalEntry,
            onSaveEntry = { entry ->
                journalRepo.saveEntry(entry)
                refreshTrigger++
                appContainer.notifyStudyDataChanged()
                editingJournalEntry = null
            },
            onDismissRequest = { editingJournalEntry = null }
        )
    }

    if (showImportTrailDialog) {
        ImportCommunityTrailDialog(
            shareCodeInput = shareCodeInput,
            onShareCodeChange = { shareCodeInput = it },
            onConfirmImport = {
                val imported = cloudSyncRepo.importCommunityTrailByCode(shareCodeInput, studyTrailRepo)
                showImportTrailDialog = false
                shareCodeInput = ""
                if (imported != null) {
                    refreshTrigger++
                    appContainer.notifyStudyDataChanged()
                    scope.launch { snackbarHostState.showSnackbar("Imported: ${imported.titleLabel}!") }
                } else {
                    scope.launch { snackbarHostState.showSnackbar("No community trail found for that code.") }
                }
            },
            onDismiss = { showImportTrailDialog = false }
        )
    }

    memorizeVerseTarget?.let { targetVerse ->
        MemoryStudioDialog(
            verse = targetVerse,
            onPracticeSaved = { refreshTrigger++ },
            onDismissRequest = { memorizeVerseTarget = null }
        )
    }

    if (showBibleAtlas) {
        BibleAtlasDialog(
            onOpenBookChapter = { bookId, chapter ->
                onNavigateToVerse(bookId, chapter, 1)
            },
            onDismissRequest = { showBibleAtlas = false }
        )
    }

    if (showSavedGuide) {
        SectionGuideSheet(
            initialSection = GuideSection.SAVED,
            primaryActionLabel = "Open Bible Atlas & Chronicle",
            onPrimaryAction = { showBibleAtlas = true },
            onResetTips = {
                readerPrefs.resetAllSectionTips()
                tipRefreshTrigger++
            },
            onDismissRequest = { showSavedGuide = false }
        )
    }

    if (showAccountSheet) {
        AccountAndFriendsSheet(
            initialTab = 0,
            onNavigateToVerse = { bId, ch, vNum ->
                showAccountSheet = false
                onNavigateToVerse(bId, ch, vNum)
            },
            onOpenScriptoriumPlus = {
                showAccountSheet = false
                showScriptoriumPlusSheet = true
            },
            onDismissRequest = { showAccountSheet = false }
        )
    }

    if (showScriptoriumPlusSheet) {
        ScriptoriumPlusSheet(
            onDismissRequest = { showScriptoriumPlusSheet = false }
        )
    }
}

@Composable
private fun HubEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
