package com.example.audio

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.alarm.MiqatNotificationHelper

/**
 * Foreground mediaPlayback service that keeps Quran recitation alive in the background
 * and exposes lock-screen / notification shade controls (Previous, Play/Pause, Next, Stop).
 * It delegates playback state mutations to the process-wide [QuranAudioManager] instance.
 */
class QuranPlaybackService : Service() {

    private var mediaSession: MediaSession? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        MiqatNotificationHelper.ensureChannels(this)
        setupMediaSession()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val delegate = activeManager
        when (action) {
            ACTION_TOGGLE_PLAY_PAUSE -> {
                delegate?.togglePlayPause()
                delegate?.audioState?.value?.let { updateNotification(it) }
                return START_NOT_STICKY
            }
            ACTION_NEXT -> {
                delegate?.playNextSurah()
                delegate?.audioState?.value?.let { updateNotification(it) }
                return START_NOT_STICKY
            }
            ACTION_PREV -> {
                delegate?.playPreviousSurah()
                delegate?.audioState?.value?.let { updateNotification(it) }
                return START_NOT_STICKY
            }
            ACTION_STOP -> {
                delegate?.stop(stopService = false)
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val state = delegate?.audioState?.value
        if (state == null || state.surahNumber == null) {
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildMediaNotification(state)
        startForegroundCompat(notification)
        updateMediaSession(state)
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        activeManager?.stop(stopService = false)
        stopForegroundCompat()
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        runCatching {
            mediaSession?.isActive = false
            mediaSession?.release()
        }
        mediaSession = null
        super.onDestroy()
    }

    private fun setupMediaSession() {
        val session = MediaSession(this, "MiqatQuranAudioSession")
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() {
                if (activeManager?.audioState?.value?.isPlaying == false) {
                    activeManager?.togglePlayPause()
                }
            }

            override fun onPause() {
                if (activeManager?.audioState?.value?.isPlaying == true) {
                    activeManager?.togglePlayPause()
                }
            }

            override fun onSkipToNext() {
                activeManager?.playNextSurah()
            }

            override fun onSkipToPrevious() {
                activeManager?.playPreviousSurah()
            }

            override fun onSeekTo(pos: Long) {
                activeManager?.seekTo(pos.toInt())
            }

            override fun onStop() {
                activeManager?.stop(stopService = false)
                stopForegroundCompat()
                stopSelf()
            }
        })
        session.isActive = true
        mediaSession = session
    }

    private fun updateMediaSession(state: QuranAudioState) {
        val session = mediaSession ?: return
        val metadata = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, state.surahNameArabic.ifBlank { "القرآن الكريم" })
            .putString(MediaMetadata.METADATA_KEY_ARTIST, state.reciter.arabicName)
            .putString(
                MediaMetadata.METADATA_KEY_ALBUM,
                if (state.isPlayingOfflineFile) "تلاوة محفوظة بدون إنترنت" else "تلاوة القرآن الكريم"
            )
            .putLong(
                MediaMetadata.METADATA_KEY_DURATION,
                if (state.isUsingOfflineTts) -1L else state.durationMs.toLong().coerceAtLeast(0L)
            )
            .build()
        session.setMetadata(metadata)

        val playbackStateValue = when {
            state.isBuffering -> PlaybackState.STATE_BUFFERING
            state.isPlaying -> PlaybackState.STATE_PLAYING
            state.surahNumber != null -> PlaybackState.STATE_PAUSED
            else -> PlaybackState.STATE_STOPPED
        }
        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SEEK_TO or
            PlaybackState.ACTION_STOP

        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(actions)
                .setState(
                    playbackStateValue,
                    state.positionMs.toLong().coerceAtLeast(0L),
                    state.playbackSpeed
                )
                .build()
        )
    }

    private fun updateNotification(state: QuranAudioState) {
        if (state.surahNumber == null) {
            stopForegroundCompat()
            stopSelf()
            return
        }
        updateMediaSession(state)
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching {
            manager.notify(MiqatNotificationHelper.QURAN_AUDIO_NOTIFICATION_ID, buildMediaNotification(state))
        }
    }

    private fun buildMediaNotification(state: QuranAudioState): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            900,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevPending = serviceActionPendingIntent(ACTION_PREV, 901)
        val togglePending = serviceActionPendingIntent(ACTION_TOGGLE_PLAY_PAUSE, 902)
        val nextPending = serviceActionPendingIntent(ACTION_NEXT, 903)
        val stopPending = serviceActionPendingIntent(ACTION_STOP, 904)

        val sourceLabel = when {
            state.isBuffering -> "جاري التحضير…"
            state.isPlayingOfflineFile -> "بدون إنترنت"
            state.isUsingOfflineTts -> "قراءة محلية"
            else -> "أونلاين"
        }
        val subtitle = "${state.reciter.arabicName} • $sourceLabel"

        val playPauseIcon = if (state.isPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        val playPauseLabel = if (state.isPlaying) "إيقاف مؤقت" else "تشغيل"

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, MiqatNotificationHelper.QURAN_AUDIO_CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val largeIcon = runCatching {
            BitmapFactory.decodeResource(resources, R.mipmap.ic_launcher)
        }.getOrNull()

        builder
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(state.surahNameArabic.ifBlank { "القرآن الكريم" })
            .setContentText(subtitle)
            .setContentIntent(openPending)
            .setOngoing(state.isPlaying || state.isBuffering)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_previous,
                    "السابقة",
                    prevPending
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    playPauseIcon,
                    playPauseLabel,
                    togglePending
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_next,
                    "التالية",
                    nextPending
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "إيقاف",
                    stopPending
                ).build()
            )

        if (largeIcon != null) {
            builder.setLargeIcon(largeIcon)
        }

        val mediaStyle = Notification.MediaStyle()
            .setShowActionsInCompactView(0, 1, 2)
        mediaSession?.sessionToken?.let { token ->
            mediaStyle.setMediaSession(token)
        }
        builder.style = mediaStyle

        return builder.build()
    }

    private fun serviceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, QuranPlaybackService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                MiqatNotificationHelper.QURAN_AUDIO_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(MiqatNotificationHelper.QURAN_AUDIO_NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    companion object {
        const val ACTION_UPDATE = "com.example.audio.QURAN_UPDATE"
        const val ACTION_TOGGLE_PLAY_PAUSE = "com.example.audio.QURAN_TOGGLE"
        const val ACTION_NEXT = "com.example.audio.QURAN_NEXT"
        const val ACTION_PREV = "com.example.audio.QURAN_PREV"
        const val ACTION_STOP = "com.example.audio.QURAN_STOP"

        @Volatile
        private var activeManager: QuranAudioManager? = null

        fun attachManager(manager: QuranAudioManager) {
            activeManager = manager
        }

        fun sync(context: Context, manager: QuranAudioManager) {
            activeManager = manager
            val state = manager.audioState.value
            if (state.surahNumber == null) {
                stopService(context)
                return
            }
            val intent = Intent(context, QuranPlaybackService::class.java).apply {
                action = ACTION_UPDATE
            }
            runCatching {
                if (state.isPlaying || state.isBuffering) {
                    ContextCompat.startForegroundService(context, intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stopService(context: Context) {
            runCatching {
                context.stopService(Intent(context, QuranPlaybackService::class.java))
            }
        }
    }
}
