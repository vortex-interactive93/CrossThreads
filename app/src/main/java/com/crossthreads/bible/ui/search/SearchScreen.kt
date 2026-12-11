package com.crossthreads.bible.ui.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.data.repository.SearchVerseResult
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.UiFontFamily
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onNavigateToVerse: (String, Int, Int) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SearchVerseResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    val starterSuggestions = listOf(
        "John 3:16",
        "Ps 23",
        "Rom 8:28",
        "living water",
        "shepherd",
        "faith",
        "grace",
        "peace",
        "light of the world"
    )

    // Debounced search trigger (~250ms)
    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            results = emptyList()
            isSearching = false
        } else {
            isSearching = true
            delay(250L)
            results = BibleRepository.searchVerses(q)
            isSearching = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Scripture Search",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Search Text Field
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        "Search verses or references (e.g. John 3:16, grace)...",
                        fontSize = 14.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = AntiqueGold
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear Search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AntiqueGold,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (searchQuery.trim().isEmpty()) {
                // Starter Suggestions when empty
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "POPULAR SEARCHES & REFERENCES",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val scrollState = rememberScrollState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(scrollState),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        starterSuggestions.forEach { suggestion ->
                            Surface(
                                onClick = { searchQuery = suggestion },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = suggestion,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // Results Counter Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSearching) {
                        Text(
                            text = "Searching BSB Scripture...",
                            style = MaterialTheme.typography.labelMedium,
                            color = AntiqueGold
                        )
                        CircularProgressIndicator(
                            color = AntiqueGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text(
                            text = if (results.isNotEmpty()) "${results.size} MATCHING VERSES" else "NO MATCHING VERSES FOUND",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Results List
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(results, key = { it.canonicalKey }) { result ->
                        SearchResultCard(
                            result = result,
                            query = searchQuery,
                            onClick = {
                                onNavigateToVerse(result.bookId, result.chapter, result.verseNumber)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    result: SearchVerseResult,
    query: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header Row: Reference ("John 4:10") + Threads Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${result.bookName} ${result.chapter}:${result.verseNumber}",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = UiFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold
                )

                if (result.threadCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AntiqueGold.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Hub,
                                contentDescription = "Threads",
                                tint = AntiqueGold,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${result.threadCount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold
                            )
                        }
                    }
                }
            }

            // Highlighted Scripture Text
            val cleanResultText = result.text.replace("<wj>", "").replace("</wj>", "")
            Text(
                text = buildHighlightedScriptureText(cleanResultText, query),
                style = TextStyle(
                    fontFamily = ScriptureFontFamily,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
            )
        }
    }
}

private fun buildHighlightedScriptureText(text: String, query: String) = buildAnnotatedString {
    val keywords = query.split(Regex("""\s+"""))
        .map { it.replace(Regex("""[^\w]"""), "") }
        .filter { it.length >= 2 }

    if (keywords.isEmpty()) {
        append(text)
        return@buildAnnotatedString
    }

    val lowerText = text.lowercase(Locale.US)
    val matches = mutableListOf<Pair<Int, Int>>()

    for (kw in keywords) {
        val lowerKw = kw.lowercase(Locale.US)
        var startIndex = 0
        while (startIndex < lowerText.length) {
            val found = lowerText.indexOf(lowerKw, startIndex)
            if (found != -1) {
                matches.add(Pair(found, found + lowerKw.length))
                startIndex = found + lowerKw.length
            } else {
                break
            }
        }
    }

    if (matches.isEmpty()) {
        append(text)
        return@buildAnnotatedString
    }

    // Merge overlapping match ranges
    val sortedMatches = matches.sortedBy { it.first }
    val merged = mutableListOf<Pair<Int, Int>>()
    var curr = sortedMatches.first()

    for (i in 1 until sortedMatches.size) {
        val next = sortedMatches[i]
        if (next.first <= curr.second) {
            curr = Pair(curr.first, maxOf(curr.second, next.second))
        } else {
            merged.add(curr)
            curr = next
        }
    }
    merged.add(curr)

    var cursor = 0
    for (range in merged) {
        if (range.first > cursor) {
            append(text.substring(cursor, range.first))
        }
        withStyle(
            style = SpanStyle(
                color = AntiqueGold,
                fontWeight = FontWeight.Bold
            )
        ) {
            append(text.substring(range.first, range.second))
        }
        cursor = range.second
    }
    if (cursor < text.length) {
        append(text.substring(cursor))
    }
}
