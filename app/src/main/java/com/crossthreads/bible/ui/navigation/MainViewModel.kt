package com.crossthreads.bible.ui.navigation

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.crossthreads.bible.CrossThreadsApplication
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.SavedStudyTrail
import com.crossthreads.bible.data.model.TrailStop
import com.crossthreads.bible.data.model.TriviaSessionState
import com.crossthreads.bible.data.repository.BibleTranslation
import com.crossthreads.bible.data.repository.LineSpacingMode
import com.crossthreads.bible.di.AppContainer
import com.crossthreads.bible.ui.reader.AmbientSoundscapeController
import com.crossthreads.bible.ui.reader.BibleAudioController
import com.crossthreads.bible.ui.theme.ThemeMode
import com.crossthreads.bible.widget.VerseOfTheDayWidgetReceiver

/**
 * Activity-scoped ViewModel holding shared reader settings, study trail, hub navigation state,
 * and the lifecycle-managed [BibleAudioController] (replacing deprecated non-config retention).
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    val container: AppContainer =
        (application as? CrossThreadsApplication)?.container ?: AppContainer(application)

    private val readerPrefs = container.readerPreferences
    private val studyTrailRepo = container.studyTrailRepository

    val audioController: BibleAudioController = BibleAudioController(application, container.audioPreferences)
    val soundscapeController: AmbientSoundscapeController = AmbientSoundscapeController(application, container.audioPreferences)

    init {
        audioController.onSleepTimerFinished = {
            soundscapeController.fadeOutAndStop()
        }
    }

    var currentBookId by mutableStateOf(readerPrefs.lastBookId)
        private set
    var currentChapter by mutableIntStateOf(readerPrefs.lastChapter)
        private set
    var targetVerseNumber by mutableStateOf<Int?>(null)
        private set
    var autoOpenBottomSheetVerseNumber by mutableStateOf<Int?>(null)
        private set

    var currentTheme by mutableStateOf(readerPrefs.themeMode)
        private set
    var currentFontSizeSp by mutableFloatStateOf(readerPrefs.fontSizeSp)
        private set
    var wordsOfChristEnabled by mutableStateOf(readerPrefs.wordsOfChristEnabled)
        private set
    var cleanReaderMode by mutableStateOf(readerPrefs.cleanReaderMode)
        private set
    var lineSpacingMode by mutableStateOf(readerPrefs.lineSpacingMode)
        private set
    var useSerifScripture by mutableStateOf(readerPrefs.useSerifScripture)
        private set
    var showVerseNumbers by mutableStateOf(readerPrefs.showVerseNumbers)
        private set
    var dropCapEnabled by mutableStateOf(readerPrefs.dropCapEnabled)
        private set
    var activeTranslation by mutableStateOf(BibleTranslation.fromCode(readerPrefs.activeTranslationCode))
        private set
    var pendingSearchQuery by mutableStateOf<String?>(null)
        private set

    fun requestSearch(query: String) {
        pendingSearchQuery = query
    }

    fun consumePendingSearchQuery(): String? {
        val q = pendingSearchQuery
        pendingSearchQuery = null
        return q
    }

    var studyTrail by mutableStateOf<List<TrailStop>>(emptyList())
        private set

    var exploreHubMode by mutableIntStateOf(0)
    var activeInsightsMode by mutableIntStateOf(0)
    var triviaState by mutableStateOf(TriviaSessionState())
    var returnToTriviaLabel by mutableStateOf<String?>(null)
        private set

    /**
     * Counter bumped whenever a deep link arrives so [MainScreen] can navigate to Reader.
     */
    var deepLinkNavigationEvent by mutableIntStateOf(0)
        private set

    var openDailyScriptoriumEvent by mutableIntStateOf(0)
        private set

    fun consumeDailyScriptoriumEvent() {
        openDailyScriptoriumEvent = 0
    }

    fun applyDeepLink(deepLink: ParsedDeepLink) {
        if (deepLink.openDailyScriptorium) {
            openDailyScriptoriumEvent++
            return
        }
        val bookId = deepLink.bookId ?: return
        val chapter = deepLink.chapter ?: return
        currentBookId = bookId
        currentChapter = chapter
        targetVerseNumber = deepLink.verseNumber
        autoOpenBottomSheetVerseNumber = if (deepLink.openThreads) deepLink.verseNumber else null
        readerPrefs.lastBookId = bookId
        readerPrefs.lastChapter = chapter
        deepLinkNavigationEvent++
    }

    fun navigateToPassage(
        bookId: String,
        chapter: Int,
        verseNumber: Int? = null,
        clearTrail: Boolean = false,
        openThreads: Boolean = false
    ) {
        currentBookId = bookId
        currentChapter = chapter
        targetVerseNumber = verseNumber
        autoOpenBottomSheetVerseNumber = if (openThreads) verseNumber else null
        if (clearTrail) {
            studyTrail = emptyList()
        }
        readerPrefs.lastBookId = bookId
        readerPrefs.lastChapter = chapter
    }

    fun navigateFromTrivia(bookId: String, chapter: Int, verseNumber: Int, questionIndex: Int) {
        returnToTriviaLabel = "Back to Trivia (Q${questionIndex + 1}/5)"
        navigateToPassage(bookId, chapter, verseNumber, clearTrail = true)
    }

    fun consumeReturnToTrivia() {
        returnToTriviaLabel = null
        exploreHubMode = 1
        activeInsightsMode = 1
    }

    fun clearTargetVerse() {
        targetVerseNumber = null
        autoOpenBottomSheetVerseNumber = null
    }

    fun updateTheme(newTheme: ThemeMode, context: Context) {
        currentTheme = newTheme
        readerPrefs.themeMode = newTheme
        VerseOfTheDayWidgetReceiver.updateAllWidgets(context)
    }

    fun updateFontSize(newSize: Float) {
        currentFontSizeSp = newSize
        readerPrefs.fontSizeSp = newSize
    }

    fun updateWordsOfChrist(enabled: Boolean) {
        wordsOfChristEnabled = enabled
        readerPrefs.wordsOfChristEnabled = enabled
    }

    fun updateCleanReaderMode(enabled: Boolean) {
        cleanReaderMode = enabled
        readerPrefs.cleanReaderMode = enabled
    }

    fun updateLineSpacing(mode: LineSpacingMode) {
        lineSpacingMode = mode
        readerPrefs.lineSpacingMode = mode
    }

    fun updateUseSerif(enabled: Boolean) {
        useSerifScripture = enabled
        readerPrefs.useSerifScripture = enabled
    }

    fun updateShowVerseNumbers(enabled: Boolean) {
        showVerseNumbers = enabled
        readerPrefs.showVerseNumbers = enabled
    }

    fun updateDropCapEnabled(enabled: Boolean) {
        dropCapEnabled = enabled
        readerPrefs.dropCapEnabled = enabled
    }

    fun updateTranslation(translation: BibleTranslation) {
        activeTranslation = translation
        readerPrefs.activeTranslationCode = translation.code
    }

    fun addTrailIntersection(
        originVerse: BibleVerse,
        targetBookId: String,
        targetChapter: Int,
        targetVerseNum: Int,
        targetBookName: String
    ) {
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

        if (originStop == destStop) {
            navigateToPassage(targetBookId, targetChapter, targetVerseNum)
            return
        }

        val newTrail = studyTrail.toMutableList()
        if (newTrail.isEmpty()) {
            newTrail.add(originStop)
        }
        if (newTrail.lastOrNull() != destStop) {
            newTrail.add(destStop)
        }
        studyTrail = newTrail
        navigateToPassage(targetBookId, targetChapter, targetVerseNum)
    }

    fun selectTrailStop(index: Int, stop: TrailStop) {
        studyTrail = studyTrail.take(index + 1)
        navigateToPassage(stop.bookId, stop.chapter, stop.verseNumber)
    }

    fun clearTrail() {
        studyTrail = emptyList()
    }

    fun saveTrail(stops: List<TrailStop>) {
        if (stops.isNotEmpty()) {
            studyTrailRepo.createAndSaveTrail("", stops)
            container.notifyStudyDataChanged()
        }
    }

    fun resumeTrail(trail: SavedStudyTrail): Boolean {
        val firstStop = trail.startStop ?: return false
        studyTrail = trail.stops
        navigateToPassage(firstStop.bookId, firstStop.chapter, firstStop.verseNumber)
        return true
    }

    override fun onCleared() {
        super.onCleared()
        audioController.shutdown()
        soundscapeController.shutdown()
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                return MainViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
