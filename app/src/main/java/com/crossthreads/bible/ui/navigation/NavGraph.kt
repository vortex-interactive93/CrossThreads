package com.crossthreads.bible.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.crossthreads.bible.data.model.TrailStop
import com.crossthreads.bible.data.repository.ReaderPreferences
import com.crossthreads.bible.ui.bookmarks.BookmarksScreen
import com.crossthreads.bible.ui.plans.PlansScreen
import com.crossthreads.bible.ui.reader.BibleAudioController
import com.crossthreads.bible.ui.reader.ReaderScreen
import com.crossthreads.bible.ui.reader.rememberBibleAudioController
import com.crossthreads.bible.ui.search.SearchScreen
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.CrossThreadsTheme

sealed class Screen(val route: String, val title: String) {
    object Reader : Screen("reader", "Reader")
    object Search : Screen("search", "Search")
    object Plans : Screen("plans", "Plans")
    object Bookmarks : Screen("bookmarks", "Bookmarks")
}

@Composable
fun MainScreen(
    audioController: BibleAudioController = rememberBibleAudioController(LocalContext.current),
    initialBookId: String? = null,
    initialChapter: Int? = null,
    initialVerse: Int? = null
) {
    val context = LocalContext.current
    val readerPrefs = remember { ReaderPreferences(context) }
    val navController = rememberNavController()

    var currentBookId by remember { mutableStateOf(initialBookId ?: readerPrefs.lastBookId) }
    var currentChapter by remember { mutableIntStateOf(initialChapter ?: readerPrefs.lastChapter) }
    var targetVerseNumber by remember { mutableStateOf<Int?>(initialVerse) }
    var currentTheme by remember { mutableStateOf(readerPrefs.themeMode) }
    var currentFontSizeSp by remember { mutableFloatStateOf(readerPrefs.fontSizeSp) }
    var wordsOfChristEnabled by remember { mutableStateOf(readerPrefs.wordsOfChristEnabled) }
    var studyTrail by remember { mutableStateOf<List<TrailStop>>(emptyList()) }

    CrossThreadsTheme(
        themeMode = currentTheme,
        fontSizeSp = currentFontSizeSp
    ) {
        Scaffold(
            bottomBar = {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    NavigationBarItem(
                        selected = currentRoute == Screen.Reader.route,
                        onClick = {
                            navController.navigate(Screen.Reader.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = "Reader"
                            )
                        },
                        label = {
                            Text(
                                "Reader",
                                fontWeight = if (currentRoute == Screen.Reader.route) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AntiqueGold,
                            selectedTextColor = AntiqueGold,
                            indicatorColor = AntiqueGold.copy(alpha = 0.15f)
                        )
                    )

                    NavigationBarItem(
                        selected = currentRoute == Screen.Search.route,
                        onClick = {
                            navController.navigate(Screen.Search.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search"
                            )
                        },
                        label = {
                            Text(
                                "Search",
                                fontWeight = if (currentRoute == Screen.Search.route) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AntiqueGold,
                            selectedTextColor = AntiqueGold,
                            indicatorColor = AntiqueGold.copy(alpha = 0.15f)
                        )
                    )

                    NavigationBarItem(
                        selected = currentRoute == Screen.Plans.route,
                        onClick = {
                            navController.navigate(Screen.Plans.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Plans"
                            )
                        },
                        label = {
                            Text(
                                "Plans",
                                fontWeight = if (currentRoute == Screen.Plans.route) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AntiqueGold,
                            selectedTextColor = AntiqueGold,
                            indicatorColor = AntiqueGold.copy(alpha = 0.15f)
                        )
                    )

                    NavigationBarItem(
                        selected = currentRoute == Screen.Bookmarks.route,
                        onClick = {
                            navController.navigate(Screen.Bookmarks.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Bookmark,
                                contentDescription = "Saved"
                            )
                        },
                        label = {
                            Text(
                                "Saved",
                                fontWeight = if (currentRoute == Screen.Bookmarks.route) FontWeight.Bold else FontWeight.Normal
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
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Reader.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(Screen.Reader.route) {
                    ReaderScreen(
                        audioController = audioController,
                        currentBookId = currentBookId,
                        currentChapter = currentChapter,
                        targetVerseNumber = targetVerseNumber,
                        currentTheme = currentTheme,
                        currentFontSizeSp = currentFontSizeSp,
                        wordsOfChristEnabled = wordsOfChristEnabled,
                        studyTrail = studyTrail,
                        onChapterChanged = { newBookId, newChapter, newVerseNum ->
                            currentBookId = newBookId
                            currentChapter = newChapter
                            targetVerseNumber = newVerseNum
                            readerPrefs.lastBookId = newBookId
                            readerPrefs.lastChapter = newChapter
                        },
                        onThemeChanged = { newTheme ->
                            currentTheme = newTheme
                            readerPrefs.themeMode = newTheme
                        },
                        onFontSizeChanged = { newSize ->
                            currentFontSizeSp = newSize
                            readerPrefs.fontSizeSp = newSize
                        },
                        onWordsOfChristToggle = { enabled ->
                            wordsOfChristEnabled = enabled
                            readerPrefs.wordsOfChristEnabled = enabled
                        },
                        onClearTargetVerse = {
                            targetVerseNumber = null
                        },
                        onAddTrailIntersection = { originVerse, targetBookId, targetChapter, targetVerseNum, targetBookName ->
                            val originStop = TrailStop(
                                originVerse.bookId,
                                originVerse.bookName,
                                originVerse.chapter,
                                originVerse.verseNumber
                            )
                            val destStop = TrailStop(
                                targetBookId,
                                targetBookName,
                                targetChapter,
                                targetVerseNum
                            )

                            val newTrail = studyTrail.toMutableList()
                            if (newTrail.isEmpty()) {
                                newTrail.add(originStop)
                            }
                            if (newTrail.lastOrNull() != destStop) {
                                newTrail.add(destStop)
                            }
                            studyTrail = newTrail

                            currentBookId = targetBookId
                            currentChapter = targetChapter
                            targetVerseNumber = targetVerseNum
                            readerPrefs.lastBookId = targetBookId
                            readerPrefs.lastChapter = targetChapter
                        },
                        onSelectTrailStop = { index, stop ->
                            studyTrail = studyTrail.take(index + 1)
                            currentBookId = stop.bookId
                            currentChapter = stop.chapter
                            targetVerseNumber = stop.verseNumber
                            readerPrefs.lastBookId = stop.bookId
                            readerPrefs.lastChapter = stop.chapter
                        },
                        onClearTrail = {
                            studyTrail = emptyList()
                        }
                    )
                }

                composable(Screen.Search.route) {
                    SearchScreen(
                        onNavigateToVerse = { bookId, chapter, verseNum ->
                            currentBookId = bookId
                            currentChapter = chapter
                            targetVerseNumber = verseNum
                            studyTrail = emptyList() // Clear study trail on direct search jump
                            readerPrefs.lastBookId = bookId
                            readerPrefs.lastChapter = chapter
                            navController.navigate(Screen.Reader.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }

                composable(Screen.Plans.route) {
                    PlansScreen(
                        onNavigateToPassage = { bookId, chapter, verseNum ->
                            currentBookId = bookId
                            currentChapter = chapter
                            targetVerseNumber = verseNum
                            studyTrail = emptyList() // Clear study trail on direct plan jump
                            readerPrefs.lastBookId = bookId
                            readerPrefs.lastChapter = chapter
                            navController.navigate(Screen.Reader.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }

                composable(Screen.Bookmarks.route) {
                    BookmarksScreen(
                        onNavigateToVerse = { bookId, chapter, verseNum ->
                            currentBookId = bookId
                            currentChapter = chapter
                            targetVerseNumber = verseNum
                            studyTrail = emptyList() // Clear study trail on direct bookmark jump
                            readerPrefs.lastBookId = bookId
                            readerPrefs.lastChapter = chapter
                            navController.navigate(Screen.Reader.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    }
}
