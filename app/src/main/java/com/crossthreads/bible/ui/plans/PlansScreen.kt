package com.crossthreads.bible.ui.plans

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.crossthreads.bible.R
import com.crossthreads.bible.data.model.PlanCategory
import com.crossthreads.bible.data.model.ReadingPlan
import com.crossthreads.bible.data.model.TriviaSessionState
import com.crossthreads.bible.data.repository.ReadingPlanRepository
import com.crossthreads.bible.di.rememberAppContainer
import com.crossthreads.bible.ui.common.scriptoriumScrollStabilizer
import com.crossthreads.bible.ui.insights.ScriptureInsightsScreen
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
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

    val activeProgress = remember(activePlan, completedDays) {
        repo.getActivePlanProgress()
    }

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
            // Segmented Top Hub Toggle: Reading Plans vs Insights & Trivia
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
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val isPlansMode = exploreHubMode == 0
                    val plansBg by animateColorAsState(
                        targetValue = if (isPlansMode) AntiqueGold.copy(alpha = 0.22f) else Color.Transparent,
                        label = "PlansBg"
                    )
                    val plansText by animateColorAsState(
                        targetValue = if (isPlansMode) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "PlansText"
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = plansBg,
                        border = BorderStroke(1.dp, if (isPlansMode) AntiqueGold else Color.Transparent),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onExploreHubModeChange(0) }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = plansText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Reading Plans",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = plansText
                            )
                        }
                    }

                    val isInsightsMode = exploreHubMode == 1
                    val insightsBg by animateColorAsState(
                        targetValue = if (isInsightsMode) AntiqueGold.copy(alpha = 0.22f) else Color.Transparent,
                        label = "InsightsBg"
                    )
                    val insightsText by animateColorAsState(
                        targetValue = if (isInsightsMode) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "InsightsText"
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = insightsBg,
                        border = BorderStroke(1.dp, if (isInsightsMode) AntiqueGold else Color.Transparent),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onExploreHubModeChange(1) }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = insightsText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Insights & Trivia",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = insightsText
                            )
                        }
                    }
                }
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
                    // Category Selector Chips Row
                    item(key = "categories_row") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(end = 24.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(PlanCategory.entries.toTypedArray()) { category ->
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

                    // Active Plan Summary Card (Hero Section)
                    item(key = "active_plan_hero") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                            tonalElevation = 3.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // 4:3 Aspect Ratio Header Image for Hero Plan
                                val heroImageRes = activePlan.imageResId ?: R.drawable.plan_scarlet_thread
                                Image(
                                    painter = painterResource(heroImageRes),
                                    contentDescription = activePlan.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(4f / 3f)
                                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                                )

                                Column(
                                    modifier = Modifier
                                        .padding(16.dp)
                                        .fillMaxWidth(),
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
                                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f))
                                        ) {
                                            Text(
                                                text = "ACTIVE PLAN · ${activePlan.category.title.uppercase()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = AntiqueGold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }

                                        Text(
                                            text = "${completedDays.size} / ${activePlan.totalDays} Days",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Text(
                                        text = activePlan.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    // Progress Bar
                                    LinearProgressIndicator(
                                        progress = { progressFraction },
                                        color = AntiqueGold,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape)
                                    )

                                    if (completedDays.size >= activePlan.totalDays) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = AntiqueGold.copy(alpha = 0.15f),
                                            border = BorderStroke(1.dp, AntiqueGold),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        tint = AntiqueGold,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = "PLAN COMPLETED! 🎉",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = AntiqueGold,
                                                        letterSpacing = 1.sp
                                                    )
                                                }
                                                Text(
                                                    text = "Congratulations! You have completed all ${activePlan.totalDays} days of ${activePlan.title}.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    activePlan.days.forEach { day ->
                                                        repo.markDayCompleted(activePlan.id, day.dayNumber, false)
                                                    }
                                                    repo.setSessionDayNumber(activePlan.id, 1)
                                                    refreshData()
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Start Again", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }

                                            Button(
                                                onClick = { selectedPlanForDetail = activePlan },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Review Days", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = "TODAY'S READING (DAY ${todayDay.dayNumber})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold,
                                            letterSpacing = 1.sp
                                        )

                                        Text(
                                            text = todayDay.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )

                                        Text(
                                            text = todayDay.primaryPassage.passageRef,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontStyle = FontStyle.Italic
                                        )

                                        Button(
                                            onClick = {
                                                repo.setSessionDayNumber(activePlan.id, todayDay.dayNumber)
                                                onNavigateToPassage(
                                                    todayDay.primaryPassage.bookId,
                                                    todayDay.primaryPassage.chapter,
                                                    todayDay.primaryPassage.startVerse
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = "Continue Reading",
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Continue Today's Reading",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Section Header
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

                    // Reading Plan Catalog Cards
                    items(filteredPlans, key = { it.id }) { plan ->
                        val isActive = plan.id == activePlanId
                        val planCompletedDays = repo.getCompletedDayNumbers(plan.id)
                        val isCompleted = plan.totalDays > 0 && planCompletedDays.size >= plan.totalDays

                        Surface(
                            onClick = { selectedPlanForDetail = plan },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isActive) AntiqueGold.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
                            ),
                            tonalElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // 4:3 Aspect Ratio Header Image
                                val planImageRes = plan.imageResId ?: R.drawable.plan_scarlet_thread
                                Image(
                                    painter = painterResource(planImageRes),
                                    contentDescription = plan.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(4f / 3f)
                                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                                )

                                Column(
                                    modifier = Modifier
                                        .padding(16.dp)
                                        .fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = AntiqueGold.copy(alpha = 0.18f)
                                            ) {
                                                Text(
                                                    text = plan.category.title.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AntiqueGold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }

                                            if (isCompleted) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = AntiqueGold.copy(alpha = 0.22f),
                                                    border = BorderStroke(1.dp, AntiqueGold)
                                                ) {
                                                    Text(
                                                        text = "COMPLETED",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = AntiqueGold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            } else if (isActive) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = AntiqueGold.copy(alpha = 0.22f),
                                                    border = BorderStroke(1.dp, AntiqueGold)
                                                ) {
                                                    Text(
                                                        text = "ACTIVE PLAN",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = AntiqueGold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = "${plan.totalDays} Days",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Text(
                                        text = plan.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Text(
                                        text = plan.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (isActive) {
                                            Button(
                                                onClick = {
                                                    val today = repo.getActivePlanDay() ?: plan.days.first()
                                                    repo.setSessionDayNumber(plan.id, today.dayNumber)
                                                    onNavigateToPassage(
                                                        today.primaryPassage.bookId,
                                                        today.primaryPassage.chapter,
                                                        today.primaryPassage.startVerse
                                                    )
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Continue Reading", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        } else {
                                            Button(
                                                onClick = {
                                                    repo.activePlanId = plan.id
                                                    val nextDay = repo.getActivePlanDay() ?: plan.days.first()
                                                    repo.setSessionDayNumber(plan.id, nextDay.dayNumber)
                                                    refreshData()
                                                    onNavigateToPassage(
                                                        nextDay.primaryPassage.bookId,
                                                        nextDay.primaryPassage.chapter,
                                                        nextDay.primaryPassage.startVerse
                                                    )
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Start Plan", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = { selectedPlanForDetail = plan },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Review Days", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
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

            // Plan Detail Bottom Sheet View
            if (selectedPlanForDetail != null) {
                val detailPlan = selectedPlanForDetail!!
                val isActive = detailPlan.id == activePlanId
                val planCompleted = repo.getCompletedDayNumbers(detailPlan.id)

                PlanDetailBottomSheet(
                    plan = detailPlan,
                    isActive = isActive,
                    completedDays = planCompleted,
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
        }
    }
}

@Composable
private fun PlanDetailBottomSheet(
    plan: ReadingPlan,
    isActive: Boolean,
    completedDays: Set<Int>,
    repo: ReadingPlanRepository,
    onStartPlan: () -> Unit,
    onNavigateToPassage: (String, Int, Int?) -> Unit,
    onDismissRequest: () -> Unit,
    onRefresh: () -> Unit
) {
    val isPlanCompleted = remember(plan, completedDays) {
        plan.totalDays > 0 && completedDays.size >= plan.totalDays
    }

    val progressFraction = remember(plan, completedDays) {
        if (plan.totalDays > 0) {
            (completedDays.size.toFloat() / plan.totalDays.toFloat()).coerceIn(0f, 1f)
        } else 0f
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
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable { onDismissRequest() }
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.25f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
                    .clickable(enabled = false) {}
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Header Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = AntiqueGold.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = plan.category.title.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }

                                if (isPlanCompleted) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = AntiqueGold.copy(alpha = 0.22f),
                                        border = BorderStroke(1.dp, AntiqueGold)
                                    ) {
                                        Text(
                                            text = "COMPLETED",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                } else if (isActive) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = AntiqueGold.copy(alpha = 0.22f),
                                        border = BorderStroke(1.dp, AntiqueGold)
                                    ) {
                                        Text(
                                            text = "ACTIVE PLAN",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            IconButton(onClick = onDismissRequest) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Detail View",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Title & Description
                        Text(
                            text = plan.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = ScriptureFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = plan.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // 4:3 Aspect Ratio Detail Header Image
                        val detailImageRes = plan.imageResId ?: R.drawable.plan_scarlet_thread
                        Image(
                            painter = painterResource(detailImageRes),
                            contentDescription = plan.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(14.dp))
                        )

                        // Progress Bar
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "PROGRESS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "${completedDays.size} of ${plan.totalDays} Days (${(progressFraction * 100).toInt()}%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            LinearProgressIndicator(
                                progress = { progressFraction },
                                color = AntiqueGold,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape)
                            )
                        }

                        if (!isActive) {
                            Button(
                                onClick = {
                                    onStartPlan()
                                    val nextDay = repo.getActivePlanDay() ?: plan.days.first()
                                    repo.setSessionDayNumber(plan.id, nextDay.dayNumber)
                                    onNavigateToPassage(
                                        nextDay.primaryPassage.bookId,
                                        nextDay.primaryPassage.chapter,
                                        nextDay.primaryPassage.startVerse
                                    )
                                    onDismissRequest()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Start This Plan",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onDismissRequest,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Browse Plans", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }

                                Button(
                                    onClick = {
                                        plan.days.forEach { day ->
                                            repo.markDayCompleted(plan.id, day.dayNumber, false)
                                        }
                                        repo.setSessionDayNumber(plan.id, 1)
                                        onRefresh()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Restart Plan", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }

                        HorizontalDivider()

                        // Complete Scrollable List of Days (1..totalDays)
                        Text(
                            text = "ALL PLAN DAYS (${plan.days.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(plan.days, key = { it.dayNumber }) { day ->
                                val isCompleted = completedDays.contains(day.dayNumber)

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isCompleted) AntiqueGold.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isCompleted) AntiqueGold.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            repo.setSessionDayNumber(plan.id, day.dayNumber)
                                            if (!isActive) {
                                                repo.activePlanId = plan.id
                                            }
                                            onNavigateToPassage(
                                                day.primaryPassage.bookId,
                                                day.primaryPassage.chapter,
                                                day.primaryPassage.startVerse
                                            )
                                            onDismissRequest()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    repo.markDayCompleted(plan.id, day.dayNumber, !isCompleted)
                                                    onRefresh()
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                                    contentDescription = if (isCompleted) "Completed" else "Uncompleted",
                                                    tint = if (isCompleted) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }

                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "Day ${day.dayNumber}: ${day.title}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = day.primaryPassage.passageRef,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontStyle = FontStyle.Italic,
                                                    color = AntiqueGold
                                                )
                                            }
                                        }

                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = "Open Passage",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
    }
}
