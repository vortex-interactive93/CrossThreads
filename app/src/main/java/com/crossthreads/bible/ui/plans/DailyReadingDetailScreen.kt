package com.crossthreads.bible.ui.plans

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.model.DailyReading
import com.crossthreads.bible.data.model.GuidedReadingPlan
import com.crossthreads.bible.data.repository.ReadingPlanAssetRepository
import com.crossthreads.bible.ui.common.scriptoriumScrollStabilizer
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.LocalThemeMode
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.UiFontFamily
import com.crossthreads.bible.ui.theme.scriptoriumBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyReadingDetailScreen(
    plan: GuidedReadingPlan,
    initialDayNumber: Int,
    repository: ReadingPlanAssetRepository,
    onBack: () -> Unit,
    onOpenPassage: (bookId: String, chapter: Int, verseNumber: Int?) -> Unit,
    onProgressChanged: () -> Unit = {}
) {
    val themeMode = LocalThemeMode.current
    var selectedDayNumber by remember(plan.id, initialDayNumber) {
        mutableIntStateOf(
            plan.days.firstOrNull { it.dayNumber == initialDayNumber }?.dayNumber
                ?: plan.days.firstOrNull()?.dayNumber
                ?: 1
        )
    }
    var completedDays by remember(plan.id) {
        mutableStateOf(repository.getCompletedDays(plan.id))
    }

    val currentIndex = remember(plan.days, selectedDayNumber) {
        plan.days.indexOfFirst { it.dayNumber == selectedDayNumber }.coerceAtLeast(0)
    }
    val currentReading: DailyReading? = plan.days.getOrNull(currentIndex)
    val isCurrentDayCompleted = currentReading != null && completedDays.contains(currentReading.dayNumber)

    val progressFraction = if (plan.totalDays > 0) {
        (completedDays.size.toFloat() / plan.totalDays.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Plans",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = plan.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = UiFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${completedDays.size} of ${plan.totalDays} days completed",
                            style = MaterialTheme.typography.labelSmall,
                            color = AntiqueGold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .scriptoriumBackground(themeMode)
                .padding(innerPadding)
                .scriptoriumScrollStabilizer(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Plan Progress & Day Switcher Strip
            item(key = "day_selector_header") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        color = AntiqueGold,
                        trackColor = AntiqueGold.copy(alpha = 0.18f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedIconButton(
                            onClick = {
                                if (currentIndex > 0) {
                                    selectedDayNumber = plan.days[currentIndex - 1].dayNumber
                                }
                            },
                            enabled = currentIndex > 0,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = "Previous Day"
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "DAY $selectedDayNumber OF ${plan.totalDays}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = AntiqueGold
                            )
                            if (currentReading != null) {
                                Text(
                                    text = currentReading.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        OutlinedIconButton(
                            onClick = {
                                if (currentIndex < plan.days.lastIndex) {
                                    selectedDayNumber = plan.days[currentIndex + 1].dayNumber
                                }
                            },
                            enabled = currentIndex < plan.days.lastIndex,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Next Day"
                            )
                        }
                    }

                    // Horizontal Day Selector Pills
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(plan.days, key = { it.dayNumber }) { day ->
                            val isSelected = day.dayNumber == selectedDayNumber
                            val isDone = completedDays.contains(day.dayNumber)
                            val pillBg by animateColorAsState(
                                targetValue = when {
                                    isSelected -> AntiqueGold.copy(alpha = 0.24f)
                                    isDone -> AntiqueGold.copy(alpha = 0.10f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                label = "DayPillBg"
                            )
                            val pillBorder by animateColorAsState(
                                targetValue = when {
                                    isSelected -> AntiqueGold
                                    isDone -> AntiqueGold.copy(alpha = 0.5f)
                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                },
                                label = "DayPillBorder"
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = pillBg,
                                border = BorderStroke(1.dp, pillBorder),
                                modifier = Modifier.clickable { selectedDayNumber = day.dayNumber }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isDone) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Completed",
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        text = "Day ${day.dayNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected || isDone) AntiqueGold
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Optional Track Structure Overview for multi-month Whole-Bible tracks
            if (!plan.structureSummary.isNullOrBlank()) {
                item(key = "track_structure_summary") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "TRACK STRUCTURE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = AntiqueGold
                            )
                            Text(
                                text = plan.structureSummary,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = UiFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (currentReading != null) {
                // STEP 1: Context Summary
                item(key = "step_1_context_${currentReading.dayNumber}") {
                    ReadingStepCard(
                        stepNumber = 1,
                        stepLabel = "CONTEXT SUMMARY",
                        icon = Icons.Default.Info
                    ) {
                        Text(
                            text = currentReading.contextSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 24.sp
                        )
                    }
                }

                // STEP 2: Scripture References (Berean Standard Bible)
                item(key = "step_2_scripture_${currentReading.dayNumber}") {
                    ReadingStepCard(
                        stepNumber = 2,
                        stepLabel = "SCRIPTURE READINGS (BSB)",
                        icon = Icons.AutoMirrored.Filled.MenuBook
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Tap any passage to open it directly in the CrossThreads Bible Reader.",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = UiFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            currentReading.scriptureReferences.forEach { reference ->
                                val parsed = remember(reference) {
                                    ReadingPlanAssetRepository.parseBsbReference(reference)
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = parsed != null) {
                                            if (parsed != null) {
                                                onOpenPassage(
                                                    parsed.bookId,
                                                    parsed.chapter,
                                                    parsed.startVerse
                                                )
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                                contentDescription = null,
                                                tint = AntiqueGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = reference,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = ScriptureFontFamily
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "Read",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = AntiqueGold
                                            )
                                            Icon(
                                                imageVector = Icons.Default.ChevronRight,
                                                contentDescription = null,
                                                tint = AntiqueGold,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // STEP 3: Reflection Prompt
                item(key = "step_3_reflection_${currentReading.dayNumber}") {
                    ReadingStepCard(
                        stepNumber = 3,
                        stepLabel = "REFLECTION PROMPT",
                        icon = Icons.Default.EditNote
                    ) {
                        Text(
                            text = currentReading.reflectionPrompt,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = ScriptureFontFamily,
                                fontStyle = FontStyle.Italic
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 27.sp
                        )
                    }
                }

                // STEP 4: Mark Day Complete Toggle
                item(key = "step_4_complete_${currentReading.dayNumber}") {
                    ReadingStepCard(
                        stepNumber = 4,
                        stepLabel = "COMPLETE TODAY'S READING",
                        icon = if (isCurrentDayCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            val buttonContainer by animateColorAsState(
                                targetValue = if (isCurrentDayCompleted) AntiqueGold.copy(alpha = 0.2f)
                                else AntiqueGold,
                                label = "CompleteBtnBg"
                            )
                            val buttonContent by animateColorAsState(
                                targetValue = if (isCurrentDayCompleted) AntiqueGold
                                else MaterialTheme.colorScheme.onPrimary,
                                label = "CompleteBtnContent"
                            )

                            Button(
                                onClick = {
                                    val newCompleted = !isCurrentDayCompleted
                                    completedDays = repository.setDayCompleted(
                                        planId = plan.id,
                                        dayNumber = currentReading.dayNumber,
                                        completed = newCompleted
                                    )
                                    onProgressChanged()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = buttonContainer,
                                    contentColor = buttonContent
                                ),
                                border = if (isCurrentDayCompleted) {
                                    BorderStroke(1.dp, AntiqueGold)
                                } else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Icon(
                                    imageVector = if (isCurrentDayCompleted) Icons.Default.CheckCircle
                                    else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isCurrentDayCompleted) {
                                        "Day ${currentReading.dayNumber} Completed (Tap to Undo)"
                                    } else {
                                        "Mark Day ${currentReading.dayNumber} Complete"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (isCurrentDayCompleted && currentIndex < plan.days.lastIndex) {
                                val nextDay = plan.days[currentIndex + 1]
                                OutlinedButton(
                                    onClick = { selectedDayNumber = nextDay.dayNumber },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Continue to Day ${nextDay.dayNumber}: ${nextDay.title}",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "detail_bottom_spacer") {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun ReadingStepCard(
    stepNumber: Int,
    stepLabel: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = AntiqueGold.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stepNumber.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )
                    }
                }

                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AntiqueGold,
                    modifier = Modifier.size(16.dp)
                )

                Text(
                    text = stepLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = AntiqueGold
                )
            }

            content()
        }
    }
}
