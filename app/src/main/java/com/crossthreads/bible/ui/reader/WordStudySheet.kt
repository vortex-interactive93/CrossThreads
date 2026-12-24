package com.crossthreads.bible.ui.reader

import android.speech.tts.TextToSpeech
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.repository.BibleDictionaryEntry
import com.crossthreads.bible.data.repository.DictionaryCategory
import com.crossthreads.bible.data.repository.StrongsEntry
import com.crossthreads.bible.data.repository.StrongsMatcher
import com.crossthreads.bible.data.repository.StudyLibraryRepository
import com.crossthreads.bible.di.rememberAppContainer
import com.crossthreads.bible.ui.common.rememberIsWideStudySpread
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.UiFontFamily
import com.crossthreads.bible.ui.theme.goldLeafFoilBorder
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Non-bouncing Scriptorium sheet combining:
 * 1) Plain-English Bible Dictionary, Pronunciation Guide (with 1-tap audio), & People/Places Glossary (100% offline)
 * 2) All 14,197 Strong's Hebrew & Greek Lexicon entries (100% offline)
 */
@Composable
fun WordStudySheet(
    anchorVerse: BibleVerse? = null,
    initialTab: Int = 0, // 0 = Plain English, 1 = Greek & Hebrew
    initialDictionaryQuery: String = "",
    onJumpToVerse: ((String, Int, Int, String) -> Unit)? = null,
    onSearchWordInBible: ((String) -> Unit)? = null,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val dictRepo = rememberAppContainer().bibleDictionaryRepository
    val isWideSpread = rememberIsWideStudySpread()

    // Lightweight local TextToSpeech instance strictly for 1-tap word/name pronunciation.
    var pronouncerReady by remember { mutableStateOf(false) }
    val pronouncer = remember(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.US
                pronouncerReady = true
            }
        }
        engine
    }
    DisposableEffect(pronouncer) {
        onDispose {
            try {
                pronouncer.stop()
                pronouncer.shutdown()
            } catch (_: Exception) {}
        }
    }

    fun speakWord(word: String) {
        if (!pronouncerReady) return
        try {
            pronouncer.setSpeechRate(0.88f)
            pronouncer.speak(word, TextToSpeech.QUEUE_FLUSH, null, "dict_pron_$word")
        } catch (_: Exception) {}
    }

    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    // --- Plain-English Dictionary State ---
    val verseMatchedDictEntries = remember(anchorVerse?.canonicalKey) {
        anchorVerse?.let { dictRepo.findTermsInVerseText(it.plainText, maxResults = 8) } ?: emptyList()
    }
    var dictQuery by remember(initialDictionaryQuery) { mutableStateOf(initialDictionaryQuery) }
    var dictCategory by remember { mutableStateOf(DictionaryCategory.ALL) }
    val dictResults = remember(dictQuery, dictCategory, verseMatchedDictEntries) {
        when {
            dictQuery.isNotBlank() -> dictRepo.search(dictQuery, dictCategory)
            dictCategory == DictionaryCategory.ALL && verseMatchedDictEntries.isNotEmpty() -> {
                // Show words detected in this verse first, followed by the full A-Z glossary.
                val matchedIds = verseMatchedDictEntries.map { it.id }.toSet()
                verseMatchedDictEntries + dictRepo.allEntries.filter { it.id !in matchedIds }
            }
            else -> dictRepo.filterByCategory(dictCategory)
        }
    }

    // --- Strong's Hebrew & Greek State ---
    val preferGreek = remember(anchorVerse?.bookId) {
        anchorVerse?.let { !isOldTestament(it.bookId) } ?: true
    }
    val verseTokens = remember(anchorVerse?.canonicalKey) {
        anchorVerse?.let { StrongsMatcher.extractStudyTokens(it.plainText, maxTokens = 8) }
            ?: listOf("love", "grace", "peace", "faith", "truth", "holy", "spirit", "wisdom")
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedToken by remember(anchorVerse?.canonicalKey) { mutableStateOf(verseTokens.firstOrNull() ?: "grace") }
    var entries by remember { mutableStateOf<List<StrongsEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(activeTab, searchQuery, selectedToken, preferGreek) {
        if (activeTab != 1) return@LaunchedEffect
        val q = searchQuery.trim()
        if (q.isNotEmpty()) {
            isLoading = true
            delay(180L)
            entries = StudyLibraryRepository.searchStrongs(q, limit = 20)
            isLoading = false
        } else {
            isLoading = true
            entries = StudyLibraryRepository.lookupStrongsForEnglishWord(selectedToken, preferGreek = preferGreek, limit = 10)
            isLoading = false
        }
    }

    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.58f))
                .clickable { onDismissRequest() }
        ) {
            Surface(
                shape = sheetShape,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(
                        if (isWideSpread) {
                            Modifier
                                .widthIn(max = 640.dp)
                                .fillMaxWidth()
                                .fillMaxHeight(0.88f)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.91f)
                        }
                    )
                    .goldLeafFoilBorder(shape = sheetShape, borderWidth = 1.dp, alpha = 0.55f, animated = false)
                    .clickable(enabled = false) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(AntiqueGold.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (activeTab == 0) Icons.AutoMirrored.Filled.MenuBook else Icons.Default.Translate,
                                    contentDescription = "Dictionary & Word Study",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (activeTab == 0) "Plain-English Dictionary" else "Hebrew & Greek Word Study",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (activeTab == 0) {
                                        val prefix = anchorVerse?.let { "${it.verseKey} · " } ?: ""
                                        "$prefix${dictRepo.allEntries.size} Words, People & Places · Pronunciation"
                                    } else {
                                        if (anchorVerse != null) {
                                            "${anchorVerse.verseKey} · 14,197 Strong's Roots Offline"
                                        } else {
                                            "14,197 Strong's Lexicon Entries Offline"
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AntiqueGold
                                )
                            }
                        }

                        IconButton(onClick = onDismissRequest) {
                            Icon(Icons.Default.Close, contentDescription = "Close Word Study")
                        }
                    }

                    // Mode Toggle: Plain English | Greek & Hebrew
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val tabs = listOf(0 to "Plain English", 1 to "Greek & Hebrew")
                            tabs.forEach { (tabIndex, label) ->
                                val isSelected = activeTab == tabIndex
                                val bg by animateColorAsState(
                                    targetValue = if (isSelected) AntiqueGold.copy(alpha = 0.22f) else Color.Transparent,
                                    label = "DictTabBg_$tabIndex"
                                )
                                val fg by animateColorAsState(
                                    targetValue = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    label = "DictTabFg_$tabIndex"
                                )
                                Surface(
                                    onClick = { activeTab = tabIndex },
                                    shape = RoundedCornerShape(10.dp),
                                    color = bg,
                                    border = BorderStroke(1.dp, if (isSelected) AntiqueGold else Color.Transparent),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = UiFontFamily),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = fg,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (activeTab == 0) {
                        // Plain-English Search Bar
                        OutlinedTextField(
                            value = dictQuery,
                            onValueChange = { dictQuery = it },
                            placeholder = { Text("Search word, person, or place (e.g. grace, Pharisee, Jericho)...", fontSize = 12.sp, maxLines = 1) },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(18.dp))
                            },
                            trailingIcon = {
                                if (dictQuery.isNotEmpty()) {
                                    IconButton(onClick = { dictQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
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

                        // Category Filter Chips
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(
                                items = DictionaryCategory.entries,
                                key = { cat -> "dict_cat_${cat.name}" }
                            ) { cat ->
                                val isSelected = cat == dictCategory
                                Surface(
                                    onClick = { dictCategory = cat },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) AntiqueGold.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    )
                                ) {
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                        if (dictResults.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "No dictionary entry matched \"$dictQuery\".",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Try the Greek & Hebrew tab for all 14,197 Strong's roots.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AntiqueGold
                                    )
                                }
                            }
                        } else {
                            val matchedIds = remember(verseMatchedDictEntries) {
                                verseMatchedDictEntries.map { it.id }.toSet()
                            }
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (dictQuery.isBlank() && dictCategory == DictionaryCategory.ALL && verseMatchedDictEntries.isNotEmpty()) {
                                    item(key = "dict_header_in_verse") {
                                        Text(
                                            text = "FOUND IN THIS VERSE (${verseMatchedDictEntries.size})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp,
                                            color = AntiqueGold,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }

                                items(
                                    items = dictResults,
                                    key = { entry -> "dict_entry_${entry.id}" }
                                ) { entry ->
                                    val isInCurrentVerse = entry.id in matchedIds && dictQuery.isBlank()
                                    DictionaryEntryCard(
                                        entry = entry,
                                        highlightBadge = isInCurrentVerse,
                                        canSpeak = pronouncerReady,
                                        onSpeak = { speakWord(entry.term) },
                                        onJumpToVerse = onJumpToVerse?.let { cb ->
                                            {
                                                onDismissRequest()
                                                cb(entry.bookId, entry.chapter, entry.verseNumber, entry.reference)
                                            }
                                        },
                                        onSearchInBible = onSearchWordInBible?.let { cb ->
                                            {
                                                onDismissRequest()
                                                cb(entry.term)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        // Strong's Greek & Hebrew Lexicon Search Bar
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search word, G26, H2617, shalom, agape...", fontSize = 12.5.sp, maxLines = 1) },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(18.dp))
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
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

                        // Key Word Chips from Verse
                        if (searchQuery.isBlank() && verseTokens.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(
                                    items = verseTokens,
                                    key = { tok -> "ws_tok_$tok" }
                                ) { token ->
                                    val isSelected = token == selectedToken
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) AntiqueGold.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier.clickable { selectedToken = token }
                                    ) {
                                        Text(
                                            text = token.replaceFirstChar { it.titlecase(Locale.US) },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                        if (isLoading) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = AntiqueGold)
                            }
                        } else if (entries.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No lexicon roots matched \"${searchQuery.ifBlank { selectedToken }}\".",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(
                                    items = entries,
                                    key = { entry -> "strongs_${entry.code}" }
                                ) { entry ->
                                    StrongsLexiconCard(
                                        entry = entry,
                                        searchTerm = searchQuery.ifBlank { selectedToken },
                                        onSearchInBible = onSearchWordInBible?.let { cb ->
                                            {
                                                onDismissRequest()
                                                cb(searchQuery.ifBlank { selectedToken })
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DictionaryEntryCard(
    entry: BibleDictionaryEntry,
    highlightBadge: Boolean,
    canSpeak: Boolean,
    onSpeak: () -> Unit,
    onJumpToVerse: (() -> Unit)?,
    onSearchInBible: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (highlightBadge) {
            AntiqueGold.copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = AntiqueGold.copy(alpha = if (highlightBadge) 0.58f else 0.32f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = AntiqueGold.copy(alpha = 0.20f)
                    ) {
                        Text(
                            text = entry.category.label.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = AntiqueGold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (highlightBadge) {
                        Text(
                            text = "IN THIS VERSE",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = AntiqueGold
                        )
                    }
                }

                // 1-Tap Pronunciation Speaker Pill
                if (entry.pronunciation.isNotBlank()) {
                    Surface(
                        onClick = onSpeak,
                        enabled = canSpeak,
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Pronounce ${entry.term}",
                                tint = AntiqueGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = entry.pronunciation,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Text(
                text = entry.term,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = entry.simpleMeaning,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = ScriptureFontFamily,
                    lineHeight = 21.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            if (entry.everydayPicture.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "EVERYDAY PICTURE",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = AntiqueGold
                        )
                        Text(
                            text = entry.everydayPicture,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (entry.whyItMatters.isNotBlank()) {
                Text(
                    text = "Why it matters: ${entry.whyItMatters}",
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onJumpToVerse != null) {
                    OutlinedButton(
                        onClick = onJumpToVerse,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f))
                    ) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = entry.reference,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )
                    }
                } else {
                    Text(
                        text = "Key Verse: ${entry.reference}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AntiqueGold,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }

                if (onSearchInBible != null) {
                    OutlinedButton(
                        onClick = onSearchInBible,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Find Uses",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StrongsLexiconCard(
    entry: StrongsEntry,
    searchTerm: String,
    onSearchInBible: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.38f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = AntiqueGold.copy(alpha = 0.20f)
                    ) {
                        Text(
                            text = entry.code,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = entry.languageLabel.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (entry.translit.isNotBlank()) {
                    Text(
                        text = entry.translit,
                        style = MaterialTheme.typography.labelMedium,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold
                    )
                }
            }

            // Original Script Lemma + Pronunciation
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = entry.lemma,
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = ScriptureFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (entry.pron.isNotBlank()) {
                    Text(
                        text = "(${entry.pron})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }

            if (entry.strongsDef.isNotBlank()) {
                Text(
                    text = entry.strongsDef,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 20.sp
                )
            }

            if (entry.kjvDef.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "KJV RENDERINGS",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = AntiqueGold
                    )
                    Text(
                        text = formatKjvRenderings(entry.kjvDef),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (entry.derivation.isNotBlank()) {
                Text(
                    text = "Origin: ${entry.derivation}",
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    fontSize = 11.sp
                )
            }

            if (onSearchInBible != null && !StrongsMatcher.isStrongsCode(searchTerm)) {
                OutlinedButton(
                    onClick = onSearchInBible,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Find \"$searchTerm\" in Bible",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold
                    )
                }
            }
        }
    }
}

internal fun formatKjvRenderings(raw: String): String {
    if (raw.isBlank()) return ""
    return raw
        .replace(Regex("""\[(?:idiom|phrase|fig\.|lit\.|marg\.)\]\s*""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\(\(([^)]*)\)\)"""), "$1")
        .replace(Regex("""[+×]"""), "")
        .replace(Regex("""\s*,\s*"""), ", ")
        .replace(Regex("""\s{2,}"""), " ")
        .trim()
        .trimStart(',', ';', ':', '-')
        .trim()
}
