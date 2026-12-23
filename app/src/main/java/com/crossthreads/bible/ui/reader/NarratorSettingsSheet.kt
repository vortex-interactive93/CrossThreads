package com.crossthreads.bible.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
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
import com.crossthreads.bible.data.repository.StudioAudioRepository
import com.crossthreads.bible.ui.theme.AntiqueGold
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NarratorSettingsSheet(
    audioController: BibleAudioController,
    soundscapeController: AmbientSoundscapeController? = null,
    onOpenSoundscape: (() -> Unit)? = null,
    currentBookId: String? = null,
    currentBookName: String? = null,
    currentBookChapters: Int = 0,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var cacheRefreshTick by remember { mutableIntStateOf(0) }
    var isDownloadingBook by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(0 to 0) }
    var downloadSummary by remember { mutableStateOf<String?>(null) }

    val cachedCount = remember(cacheRefreshTick) { audioController.getCachedChapterCount() }
    val cachedSizeBytes = remember(cacheRefreshTick) { audioController.getCacheSizeBytes() }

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
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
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

            // Narrator Mode Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "NARRATOR MODE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val studioSelected = audioController.useStudioAudio
                    Surface(
                        onClick = { audioController.updateUseStudioAudio(true) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (studioSelected) AntiqueGold.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            width = if (studioSelected) 1.5.dp else 1.dp,
                            color = if (studioSelected) AntiqueGold else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Headphones,
                                    contentDescription = null,
                                    tint = if (studioSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Studio Human",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (studioSelected) AntiqueGold else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Barry Hays · BSB\nAuto-cached offline",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val ttsSelected = !audioController.useStudioAudio
                    Surface(
                        onClick = { audioController.updateUseStudioAudio(false) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (ttsSelected) AntiqueGold.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            width = if (ttsSelected) 1.5.dp else 1.dp,
                            color = if (ttsSelected) AntiqueGold else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = if (ttsSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Offline Voice",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ttsSelected) AntiqueGold else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "All translations\nVerse highlighting",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (audioController.useStudioAudio) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "OFFLINE STUDIO CACHE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold
                                )
                                Text(
                                    text = "$cachedCount ch. · ${StudioAudioRepository.formatCacheSize(cachedSizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = "Chapters stream from Cloudflare R2 and save automatically for offline replay. Falls back seamlessly to Offline Voice on KJV/ASV/YLT or without internet.",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (isDownloadingBook) {
                                val (done, total) = downloadProgress
                                val frac = if (total > 0) done.toFloat() / total.toFloat() else 0f
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        color = AntiqueGold,
                                        trackColor = AntiqueGold.copy(alpha = 0.2f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                    )
                                    Text(
                                        text = "Downloading ${currentBookName ?: currentBookId} ($done / $total)...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AntiqueGold
                                    )
                                }
                            } else if (downloadSummary != null) {
                                Text(
                                    text = downloadSummary.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AntiqueGold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!currentBookId.isNullOrBlank() && currentBookChapters > 0) {
                                    OutlinedButton(
                                        onClick = {
                                            if (!isDownloadingBook) {
                                                isDownloadingBook = true
                                                downloadSummary = null
                                                downloadProgress = 0 to currentBookChapters
                                                coroutineScope.launch {
                                                    val saved = audioController.downloadBookOffline(
                                                        bookId = currentBookId,
                                                        chapterCount = currentBookChapters
                                                    ) { done, total ->
                                                        downloadProgress = done to total
                                                    }
                                                    isDownloadingBook = false
                                                    cacheRefreshTick++
                                                    downloadSummary = "$saved of $currentBookChapters chapters saved offline."
                                                }
                                            }
                                        },
                                        enabled = !isDownloadingBook,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Download ${currentBookName ?: currentBookId}",
                                            fontSize = 11.sp,
                                            maxLines = 1
                                        )
                                    }
                                }

                                if (cachedCount > 0) {
                                    TextButton(
                                        onClick = {
                                            audioController.clearStudioAudioCache()
                                            downloadSummary = "Offline audio cache cleared."
                                            cacheRefreshTick++
                                        },
                                        enabled = !isDownloadingBook,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Clear Cache",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Clear",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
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
                        activeTrackColor = AntiqueGold,
                        inactiveTrackColor = AntiqueGold.copy(alpha = 0.22f)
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
                        activeTrackColor = AntiqueGold,
                        inactiveTrackColor = AntiqueGold.copy(alpha = 0.22f)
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
