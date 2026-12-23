package com.crossthreads.bible.ui.reader

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.crossthreads.bible.data.repository.AudioPreferences
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lifecycle-managed controller streaming procedural ambient soundscapes via [AudioTrack]
 * on a dedicated daemon thread. 100% offline with zero bundled audio files.
 */
class AmbientSoundscapeController(
    private val audioPrefs: AudioPreferences
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sampleRate = 22050
    private val chunkSize = 2048

    var selectedSoundscape by mutableStateOf(AmbientSoundscape.fromId(audioPrefs.ambientSoundscapeId))
        private set

    var isPlaying by mutableStateOf(false)
        private set

    var volume by mutableFloatStateOf(audioPrefs.ambientVolume.coerceIn(0.05f, 1.0f))
        private set

    @Volatile
    private var desiredSoundscape: AmbientSoundscape = selectedSoundscape

    @Volatile
    private var desiredVolume: Float = volume

    @Volatile
    private var targetActive: Boolean = false

    private val threadRunning = AtomicBoolean(false)
    private var workerThread: Thread? = null

    fun selectSoundscape(soundscape: AmbientSoundscape) {
        selectedSoundscape = soundscape
        desiredSoundscape = soundscape
        audioPrefs.ambientSoundscapeId = soundscape.id

        if (soundscape == AmbientSoundscape.OFF) {
            fadeOutAndStop()
        } else {
            targetActive = true
            isPlaying = true
            ensureWorkerStarted()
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
    }

    fun fadeOutAndStop() {
        targetActive = false
        isPlaying = false
    }

    fun shutdown() {
        targetActive = false
        isPlaying = false
        threadRunning.set(false)
        workerThread?.interrupt()
        workerThread = null
    }

    private fun ensureWorkerStarted() {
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
                ensureWorkerStarted()
            }
        }
    }
}
