package com.crossthreads.bible.ui.bookmarks

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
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
import com.crossthreads.bible.data.repository.AnnotationRepository
import com.crossthreads.bible.data.repository.BookmarkRepository
import com.crossthreads.bible.data.repository.CloudSyncRepository
import com.crossthreads.bible.data.repository.JournalRepository
import com.crossthreads.bible.data.repository.ReadingHistoryRepository
import com.crossthreads.bible.di.rememberAppContainer
import com.crossthreads.bible.data.repository.StudyBackupManager
import com.crossthreads.bible.data.repository.StudyTrailRepository
import com.crossthreads.bible.ui.common.JournalEntryDialog
import com.crossthreads.bible.ui.common.scriptoriumScrollStabilizer
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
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

    var selectedFilter by remember { mutableStateOf("All") }
    var selectedColorFilter by remember { mutableStateOf<HighlightColor?>(null) }
    var selectedJournalFilter by remember { mutableStateOf("All") } // "All", "Prayers", "Reflections", "Answered"
    var searchQuery by remember { mutableStateOf("") }

    var savedItems by remember { mutableStateOf<List<SavedHubItem>>(emptyList()) }
    var historyItems by remember { mutableStateOf<List<ReadingHistoryItem>>(emptyList()) }
    var journalEntries by remember { mutableStateOf<List<JournalEntry>>(emptyList()) }
    var savedTrails by remember { mutableStateOf<List<SavedStudyTrail>>(emptyList()) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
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
    var shareCodeInput by remember { mutableStateOf("") }

    // Export Backup Launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = StudyBackupManager.exportToUri(context, uri)
                res.onSuccess { summary ->
                    snackbarHostState.showSnackbar(
                        "Backup exported successfully! (${summary.bookmarkCount} bookmarks, ${summary.annotationCount} notes, ${summary.journalEntryCount} journal entries)"
                    )
                }.onFailure { err ->
                    snackbarHostState.showSnackbar("Export failed: ${err.localizedMessage}")
                }
            }
        }
    }

    // Restore Backup Launcher
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = StudyBackupManager.importFromUri(context, uri)
                res.onSuccess { summary ->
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

    LaunchedEffect(refreshTrigger) {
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

    // Filter Saved Items by Category, Search Query, and Highlight Color
    val filteredItems = remember(savedItems, selectedFilter, selectedColorFilter, searchQuery) {
        val base = when (selectedFilter) {
            "Bookmarks" -> savedItems.filter { it.isBookmarked }
            "Highlights" -> savedItems.filter { it.annotation?.highlightColor != null }
            "Notes" -> savedItems.filter { !it.annotation?.noteText.isNullOrEmpty() }
            else -> savedItems
        }

        val colorFiltered = if (selectedColorFilter != null) {
            base.filter { it.annotation?.highlightColor == selectedColorFilter }
        } else base

        if (searchQuery.trim().isEmpty()) {
            colorFiltered
        } else {
            val q = searchQuery.trim().lowercase(Locale.getDefault())
            colorFiltered.filter { item ->
                item.verse.verseKey.lowercase(Locale.getDefault()).contains(q) ||
                item.verse.plainText.lowercase(Locale.getDefault()).contains(q) ||
                (item.annotation?.noteText?.lowercase(Locale.getDefault())?.contains(q) == true)
            }
        }
    }

    // Filter History Items by Search Query
    val filteredHistory = remember(historyItems, searchQuery) {
        if (searchQuery.trim().isEmpty()) {
            historyItems
        } else {
            val q = searchQuery.trim().lowercase(Locale.getDefault())
            historyItems.filter { item ->
                "${item.bookName} ${item.chapter}".lowercase(Locale.getDefault()).contains(q) ||
                item.previewSnippet.lowercase(Locale.getDefault()).contains(q)
            }
        }
    }

    // Filter Journal Entries by Sub-Filter & Search Query
    val filteredJournal = remember(journalEntries, selectedJournalFilter, searchQuery) {
        val base = when (selectedJournalFilter) {
            "Prayers" -> journalEntries.filter { it.entryType == JournalType.PRAYER }
            "Reflections" -> journalEntries.filter { it.entryType == JournalType.REFLECTION }
            "Answered" -> journalEntries.filter { it.entryType == JournalType.PRAYER && it.isAnswered }
            else -> journalEntries
        }

        if (searchQuery.trim().isEmpty()) {
            base
        } else {
            val q = searchQuery.trim().lowercase(Locale.getDefault())
            base.filter { entry ->
                entry.title.lowercase(Locale.getDefault()).contains(q) ||
                entry.body.lowercase(Locale.getDefault()).contains(q) ||
                (entry.referenceLabel?.lowercase(Locale.getDefault())?.contains(q) == true)
            }
        }
    }

    // Filter Saved Study Trails by Search Query
    val filteredTrails = remember(savedTrails, searchQuery) {
        if (searchQuery.trim().isEmpty()) {
            savedTrails
        } else {
            val q = searchQuery.trim().lowercase(Locale.getDefault())
            savedTrails.filter { trail ->
                trail.titleLabel.lowercase(Locale.getDefault()).contains(q) ||
                trail.stops.any { it.displayLabel.lowercase(Locale.getDefault()).contains(q) }
            }
        }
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
            // Backup & Restore Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(14.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SdCard,
                            contentDescription = "Backup",
                            tint = AntiqueGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "OFFLINE DATA & BACKUP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )
                    }

                    Text(
                        text = "Export or restore your study notes, highlights, bookmarks, reading history, and prayer journal 100% offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { exportLauncher.launch(StudyBackupManager.generateBackupFilename()) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Upload,
                                contentDescription = "Export",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export Backup", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "Restore",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore Backup", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Real-Time In-Hub Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search verse ref, text, note, journal, or history...", fontSize = 13.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search Hub",
                        tint = AntiqueGold,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear Search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AntiqueGold,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Primary Filter Pills Row
            val filterScrollState = rememberScrollState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(filterScrollState),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val filters = listOf("All", "Bookmarks", "Highlights", "Notes", "Trails", "Journal", "History")
                filters.forEach { filterName ->
                    val isSelected = selectedFilter == filterName
                    val count = when (filterName) {
                        "Bookmarks" -> savedItems.count { it.isBookmarked }
                        "Highlights" -> savedItems.count { it.annotation?.highlightColor != null }
                        "Notes" -> savedItems.count { !it.annotation?.noteText.isNullOrEmpty() }
                        "Trails" -> savedTrails.size
                        "Journal" -> journalEntries.size
                        "History" -> historyItems.size
                        else -> savedItems.size + savedTrails.size
                    }

                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFilter = filterName },
                        label = { Text("$filterName ($count)", fontSize = 11.sp) },
                        modifier = Modifier.height(30.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AntiqueGold.copy(alpha = 0.2f),
                            selectedLabelColor = AntiqueGold
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MaterialTheme.colorScheme.outline,
                            selectedBorderColor = AntiqueGold
                        )
                    )
                }
            }

            // Secondary Highlight Color Filter Pills (Shown when "Highlights" or "All" tab is active)
            if (selectedFilter == "Highlights" || selectedFilter == "All") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isAllColorSelected = selectedColorFilter == null
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isAllColorSelected) AntiqueGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (isAllColorSelected) AntiqueGold else Color.Transparent),
                        modifier = Modifier.clickable { selectedColorFilter = null }
                    ) {
                        Text(
                            text = "All Colors",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = if (isAllColorSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isAllColorSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    HighlightColor.entries.forEach { colorEnum ->
                        val isSelected = selectedColorFilter == colorEnum
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) colorEnum.composeColor.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (isSelected) colorEnum.composeColor else Color.Transparent),
                            modifier = Modifier.clickable { selectedColorFilter = if (isSelected) null else colorEnum }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(colorEnum.composeColor)
                                )
                                Text(
                                    text = colorEnum.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) colorEnum.composeColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Secondary Journal Filter Pills (Shown when "Journal" tab is active)
            if (selectedFilter == "Journal") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val journalSubFilters = listOf("All", "Prayers", "Reflections", "Answered")
                    journalSubFilters.forEach { sub ->
                        val isSelected = selectedJournalFilter == sub
                        val chipBg by animateColorAsState(
                            targetValue = if (isSelected) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                            label = "JournSubBg"
                        )
                        val chipBorder by animateColorAsState(
                            targetValue = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            label = "JournSubBorder"
                        )

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = chipBg,
                            border = BorderStroke(1.dp, chipBorder),
                            modifier = Modifier.clickable { selectedJournalFilter = sub }
                        ) {
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AntiqueGold)
                }
            } else if (selectedFilter == "Journal") {
                // Journal Tab View
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header Bar with "+ Add Journal Entry"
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
                                    imageVector = Icons.Default.VolunteerActivism,
                                    contentDescription = "No Journal Entries",
                                    modifier = Modifier.size(56.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                                Text(
                                    text = "No journal entries found",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tap 'New Entry' above or tap 'Add Journal Entry' in the reader to anchor a prayer or reflection to a verse.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .scriptoriumScrollStabilizer(),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredJournal, key = { it.id }) { entry ->
                                JournalEntryCard(
                                    entry = entry,
                                    onToggleAnswered = {
                                        journalRepo.toggleAnswered(entry.id)
                                        refreshTrigger++
                                    },
                                    onEdit = { editingJournalEntry = entry },
                                    onDelete = {
                                        journalRepo.deleteEntry(entry.id)
                                        refreshTrigger++
                                    },
                                    onNavigateToVerse = { bId, ch, vNum ->
                                        onNavigateToVerse(bId, ch, vNum)
                                    }
                                )
                            }
                        }
                    }
                }
            } else if (selectedFilter == "History") {
                // History List View
                if (filteredHistory.isEmpty()) {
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
                                imageVector = Icons.Default.History,
                                contentDescription = "No History",
                                modifier = Modifier.size(56.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Text(
                                text = "No recent reading history",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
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
                                onReadChapter = {
                                    onNavigateToVerse(item.bookId, item.chapter, item.verseNumber)
                                }
                            )
                        }
                    }
                }
            } else if (selectedFilter == "Trails") {
                // Saved Trails Tab View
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
                                    imageVector = Icons.Default.Explore,
                                    contentDescription = "No Saved Trails",
                                    modifier = Modifier.size(56.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                                Text(
                                    text = "No saved study trails found",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "When exploring scripture intersections, tap 'Save Trail' on active study trail bars or cards to save your multi-stop study pathways offline.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .scriptoriumScrollStabilizer(),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredTrails, key = { it.id }) { trail ->
                                SavedStudyTrailCard(
                                    trail = trail,
                                    onResumeTrail = { onResumeTrail(trail) },
                                    onShareTrail = {
                                        val code = cloudSyncRepo.publishTrailToCommunity(trail)
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Trail published! Share code: $code")
                                        }
                                    },
                                    onDelete = {
                                        studyTrailRepo.deleteTrail(trail.id)
                                        refreshTrigger++
                                    },
                                    onNavigateToVerse = { bId, ch, vNum ->
                                        onNavigateToVerse(bId, ch, vNum)
                                    }
                                )
                            }
                        }
                    }
                }
            } else if (selectedFilter == "All") {
                if (filteredItems.isEmpty() && filteredTrails.isEmpty()) {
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
                                imageVector = Icons.Default.BookmarkRemove,
                                contentDescription = "No Saved Items",
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )

                            Text(
                                text = "No saved items found",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = "Tap any verse in the reader to bookmark, highlight in multi-color, or add personal study notes—or save active study trails.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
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
                                    onShareTrail = {
                                        val code = cloudSyncRepo.publishTrailToCommunity(trail)
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Trail published! Share code: $code")
                                        }
                                    },
                                    onDelete = {
                                        studyTrailRepo.deleteTrail(trail.id)
                                        refreshTrigger++
                                    },
                                    onNavigateToVerse = { bId, ch, vNum ->
                                        onNavigateToVerse(bId, ch, vNum)
                                    }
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
                                    onReadVerse = {
                                        onNavigateToVerse(item.verse.bookId, item.verse.chapter, item.verse.verseNumber)
                                    },
                                    onRemoveBookmark = {
                                        if (item.isBookmarked) {
                                            bookmarkRepo.toggleBookmark(item.verse.canonicalKey)
                                        }
                                        if (item.annotation?.highlightColor != null) {
                                            annotationRepo.setHighlight(item.verse.canonicalKey, null)
                                        }
                                        if (!item.annotation?.noteText.isNullOrEmpty()) {
                                            annotationRepo.deleteNote(item.verse.canonicalKey)
                                        }
                                        refreshTrigger++
                                    }
                                )
                            }
                        }
                    }
                }
            } else if (filteredItems.isEmpty()) {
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
                            imageVector = Icons.Default.BookmarkRemove,
                            contentDescription = "No Saved Items",
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )

                        Text(
                            text = "No saved items found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = "Tap any verse in the reader to bookmark, highlight in multi-color, or add personal study notes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .scriptoriumScrollStabilizer(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredItems, key = { it.verse.canonicalKey }) { item ->
                        SavedItemCard(
                            item = item,
                            onReadVerse = {
                                onNavigateToVerse(item.verse.bookId, item.verse.chapter, item.verse.verseNumber)
                            },
                            onRemoveBookmark = {
                                if (item.isBookmarked) {
                                    bookmarkRepo.toggleBookmark(item.verse.canonicalKey)
                                }
                                if (item.annotation?.highlightColor != null) {
                                    annotationRepo.setHighlight(item.verse.canonicalKey, null)
                                }
                                if (!item.annotation?.noteText.isNullOrEmpty()) {
                                    annotationRepo.deleteNote(item.verse.canonicalKey)
                                }
                                refreshTrigger++
                            }
                        )
                    }
                }
            }
        }
    }

    // Modal Dialogs for Journaling
    if (showNewJournalDialog) {
        JournalEntryDialog(
            onSaveEntry = { entry ->
                journalRepo.saveEntry(entry)
                refreshTrigger++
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
                editingJournalEntry = null
            },
            onDismissRequest = { editingJournalEntry = null }
        )
    }

    if (showImportTrailDialog) {
        AlertDialog(
            onDismissRequest = { showImportTrailDialog = false },
            title = {
                Text(
                    text = "Import Community Trail",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter a 6-character trail share code (e.g. TRL-89A2 or SAMPLE) to import into your offline study library:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = shareCodeInput,
                        onValueChange = { shareCodeInput = it },
                        placeholder = { Text("e.g. TRL-89A2", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AntiqueGold,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val imported = cloudSyncRepo.importCommunityTrailByCode(shareCodeInput, studyTrailRepo)
                        showImportTrailDialog = false
                        shareCodeInput = ""
                        if (imported != null) {
                            refreshTrigger++
                            scope.launch {
                                snackbarHostState.showSnackbar("Imported: ${imported.titleLabel}!")
                            }
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("No community trail found for that code.")
                            }
                        }
                    },
                    enabled = shareCodeInput.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold)
                ) {
                    Text("Import Trail", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportTrailDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun JournalEntryCard(
    entry: JournalEntry,
    onToggleAnswered: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onNavigateToVerse: (String, Int, Int) -> Unit
) {
    val isPrayer = entry.entryType == JournalType.PRAYER

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isPrayer) AntiqueGold.copy(alpha = 0.5f) else Color(0xFF388E3C).copy(alpha = 0.5f)),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row: Type Badge, Title, Relative Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isPrayer) AntiqueGold.copy(alpha = 0.18f) else Color(0xFF388E3C).copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = entry.entryType.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isPrayer) AntiqueGold else Color(0xFF388E3C),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (isPrayer && entry.isAnswered) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AntiqueGold.copy(alpha = 0.25f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = "ANSWERED",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold
                                )
                            }
                        }
                    }
                }

                Text(
                    text = formatRelativeTime(entry.updatedAtEpochMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (entry.title.isNotEmpty()) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Anchored Verse Link Pill (if verse linked)
            if (entry.referenceLabel != null && entry.bookId != null && entry.chapter != null && entry.verseNumber != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = AntiqueGold.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.3f)),
                    modifier = Modifier.clickable {
                        onNavigateToVerse(entry.bookId, entry.chapter, entry.verseNumber)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = AntiqueGold,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = entry.referenceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )
                    }
                }
            }

            // Journal Body Text
            Text(
                text = entry.body,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Action Buttons (Toggle Answered, Edit, Delete)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isPrayer) {
                    TextButton(onClick = onToggleAnswered) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (entry.isAnswered) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (entry.isAnswered) "Answered" else "Mark Answered",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (entry.isAnswered) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryItemCard(
    item: ReadingHistoryItem,
    onReadChapter: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onReadChapter)
    ) {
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
                Text(
                    text = "${item.bookName} ${item.chapter}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold
                )

                Text(
                    text = formatRelativeTime(item.visitedAtEpochMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (item.previewSnippet.isNotEmpty()) {
                Text(
                    text = "\"${item.previewSnippet}\"",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }
    }
}

private fun formatRelativeTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val seconds = diff / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24

    return when {
        seconds < 60 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days == 1L -> "Yesterday"
        days in 2..30 -> "${days}d ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))
    }
}

@Composable
private fun SavedItemCard(
    item: SavedHubItem,
    onReadVerse: () -> Unit,
    onRemoveBookmark: () -> Unit
) {
    val verse = item.verse
    val ann = item.annotation
    val highlightColor = ann?.highlightColor

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (highlightColor != null) highlightColor.composeColor else MaterialTheme.colorScheme.outline),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row: Reference & Badge Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = verse.verseKey,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold
                    )

                    if (item.isBookmarked) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AntiqueGold.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "Bookmarked",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (highlightColor != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = highlightColor.composeColor.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = highlightColor.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = highlightColor.composeColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onRemoveBookmark,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkRemove,
                        contentDescription = "Remove",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Scripture Verse Body
            Text(
                text = verse.text,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Personal Study Note Box
            if (!ann?.noteText.isNullOrEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = "Note",
                            tint = AntiqueGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = ann.noteText,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = ScriptureFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Read Verse Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onReadVerse) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = "Read",
                        modifier = Modifier.size(16.dp),
                        tint = AntiqueGold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Read Verse", color = AntiqueGold)
                }
            }
        }
    }
}

@Composable
private fun SavedStudyTrailCard(
    trail: SavedStudyTrail,
    onResumeTrail: () -> Unit,
    onShareTrail: () -> Unit = {},
    onDelete: () -> Unit,
    onNavigateToVerse: (String, Int, Int) -> Unit
) {
    val dateStr = remember(trail.createdAtEpochMs) {
        val sdf = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
        sdf.format(Date(trail.createdAtEpochMs))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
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
                        imageVector = Icons.Default.Explore,
                        contentDescription = null,
                        tint = AntiqueGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "SAVED STUDY TRAIL (${trail.stops.size} STOPS)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold,
                        letterSpacing = 1.sp
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete Trail",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = trail.titleLabel,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = dateStr,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(trail.stops) { idx, stop ->
                    val isLast = idx == trail.stops.size - 1
                    Surface(
                        onClick = { onNavigateToVerse(stop.bookId, stop.chapter, stop.verseNumber) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isLast) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (isLast) AntiqueGold else Color.Transparent)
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onShareTrail,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share Trail",
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Share Trail", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }

                Button(
                    onClick = onResumeTrail,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = "Resume Trail",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Resume Trail", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}
