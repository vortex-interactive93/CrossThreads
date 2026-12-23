package com.crossthreads.bible.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.JournalEntry
import com.crossthreads.bible.data.model.JournalType
import com.crossthreads.bible.data.model.PrayerCategory
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily

data class GuidedPrompt(
    val title: String,
    val question: String
)

private val reflectionPrompts = listOf(
    GuidedPrompt("Key Takeaway", "What truth, word, or detail stands out to you most in this verse?"),
    GuidedPrompt("Life Application", "How does this connect to what you're walking through right now?"),
    GuidedPrompt("Prayer Response", "How can you turn this passage into an honest prayer today?"),
    GuidedPrompt("Next Step", "What practical step of faith or obedience is this inviting you to take?")
)

private val prayerPrompts = listOf(
    GuidedPrompt("Thanksgiving", "What blessings, answers, or gifts are you giving thanks for today?"),
    GuidedPrompt("Guidance", "What decision or situation are you asking the Lord to direct?"),
    GuidedPrompt("Strength", "Where do you need God's peace, endurance, or courage right now?"),
    GuidedPrompt("Intercession", "Who are you lifting up in prayer today, and what are their needs?")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalEntryDialog(
    anchorVerse: BibleVerse? = null,
    initialEntry: JournalEntry? = null,
    onSaveEntry: (JournalEntry) -> Unit,
    onDismissRequest: () -> Unit
) {
    var selectedType by remember { mutableStateOf(initialEntry?.entryType ?: JournalType.REFLECTION) }
    var selectedCategory by remember { mutableStateOf(initialEntry?.category ?: PrayerCategory.GENERAL) }
    var titleText by remember { mutableStateOf(initialEntry?.title ?: "") }
    var bodyText by remember { mutableStateOf(initialEntry?.body ?: "") }
    var isAnswered by remember { mutableStateOf(initialEntry?.isAnswered ?: false) }

    var selectedPromptTitle by remember { mutableStateOf<String?>(initialEntry?.title?.takeIf { it.isNotEmpty() }) }

    val currentPrompts = remember(selectedType) {
        if (selectedType == JournalType.PRAYER) prayerPrompts else reflectionPrompts
    }

    val activePrompt = remember(selectedPromptTitle, currentPrompts) {
        currentPrompts.firstOrNull { it.title == selectedPromptTitle }
    }

    val refLabel = remember(anchorVerse, initialEntry) {
        initialEntry?.referenceLabel
            ?: if (anchorVerse != null) "${anchorVerse.bookName} ${anchorVerse.chapter}:${anchorVerse.verseNumber}" else null
    }

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .imePadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
                    .scriptoriumScrollStabilizer(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (selectedType == JournalType.PRAYER) Icons.Default.VolunteerActivism else Icons.Default.EditNote,
                            contentDescription = null,
                            tint = AntiqueGold
                        )
                        Text(
                            text = if (initialEntry != null) "Edit Journal Entry" else "New Journal Entry",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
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

                // Type Segmented Switch (Reflection vs Prayer)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val isReflection = selectedType == JournalType.REFLECTION
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isReflection) AntiqueGold.copy(alpha = 0.22f) else androidx.compose.ui.graphics.Color.Transparent,
                            border = BorderStroke(1.dp, if (isReflection) AntiqueGold else androidx.compose.ui.graphics.Color.Transparent),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    if (selectedType != JournalType.REFLECTION) {
                                        selectedType = JournalType.REFLECTION
                                        selectedPromptTitle = null
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = null,
                                    tint = if (isReflection) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Reflection",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isReflection) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        val isPrayer = selectedType == JournalType.PRAYER
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isPrayer) AntiqueGold.copy(alpha = 0.22f) else androidx.compose.ui.graphics.Color.Transparent,
                            border = BorderStroke(1.dp, if (isPrayer) AntiqueGold else androidx.compose.ui.graphics.Color.Transparent),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    if (selectedType != JournalType.PRAYER) {
                                        selectedType = JournalType.PRAYER
                                        selectedPromptTitle = null
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolunteerActivism,
                                    contentDescription = null,
                                    tint = if (isPrayer) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Prayer",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPrayer) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Verse Anchor Pill (if linked to a verse)
                if (refLabel != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AntiqueGold.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Anchored Verse: $refLabel",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold
                            )
                        }
                    }
                }

                // Prayer Category Selector (Prayers only)
                if (selectedType == JournalType.PRAYER) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "CATEGORY",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 1.sp
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(
                                items = PrayerCategory.entries,
                                key = { cat -> "prayer_cat_${cat.name}" }
                            ) { cat ->
                                val isCatSelected = selectedCategory == cat
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isCatSelected) AntiqueGold.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isCatSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier.clickable { selectedCategory = cat }
                                ) {
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 11.sp,
                                        fontWeight = if (isCatSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isCatSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Plain Universal Guided Prompts
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = "Guided Prompts",
                            tint = AntiqueGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "GUIDED PROMPTS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 1.sp
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(currentPrompts) { item ->
                            val isSelected = selectedPromptTitle == item.title
                            val chipBg by animateColorAsState(
                                targetValue = if (isSelected) AntiqueGold.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                label = "PromptChipBg"
                            )
                            val chipBorder by animateColorAsState(
                                targetValue = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                label = "PromptChipBorder"
                            )

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = chipBg,
                                border = BorderStroke(1.dp, chipBorder),
                                modifier = Modifier.clickable {
                                    val isTogglingOff = isSelected
                                    selectedPromptTitle = if (isTogglingOff) null else item.title
                                }
                            ) {
                                Text(
                                    text = item.title,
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

                // Visual Helper Callout Card (shown when a prompt chip is selected)
                if (activePrompt != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AntiqueGold.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = activePrompt.title.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = activePrompt.question,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = ScriptureFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontStyle = FontStyle.Italic
                                )
                            }
                        }
                    }
                }

                // Title Input Field (True placeholder behavior)
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text("Title (Optional)", fontSize = 13.sp) },
                    placeholder = {
                        Text(
                            text = activePrompt?.title ?: "e.g., Key Takeaway",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AntiqueGold,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Body Input Field (Clean non-duplicate placeholder)
                OutlinedTextField(
                    value = bodyText,
                    onValueChange = { bodyText = it },
                    label = { Text(if (selectedType == JournalType.PRAYER) "Write your prayer..." else "Write your reflection...", fontSize = 13.sp) },
                    placeholder = {
                        Text(
                            text = if (selectedType == JournalType.PRAYER) "Write your prayer..." else "Write your reflection...",
                            fontSize = 13.sp,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    },
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AntiqueGold,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Answered Switch for Prayers
                if (selectedType == JournalType.PRAYER) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mark as Answered Prayer",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Switch(
                            checked = isAnswered,
                            onCheckedChange = { isAnswered = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.surface,
                                checkedTrackColor = AntiqueGold,
                                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                                uncheckedBorderColor = AntiqueGold.copy(alpha = 0.55f)
                            )
                        )
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismissRequest,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            if (bodyText.trim().isNotEmpty()) {
                                val finalTitle = titleText.trim().ifEmpty { activePrompt?.title ?: "" }
                                val newEntry = (initialEntry ?: JournalEntry()).copy(
                                    entryType = selectedType,
                                    title = finalTitle,
                                    body = bodyText.trim(),
                                    canonicalKey = initialEntry?.canonicalKey ?: anchorVerse?.canonicalKey,
                                    bookId = initialEntry?.bookId ?: anchorVerse?.bookId,
                                    chapter = initialEntry?.chapter ?: anchorVerse?.chapter,
                                    verseNumber = initialEntry?.verseNumber ?: anchorVerse?.verseNumber,
                                    referenceLabel = refLabel,
                                    isAnswered = if (selectedType == JournalType.PRAYER) isAnswered else false,
                                    category = if (selectedType == JournalType.PRAYER) selectedCategory else PrayerCategory.GENERAL,
                                    answeredAtEpochMs = if (selectedType == JournalType.PRAYER && isAnswered) {
                                        initialEntry?.answeredAtEpochMs ?: System.currentTimeMillis()
                                    } else null,
                                    updatedAtEpochMs = System.currentTimeMillis()
                                )
                                onSaveEntry(newEntry)
                                onDismissRequest()
                            }
                        },
                        enabled = bodyText.trim().isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AntiqueGold,
                            disabledContainerColor = AntiqueGold.copy(alpha = 0.25f),
                            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Entry", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
