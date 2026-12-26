package com.crossthreads.bible.di

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.crossthreads.bible.CrossThreadsApplication
import com.crossthreads.bible.data.repository.AccountSyncRepository
import com.crossthreads.bible.data.repository.AnnotationRepository
import com.crossthreads.bible.data.repository.AudioPreferences
import com.crossthreads.bible.data.repository.BibleDictionaryRepository
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.data.repository.BookmarkRepository
import com.crossthreads.bible.data.repository.CloudSyncRepository
import com.crossthreads.bible.data.repository.ContentPackRepository
import com.crossthreads.bible.data.repository.GuidedPerspectivesRepository
import com.crossthreads.bible.data.repository.JournalRepository
import com.crossthreads.bible.data.repository.MemoryPracticeRepository
import com.crossthreads.bible.data.repository.ReaderPreferences
import com.crossthreads.bible.data.repository.ReadingHistoryRepository
import com.crossthreads.bible.data.repository.ReadingPlanRepository
import com.crossthreads.bible.data.repository.ScriptoriumBillingRepository
import com.crossthreads.bible.data.repository.ScriptureInsightsRepository
import com.crossthreads.bible.data.repository.StudyChronicleRepository
import com.crossthreads.bible.data.repository.StudyLibraryRepository
import com.crossthreads.bible.data.repository.StudyNoteRepository
import com.crossthreads.bible.data.repository.StudyTrailRepository
import com.crossthreads.bible.data.repository.WhereToTurnRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Application-scoped dependency container holding shared singleton repository instances.
 * Avoids repeated JSON asset parsing and SharedPreferences wiring across Compose screens.
 */
class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext

    init {
        BibleRepository.init(appContext)
        StudyLibraryRepository.init(appContext)
    }

    val readerPreferences: ReaderPreferences by lazy { ReaderPreferences(appContext) }
    val audioPreferences: AudioPreferences by lazy { AudioPreferences(appContext) }
    val readingPlanRepository: ReadingPlanRepository by lazy { ReadingPlanRepository(appContext) }
    val studyNoteRepository: StudyNoteRepository by lazy { StudyNoteRepository(appContext) }
    val scriptureInsightsRepository: ScriptureInsightsRepository by lazy { ScriptureInsightsRepository(appContext) }
    val whereToTurnRepository: WhereToTurnRepository by lazy { WhereToTurnRepository(appContext) }
    val bibleDictionaryRepository: BibleDictionaryRepository by lazy { BibleDictionaryRepository(appContext) }
    val bookmarkRepository: BookmarkRepository by lazy { BookmarkRepository(appContext) }
    val annotationRepository: AnnotationRepository by lazy { AnnotationRepository(appContext) }
    val journalRepository: JournalRepository by lazy { JournalRepository(appContext) }
    val memoryPracticeRepository: MemoryPracticeRepository by lazy { MemoryPracticeRepository(appContext) }
    val studyChronicleRepository: StudyChronicleRepository by lazy { StudyChronicleRepository(appContext) }
    val readingHistoryRepository: ReadingHistoryRepository by lazy { ReadingHistoryRepository(appContext) }
    val studyTrailRepository: StudyTrailRepository by lazy { StudyTrailRepository(appContext) }
    val cloudSyncRepository: CloudSyncRepository by lazy { CloudSyncRepository(appContext) }
    val accountSyncRepository: AccountSyncRepository by lazy { AccountSyncRepository(appContext) }
    val billingRepository: ScriptoriumBillingRepository by lazy { ScriptoriumBillingRepository(appContext) }
    val contentPackRepository: ContentPackRepository by lazy { ContentPackRepository(appContext) }
    val guidedPerspectivesRepository: GuidedPerspectivesRepository by lazy {
        GuidedPerspectivesRepository(appContext, studyNoteRepository)
    }

    private val _studyDataVersion = MutableStateFlow(0L)
    val studyDataVersion: StateFlow<Long> = _studyDataVersion.asStateFlow()

    fun notifyStudyDataChanged() {
        _studyDataVersion.value = _studyDataVersion.value + 1L
    }
}

val LocalAppContainer = staticCompositionLocalOf<AppContainer?> { null }

/**
 * Returns the shared [AppContainer] from [LocalAppContainer], falling back to the
 * [CrossThreadsApplication] singleton or a remembered instance in Compose previews.
 */
@Composable
fun rememberAppContainer(): AppContainer {
    val provided = LocalAppContainer.current
    if (provided != null) return provided
    val context = LocalContext.current
    return remember(context) {
        (context.applicationContext as? CrossThreadsApplication)?.container
            ?: AppContainer(context)
    }
}

@Composable
fun ProvideAppContainer(
    container: AppContainer,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalAppContainer provides container, content = content)
}
