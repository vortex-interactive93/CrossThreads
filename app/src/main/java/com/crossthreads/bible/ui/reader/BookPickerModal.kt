package com.crossthreads.bible.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.crossthreads.bible.data.model.Book
import com.crossthreads.bible.data.model.Testament
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.ui.theme.AntiqueGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookPickerModal(
    currentBookId: String,
    currentChapter: Int,
    onChapterSelected: (String, Int) -> Unit,
    onDismissRequest: () -> Unit
) {
    var selectedTestament by remember { mutableStateOf(Testament.OLD) }
    var allBooks by remember { mutableStateOf<List<Book>>(emptyList()) }
    var selectedBook by remember { mutableStateOf<Book?>(null) }

    LaunchedEffect(currentBookId) {
        allBooks = BibleRepository.getBooks()
        selectedBook = BibleRepository.getBookById(currentBookId) ?: allBooks.firstOrNull()
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight(0.85f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (selectedBook != null && selectedBook?.id != currentBookId) {
                    IconButton(onClick = { selectedBook = null }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Books"
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }

                Text(
                    text = if (selectedBook != null) "${selectedBook?.name} - Select Chapter" else "Select Scripture",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                IconButton(onClick = onDismissRequest) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            HorizontalDivider()

            if (selectedBook == null) {
                // Testament Tabs
                PrimaryTabRow(
                    selectedTabIndex = if (selectedTestament == Testament.OLD) 0 else 1,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = AntiqueGold
                ) {
                    Tab(
                        selected = selectedTestament == Testament.OLD,
                        onClick = { selectedTestament = Testament.OLD },
                        text = {
                            Text(
                                "Old Testament",
                                fontWeight = if (selectedTestament == Testament.OLD) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                    Tab(
                        selected = selectedTestament == Testament.NEW,
                        onClick = { selectedTestament = Testament.NEW },
                        text = {
                            Text(
                                "New Testament",
                                fontWeight = if (selectedTestament == Testament.NEW) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Book List
                val filteredBooks = allBooks.filter { it.testament == selectedTestament }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredBooks) { book ->
                        BookItemRow(
                            book = book,
                            isSelected = book.id.equals(currentBookId, ignoreCase = true),
                            onClick = { selectedBook = book }
                        )
                    }
                }
            } else {
                // Chapter Picker Grid
                val book = selectedBook!!
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${book.name} (${book.totalChapters} Chapters)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        TextButton(onClick = { selectedBook = null }) {
                            Text("Change Book", color = AntiqueGold)
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 54.dp),
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(book.totalChapters) { index ->
                            val ch = index + 1
                            val isCurrent = book.id.equals(currentBookId, ignoreCase = true) && ch == currentChapter
                            ChapterBox(
                                chapter = ch,
                                isSelected = isCurrent,
                                onClick = {
                                    onChapterSelected(book.id, ch)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookItemRow(
    book: Book,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) AntiqueGold.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = book.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "${book.totalChapters} ch",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChapterBox(
    chapter: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) AntiqueGold else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$chapter",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface
        )
    }
}
