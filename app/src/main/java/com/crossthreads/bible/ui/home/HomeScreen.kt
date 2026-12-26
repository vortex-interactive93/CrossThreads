package com.crossthreads.bible.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.crossthreads.bible.R
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.Book
import com.crossthreads.bible.data.model.PerspectiveLens
import com.crossthreads.bible.data.model.TrailStop
import com.crossthreads.bible.di.rememberAppContainer
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.data.repository.GuidedPerspectivesRepository
import com.crossthreads.bible.data.repository.ReaderPreferences
import com.crossthreads.bible.data.repository.ReadingPlanRepository
import com.crossthreads.bible.data.repository.StudyChronicleLogic
import com.crossthreads.bible.data.repository.StudyNoteRepository
import com.crossthreads.bible.data.repository.StudyTrailRepository
import com.crossthreads.bible.data.repository.ScriptoriumBillingRepository
import androidx.compose.material.icons.filled.CheckCircle
import com.crossthreads.bible.ui.account.AccountAndFriendsSheet
import com.crossthreads.bible.ui.account.ScriptoriumPlusSheet
import com.crossthreads.bible.ui.atlas.BibleAtlasDialog
import com.crossthreads.bible.ui.common.GuideSection
import com.crossthreads.bible.ui.common.SectionGuideSheet
import com.crossthreads.bible.ui.common.SectionQuickTipBanner
import com.crossthreads.bible.ui.common.scriptoriumScrollStabilizer
import com.crossthreads.bible.ui.memory.MemoryStudioDialog
import com.crossthreads.bible.ui.navigation.Screen
import com.crossthreads.bible.ui.quiettime.DailyScriptoriumDialog
import com.crossthreads.bible.ui.reader.AmbientSoundscapeController
import com.crossthreads.bible.ui.reader.BibleAudioController
import com.crossthreads.bible.ui.reader.SoundscapeSheet
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.CrossThreadsMark
import com.crossthreads.bible.ui.theme.PerspectiveLensEmblem
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.ThemeMode
import com.crossthreads.bible.ui.theme.UiFontFamily
import com.crossthreads.bible.ui.theme.goldLeafFoilBorder
import com.crossthreads.bible.ui.theme.rememberDeviceTilt
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToReader: (String, Int, Int?) -> Unit,
    onNavigateToThread: (String, Int, Int) -> Unit,
    onNavigateToTab: (Screen) -> Unit,
    onOpenTrivia: () -> Unit = { onNavigateToTab(Screen.Plans) },
    onOpenWidgetConfig: () -> Unit = {},
    audioController: BibleAudioController? = null,
    soundscapeController: AmbientSoundscapeController? = null,
    autoOpenDailyScriptorium: Boolean = false,
    onConsumeAutoOpenDailyScriptorium: () -> Unit = {},
    studyTrail: List<TrailStop> = emptyList(),
    onSelectTrailStop: (Int, TrailStop) -> Unit = { _, _ -> },
    onSaveTrail: (List<TrailStop>) -> Unit = {},
    currentTheme: ThemeMode = ThemeMode.DARK,
    onThemeChanged: (ThemeMode) -> Unit = {}
) {
    val context = LocalContext.current
    val appContainer = rememberAppContainer()
    val readerPrefs = appContainer.readerPreferences
    val planRepo = appContainer.readingPlanRepository
    val studyNoteRepo = appContainer.studyNoteRepository
    val studyTrailRepo = appContainer.studyTrailRepository
    val bookmarkRepo = appContainer.bookmarkRepository
    val memoryRepo = appContainer.memoryPracticeRepository
    val chronicleRepo = appContainer.studyChronicleRepository
    val historyRepo = appContainer.readingHistoryRepository
    val journalRepo = appContainer.journalRepository
    val accountRepo = appContainer.accountSyncRepository
    val billingRepo = appContainer.billingRepository
    val currentAccount by accountRepo.currentAccount.collectAsState()
    val accountBadgeCount by accountRepo.badgeCount.collectAsState()
    val currentTier by billingRepo.entitlementTier.collectAsState()
    val studyDataVersion by appContainer.studyDataVersion.collectAsState()
    var trailSaveTrigger by remember { mutableIntStateOf(0) }
    var showDailyScriptorium by remember { mutableStateOf(false) }
    var showSoundscapeSheet by remember { mutableStateOf(false) }
    var showBibleAtlas by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showFeatureGuide by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showScriptoriumPlusSheet by remember { mutableStateOf(false) }
    var tipRefreshTrigger by remember { mutableIntStateOf(0) }
    val showHomeQuickTip = remember(tipRefreshTrigger) {
        !readerPrefs.isSectionTipDismissed(GuideSection.HOME.key)
    }
    var showWelcomeOnboarding by remember { mutableStateOf(!readerPrefs.hasCompletedOnboarding) }
    var memoryVerseTarget by remember { mutableStateOf<BibleVerse?>(null) }
    val deviceTilt by rememberDeviceTilt()
    var atlasChaptersRead by remember { mutableIntStateOf(0) }
    var atlasBooksStarted by remember { mutableIntStateOf(0) }
    var atlasActiveDays by remember { mutableIntStateOf(0) }

    LaunchedEffect(autoOpenDailyScriptorium) {
        if (autoOpenDailyScriptorium) {
            showDailyScriptorium = true
            onConsumeAutoOpenDailyScriptorium()
        }
    }

    LaunchedEffect(currentAccount?.id) {
        if (currentAccount != null) {
            accountRepo.refreshProfile()
        }
    }

    LaunchedEffect(studyDataVersion) {
        chronicleRepo.seedFromExistingDataIfNeeded(
            history = historyRepo.getHistory(),
            journalTimestamps = journalRepo.getAllEntries().map { it.createdAtEpochMs }
        )
        val books = BibleRepository.getBooks()
        val summary = StudyChronicleLogic.summarizeAtlas(
            books = books,
            readChapters = chronicleRepo.getReadChapterKeys(),
            dailyCounts = chronicleRepo.getDailyActivityCounts()
        )
        atlasChaptersRead = summary.totalChaptersRead
        atlasBooksStarted = summary.booksStarted
        atlasActiveDays = summary.activeDaysCount
    }

    val lastBookId = readerPrefs.lastBookId
    val lastChapter = readerPrefs.lastChapter

    var lastBookName by remember { mutableStateOf(lastBookId) }
    var previewVerse by remember { mutableStateOf<BibleVerse?>(null) }

    // Today's Spotlight Note Calculation
    val allNotes = remember { studyNoteRepo.allStudyNotes.values.toList().distinctBy { it.canonicalKey } }
    val spotlightNote = remember(allNotes) {
        if (allNotes.isNotEmpty()) {
            val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            allNotes[dayOfYear % allNotes.size]
        } else null
    }

    // Active Plan Calculation & Sync
    var activePlan by remember { mutableStateOf(planRepo.getActivePlan()) }
    var completedDays by remember { mutableStateOf(planRepo.getCompletedDayNumbers(activePlan.id)) }
    var todayDay by remember { mutableStateOf(planRepo.getActivePlanDay() ?: activePlan.days.first()) }

    fun refreshActivePlanState() {
        val currentPlan = planRepo.getActivePlan()
        activePlan = currentPlan
        completedDays = planRepo.getCompletedDayNumbers(currentPlan.id)
        todayDay = planRepo.getActivePlanDay() ?: currentPlan.days.firstOrNull() ?: currentPlan.days.first()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshActivePlanState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(lastBookId, lastChapter) {
        val books = BibleRepository.getBooks()
        val foundBook = books.firstOrNull { it.id.equals(lastBookId, ignoreCase = true) }
        lastBookName = foundBook?.name ?: lastBookId

        val verses = BibleRepository.getVerses(lastBookId, lastChapter)
        previewVerse = verses.firstOrNull()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CrossThreadsMark(
                            modifier = Modifier.size(26.dp),
                            tint = AntiqueGold
                        )
                        Column {
                            Text(
                                text = "CrossThreads",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = ScriptureFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Scripture Intersections & Study",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = AntiqueGold
                            )
                        }
                    }
                },
                actions = {
                    if (soundscapeController != null) {
                        IconButton(
                            onClick = { showSoundscapeSheet = true },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = "Scriptorium Soundscapes",
                                tint = if (soundscapeController.isPlaying) {
                                    AntiqueGold
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                    IconButton(
                        onClick = { showAccountSheet = true },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Account, Sync & Friends",
                                tint = if (currentAccount != null) {
                                    AntiqueGold
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            if (accountBadgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(AntiqueGold)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { showFeatureGuide = true },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "Feature Guide",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showAboutDialog = true },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "About CrossThreads",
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
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
                .scriptoriumScrollStabilizer(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (showHomeQuickTip) {
                SectionQuickTipBanner(
                    title = "New Here? Take a Quick Look",
                    message = "Tap ? anytime for a simple walkthrough of Reading, Studio Audio, Cross-Threads, Guides & Saved Notes.",
                    onOpenGuide = { showFeatureGuide = true },
                    onDismiss = {
                        readerPrefs.dismissSectionTip(GuideSection.HOME.key)
                        tipRefreshTrigger++
                    }
                )
            }

            // Hero Card ("Continue Your Study")
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .goldLeafFoilBorder(
                        shape = RoundedCornerShape(24.dp),
                        borderWidth = 1.2.dp,
                        alpha = 0.8f,
                        tiltOffset = deviceTilt
                    )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Scriptorium WebP Artwork Background
                    Image(
                        painter = painterResource(R.drawable.home_hero_scriptorium),
                        contentDescription = "Scriptorium Hero Artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Theme-Aware Gradient Scrim
                    val scrimBrush = when (readerPrefs.themeMode) {
                        ThemeMode.LIGHT -> Brush.verticalGradient(
                            colors = listOf(Color(0xB3FBF7F0), Color(0xF2FBF7F0))
                        )
                        ThemeMode.SEPIA -> Brush.verticalGradient(
                            colors = listOf(Color(0xC0F4E8D4), Color(0xF5F4E8D4))
                        )
                        else -> Brush.verticalGradient(
                            colors = listOf(Color(0xCC0C0D12), Color(0xF5121418))
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(scrimBrush)
                    )

                    // Hero Card Content
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AntiqueGold.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, AntiqueGold)
                            ) {
                                Text(
                                    text = "CONTINUE STUDY",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            if (studyTrail.isNotEmpty()) {
                                Text(
                                    text = "🔗 ${studyTrail.size} Trail Stops",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "$lastBookName $lastChapter",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = UiFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (previewVerse != null) {
                                Text(
                                    text = formatHeroQuote(previewVerse!!.plainText),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                                    fontStyle = FontStyle.Italic,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onNavigateToReader(lastBookId, lastChapter, null) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = "Read",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Continue Reading", fontWeight = FontWeight.Bold)
                            }

                            if (studyTrail.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        val lastStop = studyTrail.lastOrNull()
                                        if (lastStop != null) {
                                            onNavigateToThread(lastStop.bookId, lastStop.chapter, lastStop.verseNumber)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, AntiqueGold)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Explore,
                                        contentDescription = "Trail",
                                        tint = AntiqueGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Trail", color = AntiqueGold, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Quick Utility Strip (4 Action Tiles)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickTile(
                    title = "Search",
                    icon = Icons.Default.Search,
                    onClick = { onNavigateToTab(Screen.Search) },
                    modifier = Modifier.weight(1f)
                )

                QuickTile(
                    title = "Saved Hub",
                    icon = Icons.Default.Bookmark,
                    onClick = { onNavigateToTab(Screen.Bookmarks) },
                    modifier = Modifier.weight(1f)
                )

                QuickTile(
                    title = "Trivia",
                    icon = Icons.Default.Psychology,
                    onClick = onOpenTrivia,
                    modifier = Modifier.weight(1f)
                )

                QuickTile(
                    title = "Widget",
                    icon = Icons.Default.Tune,
                    onClick = onOpenWidgetConfig,
                    modifier = Modifier.weight(1f)
                )
            }

            // 5-Minute Daily Scriptorium + Scripture Memory Launch Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { showDailyScriptorium = true },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .weight(1.35f)
                        .goldLeafFoilBorder(shape = RoundedCornerShape(16.dp), borderWidth = 1.dp, alpha = 0.72f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Spa,
                            contentDescription = null,
                            tint = AntiqueGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Scriptorium",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = "5-min stillness, reading & prayer",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = AntiqueGold,
                                maxLines = 1
                            )
                        }
                    }
                }

                val coroutineScope = rememberCoroutineScope()
                Surface(
                    onClick = {
                        coroutineScope.launch {
                            val keys = bookmarkRepo.getBookmarkedVerseKeys()
                            val dueKey = memoryRepo.getNextDueKey(keys)
                                ?: spotlightNote?.canonicalKey
                                ?: "PRO 3:5"
                            memoryVerseTarget = BibleRepository.getVerseByKey(dueKey)
                                ?: BibleRepository.getVerseByKey("PRO 3:5")
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.weight(0.95f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = AntiqueGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Memorize",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = "Verse memory cards",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 66-Book Bible Atlas & Study Chronicle Entry Banner
            Surface(
                onClick = { showBibleAtlas = true },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.42f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoStories,
                        contentDescription = "Bible Atlas",
                        tint = AntiqueGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Bible Atlas & Study Chronicle",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        val booksWord = if (atlasBooksStarted == 1) "Book" else "Books"
                        val chaptersWord = if (atlasChaptersRead == 1) "Chapter" else "Chapters"
                        val daysWord = if (atlasActiveDays == 1) "Day" else "Days"
                        Text(
                            text = "$atlasBooksStarted/66 $booksWord · $atlasChaptersRead $chaptersWord · $atlasActiveDays $daysWord",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.5.sp,
                            color = AntiqueGold,
                            maxLines = 1
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AntiqueGold.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${((atlasBooksStarted / 66f) * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Open Bible Atlas",
                        tint = AntiqueGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // "What's on Your Heart?" Guided Perspectives Row
            val guidedRepo = appContainer.guidedPerspectivesRepository
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Explore,
                            contentDescription = "Guided Lenses",
                            tint = AntiqueGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "WHAT'S ON YOUR HEART?",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            letterSpacing = 1.sp
                        )
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(PerspectiveLens.entries.toTypedArray(), key = { it.id }) { lens ->
                        Surface(
                            onClick = {
                                val note = guidedRepo.getTopNoteForLens(lens)
                                if (note != null) {
                                    val parts = note.canonicalKey.replace(".", " ").split(Regex("""[\s:]+"""))
                                    if (parts.size >= 3) {
                                        val bId = parts[0]
                                        val ch = parts[1].toIntOrNull() ?: 1
                                        val v = parts[2].toIntOrNull() ?: 1
                                        onNavigateToThread(bId, ch, v)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            tonalElevation = 2.dp,
                            modifier = Modifier.width(180.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 15.dp)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PerspectiveLensEmblem(
                                        lens = lens,
                                        modifier = Modifier.size(44.dp),
                                        cornerRadiusDp = 10
                                    )
                                    Text(
                                        text = lens.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        fontSize = 12.5.sp,
                                        lineHeight = 16.sp
                                    )
                                }

                                Text(
                                    text = lens.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 10.5.sp,
                                    lineHeight = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }

            // Active Session Study Trail Strip (if trail exists)
            if (studyTrail.isNotEmpty()) {
                val isTrailSaved = remember(studyTrail, trailSaveTrigger) {
                    studyTrailRepo.isTrailSaved(studyTrail)
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                Icon(
                                    imageVector = Icons.Default.Explore,
                                    contentDescription = "Trail",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "ACTIVE SESSION TRAIL (${studyTrail.size} STOPS)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold,
                                    letterSpacing = 1.sp
                                )
                            }

                            TextButton(
                                onClick = {
                                    onSaveTrail(studyTrail)
                                    trailSaveTrigger++
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = if (isTrailSaved) Icons.Default.CheckCircle else Icons.Default.Bookmark,
                                    contentDescription = if (isTrailSaved) "Saved" else "Save Trail",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isTrailSaved) "Saved ✓" else "Save Trail",
                                    color = AntiqueGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(studyTrail) { idx, stop ->
                                val isLast = idx == studyTrail.size - 1
                                Surface(
                                    onClick = { onSelectTrailStop(idx, stop) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isLast) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (isLast) AntiqueGold else Color.Transparent)
                                ) {
                                    Text(
                                        text = stop.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isLast) AntiqueGold else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                if (!isLast) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = "to",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Today's Study Spotlight Card
            if (spotlightNote != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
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
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = "Spotlight",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "TODAY'S STUDY SPOTLIGHT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold,
                                    letterSpacing = 1.sp
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AntiqueGold.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = spotlightNote.referenceLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // Meaning & Context
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "MEANING & CONTEXT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold,
                                fontSize = 9.sp,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = spotlightNote.contextNote,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 3
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                        // Life Application
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "LIFE APPLICATION",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold,
                                fontSize = 9.sp,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = spotlightNote.applicationNote,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3
                            )
                        }

                        // Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = {
                                val parts = spotlightNote.canonicalKey.replace(".", " ").split(Regex("""[\s:]+"""))
                                if (parts.size >= 3) {
                                    val bId = parts[0]
                                    val ch = parts[1].toIntOrNull() ?: 1
                                    val v = parts[2].toIntOrNull() ?: 1
                                    onNavigateToThread(bId, ch, v)
                                }
                            }) {
                                CrossThreadsMark(
                                    modifier = Modifier.size(14.dp),
                                    tint = AntiqueGold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Explore Threads", color = AntiqueGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            TextButton(onClick = {
                                val parts = spotlightNote.canonicalKey.replace(".", " ").split(Regex("""[\s:]+"""))
                                if (parts.size >= 3) {
                                    val bId = parts[0]
                                    val ch = parts[1].toIntOrNull() ?: 1
                                    val v = parts[2].toIntOrNull() ?: 1
                                    onNavigateToReader(bId, ch, v)
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = "Read Passage",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Read Passage", color = AntiqueGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Active Reading Plan Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = "Plan",
                                tint = AntiqueGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "ACTIVE READING PLAN",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold,
                                letterSpacing = 1.sp
                            )
                        }

                        Text(
                            text = "Day ${todayDay.dayNumber} of ${activePlan.totalDays}",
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

                    Text(
                        text = "Day ${todayDay.dayNumber}: ${todayDay.title} (${todayDay.primaryPassage.passageRef})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${completedDays.size} / ${activePlan.totalDays} Days",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )

                        Button(
                            onClick = {
                                planRepo.setSessionDayNumber(activePlan.id, todayDay.dayNumber)
                                val p = todayDay.primaryPassage
                                onNavigateToReader(p.bookId, p.chapter, p.startVerse)
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold)
                        ) {
                            Text("Resume Day ${todayDay.dayNumber}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Optional Scriptorium+ & Founding Patron Card
            Surface(
                onClick = { showScriptoriumPlusSheet = true },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(AntiqueGold.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = "Scriptorium+",
                                tint = AntiqueGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Scriptorium+ & Founding Patron",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = ScriptureFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val statusSubtitle = if (!ScriptoriumBillingRepository.ENFORCE_PLUS_GATES) {
                                "${currentTier.displayLabel} · Early access unlocked"
                            } else {
                                "${currentTier.displayLabel} · Core Scripture free forever"
                            }
                            Text(
                                text = statusSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = AntiqueGold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDailyScriptorium) {
        DailyScriptoriumDialog(
            spotlightNote = spotlightNote,
            audioController = audioController,
            soundscapeController = soundscapeController,
            onOpenInReader = { bId, ch, vNum -> onNavigateToReader(bId, ch, vNum) },
            onOpenThreads = { bId, ch, vNum -> onNavigateToThread(bId, ch, vNum) },
            onDismissRequest = { showDailyScriptorium = false }
        )
    }

    if (showSoundscapeSheet && soundscapeController != null) {
        SoundscapeSheet(
            soundscapeController = soundscapeController,
            onDismissRequest = { showSoundscapeSheet = false }
        )
    }

    if (showBibleAtlas) {
        BibleAtlasDialog(
            onOpenBookChapter = { bookId, chapter ->
                onNavigateToReader(bookId, chapter, null)
            },
            onDismissRequest = { showBibleAtlas = false }
        )
    }

    memoryVerseTarget?.let { targetVerse ->
        MemoryStudioDialog(
            verse = targetVerse,
            onDismissRequest = { memoryVerseTarget = null }
        )
    }

    if (showAboutDialog) {
        AboutScriptoriumDialog(
            onReplayWelcome = { showWelcomeOnboarding = true },
            onOpenFeatureGuide = { showFeatureGuide = true },
            onOpenAccount = { showAccountSheet = true },
            onOpenScriptoriumPlus = { showScriptoriumPlusSheet = true },
            onDismissRequest = { showAboutDialog = false }
        )
    }

    if (showAccountSheet) {
        AccountAndFriendsSheet(
            initialTab = if (accountBadgeCount > 0) 2 else 0,
            onNavigateToVerse = { bId, ch, vNum ->
                showAccountSheet = false
                onNavigateToReader(bId, ch, vNum)
            },
            onOpenScriptoriumPlus = {
                showAccountSheet = false
                showScriptoriumPlusSheet = true
            },
            onDismissRequest = { showAccountSheet = false }
        )
    }

    if (showScriptoriumPlusSheet) {
        ScriptoriumPlusSheet(
            onDismissRequest = { showScriptoriumPlusSheet = false }
        )
    }

    if (showFeatureGuide) {
        SectionGuideSheet(
            initialSection = GuideSection.HOME,
            primaryActionLabel = "Replay 3-Step Welcome Tour",
            onPrimaryAction = { showWelcomeOnboarding = true },
            onResetTips = {
                readerPrefs.resetAllSectionTips()
                tipRefreshTrigger++
            },
            onDismissRequest = { showFeatureGuide = false }
        )
    }

    if (showWelcomeOnboarding) {
        WelcomeOnboardingDialog(
            currentTheme = currentTheme,
            onSelectTheme = onThemeChanged,
            onComplete = {
                readerPrefs.hasCompletedOnboarding = true
                showWelcomeOnboarding = false
            }
        )
    }
}

private fun formatHeroQuote(raw: String): String {
    var text = raw.trim()
    while (text.startsWith("\"") || text.startsWith("“") || text.startsWith("”")) {
        text = text.substring(1).trimStart()
    }
    while (text.endsWith("\"") || text.endsWith("“") || text.endsWith("”")) {
        text = text.substring(0, text.length - 1).trimEnd()
    }
    return "“$text”"
}

@Composable
private fun QuickTile(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 2.dp,
        modifier = modifier.height(72.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = AntiqueGold,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
