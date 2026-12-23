package com.crossthreads.bible.ui.memory

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.repository.MemoryCardProgress
import com.crossthreads.bible.data.repository.MemoryGrade
import com.crossthreads.bible.data.repository.MemoryPracticeEngine
import com.crossthreads.bible.di.rememberAppContainer
import com.crossthreads.bible.ui.common.rememberIsWideStudySpread
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.goldLeafFoilBorder

private val MemoryStageLabels = listOf("Read", "Hints", "Blanks", "Recall")

/**
 * 4-stage offline Scripture Memorization Studio backed by local SM-2 spaced repetition.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryStudioDialog(
    verse: BibleVerse,
    onPracticeSaved: (MemoryCardProgress) -> Unit = {},
    onDismissRequest: () -> Unit
) {
    val appContainer = rememberAppContainer()
    val memoryRepo = appContainer.memoryPracticeRepository
    val haptic = LocalHapticFeedback.current
    val existingProgress = remember(verse.canonicalKey) { memoryRepo.getProgress(verse.canonicalKey) }

    var stage by remember(verse.canonicalKey) { mutableIntStateOf(0) }
    var peekedHintIndices by remember(verse.canonicalKey) { mutableStateOf(setOf<Int>()) }
    var revealedClozeIndices by remember(verse.canonicalKey) { mutableStateOf(setOf<Int>()) }
    var isRecallRevealed by remember(verse.canonicalKey) { mutableStateOf(false) }
    var completedProgress by remember(verse.canonicalKey) { mutableStateOf<MemoryCardProgress?>(null) }

    val plainWords = remember(verse.plainText) { verse.plainText.trim().split(Regex("""\s+""")).filter { it.isNotEmpty() } }
    val clozeTokens = remember(verse.plainText) { MemoryPracticeEngine.buildClozeWords(verse.plainText, 0.45f) }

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
            val isWideSpread = rememberIsWideStudySpread()
            val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            Surface(
                shape = sheetShape,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(if (isWideSpread) Modifier.widthIn(max = 620.dp).fillMaxWidth().fillMaxHeight(0.84f) else Modifier.fillMaxWidth().fillMaxHeight(0.90f))
                    .goldLeafFoilBorder(shape = sheetShape, borderWidth = 1.dp, alpha = 0.5f, animated = false)
                    .clickable(enabled = false) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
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
                                imageVector = Icons.Default.Psychology,
                                contentDescription = "Memory Studio",
                                tint = AntiqueGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "Memory Studio",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = verse.verseKey + (existingProgress?.let { " · Reviewed ${it.reviewCount}×" } ?: " · New Verse"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AntiqueGold
                                )
                            }
                        }

                        IconButton(onClick = onDismissRequest) {
                            Icon(Icons.Default.Close, contentDescription = "Close Memory Studio")
                        }
                    }

                    // Progress indicator
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { if (completedProgress != null) 1f else (stage + 1) / 4f },
                            color = AntiqueGold,
                            trackColor = AntiqueGold.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MemoryStageLabels.forEachIndexed { idx, label ->
                                val isCurrent = completedProgress == null && stage == idx
                                val isDone = completedProgress != null || stage > idx
                                Text(
                                    text = "${idx + 1}. $label",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        isCurrent -> AntiqueGold
                                        isDone -> AntiqueGold.copy(alpha = 0.65f)
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    },
                                    modifier = Modifier.clickable(enabled = completedProgress == null) { stage = idx }
                                )
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val saved = completedProgress
                        if (saved != null) {
                            item(key = "memory_complete_${verse.canonicalKey}") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .goldLeafFoilBorder(shape = RoundedCornerShape(18.dp), borderWidth = 1.dp, alpha = 0.85f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Text(
                                            text = "Verse Hidden in Your Heart",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Next review scheduled in ${saved.intervalDays} ${if (saved.intervalDays == 1) "day" else "days"} · Stage ${saved.masteryStage}/4",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = AntiqueGold,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "“${verse.plainText}”",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                                            fontStyle = FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        } else {
                            when (stage) {
                                0 -> item(key = "memory_stage_read_${verse.canonicalKey}") {
                                    StageCard(
                                        badge = "STEP 1 · READ & ABSORB",
                                        instruction = "Read the verse slowly out loud twice, noticing its rhythm and key promise."
                                    ) {
                                        Text(
                                            text = "“${verse.plainText}”",
                                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = ScriptureFontFamily),
                                            fontStyle = FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            lineHeight = 32.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp)
                                        )
                                        Text(
                                            text = "— ${verse.verseKey} (BSB)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold,
                                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                        )
                                    }
                                }

                                1 -> item(key = "memory_stage_hints_${verse.canonicalKey}") {
                                    StageCard(
                                        badge = "STEP 2 · FIRST-LETTER HINTS",
                                        instruction = "Recite using only the opening letters. Tap any word chip to peek if you get stuck."
                                    ) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 8.dp)
                                        ) {
                                            plainWords.forEachIndexed { idx, word ->
                                                val isPeeked = peekedHintIndices.contains(idx)
                                                val display = if (isPeeked) word else MemoryPracticeEngine.buildFirstLetterHint(word)
                                                Surface(
                                                    onClick = {
                                                        peekedHintIndices = if (isPeeked) peekedHintIndices - idx else peekedHintIndices + idx
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (isPeeked) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isPeeked) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                                    )
                                                ) {
                                                    Text(
                                                        text = display,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                                                        fontWeight = if (isPeeked) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isPeeked) AntiqueGold else MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                2 -> item(key = "memory_stage_cloze_${verse.canonicalKey}") {
                                    StageCard(
                                        badge = "STEP 3 · FILL THE BLANKS",
                                        instruction = "Say the missing words aloud, then tap each blank to check yourself."
                                    ) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 8.dp)
                                        ) {
                                            clozeTokens.forEach { token ->
                                                if (!token.isMasked) {
                                                    Text(
                                                        text = token.displayText,
                                                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = ScriptureFontFamily),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.padding(vertical = 4.dp)
                                                    )
                                                } else {
                                                    val isRevealed = revealedClozeIndices.contains(token.index)
                                                    Surface(
                                                        onClick = {
                                                            revealedClozeIndices = if (isRevealed) {
                                                                revealedClozeIndices - token.index
                                                            } else {
                                                                revealedClozeIndices + token.index
                                                            }
                                                        },
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = if (isRevealed) AntiqueGold.copy(alpha = 0.22f) else AntiqueGold.copy(alpha = 0.10f),
                                                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = if (isRevealed) 0.85f else 0.4f))
                                                    ) {
                                                        val label = if (isRevealed) {
                                                            token.displayText
                                                        } else {
                                                            token.leadingPunctuation + "_".repeat(token.wordOnly.length.coerceAtLeast(3)) + token.trailingPunctuation
                                                        }
                                                        Text(
                                                            text = label,
                                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                                                            fontWeight = FontWeight.Bold,
                                                            color = AntiqueGold,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                else -> item(key = "memory_stage_recall_${verse.canonicalKey}") {
                                    StageCard(
                                        badge = "STEP 4 · FULL RECALL",
                                        instruction = "Recite ${verse.verseKey} completely from memory, then reveal to grade how it went."
                                    ) {
                                        if (!isRecallRevealed) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 20.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Text(
                                                    text = verse.verseKey,
                                                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = ScriptureFontFamily),
                                                    fontWeight = FontWeight.Bold,
                                                    color = AntiqueGold
                                                )
                                                OutlinedButton(
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        isRecallRevealed = true
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, AntiqueGold),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold)
                                                ) {
                                                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Reveal Verse", fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = "“${verse.plainText}”",
                                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                                                fontStyle = FontStyle.Italic,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                lineHeight = 26.sp,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 8.dp)
                                            )

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                MemoryGrade.entries.forEach { grade ->
                                                    val isMastered = grade == MemoryGrade.MASTERED
                                                    val isAgain = grade == MemoryGrade.AGAIN
                                                    Button(
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            val result = memoryRepo.recordReview(verse.canonicalKey, grade)
                                                            completedProgress = result
                                                            appContainer.studyChronicleRepository.recordStudyActivity()
                                                            appContainer.notifyStudyDataChanged()
                                                            onPracticeSaved(result)
                                                        },
                                                        shape = RoundedCornerShape(10.dp),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = when {
                                                                isMastered -> AntiqueGold
                                                                isAgain -> Color(0xFF9E3A3A)
                                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                                            },
                                                            contentColor = when {
                                                                isMastered -> Color(0xFF14161D)
                                                                isAgain -> Color.White
                                                                else -> MaterialTheme.colorScheme.onSurface
                                                            }
                                                        ),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Text(
                                                            text = if (isAgain) "Again" else grade.label,
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1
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

                    // Navigation footer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (completedProgress != null) {
                            Button(
                                onClick = onDismissRequest,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Done", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { if (stage > 0) stage-- else onDismissRequest() },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (stage > 0) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Back")
                                } else {
                                    Text("Close")
                                }
                            }

                            if (stage < 3) {
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        stage++
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Next Step", fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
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
private fun StageCard(
    badge: String,
    instruction: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.38f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(18.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = AntiqueGold,
                letterSpacing = 1.sp
            )
            Text(
                text = instruction,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            content()
        }
    }
}
