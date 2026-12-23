package com.crossthreads.bible.ui.search

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.data.repository.SearchVerseResult
import com.crossthreads.bible.ui.common.scriptoriumScrollStabilizer
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.UiFontFamily
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onNavigateToVerse: (String, Int, Int) -> Unit,
    onOpenThread: (String, Int, Int, String) -> Unit = { _, _, _, _ -> }
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SearchVerseResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    var selectedTestament by remember { mutableStateOf("ALL") } // "ALL", "OT", "NT"
    var selectedBookFilter by remember { mutableStateOf<String?>(null) } // null or bookId

    var recentSearches by remember { mutableStateOf(getRecentSearches(context)) }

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

    var activeSearchQuery by remember { mutableStateOf("") }

    // Debounced search trigger (~250ms)
    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            results = emptyList()
            activeSearchQuery = ""
            isSearching = false
        } else {
            isSearching = true
            delay(250L)
            val searchResults = BibleRepository.searchVerses(q)
            results = searchResults
            activeSearchQuery = q
            isSearching = false
            saveRecentSearch(context, q)
            recentSearches = getRecentSearches(context)
        }
    }

    // Testament and Book Filter Calculation
    val filteredResults = remember(results, selectedTestament, selectedBookFilter) {
        var list = results
        if (selectedTestament != "ALL") {
            list = list.filter { BibleRepository.normalizeTestament(it.testament) == selectedTestament }
        }
        if (selectedBookFilter != null) {
            val targetId = selectedBookFilter!!.uppercase(Locale.US)
            list = list.filter { it.bookId.uppercase(Locale.US) == targetId }
        }
        list
    }

    val otCount = remember(results) { results.count { BibleRepository.normalizeTestament(it.testament) == "OT" } }
    val ntCount = remember(results) { results.count { BibleRepository.normalizeTestament(it.testament) == "NT" } }

    val bookMatchCounts = remember(results, selectedTestament) {
        val base = if (selectedTestament == "ALL") {
            results
        } else {
            results.filter { BibleRepository.normalizeTestament(it.testament) == selectedTestament }
        }
        val map = mutableMapOf<Pair<String, String>, Int>()
        base.forEach { res ->
            val normId = res.bookId.uppercase(Locale.US)
            val key = Pair(normId, res.bookName)
            map[key] = (map[key] ?: 0) + 1
        }
        map.toList().sortedByDescending { it.second }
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
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = AntiqueGold
                        )
                        Text(
                            text = "Visual Scripture Search",
                            style = MaterialTheme.typography.titleLarge,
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
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Search Input Field
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        "Search verses or references (e.g. John 3:16, grace)...",
                        fontSize = 13.sp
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
                        IconButton(onClick = {
                            searchQuery = ""
                            selectedBookFilter = null
                            selectedTestament = "ALL"
                        }) {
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
                // Recent Searches & Popular Suggestions
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .scriptoriumScrollStabilizer(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (recentSearches.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                        imageVector = Icons.Default.History,
                                        contentDescription = "History",
                                        tint = AntiqueGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "RECENT SEARCHES",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold,
                                        letterSpacing = 1.sp
                                    )
                                }

                                TextButton(onClick = {
                                    clearRecentSearches(context)
                                    recentSearches = emptyList()
                                }) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteSweep,
                                        contentDescription = "Clear",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Clear", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(recentSearches) { query ->
                                    Surface(
                                        onClick = { searchQuery = query },
                                        shape = RoundedCornerShape(12.dp),
                                        color = AntiqueGold.copy(alpha = 0.15f),
                                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = query,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "POPULAR SUGGESTIONS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 1.sp
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(starterSuggestions) { suggestion ->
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
                }
            } else {
                // Testament Filter Pills (ALL, OT, NT)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val testaments = listOf(
                        Triple("ALL", "All", results.size),
                        Triple("OT", "Old Testament", otCount),
                        Triple("NT", "New Testament", ntCount)
                    )

                    testaments.forEach { (code, label, count) ->
                        val isSelected = selectedTestament == code
                        val chipBg by animateColorAsState(
                            targetValue = if (isSelected) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                            label = "TestChipBg"
                        )
                        val chipBorder by animateColorAsState(
                            targetValue = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            label = "TestChipBorder"
                        )
                        val chipText by animateColorAsState(
                            targetValue = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            label = "TestChipText"
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = chipBg,
                            border = BorderStroke(1.dp, chipBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    selectedTestament = code
                                    selectedBookFilter = null
                                }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$label ($count)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.sp,
                                    color = chipText
                                )
                            }
                        }
                    }
                }

                // Matching Book Filter Chips
                if (bookMatchCounts.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item(key = "book_all_chip") {
                            val isAllSelected = selectedBookFilter == null
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isAllSelected) AntiqueGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (isAllSelected) AntiqueGold else Color.Transparent),
                                modifier = Modifier.clickable { selectedBookFilter = null }
                            ) {
                                Text(
                                    text = "All Books",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isAllSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        items(bookMatchCounts, key = { "book_${it.first.first.uppercase(Locale.US)}" }) { (bookPair, count) ->
                            val bId = bookPair.first.uppercase(Locale.US)
                            val bName = bookPair.second
                            val isSelected = selectedBookFilter?.uppercase(Locale.US) == bId

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) AntiqueGold.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (isSelected) AntiqueGold else Color.Transparent),
                                modifier = Modifier.clickable {
                                    selectedBookFilter = if (isSelected) null else bId
                                }
                            ) {
                                Text(
                                    text = "$bName ($count)",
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
                }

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
                            text = if (filteredResults.isNotEmpty()) "${filteredResults.size} MATCHING VERSES" else "NO MATCHING VERSES FOUND",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Results List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .scriptoriumScrollStabilizer(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredResults, key = { it.canonicalKey }) { result ->
                        SearchResultCard(
                            result = result,
                            query = activeSearchQuery.ifEmpty { searchQuery },
                            onClick = {
                                onNavigateToVerse(result.bookId, result.chapter, result.verseNumber)
                            },
                            onOpenThread = {
                                onOpenThread(result.bookId, result.chapter, result.verseNumber, result.canonicalKey)
                            }
                        )
                    }
                }
            }
        }
    }

@Composable
private fun SearchResultCard(
    result: SearchVerseResult,
    query: String,
    onClick: () -> Unit,
    onOpenThread: () -> Unit
) {
    Surface(
        onClick = onClick,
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
            // Header Row: Reference ("John 4:10") + Testament Badge + Thread Count Pill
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
                        text = "${result.bookName} ${result.chapter}:${result.verseNumber}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = UiFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold
                    )

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = result.testament.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (result.threadCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AntiqueGold.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f)),
                        modifier = Modifier.clickable(onClick = onOpenThread)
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
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${result.threadCount} threads",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold,
                                fontSize = 10.sp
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

            // Read Verse & Explore Threads Action Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (result.threadCount > 0) {
                    TextButton(onClick = onOpenThread) {
                        Icon(
                            imageVector = Icons.Default.Hub,
                            contentDescription = "Explore Threads",
                            modifier = Modifier.size(14.dp),
                            tint = AntiqueGold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Explore Threads", color = AntiqueGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                TextButton(onClick = onClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = "Read",
                        modifier = Modifier.size(14.dp),
                        tint = AntiqueGold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Read Verse", color = AntiqueGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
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

private const val PREFS_NAME = "crossthreads_search_history"
private const val KEY_HISTORY = "recent_queries"

private fun getRecentSearches(context: Context): List<String> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val set = prefs.getStringSet(KEY_HISTORY, emptySet()) ?: emptySet()
    return set.toList().reversed()
}

private fun saveRecentSearch(context: Context, query: String) {
    val clean = query.trim()
    if (clean.length < 2) return
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val list = getRecentSearches(context).toMutableList()
    list.remove(clean)
    list.add(0, clean)
    val trimmed = if (list.size > 10) list.take(10) else list
    prefs.edit().putStringSet(KEY_HISTORY, trimmed.toSet()).apply()
}

private fun clearRecentSearches(context: Context) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().remove(KEY_HISTORY).apply()
}
