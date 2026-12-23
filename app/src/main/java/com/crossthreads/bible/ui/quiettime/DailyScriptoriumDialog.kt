package com.crossthreads.bible.ui.quiettime

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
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
import com.crossthreads.bible.data.model.JournalEntry
import com.crossthreads.bible.data.model.JournalType
import com.crossthreads.bible.data.model.StudyNote
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.di.rememberAppContainer
import com.crossthreads.bible.ui.common.rememberIsWideStudySpread
import com.crossthreads.bible.ui.reader.AmbientSoundscapeController
import com.crossthreads.bible.ui.reader.BibleAudioController
import com.crossthreads.bible.ui.reader.SoundscapeSheet
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.CrossThreadsMark
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.goldLeafFoilBorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val QuietStages = listOf("Stillness", "Scripture", "Reflect", "Pray")

/**
 * 5-Minute "Daily Scriptorium" guided quiet-time flow combining stillness breathing,
 * today's spotlight passage + narration, curated study reflection + cross-threads, and a 1-line prayer.
 * Runs 100% offline.
 */
@Composable
fun DailyScriptoriumDialog(
    spotlightNote: StudyNote?,
    audioController: BibleAudioController? = null,
    soundscapeController: AmbientSoundscapeController? = null,
    onOpenInReader: (String, Int, Int) -> Unit,
    onOpenThreads: (String, Int, Int) -> Unit,
    onDismissRequest: () -> Unit
) {
    val appContainer = rememberAppContainer()
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var showSoundscapeSheet by remember { mutableStateOf(false) }
    var stage by remember { mutableIntStateOf(0) }
    var remainingSeconds by remember { mutableIntStateOf(60) }
    var isTimerRunning by remember { mutableStateOf(true) }
    var prayerText by remember { mutableStateOf("") }
    var prayerSaved by remember { mutableStateOf(false) }

    var spotlightVerse by remember { mutableStateOf<BibleVerse?>(null) }
    var threadCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(spotlightNote?.canonicalKey) {
        val targetKey = spotlightNote?.canonicalKey ?: "PSA 46:10"
        val loaded = BibleRepository.getVerseByKey(targetKey)
            ?: BibleRepository.getVerseByKey("PSA 46:10")
        spotlightVerse = loaded
        if (loaded != null) {
            threadCount = BibleRepository.getConnectedVerses(loaded.canonicalKey).size
        }
    }

    LaunchedEffect(stage, isTimerRunning, remainingSeconds) {
        if (stage == 0 && isTimerRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        }
    }

    val breathPhaseLabel = remember(remainingSeconds) {
        val mod = (60 - remainingSeconds).coerceAtLeast(0) % 12
        when {
            mod < 4 -> "Breathe In"
            mod < 8 -> "Hold Gently"
            else -> "Breathe Out"
        }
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
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable { onDismissRequest() }
        ) {
            val isWideSpread = rememberIsWideStudySpread()
            val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            Surface(
                shape = sheetShape,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(if (isWideSpread) Modifier.widthIn(max = 620.dp).fillMaxWidth().fillMaxHeight(0.84f) else Modifier.fillMaxWidth().fillMaxHeight(0.92f))
                    .goldLeafFoilBorder(shape = sheetShape, borderWidth = 1.dp, alpha = 0.65f, animated = true)
                    .clickable(enabled = false) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .imePadding()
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
                            Icon(Icons.Default.Spa, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(20.dp))
                            Column {
                                Text(
                                    text = "5-Min Daily Scriptorium",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Guided Quiet Time · Offline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AntiqueGold
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (soundscapeController != null) {
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showSoundscapeSheet = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (soundscapeController.isPlaying) {
                                        AntiqueGold.copy(alpha = 0.22f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (soundscapeController.isPlaying) AntiqueGold.copy(alpha = 0.65f)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.GraphicEq,
                                            contentDescription = "Ambience",
                                            tint = if (soundscapeController.isPlaying) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (soundscapeController.isPlaying) {
                                                soundscapeController.selectedSoundscape.title
                                            } else {
                                                "Ambience"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (soundscapeController.isPlaying) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            IconButton(onClick = onDismissRequest) {
                                Icon(Icons.Default.Close, contentDescription = "Close Daily Scriptorium")
                            }
                        }
                    }

                    // Step Progress
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { if (prayerSaved) 1f else (stage + 1) / 4f },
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
                            QuietStages.forEachIndexed { idx, label ->
                                Text(
                                    text = "${idx + 1} · $label",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = if (stage == idx) FontWeight.Bold else FontWeight.Medium,
                                    color = if (stage >= idx) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.clickable { stage = idx }
                                )
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when {
                            prayerSaved -> item(key = "quiet_done") {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .goldLeafFoilBorder(shape = RoundedCornerShape(20.dp), borderWidth = 1.dp, alpha = 0.85f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(28.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(52.dp))
                                        Text(
                                            text = "Amen. Your Prayer Is Saved.",
                                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = ScriptureFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "Anchored in your Prayer Journal inside Saved Hub. Go in peace today.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            stage == 0 -> item(key = "quiet_stillness") {
                                val breathTransition = rememberInfiniteTransition(label = "QuietBreath")
                                val scale by breathTransition.animateFloat(
                                    initialValue = 0.82f,
                                    targetValue = 1.12f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(durationMillis = 4000, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "QuietBreathScale"
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(20.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(190.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(180.dp)
                                                .scale(if (isTimerRunning) scale else 0.94f)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.radialGradient(
                                                        colors = listOf(
                                                            AntiqueGold.copy(alpha = 0.34f),
                                                            AntiqueGold.copy(alpha = 0.08f),
                                                            Color.Transparent
                                                        )
                                                    )
                                                )
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xFF141416),
                                            border = BorderStroke(1.5.dp, AntiqueGold.copy(alpha = 0.7f)),
                                            modifier = Modifier.size(122.dp)
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = if (remainingSeconds > 0) breathPhaseLabel else "Peace",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AntiqueGold
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "0:${remainingSeconds.toString().padStart(2, '0')}",
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = "“Be still, and know that I am God.”",
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = ScriptureFontFamily),
                                        fontStyle = FontStyle.Italic,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "PSALM 46:10 · BSB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AntiqueGold,
                                        letterSpacing = 1.sp,
                                        fontWeight = FontWeight.Bold
                                    )

                                    OutlinedButton(
                                        onClick = { isTimerRunning = !isTimerRunning },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold)
                                    ) {
                                        Icon(
                                            imageVector = if (isTimerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isTimerRunning) "Pause Timer" else "Resume Timer", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            stage == 1 -> item(key = "quiet_scripture") {
                                val verse = spotlightVerse
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(22.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "TODAY'S PASSAGE",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold,
                                            letterSpacing = 1.sp
                                        )
                                        Text(
                                            text = "“${verse?.plainText ?: "Be still, and know that I am God; I will be exalted among the nations."}”",
                                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = ScriptureFontFamily),
                                            fontStyle = FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            lineHeight = 32.sp,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "— ${verse?.verseKey ?: "Psalm 46:10"} (BSB)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (audioController != null && verse != null) {
                                                OutlinedButton(
                                                    onClick = {
                                                        coroutineScope.launch {
                                                            val chVerses = BibleRepository.getVerses(verse.bookId, verse.chapter)
                                                            val startIdx = chVerses.indexOfFirst { it.verseNumber == verse.verseNumber }.coerceAtLeast(0)
                                                            audioController.playChapter(verse.bookId, verse.chapter, chVerses, startIdx, forceTts = true)
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Default.Headphones, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Listen", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                }
                                            }
                                            if (verse != null) {
                                                OutlinedButton(
                                                    onClick = {
                                                        onDismissRequest()
                                                        onOpenInReader(verse.bookId, verse.chapter, verse.verseNumber)
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Read Chapter", fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            stage == 2 -> item(key = "quiet_reflect") {
                                val verse = spotlightVerse
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "MEANING & CONTEXT",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold,
                                            letterSpacing = 1.sp
                                        )
                                        Text(
                                            text = spotlightNote?.contextNote
                                                ?: "Scripture invites us to anchor anxious thoughts in God's unchanging faithfulness.",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            lineHeight = 22.sp
                                        )

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                                        Text(
                                            text = "LIFE APPLICATION",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold,
                                            letterSpacing = 1.sp
                                        )
                                        Text(
                                            text = spotlightNote?.applicationNote
                                                ?: "Notice one worry you can hand over to God before moving into the rest of your day.",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                                            fontStyle = FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            lineHeight = 22.sp
                                        )

                                        if (verse != null && threadCount > 0) {
                                            OutlinedButton(
                                                onClick = {
                                                    onDismissRequest()
                                                    onOpenThreads(verse.bookId, verse.chapter, verse.verseNumber)
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                CrossThreadsMark(modifier = Modifier.size(16.dp), tint = AntiqueGold)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Explore $threadCount Cross-Threads", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }

                            else -> item(key = "quiet_pray") {
                                val verse = spotlightVerse
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "1-LINE PRAYER RESPONSE",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold,
                                            letterSpacing = 1.sp
                                        )
                                        Text(
                                            text = "Turn today's verse into a short honest prayer. It will be saved privately to your Saved Hub journal.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        OutlinedTextField(
                                            value = prayerText,
                                            onValueChange = { prayerText = it },
                                            placeholder = { Text("Lord, today help me...", fontSize = 13.sp) },
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                                            minLines = 3,
                                            maxLines = 6,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = AntiqueGold,
                                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        if (verse != null) {
                                            Text(
                                                text = "Anchored to ${verse.verseKey}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AntiqueGold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Action Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (prayerSaved) {
                            Button(
                                onClick = onDismissRequest,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Finish Quiet Time", fontWeight = FontWeight.Bold)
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
                                    Text(if (stage == 0 && remainingSeconds > 0) "Continue" else "Next", fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            } else {
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val verse = spotlightVerse
                                        val body = prayerText.trim()
                                        if (body.isNotEmpty()) {
                                            appContainer.journalRepository.saveEntry(
                                                JournalEntry(
                                                    entryType = JournalType.PRAYER,
                                                    title = "Daily Scriptorium Prayer",
                                                    body = body,
                                                    canonicalKey = verse?.canonicalKey,
                                                    bookId = verse?.bookId,
                                                    chapter = verse?.chapter,
                                                    verseNumber = verse?.verseNumber,
                                                    referenceLabel = verse?.verseKey
                                                )
                                            )
                                        }
                                        appContainer.studyChronicleRepository.recordStudyActivity()
                                        appContainer.notifyStudyDataChanged()
                                        prayerSaved = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (prayerText.isBlank()) "Complete" else "Save Prayer", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSoundscapeSheet && soundscapeController != null) {
        SoundscapeSheet(
            soundscapeController = soundscapeController,
            onDismissRequest = { showSoundscapeSheet = false }
        )
    }
}
