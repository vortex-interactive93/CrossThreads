package com.crossthreads.bible.ui.plans

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.crossthreads.bible.data.model.ReadingPlan
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.data.repository.ReadingPlanRepository
import com.crossthreads.bible.notifications.DailyReminderScheduler
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.UiFontFamily
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlansScreen(
    onNavigateToPassage: (String, Int, Int?) -> Unit
) {
    val context = LocalContext.current
    val repo = remember { ReadingPlanRepository(context) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activePlanId by remember { mutableStateOf(repo.activePlanId) }
    var activePlan by remember(activePlanId) { mutableStateOf(repo.getActivePlan()) }
    var completedDays by remember(activePlanId) { mutableStateOf(repo.getCompletedDayNumbers(activePlanId)) }
    var currentStreak by remember { mutableIntStateOf(repo.getCurrentStreak()) }

    var isReminderEnabled by remember { mutableStateOf(repo.isReminderEnabled) }
    var reminderHour by remember { mutableIntStateOf(repo.reminderHour) }
    var reminderMinute by remember { mutableIntStateOf(repo.reminderMinute) }

    var showTimePickerModal by remember { mutableStateOf(false) }
    var previewPlanForDialog by remember { mutableStateOf<ReadingPlan?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            repo.isReminderEnabled = true
            isReminderEnabled = true
            DailyReminderScheduler.scheduleDailyReminder(context)
        } else {
            repo.isReminderEnabled = false
            isReminderEnabled = false
            DailyReminderScheduler.cancelReminder(context)
        }
    }

    fun refreshPlanData() {
        activePlanId = repo.activePlanId
        activePlan = repo.getActivePlan()
        completedDays = repo.getCompletedDayNumbers(activePlanId)
        currentStreak = repo.getCurrentStreak()
    }

    val todayDay = remember(activePlan, completedDays) {
        activePlan.days.firstOrNull { !completedDays.contains(it.dayNumber) }
            ?: activePlan.days.firstOrNull()
            ?: activePlan.days.first()
    }

    val isTodayCompleted = completedDays.contains(todayDay.dayNumber)
    val progressPercent = (completedDays.size.toFloat() / activePlan.totalDays.toFloat()).coerceIn(0f, 1f)

    var bookNameForToday by remember { mutableStateOf(todayDay.bookId) }
    LaunchedEffect(todayDay.bookId) {
        bookNameForToday = BibleRepository.getBookById(todayDay.bookId)?.name ?: todayDay.bookId
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Reading Plans",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Hero Card - Active Reading Plan
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Title & Category Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = AntiqueGold.copy(alpha = 0.15f),
                                    modifier = Modifier.padding(bottom = 6.dp)
                                ) {
                                    Text(
                                        text = activePlan.category.uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = activePlan.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // Streak Pill
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = AntiqueGold.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, AntiqueGold)
                            ) {
                                Text(
                                    text = "🔥 $currentStreak Day Streak",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Progress Bar & Stats
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Progress: ${completedDays.size} of ${activePlan.totalDays} Days",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${(progressPercent * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold
                                )
                            }

                            LinearProgressIndicator(
                                progress = { progressPercent },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp),
                                color = AntiqueGold,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }

                        HorizontalDivider()

                        // Today's Assigned Passage Sub-Card
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "TODAY'S DEVOTION • DAY ${todayDay.dayNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold
                                    )

                                    if (isTodayCompleted) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = AntiqueGold.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = "Completed ✓",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = AntiqueGold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "$bookNameForToday ${todayDay.chapter}",
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = UiFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Text(
                                    text = todayDay.focusNote,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            onNavigateToPassage(
                                                todayDay.bookId,
                                                todayDay.chapter,
                                                todayDay.highlightVerseNumber
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Read Passage", fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = "Read",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val newStatus = !isTodayCompleted
                                            repo.markDayCompleted(activePlan.id, todayDay.dayNumber, newStatus)
                                            refreshPlanData()
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    if (newStatus) "Day ${todayDay.dayNumber} marked complete! 🔥 Streak updated"
                                                    else "Day ${todayDay.dayNumber} marked incomplete"
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, if (isTodayCompleted) AntiqueGold else MaterialTheme.colorScheme.outline),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (isTodayCompleted) AntiqueGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface
                                        )
                                    ) {
                                        Icon(
                                            imageVector = if (isTodayCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = if (isTodayCompleted) "Completed" else "Mark Day Complete",
                                            tint = if (isTodayCompleted) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Daily Reminder Settings Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Reminder",
                                tint = AntiqueGold,
                                modifier = Modifier.size(24.dp)
                            )

                            Column {
                                Text(
                                    text = "Daily Reading Reminder",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Scheduled at ${formatTime(reminderHour, reminderMinute)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Time Chip
                            Surface(
                                onClick = { showTimePickerModal = true },
                                shape = RoundedCornerShape(10.dp),
                                color = AntiqueGold.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = "Time",
                                        tint = AntiqueGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = formatTime(reminderHour, reminderMinute),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold
                                    )
                                }
                            }

                            Switch(
                                checked = isReminderEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            repo.isReminderEnabled = true
                                            isReminderEnabled = true
                                            DailyReminderScheduler.scheduleDailyReminder(context)
                                        }
                                    } else {
                                        repo.isReminderEnabled = false
                                        isReminderEnabled = false
                                        DailyReminderScheduler.cancelReminder(context)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.surface,
                                    checkedTrackColor = AntiqueGold
                                )
                            )
                        }
                    }
                }
            }

            // Browse All Plans Section Header
            item {
                Text(
                    text = "BROWSE ALL READING PLANS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // List of All Available Plans
            items(repo.allPlans, key = { it.id }) { plan ->
                val isActive = plan.id == activePlanId
                val planCompletedDays = repo.getCompletedDayNumbers(plan.id)

                Surface(
                    onClick = { previewPlanForDialog = plan },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isActive) AntiqueGold.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (isActive) AntiqueGold else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = plan.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isActive) AntiqueGold else MaterialTheme.colorScheme.onSurface
                                )

                                if (isActive) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = AntiqueGold
                                    ) {
                                        Text(
                                            text = "Active",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = plan.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )

                            Text(
                                text = "${plan.totalDays} Days • ${planCompletedDays.size} Completed",
                                style = MaterialTheme.typography.labelSmall,
                                color = AntiqueGold
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Plan Details",
                            tint = if (isActive) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    // Time Picker Dialog
    if (showTimePickerModal) {
        val timePickerState = rememberTimePickerState(
            initialHour = reminderHour,
            initialMinute = reminderMinute,
            is24Hour = false
        )

        Dialog(onDismissRequest = { showTimePickerModal = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Set Daily Reminder Time",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    TimePicker(
                        state = timePickerState,
                        colors = TimePickerDefaults.colors(
                            selectorColor = AntiqueGold,
                            periodSelectorSelectedContainerColor = AntiqueGold.copy(alpha = 0.2f),
                            periodSelectorSelectedContentColor = AntiqueGold
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showTimePickerModal = false }) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = {
                                reminderHour = timePickerState.hour
                                reminderMinute = timePickerState.minute
                                repo.reminderHour = timePickerState.hour
                                repo.reminderMinute = timePickerState.minute
                                if (isReminderEnabled) {
                                    DailyReminderScheduler.scheduleDailyReminder(context)
                                }
                                showTimePickerModal = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold)
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Preview / Switch Plan Dialog
    previewPlanForDialog?.let { plan ->
        val planCompletedDays = remember(plan.id) { repo.getCompletedDayNumbers(plan.id) }
        val isCurrentActive = plan.id == activePlanId

        Dialog(onDismissRequest = { previewPlanForDialog = null }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.82f)
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = plan.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${plan.totalDays} Days • ${plan.category}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AntiqueGold
                            )
                        }

                        IconButton(onClick = { previewPlanForDialog = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    HorizontalDivider()

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(plan.days) { day ->
                            val isDone = planCompletedDays.contains(day.dayNumber)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isDone) AntiqueGold.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Day ${day.dayNumber}: ${day.title}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = day.focusNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }

                                    if (isDone) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Done",
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!isCurrentActive) {
                        Button(
                            onClick = {
                                repo.activePlanId = plan.id
                                refreshPlanData()
                                previewPlanForDialog = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Set as Active Plan", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private fun formatTime(hour: Int, minute: Int): String {
    val h = if (hour % 12 == 0) 12 else hour % 12
    val amPm = if (hour >= 12) "PM" else "AM"
    val m = String.format(Locale.US, "%02d", minute)
    return "$h:$m $amPm"
}
