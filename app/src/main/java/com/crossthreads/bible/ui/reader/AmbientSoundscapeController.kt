package com.crossthreads.bible.ui.reader

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import androidx.annotation.RawRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.crossthreads.bible.R
import com.crossthreads.bible.data.repository.AudioPreferences
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.pow

/**
 * Lifecycle-managed controller playing seamless, loudness-matched HQ stereo Ogg Vorbis loops
 * from `res/raw/` via [MediaPlayer] with silky fade-in, fade-out, and cross-mode switching.
 * Automatically falls back to the procedural [SoundscapeSynthEngine] if a device fails to
 * open/prepare the bundled resource. 100% offline.
 */
class AmbientSoundscapeController(
    context: Context,
    private val audioPrefs: AudioPreferences
) {
    private val appContext: Context = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sampleRate = 22050
    private val chunkSize = 2048

    private val fadeTickMs = 30L
    private val fadeStep = 30f / 450f // ~450 ms fade-in / fade-out envelope

    var selectedSoundscape by mutableStateOf(AmbientSoundscape.fromId(audioPrefs.ambientSoundscapeId))
        private set

    var isPlaying by mutableStateOf(false)
        private set

    var volume by mutableFloatStateOf(audioPrefs.ambientVolume.coerceIn(0.05f, 1.0f))
        private set

    // Primary MediaPlayer state (mutated solely on mainHandler)
    private var activeMediaPlayer: MediaPlayer? = null
    private var activeRawResId: Int? = null
    private var currentFadeGain: Float = 0f
    private var targetFadeGain: Float = 0f
    private var pendingSoundscapeSwitch: AmbientSoundscape? = null
    private var usingSynthFallback: Boolean = false

    // Procedural fallback state
    @Volatile
    private var desiredSoundscape: AmbientSoundscape = selectedSoundscape

    @Volatile
    private var desiredVolume: Float = volume

    @Volatile
    private var targetActive: Boolean = false

    private val threadRunning = AtomicBoolean(false)
    private var workerThread: Thread? = null

    private val fadeRunnable = object : Runnable {
        override fun run() {
            val mp = activeMediaPlayer ?: return

            if (currentFadeGain < targetFadeGain) {
                currentFadeGain = (currentFadeGain + fadeStep).coerceAtMost(targetFadeGain)
            } else if (currentFadeGain > targetFadeGain) {
                currentFadeGain = (currentFadeGain - fadeStep).coerceAtLeast(targetFadeGain)
            }

            applyVolumeToMediaPlayer(mp)

            if (currentFadeGain != targetFadeGain) {
                mainHandler.postDelayed(this, fadeTickMs)
                return
            }

            // Reached fade target
            if (targetFadeGain == 0f) {
                releaseMediaPlayer()
                val next = pendingSoundscapeSwitch
                pendingSoundscapeSwitch = null
                if (next != null && next != AmbientSoundscape.OFF && targetActive) {
                    startMediaPlayerFor(next)
                }
            }
        }
    }

    @RawRes
    private fun rawResFor(soundscape: AmbientSoundscape): Int? = when (soundscape) {
        AmbientSoundscape.SOFT_RAIN -> R.raw.soundscape_soft_rain
        AmbientSoundscape.WARM_HEARTH -> R.raw.soundscape_warm_hearth
        AmbientSoundscape.SCRIPTORIUM_PAD -> R.raw.soundscape_scriptorium_pad
        AmbientSoundscape.QUIET_STREAM -> R.raw.soundscape_quiet_stream
        AmbientSoundscape.OFF -> null
    }

    private fun perceptualVolume(): Float =
        (currentFadeGain * volume.pow(1.35f)).coerceIn(0f, 1f)

    private fun applyVolumeToMediaPlayer(mp: MediaPlayer) {
        val effective = perceptualVolume()
        try {
            mp.setVolume(effective, effective)
        } catch (_: Throwable) {
        }
    }

    fun selectSoundscape(soundscape: AmbientSoundscape) {
        selectedSoundscape = soundscape
        desiredSoundscape = soundscape
        audioPrefs.ambientSoundscapeId = soundscape.id

        if (soundscape == AmbientSoundscape.OFF) {
            fadeOutAndStop()
            return
        }

        targetActive = true
        isPlaying = true

        runOnMain {
            if (usingSynthFallback) {
                ensureSynthWorkerStarted()
                return@runOnMain
            }

            val desiredRawRes = rawResFor(soundscape)
            val currentMp = activeMediaPlayer
            if (currentMp != null) {
                if (activeRawResId == desiredRawRes) {
                    pendingSoundscapeSwitch = null
                    targetFadeGain = 1f
                    scheduleFade()
                } else {
                    pendingSoundscapeSwitch = soundscape
                    targetFadeGain = 0f
                    scheduleFade()
                }
            } else {
                pendingSoundscapeSwitch = null
                startMediaPlayerFor(soundscape)
            }
        }
    }

    fun toggle() {
        if (isPlaying) {
            fadeOutAndStop()
        } else {
            val target = if (selectedSoundscape == AmbientSoundscape.OFF) {
                AmbientSoundscape.SOFT_RAIN
            } else {
                selectedSoundscape
            }
            selectSoundscape(target)
        }
    }

    fun updateVolume(newVolume: Float) {
        val clamped = newVolume.coerceIn(0.05f, 1.0f)
        volume = clamped
        desiredVolume = clamped
        audioPrefs.ambientVolume = clamped

        runOnMain {
            activeMediaPlayer?.let { mp ->
                applyVolumeToMediaPlayer(mp)
            }
        }
    }

    fun fadeOutAndStop() {
        targetActive = false
        isPlaying = false

        runOnMain {
            pendingSoundscapeSwitch = null
            if (activeMediaPlayer != null) {
                targetFadeGain = 0f
                scheduleFade()
            }
        }
    }

    fun shutdown() {
        targetActive = false
        isPlaying = false
        threadRunning.set(false)
        workerThread?.interrupt()
        workerThread = null

        runOnMain {
            pendingSoundscapeSwitch = null
            mainHandler.removeCallbacks(fadeRunnable)
            releaseMediaPlayer()
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun scheduleFade() {
        mainHandler.removeCallbacks(fadeRunnable)
        mainHandler.post(fadeRunnable)
    }

    private fun startMediaPlayerFor(soundscape: AmbientSoundscape) {
        val rawResId = rawResFor(soundscape) ?: return
        releaseMediaPlayer()

        val mp = MediaPlayer()
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            appContext.resources.openRawResourceFd(rawResId).use { afd ->
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            mp.isLooping = true
            mp.setOnErrorListener { _, _, _ ->
                runOnMain {
                    releaseMediaPlayer()
                    fallbackToSynth()
                }
                true
            }
            mp.prepare()
            currentFadeGain = 0f
            targetFadeGain = 1f
            mp.setVolume(0f, 0f)
            mp.start()

            activeMediaPlayer = mp
            activeRawResId = rawResId
            usingSynthFallback = false
            scheduleFade()
        } catch (_: Throwable) {
            try {
                mp.release()
            } catch (_: Throwable) {
            }
            activeMediaPlayer = null
            activeRawResId = null
            fallbackToSynth()
        }
    }

    private fun releaseMediaPlayer() {
        val mp = activeMediaPlayer ?: return
        activeMediaPlayer = null
        activeRawResId = null
        currentFadeGain = 0f
        try {
            if (mp.isPlaying) {
                mp.stop()
            }
        } catch (_: Throwable) {
        }
        try {
            mp.release()
        } catch (_: Throwable) {
        }
    }

    private fun fallbackToSynth() {
        usingSynthFallback = true
        if (targetActive && desiredSoundscape != AmbientSoundscape.OFF) {
            ensureSynthWorkerStarted()
        }
    }

    private fun ensureSynthWorkerStarted() {
        if (threadRunning.compareAndSet(false, true)) {
            val thread = Thread({ runAudioLoop() }, "CrossThreadsSoundscape").apply {
                isDaemon = true
                priority = Thread.NORM_PRIORITY - 1
            }
            workerThread = thread
            thread.start()
        }
    }

    private fun runAudioLoop() {
        var audioTrack: AudioTrack? = null
        val engine = SoundscapeSynthEngine(sampleRate = sampleRate)
        val pcmBuffer = ShortArray(chunkSize)

        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) {
                return
            }
            val bufferSizeBytes = maxOf(minBuf * 2, chunkSize * 2 * 2)

            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(sampleRate)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferSizeBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            if (audioTrack.state != AudioTrack.STATE_INITIALIZED) {
                return
            }

            audioTrack.play()

            var silentChunks = 0
            while (threadRunning.get()) {
                val active = targetActive
                val currentMode = desiredSoundscape
                val vol = desiredVolume

                engine.fillPcm16Buffer(currentMode, pcmBuffer, vol, active)
                val written = audioTrack.write(pcmBuffer, 0, pcmBuffer.size)
                if (written < 0) {
                    break
                }

                if (!active && engine.isSilent) {
                    silentChunks++
                    if (silentChunks >= 2) {
                        break
                    }
                } else {
                    silentChunks = 0
                }
            }
        } catch (_: Throwable) {
            // Gracefully handle restricted audio environments / focus loss
        } finally {
            try {
                audioTrack?.let { track ->
                    if (track.state == AudioTrack.STATE_INITIALIZED) {
                        track.stop()
                    }
                    track.release()
                }
            } catch (_: Throwable) {
            }
            threadRunning.set(false)
            workerThread = null
            if (!targetActive) {
                mainHandler.post { isPlaying = false }
            } else {
                // Edge case: user re-activated during fade-out shutdown
                ensureSynthWorkerStarted()
            }
        }
    }
}
