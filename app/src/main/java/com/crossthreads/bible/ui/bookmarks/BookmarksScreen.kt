package com.crossthreads.bible.ui.bookmarks

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.VerseAnnotation
import com.crossthreads.bible.data.repository.AnnotationRepository
import com.crossthreads.bible.data.repository.BookmarkRepository
import com.crossthreads.bible.data.repository.StudyBackupManager
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import kotlinx.coroutines.launch

data class SavedHubItem(
    val verse: BibleVerse,
    val isBookmarked: Boolean,
    val annotation: VerseAnnotation?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksScreen(
    onNavigateToVerse: (String, Int, Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val bookmarkRepo = remember { BookmarkRepository(context) }
    val annotationRepo = remember { AnnotationRepository(context) }

    var selectedFilter by remember { mutableStateOf("All") }
    var savedItems by remember { mutableStateOf<List<SavedHubItem>>(emptyList()) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }

    // Export Backup Launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = StudyBackupManager.exportToUri(context, uri)
                res.onSuccess { summary ->
                    snackbarHostState.showSnackbar(
                        "Backup exported successfully! (${summary.bookmarkCount} bookmarks, ${summary.annotationCount} notes/highlights)"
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
                        "Backup restored! (${summary.bookmarkCount} bookmarks, ${summary.annotationCount} notes/highlights, ${summary.planDayCount} plan days)"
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
        isLoading = false
    }

    val filteredItems = remember(savedItems, selectedFilter) {
        when (selectedFilter) {
            "Bookmarks" -> savedItems.filter { it.isBookmarked }
            "Highlights" -> savedItems.filter { it.annotation?.highlightColor != null }
            "Notes" -> savedItems.filter { !it.annotation?.noteText.isNullOrEmpty() }
            else -> savedItems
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
                        text = "Export or restore your study notes, highlights, bookmarks, and reading plans 100% offline.",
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

            // Filter Pills Row
            val filterScrollState = rememberScrollState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(filterScrollState),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val filters = listOf("All", "Bookmarks", "Highlights", "Notes")
                filters.forEach { filterName ->
                    val isSelected = selectedFilter == filterName
                    val count = when (filterName) {
                        "Bookmarks" -> savedItems.count { it.isBookmarked }
                        "Highlights" -> savedItems.count { it.annotation?.highlightColor != null }
                        "Notes" -> savedItems.count { !it.annotation?.noteText.isNullOrEmpty() }
                        else -> savedItems.size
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

            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AntiqueGold)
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
                    modifier = Modifier.fillMaxSize(),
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
                                refreshTrigger++
                            }
                        )
                    }
                }
            }
        }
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
                            text = ann!!.noteText,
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
