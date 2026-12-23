package com.crossthreads.bible.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crossthreads.bible.R
import com.crossthreads.bible.data.repository.ReadingPlanRepository
import com.crossthreads.bible.notifications.DailyReminderScheduler
import com.crossthreads.bible.ui.common.rememberIsWideStudySpread
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.CrossThreadsMark
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.ThemeMode
import com.crossthreads.bible.ui.theme.UiFontFamily

/**
 * Skippable 3-step Scriptorium Welcome Onboarding shown once on first launch
 * (and replayable anytime from About CrossThreads).
 */
@Composable
fun WelcomeOnboardingDialog(
    currentTheme: ThemeMode,
    onSelectTheme: (ThemeMode) -> Unit,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val isWideSpread = rememberIsWideStudySpread()
    val planRepo = remember(context) { ReadingPlanRepository(context) }

    var step by remember { mutableIntStateOf(0) }
    var reminderEnabled by remember { mutableStateOf(planRepo.isReminderEnabled) }

    Dialog(
        onDismissRequest = onComplete,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(horizontal = 18.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .then(if (isWideSpread) Modifier.widthIn(max = 520.dp) else Modifier.fillMaxWidth())
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Top bar: Mark + Skip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CrossThreadsMark(
                                modifier = Modifier.size(22.dp),
                                tint = AntiqueGold
                            )
                            Text(
                                text = "CROSSTHREADS",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp,
                                color = AntiqueGold
                            )
                        }

                        TextButton(onClick = onComplete) {
                            Text(
                                text = "Skip",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Illustrated 4:3 Banner Plate
                    val heroDrawable = when (step) {
                        0 -> R.drawable.home_hero_scriptorium
                        1 -> R.drawable.insight_jacob_ladder
                        else -> R.drawable.plan_psalms_seasons
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(heroDrawable),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.52f))
                                        )
                                    )
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.62f),
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = when (step) {
                                        0 -> "1 OF 3 · READ & HEAR"
                                        1 -> "2 OF 3 · STUDY DEEPER"
                                        else -> "3 OF 3 · MAKE IT YOURS"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = AntiqueGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Step Content
                    when (step) {
                        0 -> {
                            Text(
                                text = "Welcome to Your Scriptorium",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = ScriptureFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Read 4 offline translations (BSB, KJV, ASV, YLT) with Red-Letter Words of Christ, or listen to full studio narration by Barry Hays layered with calming ambient rain.",
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            WelcomeHighlightRow(
                                icon = Icons.Default.GraphicEq,
                                title = "Studio Audio + Calming Soundscapes",
                                subtitle = "Stream any chapter or download whole books offline — 100% free & ad-free."
                            )
                        }

                        1 -> {
                            Text(
                                text = "Trace Every Thread of Scripture",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = ScriptureFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap any verse to uncover Old & New Testament cross-threads, Greek & Hebrew word studies, 68 \"Where to Turn\" guides, 48 illustrated insights, and 280 trivia & study games.",
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            WelcomeHighlightRow(
                                icon = Icons.Default.Hub,
                                title = "Ask the Scriptorium AI Companion",
                                subtitle = "Tap Ask on any verse for instant historical context, cross-references, and study questions."
                            )
                        }

                        else -> {
                            Text(
                                text = "Personalize Your Space",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = ScriptureFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pick your favorite Scriptorium finish—you can switch themes or typography anytime from the Reader.",
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Live Theme Picker
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemeChoiceCard(
                                    label = "Obsidian",
                                    swatchBg = Color(0xFF0B0B0D),
                                    swatchInk = Color(0xFFF4F0E8),
                                    selected = currentTheme == ThemeMode.DARK,
                                    onClick = { onSelectTheme(ThemeMode.DARK) },
                                    modifier = Modifier.weight(1f)
                                )
                                ThemeChoiceCard(
                                    label = "Parchment",
                                    swatchBg = Color(0xFFFBF7F0),
                                    swatchInk = Color(0xFF1F1B16),
                                    selected = currentTheme == ThemeMode.LIGHT,
                                    onClick = { onSelectTheme(ThemeMode.LIGHT) },
                                    modifier = Modifier.weight(1f)
                                )
                                ThemeChoiceCard(
                                    label = "Sepia",
                                    swatchBg = Color(0xFFF4E8D4),
                                    swatchInk = Color(0xFF3E2F1E),
                                    selected = currentTheme == ThemeMode.SEPIA,
                                    onClick = { onSelectTheme(ThemeMode.SEPIA) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Daily Reminder Toggle
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsActive,
                                            contentDescription = null,
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Daily Quiet Time Reminder",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Gentle nudge each morning at 8:00 AM",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = reminderEnabled,
                                        onCheckedChange = { enabled ->
                                            reminderEnabled = enabled
                                            planRepo.isReminderEnabled = enabled
                                            if (enabled) {
                                                planRepo.reminderHour = 8
                                                planRepo.reminderMinute = 0
                                                DailyReminderScheduler.scheduleDailyReminder(context)
                                            } else {
                                                DailyReminderScheduler.cancelReminder(context)
                                            }
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color(0xFF121212),
                                            checkedTrackColor = AntiqueGold
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Progress Dots + Primary CTA
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(3) { idx ->
                                Box(
                                    modifier = Modifier
                                        .height(7.dp)
                                        .width(if (idx == step) 22.dp else 7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (idx == step) AntiqueGold
                                            else AntiqueGold.copy(alpha = 0.25f)
                                        )
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (step < 2) step++ else onComplete()
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AntiqueGold,
                                contentColor = Color(0xFF121212)
                            )
                        ) {
                            Text(
                                text = if (step < 2) "Next" else "Enter Scriptorium",
                                fontFamily = UiFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (step < 2) Icons.AutoMirrored.Filled.ArrowForward else Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeHighlightRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AntiqueGold.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AntiqueGold,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ThemeChoiceCard(
    label: String,
    swatchBg: Color,
    swatchInk: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = swatchBg,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) AntiqueGold else AntiqueGold.copy(alpha = 0.30f)
        ),
        modifier = modifier.height(74.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (selected) Icons.Default.Check else Icons.Default.Palette,
                contentDescription = label,
                tint = if (selected) AntiqueGold else swatchInk.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = swatchInk,
                textAlign = TextAlign.Center
            )
        }
    }
}
