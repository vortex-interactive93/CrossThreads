package com.crossthreads.bible.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.CrossReference
import com.crossthreads.bible.data.model.HighlightColor
import com.crossthreads.bible.data.repository.AnnotationRepository
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.ThemeMode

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
    onDismissRequest: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
        containerColor = MaterialTheme.colorScheme.surface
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
            modifier = Modifier
                .fillMaxHeight(0.88f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        )
    }
}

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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val annotationRepo = remember { AnnotationRepository(context) }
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
    var isLoading by remember { mutableStateOf(true) }

    val wordsOfChristColor = getWordsOfChristColor(currentTheme)

    LaunchedEffect(verse.canonicalKey) {
        isLoading = true
        connectedVerses = BibleRepository.getConnectedVerses(verse.canonicalKey)
        isLoading = false
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Header Row Item
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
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
                    }

                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                HorizontalDivider()
            }
        }

        // Selected Verse Card Item
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                            // "Listen from here" Action Button
                            IconButton(onClick = {
                                onListenFromHere()
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Headphones,
                                    contentDescription = "Listen from here",
                                    tint = AntiqueGold
                                )
                            }

                            // Bookmark Action Button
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

                    // Highlight Swatches Row
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "HIGHLIGHT VERSE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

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
                                if (!currentAnnotation?.noteText.isNullOrEmpty()) {
                                    TextButton(onClick = {
                                        annotationRepo.deleteNote(verse.canonicalKey)
                                        noteInputText = ""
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

        // Section Title Item
        item {
            Text(
                text = "CONNECTED THREADS (${connectedVerses.size})",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AntiqueGold)
                }
            }
        } else if (connectedVerses.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No cross-references registered for this verse yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(connectedVerses) { (ref, targetVerse) ->
                CrossReferenceCard(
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
}

@Composable
private fun CrossReferenceCard(
    ref: CrossReference,
    targetVerse: BibleVerse,
    currentTheme: ThemeMode,
    wordsOfChristEnabled: Boolean,
    onJumpToVerse: () -> Unit
) {
    val wordsOfChristColor = getWordsOfChristColor(currentTheme)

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

                // Study Bible Relevance Badge
                if (ref.votes >= 100) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = AntiqueGold.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "Key Thread",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else if (ref.votes in 25..99) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = "Strong Link",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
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

private fun getWordsOfChristColor(themeMode: ThemeMode): Color {
    return when (themeMode) {
        ThemeMode.DARK -> Color(0xFFE06C65) // Warm coral-crimson for Midnight & Gold
        ThemeMode.LIGHT -> Color(0xFF9E1B1B) // Deep rubric crimson for Parchment
        ThemeMode.SEPIA -> Color(0xFF8F321E) // Warm oxblood / burnt rust for Sepia
    }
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
