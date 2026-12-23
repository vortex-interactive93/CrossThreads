package com.crossthreads.bible.ui.reader

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.crossthreads.bible.MainActivity
import com.crossthreads.bible.R

/**
 * Shared callback bridge connecting [BibleAudioController] to [BibleAudioPlaybackService]
 * so lock-screen, notification, car Bluetooth, and earbud media buttons control playback cleanly.
 */
object BibleAudioMediaBridge {
    @Volatile var onPlay: (() -> Unit)? = null
    @Volatile var onPause: (() -> Unit)? = null
    @Volatile var onSkipPrev: (() -> Unit)? = null
    @Volatile var onSkipNext: (() -> Unit)? = null
    @Volatile var onSeekTo: ((Long) -> Unit)? = null
    @Volatile var onStop: (() -> Unit)? = null

    fun syncState(
        context: Context,
        title: String,
        subtitle: String,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        playbackSpeed: Float
    ) {
        val intent = Intent(context.applicationContext, BibleAudioPlaybackService::class.java).apply {
            action = BibleAudioPlaybackService.ACTION_UPDATE
            putExtra(BibleAudioPlaybackService.EXTRA_TITLE, title)
            putExtra(BibleAudioPlaybackService.EXTRA_SUBTITLE, subtitle)
            putExtra(BibleAudioPlaybackService.EXTRA_IS_PLAYING, isPlaying)
            putExtra(BibleAudioPlaybackService.EXTRA_POSITION_MS, positionMs)
            putExtra(BibleAudioPlaybackService.EXTRA_DURATION_MS, durationMs)
            putExtra(BibleAudioPlaybackService.EXTRA_SPEED, playbackSpeed)
        }
        try {
            // App is already active in foreground when playback starts; using startService()
            // lets onStartCommand promote to foreground safely without Android 14+
            // ForegroundServiceDidNotStartInTimeException races when stop() runs rapidly.
            context.applicationContext.startService(intent)
        } catch (e: Exception) {
            Log.w("BibleAudioService", "Unable to sync audio service: ${e.message}")
        }
    }

    fun stopService(context: Context) {
        try {
            context.applicationContext.stopService(
                Intent(context.applicationContext, BibleAudioPlaybackService::class.java)
            )
        } catch (_: Exception) {}
    }
}

/**
 * Foreground MediaSession service enabling lock-screen, Bluetooth, and earbud playback controls
 * while Barry Hays Studio Audio or Offline Read Aloud runs with the screen turned off.
 */
class BibleAudioPlaybackService : Service() {

    companion object {
        const val CHANNEL_ID = "crossthreads_audio_playback"
        const val NOTIFICATION_ID = 4108

        const val ACTION_UPDATE = "com.crossthreads.bible.audio.UPDATE"
        const val ACTION_TOGGLE_PLAY_PAUSE = "com.crossthreads.bible.audio.TOGGLE"
        const val ACTION_PREV = "com.crossthreads.bible.audio.PREV"
        const val ACTION_NEXT = "com.crossthreads.bible.audio.NEXT"
        const val ACTION_STOP_SERVICE = "com.crossthreads.bible.audio.STOP"

        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SUBTITLE = "extra_subtitle"
        const val EXTRA_IS_PLAYING = "extra_is_playing"
        const val EXTRA_POSITION_MS = "extra_position_ms"
        const val EXTRA_DURATION_MS = "extra_duration_ms"
        const val EXTRA_SPEED = "extra_speed"
    }

    private var mediaSession: MediaSession? = null
    private var lastTitle: String = "CrossThreads Audio"
    private var lastSubtitle: String = "Barry Hays · BSB Studio"
    private var lastIsPlaying: Boolean = false
    private var lastPositionMs: Long = 0L
    private var lastDurationMs: Long = 0L
    private var lastSpeed: Float = 1.0f
    private var isForegroundActive: Boolean = false

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
        mediaSession = MediaSession(this, "CrossThreadsAudioSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    BibleAudioMediaBridge.onPlay?.invoke()
                }

                override fun onPause() {
                    BibleAudioMediaBridge.onPause?.invoke()
                }

                override fun onSkipToPrevious() {
                    BibleAudioMediaBridge.onSkipPrev?.invoke()
                }

                override fun onSkipToNext() {
                    BibleAudioMediaBridge.onSkipNext?.invoke()
                }

                override fun onSeekTo(pos: Long) {
                    BibleAudioMediaBridge.onSeekTo?.invoke(pos)
                }

                override fun onStop() {
                    BibleAudioMediaBridge.onStop?.invoke()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_PLAY_PAUSE -> {
                if (lastIsPlaying) {
                    BibleAudioMediaBridge.onPause?.invoke()
                } else {
                    BibleAudioMediaBridge.onPlay?.invoke()
                }
            }

            ACTION_PREV -> BibleAudioMediaBridge.onSkipPrev?.invoke()
            ACTION_NEXT -> BibleAudioMediaBridge.onSkipNext?.invoke()
            ACTION_STOP_SERVICE -> {
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_UPDATE -> {
                lastTitle = intent.getStringExtra(EXTRA_TITLE) ?: lastTitle
                lastSubtitle = intent.getStringExtra(EXTRA_SUBTITLE) ?: lastSubtitle
                lastIsPlaying = intent.getBooleanExtra(EXTRA_IS_PLAYING, false)
                lastPositionMs = intent.getLongExtra(EXTRA_POSITION_MS, 0L)
                lastDurationMs = intent.getLongExtra(EXTRA_DURATION_MS, 0L)
                lastSpeed = intent.getFloatExtra(EXTRA_SPEED, 1.0f)

                updateMediaSessionState()
                val notification = buildNotification()
                val nm = getSystemService(NotificationManager::class.java)
                if (lastIsPlaying) {
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            startForeground(
                                NOTIFICATION_ID,
                                notification,
                                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                            )
                        } else {
                            startForeground(NOTIFICATION_ID, notification)
                        }
                        isForegroundActive = true
                    } catch (e: Exception) {
                        Log.w("BibleAudioService", "startForeground fallback: ${e.message}")
                        nm?.notify(NOTIFICATION_ID, notification)
                    }
                } else {
                    if (isForegroundActive) {
                        try {
                            stopForeground(STOP_FOREGROUND_DETACH)
                        } catch (_: Exception) {}
                        isForegroundActive = false
                    }
                    nm?.notify(NOTIFICATION_ID, notification)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun updateMediaSessionState() {
        val session = mediaSession ?: return
        val metadataBuilder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, lastTitle)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, lastSubtitle)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, "CrossThreads Bible")
        if (lastDurationMs > 0L) {
            metadataBuilder.putLong(MediaMetadata.METADATA_KEY_DURATION, lastDurationMs)
        }
        session.setMetadata(metadataBuilder.build())

        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_STOP or
            (if (lastDurationMs > 0L) PlaybackState.ACTION_SEEK_TO else 0L)

        val stateCode = if (lastIsPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        val playbackState = PlaybackState.Builder()
            .setActions(actions)
            .setState(stateCode, lastPositionMs, if (lastIsPlaying) lastSpeed else 0f)
            .build()
        session.setPlaybackState(playbackState)
    }

    private fun buildNotification(): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevIntent = servicePendingIntent(ACTION_PREV, 1)
        val playPauseIntent = servicePendingIntent(ACTION_TOGGLE_PLAY_PAUSE, 2)
        val nextIntent = servicePendingIntent(ACTION_NEXT, 3)
        val stopIntent = servicePendingIntent(ACTION_STOP_SERVICE, 4)

        val playPauseIcon = if (lastIsPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        val playPauseLabel = if (lastIsPlaying) "Pause" else "Play"

        val mediaStyle = Notification.MediaStyle()
            .setShowActionsInCompactView(0, 1, 2)
        mediaSession?.sessionToken?.let { token ->
            mediaStyle.setMediaSession(token)
        }

        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle(lastTitle)
            .setContentText(lastSubtitle)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(contentIntent)
            .setDeleteIntent(stopIntent)
            .setOngoing(lastIsPlaying)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setStyle(mediaStyle)
            .addAction(Notification.Action.Builder(Icon.createWithResource(this, android.R.drawable.ic_media_previous), "Back", prevIntent).build())
            .addAction(Notification.Action.Builder(Icon.createWithResource(this, playPauseIcon), playPauseLabel, playPauseIntent).build())
            .addAction(Notification.Action.Builder(Icon.createWithResource(this, android.R.drawable.ic_media_next), "Forward", nextIntent).build())
            .build()
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, BibleAudioPlaybackService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureNotificationChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val existing = nm.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Bible Audio Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Lock-screen and Bluetooth controls for CrossThreads Bible audio"
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun stopForegroundCompat() {
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {}
        isForegroundActive = false
        try {
            getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        stopForegroundCompat()
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
