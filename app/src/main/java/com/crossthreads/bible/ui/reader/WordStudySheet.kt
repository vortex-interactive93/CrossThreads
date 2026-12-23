package com.crossthreads.bible.ui.reader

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.repository.StrongsEntry
import com.crossthreads.bible.data.repository.StrongsMatcher
import com.crossthreads.bible.data.repository.StudyLibraryRepository
import com.crossthreads.bible.ui.common.rememberIsWideStudySpread
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.goldLeafFoilBorder
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Non-bouncing Scriptorium sheet exploring all 14,197 offline Strong's Hebrew & Greek entries
 * with 1-tap key word chips extracted from the active verse and instant code/root search.
 */
@Composable
fun WordStudySheet(
    anchorVerse: BibleVerse? = null,
    onSearchWordInBible: ((String) -> Unit)? = null,
    onDismissRequest: () -> Unit
) {
    val isWideSpread = rememberIsWideStudySpread()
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

    LaunchedEffect(searchQuery, selectedToken, preferGreek) {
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
                                .fillMaxHeight(0.86f)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.90f)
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
                                    imageVector = Icons.Default.Translate,
                                    contentDescription = "Word Study",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Hebrew & Greek Word Study",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (anchorVerse != null) {
                                        "${anchorVerse.verseKey} · 14,197 Strong's Roots Offline"
                                    } else {
                                        "14,197 Strong's Lexicon Entries Offline"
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

                    // Lexicon Search Bar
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
