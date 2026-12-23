package com.crossthreads.bible.data.repository

import android.content.Context
import android.content.SharedPreferences

data class AudioPreferencesSnapshot(
    val selectedVoiceName: String = "",
    val speechRate: Float = 1.0f,
    val pitch: Float = 0.95f,
    val continuousPlayback: Boolean = false,
    val favoriteVoices: Set<String> = emptySet(),
    val ambientSoundscapeId: String = "OFF",
    val ambientVolume: Float = 0.40f,
    val useStudioAudio: Boolean = true
)

class AudioPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "crossthreads_audio_prefs"
        private const val KEY_SELECTED_VOICE = "selected_voice_name"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_PITCH = "pitch"
        private const val KEY_CONTINUOUS_PLAYBACK = "continuous_playback"
        private const val KEY_FAVORITE_VOICES = "favorite_voice_names"
        private const val KEY_AMBIENT_SOUNDSCAPE = "ambient_soundscape_id"
        private const val KEY_AMBIENT_VOLUME = "ambient_volume"
        private const val KEY_USE_STUDIO_AUDIO = "use_studio_audio"
    }

    var selectedVoiceName: String?
        get() = prefs.getString(KEY_SELECTED_VOICE, null)
        set(value) = prefs.edit().putString(KEY_SELECTED_VOICE, value).apply()

    var speechRate: Float
        get() = prefs.getFloat(KEY_SPEECH_RATE, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_SPEECH_RATE, value).apply()

    var pitch: Float
        get() = prefs.getFloat(KEY_PITCH, 0.95f)
        set(value) = prefs.edit().putFloat(KEY_PITCH, value).apply()

    var continuousPlayback: Boolean
        get() = prefs.getBoolean(KEY_CONTINUOUS_PLAYBACK, false)
        set(value) = prefs.edit().putBoolean(KEY_CONTINUOUS_PLAYBACK, value).apply()

    var favoriteVoiceNames: Set<String>
        get() = prefs.getStringSet(KEY_FAVORITE_VOICES, emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_FAVORITE_VOICES, value.toSet()).apply()

    var ambientSoundscapeId: String
        get() = prefs.getString(KEY_AMBIENT_SOUNDSCAPE, "OFF") ?: "OFF"
        set(value) = prefs.edit().putString(KEY_AMBIENT_SOUNDSCAPE, value).apply()

    var ambientVolume: Float
        get() = prefs.getFloat(KEY_AMBIENT_VOLUME, 0.40f).coerceIn(0.05f, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_AMBIENT_VOLUME, value.coerceIn(0.05f, 1.0f)).apply()

    var useStudioAudio: Boolean
        get() = prefs.getBoolean(KEY_USE_STUDIO_AUDIO, true)
        set(value) = prefs.edit().putBoolean(KEY_USE_STUDIO_AUDIO, value).apply()

    fun exportSnapshot(): AudioPreferencesSnapshot {
        return AudioPreferencesSnapshot(
            selectedVoiceName = selectedVoiceName.orEmpty(),
            speechRate = speechRate,
            pitch = pitch,
            continuousPlayback = continuousPlayback,
            favoriteVoices = favoriteVoiceNames,
            ambientSoundscapeId = ambientSoundscapeId,
            ambientVolume = ambientVolume,
            useStudioAudio = useStudioAudio
        )
    }

    fun restoreSnapshot(snapshot: AudioPreferencesSnapshot) {
        val editor = prefs.edit()
        if (snapshot.selectedVoiceName.isNotEmpty()) {
            editor.putString(KEY_SELECTED_VOICE, snapshot.selectedVoiceName)
        }
        editor.putFloat(KEY_SPEECH_RATE, snapshot.speechRate.coerceIn(0.75f, 1.30f))
        editor.putFloat(KEY_PITCH, snapshot.pitch.coerceIn(0.75f, 1.20f))
        editor.putBoolean(KEY_CONTINUOUS_PLAYBACK, snapshot.continuousPlayback)
        editor.putStringSet(KEY_FAVORITE_VOICES, snapshot.favoriteVoices.toSet())
        editor.putString(KEY_AMBIENT_SOUNDSCAPE, snapshot.ambientSoundscapeId)
        editor.putFloat(KEY_AMBIENT_VOLUME, snapshot.ambientVolume.coerceIn(0.05f, 1.0f))
        editor.putBoolean(KEY_USE_STUDIO_AUDIO, snapshot.useStudioAudio)
        editor.apply()
    }
}
