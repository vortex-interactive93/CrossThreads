package com.crossthreads.bible.ui.navigation

import android.appwidget.AppWidgetManager
import android.content.Intent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.crossthreads.bible.ui.bookmarks.BookmarksScreen
import com.crossthreads.bible.ui.home.HomeScreen
import com.crossthreads.bible.ui.plans.PlansScreen
import com.crossthreads.bible.ui.reader.ReaderScreen
import com.crossthreads.bible.ui.search.SearchScreen
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.CrossThreadsTheme
import com.crossthreads.bible.widget.WidgetConfigActivity

sealed class Screen(val route: String, val title: String) {
    object Home : Screen("home", "Home")
    object Reader : Screen("reader", "Reader")
    object Search : Screen("search", "Search")
    object Plans : Screen("plans", "Plans")
    object Bookmarks : Screen("bookmarks", "Bookmarks")
}

private data class BottomNavTab(
    val screen: Screen,
    val label: String,
    val icon: ImageVector
)

private val BottomNavTabs = listOf(
    BottomNavTab(Screen.Home, "Home", Icons.Default.Home),
    BottomNavTab(Screen.Reader, "Reader", Icons.AutoMirrored.Filled.MenuBook),
    BottomNavTab(Screen.Search, "Search", Icons.Default.Search),
    BottomNavTab(Screen.Plans, "Plans", Icons.Default.CalendarMonth),
    BottomNavTab(Screen.Bookmarks, "Saved", Icons.Default.Bookmark)
)

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    startOnReader: Boolean = false
) {
    val context = LocalContext.current
    val navController = rememberNavController()

    LaunchedEffect(viewModel.deepLinkNavigationEvent) {
        if (viewModel.deepLinkNavigationEvent > 0) {
            navController.navigateToTab(Screen.Reader.route)
        }
    }

    LaunchedEffect(viewModel.openDailyScriptoriumEvent) {
        if (viewModel.openDailyScriptoriumEvent > 0) {
            navController.navigateToTab(Screen.Home.route)
        }
    }

    CrossThreadsTheme(
        themeMode = viewModel.currentTheme,
        fontSizeSp = viewModel.currentFontSizeSp
    ) {
        Scaffold(
            bottomBar = {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    BottomNavTabs.forEach { tab ->
                        val isSelected = currentRoute == tab.screen.route
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { navController.navigateToTab(tab.screen.route) },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AntiqueGold,
                                selectedTextColor = AntiqueGold,
                                indicatorColor = AntiqueGold.copy(alpha = 0.15f)
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = if (startOnReader) Screen.Reader.route else Screen.Home.route,
                    enterTransition = { EnterTransition.None },
                    exitTransition = { ExitTransition.None },
                    popEnterTransition = { EnterTransition.None },
                    popExitTransition = { ExitTransition.None },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    composable(Screen.Home.route) {
                        HomeScreen(
                            onNavigateToReader = { bookId, chapter, verseNum ->
                                viewModel.navigateToPassage(bookId, chapter, verseNum)
                                navController.navigateToTab(Screen.Reader.route)
                            },
                            onNavigateToThread = { bookId, chapter, verseNum ->
                                viewModel.navigateToPassage(
                                    bookId = bookId,
                                    chapter = chapter,
                                    verseNumber = verseNum,
                                    openThreads = true
                                )
                                navController.navigateToTab(Screen.Reader.route)
                            },
                            onNavigateToTab = { screen ->
                                navController.navigateToTab(screen.route)
                            },
                            onOpenTrivia = {
                                viewModel.exploreHubMode = 1
                                viewModel.activeInsightsMode = 1
                                navController.navigateToTab(Screen.Plans.route)
                            },
                            onOpenWidgetConfig = {
                                val intent = Intent(context, WidgetConfigActivity::class.java).apply {
                                    putExtra(
                                        AppWidgetManager.EXTRA_APPWIDGET_ID,
                                        AppWidgetManager.INVALID_APPWIDGET_ID
                                    )
                                }
                                context.startActivity(intent)
                            },
                            audioController = viewModel.audioController,
                            soundscapeController = viewModel.soundscapeController,
                            autoOpenDailyScriptorium = viewModel.openDailyScriptoriumEvent > 0,
                            onConsumeAutoOpenDailyScriptorium = viewModel::consumeDailyScriptoriumEvent,
                            studyTrail = viewModel.studyTrail,
                            onSelectTrailStop = { index, stop ->
                                viewModel.selectTrailStop(index, stop)
                                navController.navigateToTab(Screen.Reader.route)
                            },
                            onSaveTrail = { stops ->
                                viewModel.saveTrail(stops)
                            },
                            currentTheme = viewModel.currentTheme,
                            onThemeChanged = { newTheme ->
                                viewModel.updateTheme(newTheme, context)
                            }
                        )
                    }

                    composable(Screen.Reader.route) {
                        ReaderScreen(
                            audioController = viewModel.audioController,
                            soundscapeController = viewModel.soundscapeController,
                            currentBookId = viewModel.currentBookId,
                            currentChapter = viewModel.currentChapter,
                            targetVerseNumber = viewModel.targetVerseNumber,
                            currentTheme = viewModel.currentTheme,
                            currentFontSizeSp = viewModel.currentFontSizeSp,
                            wordsOfChristEnabled = viewModel.wordsOfChristEnabled,
                            cleanReaderMode = viewModel.cleanReaderMode,
                            lineSpacingMode = viewModel.lineSpacingMode,
                            useSerifScripture = viewModel.useSerifScripture,
                            showVerseNumbers = viewModel.showVerseNumbers,
                            dropCapEnabled = viewModel.dropCapEnabled,
                            activeTranslation = viewModel.activeTranslation,
                            returnToTriviaLabel = viewModel.returnToTriviaLabel,
                            openBottomSheetOnVerseNumber = viewModel.autoOpenBottomSheetVerseNumber,
                            studyTrail = viewModel.studyTrail,
                            onChapterChanged = { newBookId, newChapter, newVerseNum ->
                                viewModel.navigateToPassage(newBookId, newChapter, newVerseNum)
                            },
                            onThemeChanged = { newTheme ->
                                viewModel.updateTheme(newTheme, context)
                            },
                            onFontSizeChanged = viewModel::updateFontSize,
                            onWordsOfChristToggle = viewModel::updateWordsOfChrist,
                            onCleanReaderModeToggle = viewModel::updateCleanReaderMode,
                            onLineSpacingChanged = viewModel::updateLineSpacing,
                            onUseSerifToggle = viewModel::updateUseSerif,
                            onShowVerseNumbersToggle = viewModel::updateShowVerseNumbers,
                            onDropCapToggle = viewModel::updateDropCapEnabled,
                            onTranslationChanged = viewModel::updateTranslation,
                            onSearchWordInBible = { word ->
                                viewModel.requestSearch(word)
                                navController.navigateToTab(Screen.Search.route)
                            },
                            onReturnToTrivia = {
                                viewModel.consumeReturnToTrivia()
                                navController.navigateToTab(Screen.Plans.route)
                            },
                            onOpenSearch = {
                                navController.navigateToTab(Screen.Search.route)
                            },
                            onClearTargetVerse = viewModel::clearTargetVerse,
                            onAddTrailIntersection = viewModel::addTrailIntersection,
                            onSelectTrailStop = viewModel::selectTrailStop,
                            onClearTrail = viewModel::clearTrail,
                            onSaveTrail = viewModel::saveTrail
                        )
                    }

                    composable(Screen.Search.route) {
                        SearchScreen(
                            initialQuery = viewModel.pendingSearchQuery,
                            onConsumeInitialQuery = { viewModel.consumePendingSearchQuery() },
                            onNavigateToVerse = { bookId, chapter, verseNum ->
                                viewModel.navigateToPassage(
                                    bookId = bookId,
                                    chapter = chapter,
                                    verseNumber = verseNum,
                                    clearTrail = true
                                )
                                navController.navigateToTab(Screen.Reader.route)
                            },
                            onOpenThread = { bookId, chapter, verseNum, _ ->
                                viewModel.navigateToPassage(
                                    bookId = bookId,
                                    chapter = chapter,
                                    verseNumber = verseNum,
                                    clearTrail = true,
                                    openThreads = true
                                )
                                navController.navigateToTab(Screen.Reader.route)
                            }
                        )
                    }

                    composable(Screen.Plans.route) {
                        PlansScreen(
                            exploreHubMode = viewModel.exploreHubMode,
                            activeInsightsMode = viewModel.activeInsightsMode,
                            triviaState = viewModel.triviaState,
                            onExploreHubModeChange = { viewModel.exploreHubMode = it },
                            onInsightsModeChange = { viewModel.activeInsightsMode = it },
                            onTriviaStateChange = { viewModel.triviaState = it },
                            onNavigateToVerseFromTrivia = { bookId, chapter, verseNum, qIndex ->
                                viewModel.navigateFromTrivia(bookId, chapter, verseNum, qIndex)
                                navController.navigateToTab(Screen.Reader.route)
                            },
                            onNavigateToPassage = { bookId, chapter, verseNum ->
                                viewModel.navigateToPassage(
                                    bookId = bookId,
                                    chapter = chapter,
                                    verseNumber = verseNum,
                                    clearTrail = true
                                )
                                navController.navigateToTab(Screen.Reader.route)
                            },
                            onOpenThread = { bookId, chapter, verseNum, _ ->
                                viewModel.navigateToPassage(
                                    bookId = bookId,
                                    chapter = chapter,
                                    verseNumber = verseNum,
                                    clearTrail = true
                                )
                                navController.navigateToTab(Screen.Reader.route)
                            }
                        )
                    }

                    composable(Screen.Bookmarks.route) {
                        BookmarksScreen(
                            onNavigateToVerse = { bookId, chapter, verseNum ->
                                viewModel.navigateToPassage(
                                    bookId = bookId,
                                    chapter = chapter,
                                    verseNumber = verseNum,
                                    clearTrail = true
                                )
                                navController.navigateToTab(Screen.Reader.route)
                            },
                            onResumeTrail = { trail ->
                                if (viewModel.resumeTrail(trail)) {
                                    navController.navigateToTab(Screen.Reader.route)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
