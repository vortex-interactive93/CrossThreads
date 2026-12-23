package com.crossthreads.bible.ui.guides

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.data.repository.GuideCategory
import com.crossthreads.bible.data.repository.GuideVerseRef
import com.crossthreads.bible.data.repository.WhereToTurnGuide
import com.crossthreads.bible.data.repository.WhereToTurnMatcher
import com.crossthreads.bible.di.rememberAppContainer
import com.crossthreads.bible.ui.common.rememberIsWideStudySpread
import com.crossthreads.bible.ui.common.scriptoriumScrollStabilizer
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.UiFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhereToTurnScreen(
    onNavigateToVerse: (String, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val repo = rememberAppContainer().whereToTurnRepository
    val isWideSpread = rememberIsWideStudySpread()

    var selectedCategory by remember { mutableStateOf(GuideCategory.ALL) }
    var filterQuery by remember { mutableStateOf("") }
    var activeGuide by remember { mutableStateOf<WhereToTurnGuide?>(null) }

    val displayedGuides = remember(repo.allGuides, selectedCategory, filterQuery) {
        val byCat = WhereToTurnMatcher.filterByCategory(repo.allGuides, selectedCategory)
        if (filterQuery.trim().length >= 2) {
            WhereToTurnMatcher.matchGuides(byCat, filterQuery, maxResults = byCat.size)
        } else {
            byCat
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Search / Filter input
        OutlinedTextField(
            value = filterQuery,
            onValueChange = { filterQuery = it },
            placeholder = {
                Text(
                    text = "Where to turn when feeling...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Filter guides",
                    tint = AntiqueGold,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (filterQuery.isNotEmpty()) {
                    IconButton(onClick = { filterQuery = "" }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear filter",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AntiqueGold,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        )

        // Category Filter Row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(GuideCategory.entries.toTypedArray(), key = { "guide_cat_${it.id}" }) { cat ->
                val isSelected = selectedCategory == cat
                val chipBg by animateColorAsState(
                    targetValue = if (isSelected) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                    label = "GuideCatBg_${cat.id}"
                )
                val chipFg by animateColorAsState(
                    targetValue = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "GuideCatFg_${cat.id}"
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = chipBg,
                    border = BorderStroke(1.dp, if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.clickable { selectedCategory = cat }
                ) {
                    Text(
                        text = cat.shortTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = chipFg,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Subtitle count
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "WHERE TO TURN · ${displayedGuides.size} GUIDES",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = AntiqueGold
            )
            Text(
                text = "100% Offline BSB",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Guide Cards Grid / List
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .scriptoriumScrollStabilizer(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (displayedGuides.isEmpty()) {
                item(key = "guides_empty_state") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Spa,
                                contentDescription = null,
                                tint = AntiqueGold.copy(alpha = 0.7f),
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "No matching guide for \"$filterQuery\"",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Try words like worthless, anxious, lonely, decision, forgive, hope, or rest.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (isWideSpread) {
                val rows = displayedGuides.chunked(2)
                items(rows, key = { row -> "guide_row_${row.joinToString("_") { it.id }}" }) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        row.forEach { guide ->
                            WhereToTurnCard(
                                guide = guide,
                                onClick = { activeGuide = guide },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (row.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(displayedGuides, key = { "guide_card_${it.id}" }) { guide ->
                    WhereToTurnCard(
                        guide = guide,
                        onClick = { activeGuide = guide },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    activeGuide?.let { guide ->
        WhereToTurnGuideDialog(
            guide = guide,
            onNavigateToVerse = { bookId, ch, v ->
                activeGuide = null
                onNavigateToVerse(bookId, ch, v)
            },
            onDismissRequest = { activeGuide = null }
        )
    }
}

@Composable
private fun WhereToTurnCard(
    guide: WhereToTurnGuide,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
        modifier = modifier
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
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = AntiqueGold.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = guide.category.shortTitle.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold,
                        letterSpacing = 0.6.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "${guide.totalVerses} passages",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = guide.title,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = UiFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = guide.openingReflection,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = ScriptureFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = guide.sections.firstOrNull()?.verses?.firstOrNull()?.label.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AntiqueGold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open guide",
                    tint = AntiqueGold,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Non-bouncing Scriptorium Dialog Sheet presenting a complete "Where to Turn" guide
 * with live offline BSB Scripture text, thematic sections, and a closing prayer.
 */
@Composable
fun WhereToTurnGuideDialog(
    guide: WhereToTurnGuide,
    onNavigateToVerse: (String, Int, Int) -> Unit,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    var loadedVerses by remember(guide.id) { mutableStateOf<Map<String, BibleVerse>>(emptyMap()) }

    LaunchedEffect(guide.id) {
        val map = mutableMapOf<String, BibleVerse>()
        guide.sections.forEach { section ->
            section.verses.forEach { ref ->
                if (!map.containsKey(ref.canonicalKey)) {
                    BibleRepository.getVerseByKey(ref.canonicalKey)?.let { verse ->
                        map[ref.canonicalKey] = verse
                    }
                }
            }
        }
        loadedVerses = map
    }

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
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable { onDismissRequest() }
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.25f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.90f)
                    .clickable(enabled = false) {}
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Spa,
                                    contentDescription = null,
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "WHERE TO TURN · ${guide.category.shortTitle.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.9.sp,
                                    color = AntiqueGold
                                )
                            }
                            Text(
                                text = guide.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = UiFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, guide.title)
                                        putExtra(Intent.EXTRA_TEXT, guide.formatShareText())
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Guide"))
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share Guide",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = onDismissRequest) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = AntiqueGold.copy(alpha = 0.22f))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        // Opening Reflection
                        item(key = "guide_intro_${guide.id}") {
                            Text(
                                text = guide.openingReflection,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = ScriptureFontFamily,
                                    lineHeight = 26.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Thematic Sections
                        guide.sections.forEachIndexed { sIdx, section ->
                            item(key = "guide_sec_${guide.id}_$sIdx") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = AntiqueGold.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                text = "${sIdx + 1}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = AntiqueGold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = section.heading,
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = UiFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Text(
                                        text = section.summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    section.verses.forEachIndexed { vIdx, ref ->
                                        GuideVerseCard(
                                            ref = ref,
                                            verse = loadedVerses[ref.canonicalKey],
                                            onOpenInReader = {
                                                onNavigateToVerse(ref.bookId, ref.chapter, ref.verseNumber)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Closing Prayer Card
                        item(key = "guide_prayer_${guide.id}") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = AntiqueGold.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FavoriteBorder,
                                            contentDescription = null,
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "A SHORT PRAYER",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.9.sp,
                                            color = AntiqueGold
                                        )
                                    }
                                    Text(
                                        text = guide.closingPrayer,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = ScriptureFontFamily,
                                            fontStyle = FontStyle.Italic,
                                            lineHeight = 23.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        item(key = "guide_footer_spacer_${guide.id}") {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideVerseCard(
    ref: GuideVerseRef,
    verse: BibleVerse?,
    onOpenInReader: () -> Unit
) {
    Surface(
        onClick = onOpenInReader,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ref.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Read",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = AntiqueGold.copy(alpha = 0.85f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open ${ref.label}",
                        tint = AntiqueGold.copy(alpha = 0.85f),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            if (verse != null) {
                Text(
                    text = verse.plainText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = ScriptureFontFamily,
                        lineHeight = 22.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
