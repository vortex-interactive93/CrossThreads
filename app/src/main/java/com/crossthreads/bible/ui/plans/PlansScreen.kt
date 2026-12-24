package com.crossthreads.bible.ui.plans

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.crossthreads.bible.data.model.PlanCategory
import com.crossthreads.bible.data.model.ReadingPlan
import com.crossthreads.bible.data.model.TriviaSessionState
import com.crossthreads.bible.di.rememberAppContainer
import com.crossthreads.bible.ui.common.GuideSection
import com.crossthreads.bible.ui.common.SectionGuideSheet
import com.crossthreads.bible.ui.common.SectionQuickTipBanner
import com.crossthreads.bible.ui.common.rememberIsWideStudySpread
import com.crossthreads.bible.ui.common.scriptoriumScrollStabilizer
import com.crossthreads.bible.ui.guides.WhereToTurnScreen
import com.crossthreads.bible.ui.insights.ScriptureInsightsScreen
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.UiFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlansScreen(
    exploreHubMode: Int = 0,
    activeInsightsMode: Int = 0,
    triviaState: TriviaSessionState = TriviaSessionState(),
    onExploreHubModeChange: (Int) -> Unit = {},
    onInsightsModeChange: (Int) -> Unit = {},
    onTriviaStateChange: (TriviaSessionState) -> Unit = {},
    onNavigateToPassage: (String, Int, Int?) -> Unit,
    onNavigateToVerseFromTrivia: (String, Int, Int, Int) -> Unit = { _, _, _, _ -> },
    onOpenThread: (String, Int, Int, String) -> Unit = { _, _, _, _ -> }
) {
    val appContainer = rememberAppContainer()
    val repo = appContainer.readingPlanRepository
    val readerPrefs = appContainer.readerPreferences
    val isWideSpread = rememberIsWideStudySpread()
    var showExploreGuide by remember { mutableStateOf(false) }
    var tipRefreshTrigger by remember { mutableIntStateOf(0) }
    val showExploreQuickTip = remember(tipRefreshTrigger) {
        !readerPrefs.isSectionTipDismissed(GuideSection.EXPLORE.key)
    }

    var selectedCategory by remember { mutableStateOf(PlanCategory.ALL) }
    var activePlanId by remember { mutableStateOf(repo.activePlanId) }
    var activePlan by remember(activePlanId) { mutableStateOf(repo.getActivePlan()) }
    var completedDays by remember(activePlanId) { mutableStateOf(repo.getCompletedDayNumbers(activePlanId)) }
    var selectedPlanForDetail by remember { mutableStateOf<ReadingPlan?>(null) }

    fun refreshData() {
        activePlanId = repo.activePlanId
        activePlan = repo.getActivePlan()
        completedDays = repo.getCompletedDayNumbers(activePlanId)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshData()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val activeProgress = remember(activePlan, completedDays) { repo.getActivePlanProgress() }
    val todayDay = remember(activePlan, activeProgress) {
        repo.getActivePlanDay() ?: activePlan.days.first()
    }
    val progressFraction = if (activePlan.totalDays > 0) {
        (completedDays.size.toFloat() / activePlan.totalDays.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val filteredPlans = remember(selectedCategory, repo.allPlans) {
        if (selectedCategory == PlanCategory.ALL) {
            repo.allPlans
        } else {
            repo.allPlans.filter { it.category == selectedCategory }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = AntiqueGold
                        )
                        Text(
                            text = "Explore & Study",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            fontFamily = UiFontFamily,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showExploreGuide = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "Explore Guide",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            ExploreHubModeToggle(
                exploreHubMode = exploreHubMode,
                activeInsightsMode = activeInsightsMode,
                onSelectPlans = { onExploreHubModeChange(0) },
                onSelectGuides = { onExploreHubModeChange(2) },
                onSelectInsights = {
                    onExploreHubModeChange(1)
                    onInsightsModeChange(0)
                },
                onSelectTrivia = {
                    onExploreHubModeChange(1)
                    onInsightsModeChange(1)
                }
            )

            if (showExploreQuickTip) {
                SectionQuickTipBanner(
                    title = "4 Ways to Grow in Scripture",
                    message = "Switch between guided Plans, 68 \"Where to Turn\" Guides, 48 Illustrated Insights, and Trivia/Games right above.",
                    onOpenGuide = { showExploreGuide = true },
                    onDismiss = {
                        readerPrefs.dismissSectionTip(GuideSection.EXPLORE.key)
                        tipRefreshTrigger++
                    },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
            }

            if (exploreHubMode == 0) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .scriptoriumScrollStabilizer(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "categories_row") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(end = 24.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(PlanCategory.entries.toTypedArray(), key = { "plan_cat_${it.id}" }) { category ->
                                val isSelected = selectedCategory == category
                                val chipBg by animateColorAsState(
                                    targetValue = if (isSelected) AntiqueGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                    label = "ChipBg"
                                )
                                val chipText by animateColorAsState(
                                    targetValue = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    label = "ChipText"
                                )

                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = chipBg,
                                    border = BorderStroke(1.dp, if (isSelected) AntiqueGold else Color.Transparent),
                                    modifier = Modifier.clickable { selectedCategory = category }
                                ) {
                                    Text(
                                        text = category.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = chipText,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    item(key = "active_plan_hero") {
                        ActivePlanHeroCard(
                            activePlan = activePlan,
                            todayDay = todayDay,
                            completedDaysCount = completedDays.size,
                            progressFraction = progressFraction,
                            isWideSpread = isWideSpread,
                            onRestartPlan = {
                                activePlan.days.forEach { day ->
                                    repo.markDayCompleted(activePlan.id, day.dayNumber, false)
                                }
                                repo.setSessionDayNumber(activePlan.id, 1)
                                refreshData()
                            },
                            onReviewDays = { selectedPlanForDetail = activePlan },
                            onContinueToday = {
                                repo.setSessionDayNumber(activePlan.id, todayDay.dayNumber)
                                onNavigateToPassage(
                                    todayDay.primaryPassage.bookId,
                                    todayDay.primaryPassage.chapter,
                                    todayDay.primaryPassage.startVerse
                                )
                            }
                        )
                    }

                    item(key = "catalog_header") {
                        Text(
                            text = "CATALOG (${filteredPlans.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (isWideSpread) {
                        val rows = filteredPlans.chunked(2)
                        items(rows, key = { row -> "catalog_row_${row.first().id}" }) { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                row.forEach { plan ->
                                    val isActive = plan.id == activePlanId
                                    val planCompletedDays = repo.getCompletedDayNumbers(plan.id)
                                    val isCompleted = plan.totalDays > 0 && planCompletedDays.size >= plan.totalDays
                                    PlanCatalogCard(
                                        plan = plan,
                                        isActive = isActive,
                                        isCompleted = isCompleted,
                                        onOpenDetail = { selectedPlanForDetail = plan },
                                        onPrimaryAction = {
                                            if (!isActive) {
                                                repo.activePlanId = plan.id
                                                refreshData()
                                            }
                                            val targetDay = repo.getActivePlanDay() ?: plan.days.first()
                                            repo.setSessionDayNumber(plan.id, targetDay.dayNumber)
                                            onNavigateToPassage(
                                                targetDay.primaryPassage.bookId,
                                                targetDay.primaryPassage.chapter,
                                                targetDay.primaryPassage.startVerse
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (row.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(filteredPlans, key = { "catalog_plan_${it.id}" }) { plan ->
                            val isActive = plan.id == activePlanId
                            val planCompletedDays = repo.getCompletedDayNumbers(plan.id)
                            val isCompleted = plan.totalDays > 0 && planCompletedDays.size >= plan.totalDays

                            PlanCatalogCard(
                                plan = plan,
                                isActive = isActive,
                                isCompleted = isCompleted,
                                onOpenDetail = { selectedPlanForDetail = plan },
                                onPrimaryAction = {
                                    if (!isActive) {
                                        repo.activePlanId = plan.id
                                        refreshData()
                                    }
                                    val targetDay = repo.getActivePlanDay() ?: plan.days.first()
                                    repo.setSessionDayNumber(plan.id, targetDay.dayNumber)
                                    onNavigateToPassage(
                                        targetDay.primaryPassage.bookId,
                                        targetDay.primaryPassage.chapter,
                                        targetDay.primaryPassage.startVerse
                                    )
                                }
                            )
                        }
                    }
                }
            } else if (exploreHubMode == 2) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    WhereToTurnScreen(
                        onNavigateToVerse = { bookId, chapter, verseNum ->
                            onNavigateToPassage(bookId, chapter, verseNum)
                        }
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    ScriptureInsightsScreen(
                        triviaState = triviaState,
                        activeInsightsMode = activeInsightsMode,
                        showModeToggle = false,
                        onInsightsModeChange = onInsightsModeChange,
                        onTriviaStateChange = onTriviaStateChange,
                        onNavigateToVerseFromTrivia = onNavigateToVerseFromTrivia,
                        onNavigateToVerse = { bookId, chapter, verseNum ->
                            onNavigateToPassage(bookId, chapter, verseNum)
                        },
                        onOpenThread = { bookId, chapter, verseNum, canonicalKey ->
                            onOpenThread(bookId, chapter, verseNum, canonicalKey)
                        }
                    )
                }
            }

            selectedPlanForDetail?.let { detailPlan ->
                PlanDetailBottomSheet(
                    plan = detailPlan,
                    isActive = detailPlan.id == activePlanId,
                    completedDays = repo.getCompletedDayNumbers(detailPlan.id),
                    repo = repo,
                    onStartPlan = {
                        repo.activePlanId = detailPlan.id
                        refreshData()
                    },
                    onNavigateToPassage = onNavigateToPassage,
                    onDismissRequest = { selectedPlanForDetail = null },
                    onRefresh = { refreshData() }
                )
            }

            if (showExploreGuide) {
                SectionGuideSheet(
                    initialSection = GuideSection.EXPLORE,
                    onResetTips = {
                        readerPrefs.resetAllSectionTips()
                        tipRefreshTrigger++
                    },
                    onDismissRequest = { showExploreGuide = false }
                )
            }
        }
    }
}

@Composable
private fun ExploreHubModeToggle(
    exploreHubMode: Int,
    activeInsightsMode: Int,
    onSelectPlans: () -> Unit,
    onSelectGuides: () -> Unit,
    onSelectInsights: () -> Unit,
    onSelectTrivia: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val isPlans = exploreHubMode == 0
            val isGuides = exploreHubMode == 2
            val isInsights = exploreHubMode == 1 && activeInsightsMode == 0
            val isTrivia = exploreHubMode == 1 && activeInsightsMode == 1

            @Composable
            fun SegmentItem(
                label: String,
                icon: androidx.compose.ui.graphics.vector.ImageVector,
                selected: Boolean,
                onClick: () -> Unit,
                modifier: Modifier = Modifier
            ) {
                val bg by animateColorAsState(
                    targetValue = if (selected) AntiqueGold.copy(alpha = 0.22f) else Color.Transparent,
                    label = "SegBg_$label"
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "SegFg_$label"
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bg,
                    border = BorderStroke(1.dp, if (selected) AntiqueGold else Color.Transparent),
                    modifier = modifier.clickable(onClick = onClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = fg,
                            maxLines = 1
                        )
                    }
                }
            }

            SegmentItem(
                label = "Plans",
                icon = Icons.Default.CalendarMonth,
                selected = isPlans,
                onClick = onSelectPlans,
                modifier = Modifier.weight(1f)
            )
            SegmentItem(
                label = "Guides",
                icon = Icons.Default.Spa,
                selected = isGuides,
                onClick = onSelectGuides,
                modifier = Modifier.weight(1f)
            )
            SegmentItem(
                label = "Insights",
                icon = Icons.Default.Lightbulb,
                selected = isInsights,
                onClick = onSelectInsights,
                modifier = Modifier.weight(1f)
            )
            SegmentItem(
                label = "Trivia",
                icon = Icons.Default.Psychology,
                selected = isTrivia,
                onClick = onSelectTrivia,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
