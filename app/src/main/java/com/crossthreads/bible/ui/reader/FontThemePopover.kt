package com.crossthreads.bible.ui.reader

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.repository.BibleTranslation
import com.crossthreads.bible.data.repository.LineSpacingMode
import com.crossthreads.bible.ui.common.scriptoriumScrollStabilizer
import com.crossthreads.bible.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FontThemePopover(
    currentTheme: ThemeMode,
    currentFontSizeSp: Float,
    wordsOfChristEnabled: Boolean = true,
    lineSpacingMode: LineSpacingMode = LineSpacingMode.COMFORTABLE,
    useSerifScripture: Boolean = true,
    showVerseNumbers: Boolean = true,
    dropCapEnabled: Boolean = true,
    activeTranslation: BibleTranslation = BibleTranslation.BSB,
    availableVoices: List<TtsVoiceOption> = emptyList(),
    selectedVoiceName: String? = null,
    activeSoundscapeLabel: String? = null,
    onThemeSelected: (ThemeMode) -> Unit,
    onFontSizeChanged: (Float) -> Unit,
    onLineSpacingSelected: (LineSpacingMode) -> Unit = {},
    onUseSerifToggle: (Boolean) -> Unit = {},
    onShowVerseNumbersToggle: (Boolean) -> Unit = {},
    onDropCapToggle: (Boolean) -> Unit = {},
    onTranslationSelected: (BibleTranslation) -> Unit = {},
    onWordsOfChristToggle: (Boolean) -> Unit = {},
    onVoiceSelected: (String) -> Unit = {},
    onOpenNarratorSettings: () -> Unit = {},
    onOpenSoundscape: (() -> Unit)? = null,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .scriptoriumScrollStabilizer(sheetState = sheetState)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Title + Close Button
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
                            imageVector = Icons.Default.TextFields,
                            contentDescription = "Reading Customization",
                            tint = AntiqueGold
                        )
                        Text(
                            text = "Reading Customization",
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

                HorizontalDivider()

                // Translation Switcher (100% Offline Public Domain)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "TRANSLATION",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BibleTranslation.entries.forEach { translation ->
                            PillOptionCard(
                                title = translation.code,
                                isSelected = activeTranslation == translation,
                                onClick = { onTranslationSelected(translation) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Text(
                        text = "${activeTranslation.displayName} (${activeTranslation.year}) · ${activeTranslation.subtitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }

                // Theme Mode Selection
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "THEME",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeOptionCard(
                            title = "Midnight",
                            bgColor = MidnightBackground,
                            textColor = MidnightOnBackground,
                            isSelected = currentTheme == ThemeMode.DARK,
                            onClick = { onThemeSelected(ThemeMode.DARK) },
                            modifier = Modifier.weight(1f)
                        )

                        ThemeOptionCard(
                            title = "Parchment",
                            bgColor = LightBackground,
                            textColor = LightOnBackground,
                            isSelected = currentTheme == ThemeMode.LIGHT,
                            onClick = { onThemeSelected(ThemeMode.LIGHT) },
                            modifier = Modifier.weight(1f)
                        )

                        ThemeOptionCard(
                            title = "Sepia",
                            bgColor = SepiaBackground,
                            textColor = SepiaOnBackground,
                            isSelected = currentTheme == ThemeMode.SEPIA,
                            onClick = { onThemeSelected(ThemeMode.SEPIA) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Font Size Slider & Stepper
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FONT SIZE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "${currentFontSizeSp.toInt()} sp",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (currentFontSizeSp > 14f) onFontSizeChanged(currentFontSizeSp - 1f)
                            },
                            enabled = currentFontSizeSp > 14f
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease Font Size", tint = AntiqueGold)
                        }

                        Slider(
                            value = currentFontSizeSp,
                            onValueChange = { onFontSizeChanged(it) },
                            valueRange = 14f..28f,
                            steps = 13,
                            colors = SliderDefaults.colors(
                                thumbColor = AntiqueGold,
                                activeTrackColor = AntiqueGold,
                                inactiveTrackColor = AntiqueGold.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        IconButton(
                            onClick = {
                                if (currentFontSizeSp < 28f) onFontSizeChanged(currentFontSizeSp + 1f)
                            },
                            enabled = currentFontSizeSp < 28f
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase Font Size", tint = AntiqueGold)
                        }
                    }
                }

                // Typeface Selector (Serif vs. Sans)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "TYPEFACE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PillOptionCard(
                            title = "Serif (Scripture)",
                            isSelected = useSerifScripture,
                            onClick = { onUseSerifToggle(true) },
                            modifier = Modifier.weight(1f)
                        )
                        PillOptionCard(
                            title = "Sans (Clean)",
                            isSelected = !useSerifScripture,
                            onClick = { onUseSerifToggle(false) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Line Spacing Pills
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "LINE SPACING",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LineSpacingMode.entries.forEach { mode ->
                            val isSelected = lineSpacingMode == mode
                            PillOptionCard(
                                title = mode.title,
                                isSelected = isSelected,
                                onClick = { onLineSpacingSelected(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                HorizontalDivider()

                // Toggles: Words of Christ & Verse Numbers
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Words of Christ",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Highlight spoken words of Jesus in rubric crimson",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Switch(
                            checked = wordsOfChristEnabled,
                            onCheckedChange = onWordsOfChristToggle,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.surface,
                                checkedTrackColor = AntiqueGold
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Inline Verse Numbers",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Show numbers for each verse or hide for continuous reading",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Switch(
                            checked = showVerseNumbers,
                            onCheckedChange = onShowVerseNumbersToggle,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.surface,
                                checkedTrackColor = AntiqueGold
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Illuminated Drop Cap",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Style the opening letter of verse 1 like a classic manuscript",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Switch(
                            checked = dropCapEnabled,
                            onCheckedChange = onDropCapToggle,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.surface,
                                checkedTrackColor = AntiqueGold
                            )
                        )
                    }
                }

                HorizontalDivider()

                // Narrator Voice Shortcut Button
                OutlinedButton(
                    onClick = {
                        onOpenNarratorSettings()
                        onDismissRequest()
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = AntiqueGold
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Choose Narrator",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Choose Narrator Voice & Tuning", fontWeight = FontWeight.SemiBold)
                }

                if (onOpenSoundscape != null) {
                    OutlinedButton(
                        onClick = {
                            onOpenSoundscape()
                            onDismissRequest()
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = AntiqueGold
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "Scriptorium Soundscapes",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val suffix = activeSoundscapeLabel?.let { " · $it" }.orEmpty()
                        Text("Scriptorium Soundscapes$suffix", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeOptionCard(
    title: String,
    bgColor: Color,
    textColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) AntiqueGold else Color.Gray.copy(alpha = 0.3f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(AntiqueGold)
                )
            }
            Text(
                text = title,
                color = textColor,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun PillOptionCard(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chipBg by animateColorAsState(
        targetValue = if (isSelected) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
        label = "PillBg"
    )
    val chipBorder by animateColorAsState(
        targetValue = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
        label = "PillBorder"
    )
    val chipText by animateColorAsState(
        targetValue = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "PillText"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = chipBg,
        border = BorderStroke(1.dp, chipBorder),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = chipText
            )
        }
    }
}
