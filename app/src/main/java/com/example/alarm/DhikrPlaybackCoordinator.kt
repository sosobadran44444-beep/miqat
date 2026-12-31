package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import com.example.R
import com.example.audio.AudioCurveStyle
import com.example.audio.AudioEnvelopeController
import com.example.audio.DhikrAudioCatalog
import com.example.data.local.DhikrReminderEntity
import com.example.domain.model.DhikrVoiceProfile
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

object DhikrPlaybackCoordinator {

    fun isSalawatDhikr(title: String, dhikrText: String): Boolean {
        val combined = "$title $dhikrText"
        return combined.contains("صل") &&
            (combined.contains("محمد") || combined.contains("النبي") || combined.contains("ﷺ"))
    }

    suspend fun triggerVoiceReminder(
        context: Context,
        item: DhikrReminderEntity,
        voiceProfile: DhikrVoiceProfile
    ) {
        val isSalawat = isSalawatDhikr(item.title, item.dhikrText)
        val startedFgs = runCatching {
            DhikrVoiceService.speakDhikr(
                context = context,
                dhikrId = item.id,
                title = item.title,
                dhikrText = item.dhikrText,
                isReminder = true,
                voiceProfile = voiceProfile
            )
        }.isSuccess

        if (startedFgs) return

        // Background foreground-service start blocked on Android 12+ (e.g. missing exact alarm or OEM restriction):
        // 1) If the dedicated alarm-stream voice notification channel is audible, SystemUI plays the Salawat voice!
        val fallbackChannel = if (isSalawat) {
            MiqatNotificationHelper.SALAWAT_VOICE_CHANNEL_ID
        } else {
            MiqatNotificationHelper.DHIKR_CHANNEL_ID
        }

        if (MiqatNotificationHelper.isChannelAudible(context, fallbackChannel)) {
            MiqatNotificationHelper.showVoiceFallbackNotification(
                context = context,
                dhikrId = item.id,
                title = item.title,
                dhikrText = item.dhikrText,
                isSalawat = isSalawat
            )
            return
        }

        // 2) If notifications are denied/muted, still post visual notification if allowed and play bundled raw audio inline
        //    under the BroadcastReceiver wake lock on USAGE_ALARM.
        if (MiqatNotificationHelper.hasNotificationPermission(context)) {
            MiqatNotificationHelper.showVoiceFallbackNotification(
                context = context,
                dhikrId = item.id,
                title = item.title,
                dhikrText = item.dhikrText,
                isSalawat = isSalawat
            )
        }

        val rawResId = if (isSalawat) {
            voiceProfile.bundledAudioResId ?: R.raw.dhikr_salawat_primary
        } else {
            DhikrAudioCatalog.resolveBundledRaw(item.title, item.dhikrText)
                ?: DhikrAudioCatalog.fallbackSheikhRecitation()
        }
        playBundledRawInline(context, rawResId, isSalawat = isSalawat)
    }

    private suspend fun playBundledRawInline(
        context: Context,
        rawResId: Int,
        isSalawat: Boolean
    ) = withContext(Dispatchers.Main) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager != null) {
            runCatching {
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
                val curVol = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
                val floor = (maxVol * if (isSalawat) 0.92f else 0.85f).toInt().coerceAtLeast(1)
                if (curVol < floor) {
                    audioManager.setStreamVolume(AudioManager.STREAM_ALARM, floor, 0)
                }
            }
        }

        val done = CompletableDeferred<Unit>()
        var enhancer: LoudnessEnhancer? = null
        var envelopeJob: Job? = null
        val peakGainMb = if (isSalawat) 1350 else 1100
        val player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                val afd = context.resources.openRawResourceFd(rawResId)
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setVolume(AudioEnvelopeController.START_FLOOR_GAIN, AudioEnvelopeController.START_FLOOR_GAIN)
                prepare()
            }
        }.getOrNull() ?: return@withContext

        try {
            enhancer = runCatching {
                LoudnessEnhancer(player.audioSessionId).apply {
                    setTargetGain(0)
                    enabled = true
                }
            }.getOrNull()
            AudioEnvelopeController.applyInitialEnvelope(player, enhancer)
            player.setOnCompletionListener {
                done.complete(Unit)
            }
            player.setOnErrorListener { _, _, _ ->
                done.complete(Unit)
                true
            }
            coroutineScope {
                player.start()
                envelopeJob = AudioEnvelopeController.launchMediaPlayerCurve(
                    scope = this,
                    player = player,
                    style = AudioCurveStyle.DHIKR_SALAWAT,
                    enhancer = enhancer,
                    peakGainMb = peakGainMb
                )
                withTimeoutOrNull(8_000L) {
                    done.await()
                }
                envelopeJob.cancel()
            }
        } finally {
            envelopeJob?.cancel()
            runCatching { enhancer?.release() }
            runCatching { player.stop() }
            runCatching { player.release() }
        }
    }
}
