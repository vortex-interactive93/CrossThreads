package com.crossthreads.bible.ui.plans

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.model.GuidedReadingPlan
import com.crossthreads.bible.data.model.PlanCategory
import com.crossthreads.bible.data.repository.ReadingPlanAssetRepository
import com.crossthreads.bible.ui.common.scriptoriumScrollStabilizer
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.LocalThemeMode
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.UiFontFamily
import com.crossthreads.bible.ui.theme.scriptoriumBackground

private data class MoodCheckInOption(
    val tag: String,
    val label: String,
    val prompt: String,
    val icon: ImageVector
)

private val MOOD_CHECK_IN_OPTIONS = listOf(
    MoodCheckInOption(
        tag = "anxious",
        label = "Anxious",
        prompt = "Trade racing thoughts for steady peace",
        icon = Icons.Default.Spa
    ),
    MoodCheckInOption(
        tag = "grieving",
        label = "Grieving",
        prompt = "Gentle passages with the God of comfort",
        icon = Icons.Default.FavoriteBorder
    ),
    MoodCheckInOption(
        tag = "trials",
        label = "In Trials",
        prompt = "Endurance and hope when life is heavy",
        icon = Icons.Default.Shield
    ),
    MoodCheckInOption(
        tag = "fresh_start",
        label = "Fresh Start",
        prompt = "Rebuild a welcoming daily rhythm",
        icon = Icons.Default.Refresh
    ),
    MoodCheckInOption(
        tag = "whole_bible",
        label = "Whole Bible",
        prompt = "Read across Scripture with structure",
        icon = Icons.AutoMirrored.Filled.MenuBook
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingPlanHubScreen(
    repository: ReadingPlanAssetRepository,
    refreshKey: Int = 0,
    onSelectPlan: (GuidedReadingPlan, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val themeMode = LocalThemeMode.current
    val allPlans = remember(repository) { repository.plans }
    var selectedCategory by remember { mutableStateOf(PlanCategory.ALL) }
    var selectedMoodTag by remember { mutableStateOf(repository.lastSelectedMoodTag) }

    val activePlan = remember(refreshKey, allPlans) {
        repository.activePlanId?.let { repository.getPlanById(it) }
    }

    val recommendedPlans = remember(selectedMoodTag, allPlans) {
        val tag = selectedMoodTag ?: return@remember emptyList()
        repository.getRecommendedPlansForMood(tag)
    }

    val filteredPlans = remember(selectedCategory, allPlans) {
        repository.getPlansByCategory(selectedCategory)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .scriptoriumBackground(themeMode)
            .scriptoriumScrollStabilizer(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. "How are you feeling?" Onboarding & Check-In Card
        item(key = "mood_checkin_header") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = AntiqueGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "HOW ARE YOU FEELING TODAY?",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = AntiqueGold
                        )
                    }

                    Text(
                        text = "Choose a reading path that meets you right where you are.",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(MOOD_CHECK_IN_OPTIONS, key = { it.tag }) { option ->
                            val isSelected = selectedMoodTag == option.tag
                            val bg by animateColorAsState(
                                targetValue = if (isSelected) AntiqueGold.copy(alpha = 0.22f)
                                else MaterialTheme.colorScheme.surfaceVariant,
                                label = "MoodBg"
                            )
                            val border by animateColorAsState(
                                targetValue = if (isSelected) AntiqueGold
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                label = "MoodBorder"
                            )
                            val fg by animateColorAsState(
                                targetValue = if (isSelected) AntiqueGold
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                label = "MoodFg"
                            )

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = bg,
                                border = BorderStroke(1.dp, border),
                                modifier = Modifier.clickable {
                                    val nextTag = if (isSelected) null else option.tag
                                    selectedMoodTag = nextTag
                                    repository.lastSelectedMoodTag = nextTag
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = option.icon,
                                        contentDescription = null,
                                        tint = fg,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = fg
                                    )
                                }
                            }
                        }
                    }

                    val activeOption = MOOD_CHECK_IN_OPTIONS.firstOrNull { it.tag == selectedMoodTag }
                    if (activeOption != null && recommendedPlans.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        Text(
                            text = "Recommended for \"${activeOption.label}\" — ${activeOption.prompt}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = UiFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            recommendedPlans.take(3).forEach { recPlan ->
                                val completedCount = repository.getCompletedDays(recPlan.id).size
                                val nextDay = repository.getNextIncompleteDayNumber(recPlan)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.3f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectPlan(recPlan, nextDay) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = recPlan.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = ScriptureFontFamily),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${recPlan.totalDays} days • ~${recPlan.estimatedMinutesPerDay} min/day" +
                                                    if (completedCount > 0) " • $completedCount done" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = "Open plan",
                                            tint = AntiqueGold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Continue Active Guided Plan Banner (when user has started a plan)
        if (activePlan != null) {
            item(key = "active_guided_plan_${activePlan.id}_$refreshKey") {
                val completedDays = repository.getCompletedDays(activePlan.id)
                val nextDay = repository.getNextIncompleteDayNumber(activePlan)
                val nextReading = activePlan.days.firstOrNull { it.dayNumber == nextDay }
                val progress = if (activePlan.totalDays > 0) {
                    (completedDays.size.toFloat() / activePlan.totalDays.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectPlan(activePlan, nextDay) }
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AntiqueGold.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "CONTINUE READING",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = AntiqueGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "${completedDays.size} / ${activePlan.totalDays} days",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = activePlan.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (nextReading != null) {
                            Text(
                                text = "Up Next • Day ${nextReading.dayNumber}: ${nextReading.title}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = UiFontFamily,
                                color = AntiqueGold
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            color = AntiqueGold,
                            trackColor = AntiqueGold.copy(alpha = 0.18f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }
        }

        // 3. Category Filter Chips (All, Whole Bible, Trials, Moods, Beginner)
        item(key = "category_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "CHOOSE A PLAN",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(PlanCategory.hubFilterCategories, key = { it.id }) { category ->
                        val isSelected = selectedCategory == category
                        val chipBg by animateColorAsState(
                            targetValue = if (isSelected) AntiqueGold.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.surfaceVariant,
                            label = "HubCatBg"
                        )
                        val chipBorder by animateColorAsState(
                            targetValue = if (isSelected) AntiqueGold
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            label = "HubCatBorder"
                        )
                        val chipText by animateColorAsState(
                            targetValue = if (isSelected) AntiqueGold
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            label = "HubCatText"
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = chipBg,
                            border = BorderStroke(1.dp, chipBorder),
                            modifier = Modifier.clickable { selectedCategory = category }
                        ) {
                            Text(
                                text = category.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = chipText,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Plan Cards
        items(filteredPlans, key = { "${it.id}_$refreshKey" }) { plan ->
            val completedDays = repository.getCompletedDays(plan.id)
            val nextDay = repository.getNextIncompleteDayNumber(plan)
            GuidedPlanCard(
                plan = plan,
                completedCount = completedDays.size,
                onClick = { onSelectPlan(plan, nextDay) }
            )
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun GuidedPlanCard(
    plan: GuidedReadingPlan,
    completedCount: Int,
    onClick: () -> Unit
) {
    val progress = if (plan.totalDays > 0) {
        (completedCount.toFloat() / plan.totalDays.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val isFinished = plan.totalDays > 0 && completedCount >= plan.totalDays

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (completedCount > 0) AntiqueGold.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = AntiqueGold.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = plan.category.title.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = AntiqueGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isFinished) Icons.Default.CheckCircle else Icons.Default.Schedule,
                        contentDescription = null,
                        tint = if (isFinished) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${plan.totalDays} days • ~${plan.estimatedMinutesPerDay} min",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = plan.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (plan.subtitle.isNotBlank()) {
                    Text(
                        text = plan.subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = AntiqueGold.copy(alpha = 0.9f)
                    )
                }
            }

            Text(
                text = plan.description,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = UiFontFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            if (completedCount > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isFinished) "Completed" else "In Progress",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = AntiqueGold
                        )
                        Text(
                            text = "$completedCount / ${plan.totalDays} days",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = AntiqueGold,
                        trackColor = AntiqueGold.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (plan.days.size < plan.totalDays) {
                            "${plan.days.size} preview days ready • Full ${plan.totalDays}-day track"
                        } else {
                            "All ${plan.totalDays} daily guides included"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Start",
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
