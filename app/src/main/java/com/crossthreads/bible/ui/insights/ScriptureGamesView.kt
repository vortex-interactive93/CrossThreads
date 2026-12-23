package com.crossthreads.bible.ui.insights

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.repository.ScriptureGamesCatalog
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily

/**
 * Interactive 5-round "Connect the Thread" game: match an Old Testament shadow or prophecy
 * to its New Testament fulfillment, then jump straight into the passage.
 */
@Composable
internal fun ColumnScope.ConnectTheThreadGameView(
    onNavigateToVerse: (String, Int, Int) -> Unit
) {
    var roundItems by remember { mutableStateOf(ScriptureGamesCatalog.generateThreadRound(5)) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var correctCount by remember { mutableIntStateOf(0) }
    var isComplete by remember { mutableStateOf(false) }

    fun startNewRound() {
        roundItems = ScriptureGamesCatalog.generateThreadRound(5)
        currentIndex = 0
        selectedOption = null
        correctCount = 0
        isComplete = false
    }

    if (isComplete) {
        GameRoundCompleteCard(
            title = "Threads Connected!",
            subtitle = "You matched $correctCount of ${roundItems.size} Old-to-New Testament threads.",
            scoreLabel = "$correctCount / ${roundItems.size}",
            onPlayAgain = { startNewRound() }
        )
        return
    }

    val item = roundItems.getOrNull(currentIndex) ?: return
    val isSubmitted = selectedOption != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Progress Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Hub, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(16.dp))
                Text(
                    text = "THREAD ${currentIndex + 1} OF ${roundItems.size}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = AntiqueGold
                )
            }
            Text(
                text = "Score: $correctCount",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LinearProgressIndicator(
            progress = { (currentIndex + 1).toFloat() / roundItems.size.toFloat() },
            color = AntiqueGold,
            trackColor = AntiqueGold.copy(alpha = 0.18f),
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
        )

        // OT Shadow Prompt Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = AntiqueGold.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = "OLD TESTAMENT SHADOW · ${item.otReference}",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = item.otTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = item.otSummary,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = ScriptureFontFamily,
                        lineHeight = 22.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Which New Testament fulfillment connects this thread?",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AntiqueGold
                )
            }
        }

        // 4 Options
        item.options.forEachIndexed { idx, optText ->
            val isCorrect = idx == item.correctIndex
            val isChosen = selectedOption == idx
            val bgColor = when {
                !isSubmitted -> MaterialTheme.colorScheme.surface
                isCorrect -> Color(0xFF2E7D32).copy(alpha = 0.22f)
                isChosen -> Color(0xFFB71C1C).copy(alpha = 0.22f)
                else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
            }
            val borderColor = when {
                !isSubmitted -> MaterialTheme.colorScheme.outline
                isCorrect -> Color(0xFF4CAF50)
                isChosen -> Color(0xFFE06C65)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            }

            Surface(
                onClick = {
                    if (!isSubmitted) {
                        selectedOption = idx
                        if (idx == item.correctIndex) correctCount++
                    }
                },
                shape = RoundedCornerShape(14.dp),
                color = bgColor,
                border = BorderStroke(if (isSubmitted && (isCorrect || isChosen)) 1.5.dp else 1.dp, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = optText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSubmitted && isCorrect) FontWeight.Bold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSubmitted && isCorrect) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Correct", tint = Color(0xFF4CAF50), modifier = Modifier.size(18.dp))
                    } else if (isSubmitted && isChosen) {
                        Icon(Icons.Default.Close, contentDescription = "Incorrect", tint = Color(0xFFE06C65), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Explanation & Next
        if (isSubmitted) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AntiqueGold.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "GOLDEN THREAD · ${item.ntReference}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold
                    )
                    Text(
                        text = item.explanation,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = ScriptureFontFamily, lineHeight = 20.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onNavigateToVerse(item.ntBookId, item.ntChapter, item.ntVerseNumber) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Read Verse", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                if (currentIndex + 1 < roundItems.size) {
                                    currentIndex++
                                    selectedOption = null
                                } else {
                                    isComplete = true
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = Color(0xFF0B0B0D)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (currentIndex + 1 < roundItems.size) "Next Thread" else "Finish Round",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive 5-round "Who Said It?" Scripture Voices challenge.
 */
@Composable
internal fun ColumnScope.WhoSaidItGameView(
    onNavigateToVerse: (String, Int, Int) -> Unit
) {
    var roundItems by remember { mutableStateOf(ScriptureGamesCatalog.generateWhoSaidItRound(5)) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var correctCount by remember { mutableIntStateOf(0) }
    var isComplete by remember { mutableStateOf(false) }

    fun startNewRound() {
        roundItems = ScriptureGamesCatalog.generateWhoSaidItRound(5)
        currentIndex = 0
        selectedOption = null
        correctCount = 0
        isComplete = false
    }

    if (isComplete) {
        GameRoundCompleteCard(
            title = "Voices Recognized!",
            subtitle = "You identified $correctCount of ${roundItems.size} biblical speakers.",
            scoreLabel = "$correctCount / ${roundItems.size}",
            onPlayAgain = { startNewRound() }
        )
        return
    }

    val item = roundItems.getOrNull(currentIndex) ?: return
    val isSubmitted = selectedOption != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(16.dp))
                Text(
                    text = "QUOTE ${currentIndex + 1} OF ${roundItems.size}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = AntiqueGold
                )
            }
            Text(
                text = "Score: $correctCount",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LinearProgressIndicator(
            progress = { (currentIndex + 1).toFloat() / roundItems.size.toFloat() },
            color = AntiqueGold,
            trackColor = AntiqueGold.copy(alpha = 0.18f),
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
        )

        // Quote Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "WHO SAID IT?",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = AntiqueGold
                )
                Text(
                    text = "“${item.quote}”",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = ScriptureFontFamily,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 25.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Hint: ${item.contextHint}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 4 Speaker Choices
        item.options.forEachIndexed { idx, speaker ->
            val isCorrect = idx == item.correctIndex
            val isChosen = selectedOption == idx
            val bgColor = when {
                !isSubmitted -> MaterialTheme.colorScheme.surface
                isCorrect -> Color(0xFF2E7D32).copy(alpha = 0.22f)
                isChosen -> Color(0xFFB71C1C).copy(alpha = 0.22f)
                else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
            }
            val borderColor = when {
                !isSubmitted -> MaterialTheme.colorScheme.outline
                isCorrect -> Color(0xFF4CAF50)
                isChosen -> Color(0xFFE06C65)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            }

            Surface(
                onClick = {
                    if (!isSubmitted) {
                        selectedOption = idx
                        if (idx == item.correctIndex) correctCount++
                    }
                },
                shape = RoundedCornerShape(14.dp),
                color = bgColor,
                border = BorderStroke(if (isSubmitted && (isCorrect || isChosen)) 1.5.dp else 1.dp, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = speaker,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSubmitted && isCorrect) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSubmitted && isCorrect) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Correct", tint = Color(0xFF4CAF50), modifier = Modifier.size(18.dp))
                    } else if (isSubmitted && isChosen) {
                        Icon(Icons.Default.Close, contentDescription = "Incorrect", tint = Color(0xFFE06C65), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (isSubmitted) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AntiqueGold.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${item.options[item.correctIndex]} · ${item.reference}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold
                    )
                    Text(
                        text = item.explanation,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = ScriptureFontFamily, lineHeight = 20.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onNavigateToVerse(item.bookId, item.chapter, item.verseNumber) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Read Verse", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                if (currentIndex + 1 < roundItems.size) {
                                    currentIndex++
                                    selectedOption = null
                                } else {
                                    isComplete = true
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = Color(0xFF0B0B0D)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (currentIndex + 1 < roundItems.size) "Next Quote" else "Finish Round",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.GameRoundCompleteCard(
    title: String,
    subtitle: String,
    scoreLabel: String,
    onPlayAgain: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .weight(1f),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = AntiqueGold,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = scoreLabel,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onPlayAgain,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AntiqueGold,
                        contentColor = Color(0xFF0B0B0D)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Play New Round", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
