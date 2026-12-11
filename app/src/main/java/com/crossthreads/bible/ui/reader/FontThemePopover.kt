package com.crossthreads.bible.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.crossthreads.bible.ui.theme.*

@Composable
fun FontThemePopover(
    currentTheme: ThemeMode,
    currentFontSizeSp: Float,
    wordsOfChristEnabled: Boolean = true,
    availableVoices: List<TtsVoiceOption> = emptyList(),
    selectedVoiceName: String? = null,
    onThemeSelected: (ThemeMode) -> Unit,
    onFontSizeChanged: (Float) -> Unit,
    onWordsOfChristToggle: (Boolean) -> Unit = {},
    onVoiceSelected: (String) -> Unit = {},
    onOpenNarratorSettings: () -> Unit = {},
    onDismissRequest: () -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Text(
                    text = "Reading Customization",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                HorizontalDivider()

                // Theme Mode Selection
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "THEME",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ThemeOptionCard(
                            title = "Midnight",
                            bgColor = MidnightBackground,
                            textColor = MidnightOnBackground,
                            isSelected = currentTheme == ThemeMode.DARK,
                            onClick = { onThemeSelected(ThemeMode.DARK) }
                        )

                        ThemeOptionCard(
                            title = "Parchment",
                            bgColor = LightBackground,
                            textColor = LightOnBackground,
                            isSelected = currentTheme == ThemeMode.LIGHT,
                            onClick = { onThemeSelected(ThemeMode.LIGHT) }
                        )

                        ThemeOptionCard(
                            title = "Sepia",
                            bgColor = SepiaBackground,
                            textColor = SepiaOnBackground,
                            isSelected = currentTheme == ThemeMode.SEPIA,
                            onClick = { onThemeSelected(ThemeMode.SEPIA) }
                        )
                    }
                }

                HorizontalDivider()

                // Font Size Scaling
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "FONT SIZE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                if (currentFontSizeSp > 14f) onFontSizeChanged(currentFontSizeSp - 2f)
                            },
                            enabled = currentFontSizeSp > 14f
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease Font Size")
                        }

                        Text(
                            text = "${currentFontSizeSp.toInt()} sp",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            fontSize = currentFontSizeSp.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        IconButton(
                            onClick = {
                                if (currentFontSizeSp < 28f) onFontSizeChanged(currentFontSizeSp + 2f)
                            },
                            enabled = currentFontSizeSp < 28f
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase Font Size")
                        }
                    }
                }

                HorizontalDivider()

                // Words of Christ (Red-Letter) Toggle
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
                            text = "Highlight the spoken words of Jesus in theme-aware crimson",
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

                HorizontalDivider()

                // Narrator Voice Shortcut & Tuning Button
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "NARRATOR VOICE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "Select narrator voices, adjust pitch and reading speed, or open system settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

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
                        Text("Choose Narrator & Tuning", fontWeight = FontWeight.SemiBold)
                    }
                }

                Button(
                    onClick = onDismissRequest,
                    modifier = Modifier.align(Alignment.End),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("Done")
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
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(84.dp)
            .height(54.dp)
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
