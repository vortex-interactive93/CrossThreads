package com.crossthreads.bible.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.ui.theme.AntiqueGold
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NarratorSettingsSheet(
    audioController: BibleAudioController,
    soundscapeController: AmbientSoundscapeController? = null,
    onOpenSoundscape: (() -> Unit)? = null,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current

    val regionCounts = remember(audioController.availableVoices) {
        audioController.availableVoices.groupingBy { it.region }.eachCount()
    }
    val availableRegions = remember(regionCounts, audioController.availableVoices) {
        val preferredOrder = listOf("All", "US", "UK", "Australian", "Indian", "Other")
        preferredOrder.filter { region ->
            if (region == "All") audioController.availableVoices.isNotEmpty()
            else (regionCounts[region] ?: 0) > 0
        }
    }

    var selectedFilter by remember(availableRegions) {
        mutableStateOf(if (availableRegions.contains("US")) "US" else availableRegions.firstOrNull() ?: "All")
    }

    val displayedVoices = remember(audioController.availableVoices, selectedFilter, audioController.favoriteVoiceNames) {
        val baseList = if (selectedFilter == "All") {
            audioController.availableVoices
        } else {
            audioController.availableVoices.filter { it.region == selectedFilter }
        }

        baseList.sortedWith(
            compareByDescending<TtsVoiceOption> { audioController.isFavoriteVoice(it.name) }
                .thenByDescending { it.isOffline }
                .thenBy { it.name }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight(0.92f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RecordVoiceOver,
                        contentDescription = "Voice Settings",
                        tint = AntiqueGold
                    )
                    Text(
                        text = "Narrator & Audio Settings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(onClick = onDismissRequest) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            HorizontalDivider()

            // Region Filter Tabs Row
            if (availableRegions.isNotEmpty()) {
                val filterScrollState = rememberScrollState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(filterScrollState),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    availableRegions.forEach { regionName ->
                        val isSelected = selectedFilter == regionName
                        val count = if (regionName == "All") audioController.availableVoices.size else (regionCounts[regionName] ?: 0)
                        val labelText = "$regionName ($count)"

                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedFilter = regionName },
                            label = { Text(labelText, fontSize = 11.sp) },
                            modifier = Modifier.height(30.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold.copy(alpha = 0.2f),
                                selectedLabelColor = AntiqueGold
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = MaterialTheme.colorScheme.outline,
                                selectedBorderColor = AntiqueGold
                            )
                        )
                    }
                }
            }

            // Vertical Voice List
            Text(
                text = "AVAILABLE VOICES (${displayedVoices.size})",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                if (displayedVoices.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No custom voices found. Uses default system narrator.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(displayedVoices, key = { "voice_${it.name}" }) { voice ->
                            val isSelected = audioController.selectedVoiceName == voice.name
                            val isFav = audioController.isFavoriteVoice(voice.name)

                            Surface(
                                onClick = { audioController.selectVoice(voice.name) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) AntiqueGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        IconButton(
                                            onClick = { audioController.toggleFavoriteVoice(voice.name) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
                                                contentDescription = "Favorite Voice",
                                                tint = if (isFav) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        Text(
                                            text = voice.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (voice.isOffline) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = AntiqueGold.copy(alpha = 0.12f)
                                            ) {
                                                Text(
                                                    text = "Offline",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 10.sp,
                                                    color = AntiqueGold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = { audioController.previewVoice(voice.name) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = "Preview ${voice.label}",
                                                tint = AntiqueGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // Pitch & Speed Sliders
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Pitch Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "VOICE PITCH",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(Locale.US, "%.2fx", audioController.pitch),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold
                    )
                }
                Slider(
                    value = audioController.pitch,
                    onValueChange = { audioController.updatePitch(it) },
                    valueRange = 0.75f..1.20f,
                    colors = SliderDefaults.colors(
                        thumbColor = AntiqueGold,
                        activeTrackColor = AntiqueGold
                    )
                )

                // Speed Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "READING SPEED",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(Locale.US, "%.2fx", audioController.speechRate),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold
                    )
                }
                Slider(
                    value = audioController.speechRate,
                    onValueChange = { audioController.setSpeed(it) },
                    valueRange = 0.75f..1.30f,
                    colors = SliderDefaults.colors(
                        thumbColor = AntiqueGold,
                        activeTrackColor = AntiqueGold
                    )
                )
            }

            HorizontalDivider()

            // Continuous Playback Switch Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Continuous Chapter Playback",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Automatically advance to the next chapter when finished",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = audioController.continuousPlayback,
                    onCheckedChange = { audioController.updateContinuousPlayback(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.surface,
                        checkedTrackColor = AntiqueGold
                    )
                )
            }

            // Sleep Timer Pill Row
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SLEEP TIMER",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SleepTimerOption.entries.forEach { option ->
                        val isSelected = audioController.sleepTimerOption == option
                        FilterChip(
                            selected = isSelected,
                            onClick = { audioController.setSleepTimer(option) },
                            label = { Text(option.label, fontSize = 11.sp) },
                            modifier = Modifier.height(30.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AntiqueGold.copy(alpha = 0.2f),
                                selectedLabelColor = AntiqueGold
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = MaterialTheme.colorScheme.outline,
                                selectedBorderColor = AntiqueGold
                            )
                        )
                    }
                }
            }

            // Preview & Reset Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { audioController.previewVoice() },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Preview",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Preview Sample")
                }

                TextButton(
                    onClick = { audioController.resetAudioDefaults() }
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset Defaults", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Ambient Soundscapes Shortcut (plays gently beneath Read Aloud)
            if (soundscapeController != null && onOpenSoundscape != null) {
                OutlinedButton(
                    onClick = {
                        onOpenSoundscape()
                        onDismissRequest()
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "Scriptorium Soundscapes",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val stateLabel = if (soundscapeController.isPlaying) {
                        soundscapeController.selectedSoundscape.title
                    } else {
                        "Off"
                    }
                    Text("Scriptorium Soundscapes · $stateLabel", fontWeight = FontWeight.SemiBold)
                }
            }

            // System Voice Settings Fallback Button with Explanatory Caption
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "CrossThreads uses the voice and sliders above for Bible narration. Open system settings only to download voice packs or change your phone's default voice for other apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = { openSystemTtsSettings(context) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open System Voice Settings", fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
