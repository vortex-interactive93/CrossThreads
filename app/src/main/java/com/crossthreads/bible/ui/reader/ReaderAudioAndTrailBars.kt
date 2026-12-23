package com.crossthreads.bible.ui.reader

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.model.TrailStop
import com.crossthreads.bible.data.repository.StudioAudioRepository
import com.crossthreads.bible.ui.theme.AntiqueGold
import java.util.Locale

@Composable
internal fun AudioControlBar(
    bookName: String,
    chapter: Int,
    activeVerseNumber: Int?,
    isPlaying: Boolean,
    isPaused: Boolean,
    isRecordedAudio: Boolean,
    speechRate: Float,
    sleepTimerOption: SleepTimerOption,
    sleepTimerRemainingSeconds: Int?,
    formatRemainingTime: (Int) -> String,
    onPlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onCycleSpeed: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    isBuffering: Boolean = false,
    narratorLabel: String = "",
    currentPositionMs: Int = 0,
    durationMs: Int = 0,
    onSeekTo: (Int) -> Unit = {}
) {
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragPositionMs by remember { mutableFloatStateOf(0f) }
    val displayPositionMs = if (isDraggingSlider) dragPositionMs.toInt() else currentPositionMs
    val canSeek = isRecordedAudio && durationMs > 0

    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 8.dp,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Verse / Chapter Label
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = "Audio Playing",
                        tint = AntiqueGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isRecordedAudio || activeVerseNumber == null) "$bookName $chapter" else "$bookName $chapter:$activeVerseNumber",
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isRecordedAudio) {
                            Text(
                                text = when {
                                    isBuffering -> "Buffering studio audio..."
                                    narratorLabel.isNotBlank() -> narratorLabel
                                    else -> StudioAudioRepository.NARRATOR_LABEL_STUDIO
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = AntiqueGold.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Playback Controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onSkipPrevious,
                        enabled = !isRecordedAudio || canSeek,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = if (isRecordedAudio) "Back 15 seconds" else "Previous Verse",
                            tint = if (!isRecordedAudio || canSeek) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    FilledIconButton(
                        onClick = onPlayPause,
                        enabled = !isBuffering,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = AntiqueGold,
                            disabledContainerColor = AntiqueGold.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier.size(36.dp)
                    ) {
                        if (isBuffering) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.surface,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onSkipNext,
                        enabled = !isRecordedAudio || canSeek,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = if (isRecordedAudio) "Forward 15 seconds" else "Next Verse",
                            tint = if (!isRecordedAudio || canSeek) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Speed Pill, Sleep Timer Pill, Settings & Dismiss Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (sleepTimerOption != SleepTimerOption.OFF) {
                        Surface(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(10.dp),
                            color = AntiqueGold.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = "Sleep Timer",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = if (sleepTimerOption == SleepTimerOption.END_OF_CHAPTER) "Ch." else (sleepTimerRemainingSeconds?.let { formatRemainingTime(it) } ?: "Timer"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onCycleSpeed,
                        shape = RoundedCornerShape(10.dp),
                        color = AntiqueGold.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.2fx", speechRate),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Open Voice Settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Audio Bar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            if (canSeek) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = StudioAudioRepository.formatDurationMs(displayPositionMs),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = displayPositionMs.coerceIn(0, durationMs).toFloat(),
                        onValueChange = { newVal ->
                            isDraggingSlider = true
                            dragPositionMs = newVal
                        },
                        onValueChangeFinished = {
                            onSeekTo(dragPositionMs.toInt())
                            isDraggingSlider = false
                        },
                        valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = AntiqueGold,
                            activeTrackColor = AntiqueGold,
                            inactiveTrackColor = AntiqueGold.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                    )
                    Text(
                        text = StudioAudioRepository.formatDurationMs(durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun StudyTrailBar(
    studyTrail: List<TrailStop>,
    isTrailSaved: Boolean,
    onSelectTrailStop: (Int, TrailStop) -> Unit,
    onClearTrail: () -> Unit,
    onSaveTrail: (List<TrailStop>) -> Unit
) {
    val scrollState = rememberScrollState()

    LaunchedEffect(studyTrail.size) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onClearTrail,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear Trail",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            IconButton(
                onClick = { onSaveTrail(studyTrail) },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = if (isTrailSaved) Icons.Default.CheckCircle else Icons.Default.Bookmark,
                    contentDescription = if (isTrailSaved) "Saved" else "Save Trail",
                    tint = AntiqueGold,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(scrollState),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                studyTrail.forEachIndexed { index, stop ->
                    val isLast = index == studyTrail.size - 1

                    val targetBgColor = if (isLast) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    val targetBorderColor = if (isLast) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    val targetTextColor = if (isLast) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant

                    val animatedBgColor by animateColorAsState(
                        targetValue = targetBgColor,
                        animationSpec = tween(280, easing = LinearOutSlowInEasing),
                        label = "TrailBgColor"
                    )

                    val animatedBorderColor by animateColorAsState(
                        targetValue = targetBorderColor,
                        animationSpec = tween(280, easing = LinearOutSlowInEasing),
                        label = "TrailBorderColor"
                    )

                    val animatedTextColor by animateColorAsState(
                        targetValue = targetTextColor,
                        animationSpec = tween(280, easing = LinearOutSlowInEasing),
                        label = "TrailTextColor"
                    )

                    Surface(
                        onClick = { onSelectTrailStop(index, stop) },
                        shape = RoundedCornerShape(12.dp),
                        color = animatedBgColor,
                        border = BorderStroke(if (isLast) 1.5.dp else 0.5.dp, animatedBorderColor),
                        shadowElevation = if (isLast) 2.dp else 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isLast) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(AntiqueGold)
                                )
                            }
                            Text(
                                text = stop.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                                color = animatedTextColor
                            )
                        }
                    }

                    if (!isLast) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "to",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
