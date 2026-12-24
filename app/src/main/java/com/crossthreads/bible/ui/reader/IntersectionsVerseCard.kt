package com.crossthreads.bible.ui.reader

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.HighlightColor
import com.crossthreads.bible.data.model.ScriptureScene
import com.crossthreads.bible.data.model.VerseAnnotation
import com.crossthreads.bible.data.repository.BibleDictionaryEntry
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.goldLeafFoilBorder

private val SHEET_WORDS_OF_CHRIST_REGEX = Regex("""<wj>(.*?)</wj>""")

@Composable
internal fun IlluminatedSceneBannerCard(
    scene: ScriptureScene,
    onClick: () -> Unit
) {
    val sceneShape = RoundedCornerShape(16.dp)
    Surface(
        onClick = onClick,
        shape = sceneShape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .goldLeafFoilBorder(shape = sceneShape, borderWidth = 1.dp, alpha = 0.78f)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(scene.drawableRes),
                contentDescription = scene.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            )

            HorizontalDivider(color = AntiqueGold.copy(alpha = 0.35f), thickness = 1.dp)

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
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = AntiqueGold.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "ILLUMINATED SCENE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = AntiqueGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Text(
                        text = scene.referenceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = scene.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = scene.summary,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = ScriptureFontFamily),
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun SelectedVerseAnnotationCard(
    verse: BibleVerse,
    isBookmarked: Boolean,
    wordsOfChristEnabled: Boolean,
    wordsOfChristColor: Color,
    currentAnnotation: VerseAnnotation?,
    noteInputText: String,
    isNoteExpanded: Boolean,
    onNoteInputChange: (String) -> Unit,
    onToggleNoteExpanded: () -> Unit,
    onSelectHighlight: (HighlightColor?) -> Unit,
    onSaveNote: () -> Unit,
    onDeleteNote: () -> Unit,
    onOpenJournalDialog: () -> Unit,
    onOpenShareDialog: () -> Unit,
    onOpenCompareDialog: () -> Unit = {},
    onOpenWordStudyDialog: () -> Unit = {},
    onOpenAskDialog: () -> Unit = {},
    dictionaryMatches: List<BibleDictionaryEntry> = emptyList(),
    onOpenDictionaryTerm: (String) -> Unit = {},
    onListenFromHere: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    val selectedCardBgColor by animateColorAsState(
        targetValue = currentAnnotation?.highlightColor?.composeColor?.copy(alpha = 0.24f)
            ?: MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = tween(280, easing = LinearOutSlowInEasing),
        label = "SelectedCardBg"
    )

    val selectedCardBorderColor by animateColorAsState(
        targetValue = currentAnnotation?.highlightColor?.composeColor?.copy(alpha = 0.65f)
            ?: MaterialTheme.colorScheme.outline,
        animationSpec = tween(280, easing = LinearOutSlowInEasing),
        label = "SelectedCardBorder"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = selectedCardBgColor,
        border = BorderStroke(1.dp, selectedCardBorderColor),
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
                    IconButton(onClick = onOpenJournalDialog) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = "Add Journal Entry",
                            tint = AntiqueGold
                        )
                    }

                    IconButton(onClick = onOpenShareDialog) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Verse Card",
                            tint = AntiqueGold
                        )
                    }

                    IconButton(onClick = onListenFromHere) {
                        Icon(
                            imageVector = Icons.Default.Headphones,
                            contentDescription = "Listen from here",
                            tint = AntiqueGold
                        )
                    }

                    IconButton(onClick = onToggleBookmark) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = if (isBookmarked) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = buildWordsOfChristAnnotatedText(
                    rawText = verse.text,
                    wordsOfChristEnabled = wordsOfChristEnabled,
                    wordsOfChristColor = wordsOfChristColor,
                    normalColor = MaterialTheme.colorScheme.onSurface
                ),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Quick Study Actions: Compare Translations & Strong's Word Study
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onOpenCompareDialog,
                    shape = RoundedCornerShape(10.dp),
                    color = AntiqueGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = "Compare Translations",
                            tint = AntiqueGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Compare",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = onOpenWordStudyDialog,
                    shape = RoundedCornerShape(10.dp),
                    color = AntiqueGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Translate,
                            contentDescription = "Hebrew and Greek Word Study",
                            tint = AntiqueGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Dictionary",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = onOpenAskDialog,
                    shape = RoundedCornerShape(10.dp),
                    color = AntiqueGold.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.65f)),
                    modifier = Modifier.weight(0.85f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Ask the Scriptorium",
                            tint = AntiqueGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Ask",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (dictionaryMatches.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "WORDS IN THIS VERSE · TAP TO EXPLAIN",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(
                            items = dictionaryMatches,
                            key = { entry -> "verse_dict_chip_${verse.canonicalKey}_${entry.id}" }
                        ) { entry ->
                            Surface(
                                onClick = { onOpenDictionaryTerm(entry.term) },
                                shape = RoundedCornerShape(999.dp),
                                color = AntiqueGold.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "${entry.term} ?",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AntiqueGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HIGHLIGHT VERSE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val activeColor = currentAnnotation?.highlightColor
                    val animBg by animateColorAsState(
                        targetValue = activeColor?.composeColor?.copy(alpha = 0.22f) ?: Color.Transparent,
                        animationSpec = tween(280, easing = LinearOutSlowInEasing),
                        label = "SheetPreviewBg"
                    )
                    val animBorder by animateColorAsState(
                        targetValue = activeColor?.composeColor?.copy(alpha = 0.65f) ?: Color.Transparent,
                        animationSpec = tween(280, easing = LinearOutSlowInEasing),
                        label = "SheetPreviewBorder"
                    )
                    val animText by animateColorAsState(
                        targetValue = activeColor?.composeColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(280, easing = LinearOutSlowInEasing),
                        label = "SheetPreviewText"
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = animBg,
                        border = BorderStroke(
                            1.dp,
                            if (animBorder != Color.Transparent) animBorder
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(activeColor?.composeColor ?: Color.Gray.copy(alpha = 0.4f))
                            )
                            Text(
                                text = activeColor?.label?.let { "$it Highlight" } ?: "No Highlight",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = animText
                            )
                        }
                    }
                }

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
                                    onSelectHighlight(if (isSelected) null else colorEnum)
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
                            onClick = { onSelectHighlight(null) },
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

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onToggleNoteExpanded)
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
                        onValueChange = onNoteInputChange,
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
                        if (!currentAnnotation?.noteText.isNullOrEmpty() || noteInputText.isNotEmpty()) {
                            TextButton(onClick = onDeleteNote) {
                                Text("Delete Note", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Button(
                            onClick = onSaveNote,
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

internal fun buildWordsOfChristAnnotatedText(
    rawText: String,
    wordsOfChristEnabled: Boolean,
    wordsOfChristColor: Color,
    normalColor: Color
): AnnotatedString = buildAnnotatedString {
    val cleanRaw = rawText.trim()

    if (wordsOfChristEnabled && cleanRaw.contains("<wj>")) {
        var lastEnd = 0
        for (match in SHEET_WORDS_OF_CHRIST_REGEX.findAll(cleanRaw)) {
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
