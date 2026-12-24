package com.crossthreads.bible.ui.reader

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import androidx.compose.runtime.*
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.repository.AudioPreferences
import com.crossthreads.bible.data.repository.BibleTranslation
import com.crossthreads.bible.data.repository.BsbVerseTimingRepository
import com.crossthreads.bible.data.repository.StudioAudioRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

enum class SleepTimerOption(val label: String, val minutes: Int?) {
    OFF("Off", null),
    FIFTEEN_MIN("15m", 15),
    THIRTY_MIN("30m", 30),
    FORTY_FIVE_MIN("45m", 45),
    END_OF_CHAPTER("End of Ch.", null)
}

data class TtsVoiceOption(
    val name: String,
    val label: String,
    val isOffline: Boolean,
    val isHighQuality: Boolean = true,
    val region: String = "OTHER",
    val toneCategory: String = "Standard"
)

fun openSystemTtsSettings(context: Context) {
    try {
        val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        try {
            val fallbackIntent = Intent(Settings.ACTION_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(fallbackIntent)
        } catch (_: Exception) {}
    }
}

class BibleAudioController(
    private val context: Context,
    private val audioPrefs: AudioPreferences = AudioPreferences(context)
) : TextToSpeech.OnInitListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val studioAudioRepo = StudioAudioRepository(context)
    private val verseTimingRepo = BsbVerseTimingRepository(context)
    private val controllerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var studioLoadJob: Job? = null

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var mediaPlayer: MediaPlayer? = null

    var isPlaying by mutableStateOf(false)
        private set

    var isPaused by mutableStateOf(false)
        private set

    var isRecordedAudio by mutableStateOf(false)
        private set

    var isBuffering by mutableStateOf(false)
        private set

    var useStudioAudio by mutableStateOf(audioPrefs.useStudioAudio)
        private set

    var currentPositionMs by mutableIntStateOf(0)
        private set

    var durationMs by mutableIntStateOf(0)
        private set

    var narratorLabel by mutableStateOf(StudioAudioRepository.NARRATOR_LABEL_OFFLINE_TTS)
        private set

    var activeVerseNumber by mutableStateOf<Int?>(null)
        private set

    var speechRate by mutableFloatStateOf(audioPrefs.speechRate)
        private set

    var pitch by mutableFloatStateOf(audioPrefs.pitch)
        private set

    var continuousPlayback by mutableStateOf(audioPrefs.continuousPlayback)
        private set

    var sleepTimerOption by mutableStateOf(SleepTimerOption.OFF)
        private set

    var sleepTimerRemainingSeconds by mutableStateOf<Int?>(null)
        private set

    var availableVoices by mutableStateOf<List<TtsVoiceOption>>(emptyList())
        private set

    var selectedVoiceName by mutableStateOf<String?>(audioPrefs.selectedVoiceName)
        private set

    var favoriteVoiceNames by mutableStateOf<Set<String>>(audioPrefs.favoriteVoiceNames)
        private set

    var onRequestNextChapter: (() -> Unit)? = null
    var onSleepTimerFinished: (() -> Unit)? = null

    private var currentVerses: List<BibleVerse> = emptyList()
    private var studioVerseTimeline: List<VerseTimeRange> = emptyList()
    private var currentIndex: Int = 0
    private var currentBookLabel: String = ""
    private var currentChapterNum: Int = 1
    private var isTtsInitialized = false

    private val timerRunnable = object : Runnable {
        override fun run() {
            if (isPlaying && !isPaused) {
                val rem = sleepTimerRemainingSeconds
                if (rem != null) {
                    if (rem <= 1) {
                        sleepTimerRemainingSeconds = 0
                        stop()
                        setSleepTimer(SleepTimerOption.OFF)
                        onSleepTimerFinished?.invoke()
                        return
                    } else {
                        sleepTimerRemainingSeconds = rem - 1
                    }
                }
            }
            mainHandler.postDelayed(this, 1000L)
        }
    }

    private val progressRunnable = object : Runnable {
        override fun run() {
            if (isRecordedAudio && isPlaying && !isPaused) {
                val mp = mediaPlayer
                if (mp != null) {
                    try {
                        val pos = mp.currentPosition
                        val dur = mp.duration
                        if (pos >= 0) currentPositionMs = pos
                        if (dur > 0) {
                            durationMs = dur
                            if (studioVerseTimeline.isEmpty() && currentVerses.isNotEmpty()) {
                                studioVerseTimeline = StudioVerseTimingEstimator.estimateTimeline(
                                    bookName = currentBookLabel,
                                    chapter = currentChapterNum,
                                    verses = currentVerses,
                                    totalDurationMs = dur
                                )
                            }
                        }
                        if (pos >= 0 && studioVerseTimeline.isNotEmpty()) {
                            val estimatedVerse = StudioVerseTimingEstimator.findActiveVerseNumber(
                                timeline = studioVerseTimeline,
                                positionMs = pos
                            )
                            if (estimatedVerse != activeVerseNumber) {
                                activeVerseNumber = estimatedVerse
                            }
                        }
                    } catch (_: Exception) {}
                }
            }
            mainHandler.postDelayed(this, 250L)
        }
    }

    init {
        setupTtsProgressListener()
        BibleAudioMediaBridge.onPlay = { mainHandler.post { resume() } }
        BibleAudioMediaBridge.onPause = { mainHandler.post { pause() } }
        BibleAudioMediaBridge.onSkipPrev = { mainHandler.post { skipPrevious() } }
        BibleAudioMediaBridge.onSkipNext = { mainHandler.post { skipNext() } }
        BibleAudioMediaBridge.onSeekTo = { posMs -> mainHandler.post { seekTo(posMs.toInt()) } }
        BibleAudioMediaBridge.onStop = { mainHandler.post { stop() } }
        mainHandler.postDelayed(timerRunnable, 1000L)
        mainHandler.postDelayed(progressRunnable, 250L)
    }

    private fun syncMediaSessionNotification() {
        if (!isPlaying && !isPaused) return
        val title = if (currentBookLabel.isNotBlank()) {
            "$currentBookLabel $currentChapterNum"
        } else {
            "CrossThreads Audio"
        }
        BibleAudioMediaBridge.syncState(
            context = context,
            title = title,
            subtitle = narratorLabel,
            isPlaying = isPlaying,
            positionMs = currentPositionMs.toLong(),
            durationMs = durationMs.toLong(),
            playbackSpeed = speechRate
        )
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.getDefault())
            }
            tts?.setPitch(pitch)
            isTtsInitialized = true
            loadAndApplyVoices()
        }
    }

    private fun loadAndApplyVoices() {
        val ttsInstance = tts ?: return
        try {
            val allVoices = ttsInstance.voices ?: emptySet()
            val englishCandidateVoices = allVoices.filter { voice ->
                val loc = voice.locale
                loc != null && (loc.language.equals("en", ignoreCase = true) || loc == Locale.US || loc == Locale.ENGLISH)
            }.sortedWith(
                compareBy<Voice> { it.isNetworkConnectionRequired }
                    .thenByDescending { it.quality }
                    .thenBy { it.latency }
                    .thenBy { it.name }
            )

            for (v in englishCandidateVoices) {
                Log.d(
                    "CrossThreadsTTS",
                    "Voice: name=${v.name}, locale=${v.locale}, quality=${v.quality}, latency=${v.latency}, networkRequired=${v.isNetworkConnectionRequired}"
                )
            }

            val friendlyNames = listOf("Warm Narrator", "Classic Studio", "Calm Storyteller", "Clear Reader", "Gentle Guide", "Deep Baritone")
            val regionCounters = mutableMapOf<String, Int>()

            val voiceOptions = englishCandidateVoices.map { v ->
                val isOffline = !v.isNetworkConnectionRequired
                val country = v.locale?.country?.uppercase(Locale.US) ?: ""
                val regionCategory = when (country) {
                    "US", "USA" -> "US"
                    "GB", "UK" -> "UK"
                    "AU" -> "Australian"
                    "IN" -> "Indian"
                    else -> "Other"
                }

                val count = (regionCounters[regionCategory] ?: 0) + 1
                regionCounters[regionCategory] = count

                val friendlySlot = friendlyNames[(count - 1) % friendlyNames.size]
                val suffix = if (count > friendlyNames.size) " ${(count - 1) / friendlyNames.size + 1}" else ""
                val label = "$regionCategory · $friendlySlot$suffix"

                val lowerName = v.name.lowercase(Locale.US)
                val toneCategory = when {
                    lowerName.contains("male") || lowerName.contains("lower") || lowerName.contains("deep") || lowerName.contains("low") -> "Deeper / Lower"
                    lowerName.contains("female") || lowerName.contains("higher") || lowerName.contains("bright") || lowerName.contains("high") -> "Brighter / Higher"
                    else -> "Standard"
                }

                TtsVoiceOption(
                    name = v.name,
                    label = label,
                    isOffline = isOffline,
                    isHighQuality = v.quality >= Voice.QUALITY_HIGH,
                    region = regionCategory,
                    toneCategory = toneCategory
                )
            }

            availableVoices = voiceOptions

            val savedName = selectedVoiceName
            if (!savedName.isNullOrEmpty()) {
                val match = englishCandidateVoices.firstOrNull { it.name == savedName }
                if (match != null) {
                    ttsInstance.voice = match
                }
            }
        } catch (e: Exception) {
            Log.e("CrossThreadsTTS", "Failed to load TTS voices", e)
        }
    }

    fun updateContinuousPlayback(enabled: Boolean) {
        continuousPlayback = enabled
        audioPrefs.continuousPlayback = enabled
    }

    fun updateUseStudioAudio(enabled: Boolean) {
        useStudioAudio = enabled
        audioPrefs.useStudioAudio = enabled
    }

    fun getCachedChapterCount(): Int = studioAudioRepo.getCachedChapterCount()

    fun getCacheSizeBytes(): Long = studioAudioRepo.getCacheSizeBytes()

    fun isChapterCached(bookId: String, chapter: Int): Boolean =
        studioAudioRepo.isChapterCached(bookId, chapter)

    suspend fun downloadBookOffline(
        bookId: String,
        chapterCount: Int,
        onProgress: (completed: Int, total: Int) -> Unit
    ): Int = studioAudioRepo.downloadBookOffline(bookId, chapterCount, onProgress)

    fun clearStudioAudioCache() {
        studioAudioRepo.clearCache()
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepTimerOption = option
        if (option.minutes != null) {
            sleepTimerRemainingSeconds = option.minutes * 60
        } else {
            sleepTimerRemainingSeconds = null
        }
    }

    fun formatRemainingTime(seconds: Int): String {
        val m = seconds / 60
        val s = seconds % 60
        return String.format(Locale.US, "%d:%02d", m, s)
    }

    fun isFavoriteVoice(voiceName: String): Boolean {
        return favoriteVoiceNames.contains(voiceName)
    }

    fun toggleFavoriteVoice(voiceName: String) {
        val current = favoriteVoiceNames.toMutableSet()
        if (current.contains(voiceName)) {
            current.remove(voiceName)
        } else {
            current.add(voiceName)
        }
        favoriteVoiceNames = current
        audioPrefs.favoriteVoiceNames = current
    }

    fun selectVoice(voiceName: String) {
        selectedVoiceName = voiceName
        audioPrefs.selectedVoiceName = voiceName

        val ttsInstance = tts ?: return
        try {
            val matchingVoice = ttsInstance.voices?.firstOrNull { it.name == voiceName }
            if (matchingVoice != null) {
                ttsInstance.voice = matchingVoice
                if (isPlaying && !isPaused && !isRecordedAudio && currentVerses.isNotEmpty()) {
                    speakCurrentIndex()
                } else if (!isPlaying && !isPaused) {
                    previewVoice(voiceName)
                }
            }
        } catch (e: Exception) {
            Log.e("CrossThreadsTTS", "Failed to set voice $voiceName", e)
        }
    }

    fun previewVoice(
        voiceName: String = selectedVoiceName ?: "",
        sampleText: String = "In the beginning was the Word, and the Word was with God, and the Word was God."
    ) {
        val ttsInstance = tts ?: return
        if (!isTtsInitialized) return

        try {
            if (voiceName.isNotEmpty()) {
                val matchingVoice = ttsInstance.voices?.firstOrNull { it.name == voiceName }
                if (matchingVoice != null) {
                    ttsInstance.voice = matchingVoice
                }
            }
            ttsInstance.setPitch(pitch)
            ttsInstance.setSpeechRate(speechRate)
            ttsInstance.speak(sampleText, TextToSpeech.QUEUE_FLUSH, null, "voice_preview")
        } catch (e: Exception) {
            Log.e("CrossThreadsTTS", "Failed to preview voice $voiceName", e)
        }
    }

    fun updatePitch(value: Float) {
        val clamped = value.coerceIn(0.75f, 1.20f)
        pitch = clamped
        audioPrefs.pitch = clamped
        tts?.setPitch(clamped)
        if (isPlaying && !isPaused && !isRecordedAudio && currentVerses.isNotEmpty()) {
            speakCurrentIndex()
        }
    }

    fun resetAudioDefaults() {
        speechRate = 1.0f
        audioPrefs.speechRate = 1.0f
        updatePitch(0.95f)
        setSleepTimer(SleepTimerOption.OFF)
        updateContinuousPlayback(false)
        if (isPlaying && !isPaused && !isRecordedAudio && currentVerses.isNotEmpty()) {
            speakCurrentIndex()
        }
    }

    private fun handleChapterCompletion() {
        if (sleepTimerOption == SleepTimerOption.END_OF_CHAPTER) {
            stop()
            setSleepTimer(SleepTimerOption.OFF)
            onSleepTimerFinished?.invoke()
        } else if (continuousPlayback && onRequestNextChapter != null) {
            mainHandler.post {
                onRequestNextChapter?.invoke()
            }
        } else {
            stop()
        }
    }

    private fun setupTtsProgressListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId == "voice_preview") return
                mainHandler.post {
                    if (!isPaused && !isRecordedAudio) {
                        isPlaying = true
                    }
                }
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId == "voice_preview") return
                mainHandler.postDelayed({
                    if (isPlaying && !isPaused && !isRecordedAudio) {
                        if (currentIndex + 1 in currentVerses.indices) {
                            currentIndex++
                            speakCurrentIndex()
                        } else {
                            handleChapterCompletion()
                        }
                    }
                }, 200L)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId == "voice_preview") return
                mainHandler.postDelayed({
                    if (isPlaying && !isPaused && !isRecordedAudio && currentIndex + 1 in currentVerses.indices) {
                        currentIndex++
                        speakCurrentIndex()
                    } else {
                        handleChapterCompletion()
                    }
                }, 200L)
            }
        })
    }

    fun hasPreRecordedAudio(bookId: String, chapter: Int): Boolean {
        val assetPath = "audio/${bookId.lowercase()}_$chapter.mp3"
        return try {
            val afd = context.assets.openFd(assetPath)
            afd.close()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun playChapter(
        bookId: String,
        chapter: Int,
        verses: List<BibleVerse>,
        startVerseIndex: Int = 0,
        forceTts: Boolean = false,
        translation: BibleTranslation = BibleTranslation.BSB,
        bookName: String = bookId
    ) {
        stop()

        if (verses.isEmpty()) return
        currentVerses = verses
        currentIndex = startVerseIndex.coerceIn(0, verses.size - 1)
        currentBookLabel = bookName.ifBlank { bookId }
        currentChapterNum = chapter

        if (!forceTts && translation == BibleTranslation.BSB && useStudioAudio) {
            playStudioChapter(bookId, chapter, startVerseIndex)
        } else if (!forceTts && startVerseIndex == 0 && hasPreRecordedAudio(bookId, chapter)) {
            playPreRecordedAudio(bookId, chapter)
        } else {
            isRecordedAudio = false
            isBuffering = false
            narratorLabel = StudioAudioRepository.NARRATOR_LABEL_OFFLINE_TTS
            isPlaying = true
            isPaused = false
            speakCurrentIndex()
        }
    }

    private fun playStudioChapter(bookId: String, chapter: Int, startVerseIndex: Int = 0) {
        studioVerseTimeline = emptyList()
        isRecordedAudio = true
        isBuffering = true
        isPlaying = false
        isPaused = false
        currentPositionMs = 0
        durationMs = 0
        activeVerseNumber = null
        narratorLabel = StudioAudioRepository.NARRATOR_LABEL_STUDIO

        studioLoadJob = controllerScope.launch {
            val cachedFile = studioAudioRepo.getOrDownloadChapter(bookId, chapter)
            if (!isActive) return@launch

            if (cachedFile == null) {
                fallbackToOfflineTts()
                return@launch
            }

            try {
                releaseMediaPlayer()
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setDataSource(cachedFile.absolutePath)
                    setOnCompletionListener {
                        mainHandler.post { handleChapterCompletion() }
                    }
                    setOnErrorListener { _, _, _ ->
                        mainHandler.post { fallbackToOfflineTts() }
                        true
                    }
                    prepare()
                }
                val dur = mp.duration.coerceAtLeast(0)
                val exactTimeline = withContext(Dispatchers.IO) {
                    verseTimingRepo.getExactTimeline(
                        bookId = bookId,
                        chapter = chapter,
                        verses = currentVerses,
                        totalDurationMs = dur
                    )
                }
                if (!isActive) {
                    try { mp.release() } catch (_: Exception) {}
                    return@launch
                }
                studioVerseTimeline = exactTimeline ?: StudioVerseTimingEstimator.estimateTimeline(
                    bookName = currentBookLabel,
                    chapter = currentChapterNum,
                    verses = currentVerses,
                    totalDurationMs = dur
                )
                val initialSeekMs = if (startVerseIndex > 0) {
                    StudioVerseTimingEstimator.findVerseStartMs(studioVerseTimeline, startVerseIndex) ?: 0
                } else {
                    0
                }
                if (initialSeekMs > 0) {
                    mp.seekTo(initialSeekMs)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    try {
                        val params = mp.playbackParams
                        params.speed = speechRate
                        mp.playbackParams = params
                    } catch (_: Exception) {}
                }
                mp.start()
                mediaPlayer = mp
                durationMs = dur
                currentPositionMs = initialSeekMs
                isBuffering = false
                isRecordedAudio = true
                isPlaying = true
                isPaused = false
                narratorLabel = StudioAudioRepository.NARRATOR_LABEL_STUDIO
                activeVerseNumber = StudioVerseTimingEstimator.findActiveVerseNumber(
                    timeline = studioVerseTimeline,
                    positionMs = initialSeekMs
                ) ?: currentVerses.getOrNull(startVerseIndex)?.verseNumber
                syncMediaSessionNotification()
            } catch (e: Exception) {
                Log.w("CrossThreadsAudio", "Studio playback failed for $bookId $chapter: ${e.message}")
                fallbackToOfflineTts()
            }
        }
    }

    private fun fallbackToOfflineTts() {
        releaseMediaPlayer()
        isBuffering = false
        isRecordedAudio = false
        currentPositionMs = 0
        durationMs = 0
        narratorLabel = StudioAudioRepository.NARRATOR_LABEL_OFFLINE_TTS
        if (currentVerses.isNotEmpty()) {
            isPlaying = true
            isPaused = false
            speakCurrentIndex()
        } else {
            isPlaying = false
            isPaused = false
        }
    }

    private fun playPreRecordedAudio(bookId: String, chapter: Int) {
        val assetPath = "audio/${bookId.lowercase()}_$chapter.mp3"
        try {
            releaseMediaPlayer()
            val afd = context.assets.openFd(assetPath)
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()

            mp.setOnCompletionListener {
                mainHandler.post { handleChapterCompletion() }
            }

            mp.prepare()
            val dur = mp.duration.coerceAtLeast(0)
            studioVerseTimeline = verseTimingRepo.getExactTimeline(
                bookId = bookId,
                chapter = chapter,
                verses = currentVerses,
                totalDurationMs = dur
            ) ?: StudioVerseTimingEstimator.estimateTimeline(
                bookName = currentBookLabel,
                chapter = currentChapterNum,
                verses = currentVerses,
                totalDurationMs = dur
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                try {
                    val params = mp.playbackParams
                    params.speed = speechRate
                    mp.playbackParams = params
                } catch (_: Exception) {}
            }

            mp.start()
            mediaPlayer = mp
            durationMs = dur
            currentPositionMs = 0
            isBuffering = false
            isRecordedAudio = true
            isPlaying = true
            isPaused = false
            narratorLabel = StudioAudioRepository.NARRATOR_LABEL_STUDIO
            activeVerseNumber = StudioVerseTimingEstimator.findActiveVerseNumber(studioVerseTimeline, 0)
                ?: currentVerses.firstOrNull()?.verseNumber
        } catch (e: Exception) {
            fallbackToOfflineTts()
        }
    }

    private fun speakCurrentIndex() {
        if (!isTtsInitialized || currentIndex !in currentVerses.indices) return
        val verse = currentVerses[currentIndex]
        activeVerseNumber = verse.verseNumber
        isPlaying = true
        isPaused = false

        tts?.setPitch(pitch)
        tts?.setSpeechRate(speechRate)
        val cleanText = verse.plainText
        val utteranceId = "verse_${verse.verseNumber}"
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        syncMediaSessionNotification()
    }

    fun pause() {
        if (isPlaying) {
            if (isRecordedAudio) {
                try {
                    mediaPlayer?.pause()
                } catch (_: Exception) {}
            } else {
                tts?.stop()
            }
            isPaused = true
            isPlaying = false
            syncMediaSessionNotification()
        }
    }

    fun resume() {
        if (isPaused) {
            if (isRecordedAudio) {
                try {
                    val mp = mediaPlayer
                    if (mp != null) {
                        mp.start()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            try {
                                val params = mp.playbackParams
                                params.speed = speechRate
                                mp.playbackParams = params
                            } catch (_: Exception) {}
                        }
                        isPlaying = true
                        isPaused = false
                        syncMediaSessionNotification()
                    } else {
                        stop()
                    }
                } catch (e: Exception) {
                    stop()
                }
            } else if (currentVerses.isNotEmpty()) {
                isPlaying = true
                isPaused = false
                speakCurrentIndex()
            }
        }
    }

    fun stop() {
        studioLoadJob?.cancel()
        studioLoadJob = null
        releaseMediaPlayer()
        if (tts != null) {
            try {
                tts?.stop()
            } catch (_: Exception) {}
        }
        isPlaying = false
        isPaused = false
        isRecordedAudio = false
        isBuffering = false
        currentPositionMs = 0
        durationMs = 0
        activeVerseNumber = null
        currentVerses = emptyList()
        studioVerseTimeline = emptyList()
        currentIndex = 0
        BibleAudioMediaBridge.stopService(context)
    }

    fun seekTo(positionMs: Int) {
        if (!isRecordedAudio) return
        val mp = mediaPlayer ?: return
        val maxMs = if (durationMs > 0) durationMs else try { mp.duration } catch (_: Exception) { 0 }
        val clamped = positionMs.coerceIn(0, maxMs.coerceAtLeast(0))
        try {
            mp.seekTo(clamped)
            currentPositionMs = clamped
            StudioVerseTimingEstimator.findActiveVerseNumber(studioVerseTimeline, clamped)?.let {
                activeVerseNumber = it
            }
            syncMediaSessionNotification()
        } catch (_: Exception) {}
    }

    fun skipNext() {
        if (isRecordedAudio) {
            if (durationMs > 0) {
                seekTo(currentPositionMs + 15_000)
            }
        } else if (currentVerses.isNotEmpty() && currentIndex + 1 in currentVerses.indices) {
            currentIndex++
            speakCurrentIndex()
        }
    }

    fun skipPrevious() {
        if (isRecordedAudio) {
            if (durationMs > 0) {
                seekTo(currentPositionMs - 15_000)
            }
        } else if (currentVerses.isNotEmpty() && currentIndex - 1 in currentVerses.indices) {
            currentIndex--
            speakCurrentIndex()
        }
    }

    fun cycleSpeed() {
        val nextRate = when (speechRate) {
            0.85f -> 1.0f
            1.0f -> 1.15f
            1.25f -> 0.85f
            else -> 0.85f
        }
        setSpeed(nextRate)
    }

    fun setSpeed(rate: Float) {
        val clamped = rate.coerceIn(0.75f, 1.30f)
        speechRate = clamped
        audioPrefs.speechRate = clamped
        if (isRecordedAudio) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && mediaPlayer?.isPlaying == true) {
                try {
                    val params = mediaPlayer!!.playbackParams
                    params.speed = speechRate
                    mediaPlayer!!.playbackParams = params
                } catch (_: Exception) {}
            }
        } else if (isPlaying && !isPaused && currentVerses.isNotEmpty()) {
            speakCurrentIndex()
        }
    }

    private fun releaseMediaPlayer() {
        mediaPlayer?.let { mp ->
            try {
                if (mp.isPlaying) {
                    mp.stop()
                }
                mp.release()
            } catch (_: Exception) {}
        }
        mediaPlayer = null
    }

    fun shutdown() {
        mainHandler.removeCallbacksAndMessages(null)
        controllerScope.cancel()
        stop()
        tts?.shutdown()
        tts = null
    }
}

@Composable
fun rememberBibleAudioController(context: Context): BibleAudioController {
    val controller = remember(context) { BibleAudioController(context) }
    DisposableEffect(controller) {
        onDispose {
            controller.shutdown()
        }
    }
    return controller
}
