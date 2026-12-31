package com.example.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.AdhanAudioManager
import com.example.audio.AudioCurveStyle
import com.example.audio.AudioEnvelopeController
import com.example.domain.model.AdhanVoice
import com.example.util.NetworkUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

class AdhanPlaybackService : Service(), TextToSpeech.OnInitListener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsFailed = false
    private var waitingForTtsSpeak = false
    private var audioFocusRequest: AudioFocusRequest? = null
    private var safetyTimeoutJob: Job? = null
    private var envelopeJob: Job? = null
    private var pendingSynthesizedFile: File? = null

    private var pendingPrayerName: String = "الصلاة"
    private var pendingIsFajr: Boolean = false
    private var pendingVoice: AdhanVoice = AdhanVoice.MAKKAH_HARAM
    private var pendingUseDedicatedFajr: Boolean = true
    private var isManualTestPlayback: Boolean = false
    private var customSpokenText: String? = null
    private var detachNotificationOnFinish: Boolean = false
    private var activeUtteranceToken: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopPlaybackAndService(detachNotification = false)
            return START_NOT_STICKY
        }

        val action = intent?.action ?: ACTION_PLAY_ADHAN
        val prayerName = intent?.getStringExtra(EXTRA_PRAYER_NAME) ?: "الظهر"
        val prayerTime = intent?.getStringExtra(EXTRA_PRAYER_TIME) ?: ""
        val respectSilent = intent?.getBooleanExtra(EXTRA_RESPECT_SILENT_MODE, false) ?: false
        val isManualTest = intent?.getBooleanExtra(EXTRA_IS_MANUAL_TEST, false) ?: false

        pendingPrayerName = prayerName
        isManualTestPlayback = isManualTest

        if (action == ACTION_SPEAK_ALERT) {
            val alertNotifId = intent?.getIntExtra(
                EXTRA_NOTIFICATION_ID,
                MiqatNotificationHelper.ADHAN_NOTIFICATION_ID
            ) ?: MiqatNotificationHelper.ADHAN_NOTIFICATION_ID
            val alertTitle = intent?.getStringExtra(EXTRA_ALERT_TITLE) ?: "تنبيه الصلاة"
            val alertBody = intent?.getStringExtra(EXTRA_ALERT_BODY)
                ?: "حان الآن موعد صلاة $prayerName، بعد إذنك سيب اللي في إيدك وقوم صلّي"
            val spokenText = intent?.getStringExtra(EXTRA_SPOKEN_TEXT) ?: alertBody

            customSpokenText = spokenText
            pendingIsFajr = false
            detachNotificationOnFinish = true

            val notification = MiqatNotificationHelper.buildVoiceAlertNotification(
                context = this,
                notificationId = alertNotifId,
                title = alertTitle,
                body = alertBody,
                withStopAction = true
            )
            startForegroundCompat(alertNotifId, notification)

            if (!isManualTest && respectSilent && MiqatNotificationHelper.isDeviceSilentOrVibrate(this)) {
                stopPlaybackAndService(detachNotification = true)
                return START_NOT_STICKY
            }

            playQuickIntroThenSpeak(label = alertTitle)
            return START_NOT_STICKY
        }

        val voice = AdhanVoice.fromName(intent?.getStringExtra(EXTRA_ADHAN_VOICE))
        val isFajr = intent?.getBooleanExtra(EXTRA_IS_FAJR, false) ?: false
        val useDedicatedFajr = intent?.getBooleanExtra(EXTRA_USE_DEDICATED_FAJR, true) ?: true
        val offlineOnly = intent?.getBooleanExtra(EXTRA_OFFLINE_ONLY, false) ?: false

        pendingIsFajr = isFajr
        pendingVoice = voice
        pendingUseDedicatedFajr = useDedicatedFajr
        customSpokenText = null
        detachNotificationOnFinish = !isManualTest

        val notification = MiqatNotificationHelper.buildAdhanNotification(
            context = this,
            prayerName = prayerName,
            prayerTime = prayerTime,
            withStopAction = true,
            voiceLabel = voice.arabicName
        )
        startForegroundCompat(MiqatNotificationHelper.ADHAN_NOTIFICATION_ID, notification)

        if (!isManualTest && respectSilent && MiqatNotificationHelper.isDeviceSilentOrVibrate(this)) {
            MiqatNotificationHelper.showPrayerNotificationOnly(
                context = this,
                prayerName = prayerName,
                prayerTime = prayerTime,
                respectSilentMode = true,
                useToneChannel = false
            )
            stopPlaybackAndService(detachNotification = false)
            return START_NOT_STICKY
        }

        startAdhanPlayback(
            voice = voice,
            preferFajr = isFajr && useDedicatedFajr,
            offlineOnly = offlineOnly
        )
        return START_NOT_STICKY
    }

    private fun startForegroundCompat(notificationId: Int, notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                notificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(notificationId, notification)
        }
    }

    private fun startAdhanPlayback(
        voice: AdhanVoice,
        preferFajr: Boolean,
        offlineOnly: Boolean
    ) {
        releaseMediaPlayerOnly()
        ensureAlarmVolumeAudible()
        requestAudioFocus()
        _isPlaying.value = true
        _activeVoiceName.value = voice.arabicName
        activeUtteranceToken++
        scheduleSafetyTimeout(activeUtteranceToken, timeoutMs = 300_000L)

        if (voice.usesPhoneAlarmRingtone) {
            playPhoneAlarmRingtone()
            return
        }

        if (!voice.isBundledOfflineOnly) {
            val offlineFile = AdhanAudioManager.getOfflineFile(this, voice, preferFajr)
            if (offlineFile != null) {
                playLocalMp3(offlineFile)
                return
            }

            if (!offlineOnly && NetworkUtils.hasInternetConnection(this)) {
                val streamUrls = voice.streamCandidates(preferFajr)
                if (streamUrls.isNotEmpty()) {
                    streamOnlineAdhan(streamUrls, index = 0)
                    return
                }
            }
        }

        // Play authentic full Sheikh Adhan bundled offline right inside the APK
        playBundledSheikhAdhan(voice, preferFajr)
    }

    private fun playPhoneAlarmRingtone() {
        releaseMediaPlayerOnly()
        ensureAlarmVolumeAudible()
        val alarmUri = MiqatNotificationHelper.resolvePhoneAlarmUri(this, R.raw.adhan_chime)
        val player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(playbackAudioAttributes())
                setDataSource(applicationContext, alarmUri)
                setVolume(AudioEnvelopeController.START_FLOOR_GAIN, AudioEnvelopeController.START_FLOOR_GAIN)
                prepare()
            }
        }.getOrNull()

        if (player == null) {
            playBundledSheikhAdhan(AdhanVoice.MASJID_ALARM_CHIME, preferFajr = false)
            return
        }

        mediaPlayer = player
        attachLoudnessEnhancer(player)
        AudioEnvelopeController.applyInitialEnvelope(player, loudnessEnhancer)
        player.setOnCompletionListener { completed ->
            runCatching { completed.release() }
            if (mediaPlayer === completed) mediaPlayer = null
            stopPlaybackAndService(detachNotification = detachNotificationOnFinish)
        }
        player.setOnErrorListener { _, _, _ ->
            releaseMediaPlayerOnly()
            playBundledSheikhAdhan(AdhanVoice.MASJID_ALARM_CHIME, preferFajr = false)
            true
        }
        player.start()
        envelopeJob = AudioEnvelopeController.launchMediaPlayerCurve(
            scope = serviceScope,
            player = player,
            style = AudioCurveStyle.ADHAN,
            enhancer = loudnessEnhancer,
            peakGainMb = 900
        )
        scheduleSafetyTimeout(activeUtteranceToken, timeoutMs = 35_000L)
    }

    private fun playBundledSheikhAdhan(voice: AdhanVoice, preferFajr: Boolean) {
        releaseMediaPlayerOnly()
        ensureAlarmVolumeAudible()
        requestAudioFocus()
        _isPlaying.value = true
        _activeVoiceName.value = voice.arabicName
        activeUtteranceToken++
        scheduleSafetyTimeout(activeUtteranceToken, timeoutMs = 300_000L)

        val rawRes = voice.bundledResFor(preferFajr)
        val player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(playbackAudioAttributes())
                val afd = resources.openRawResourceFd(rawRes)
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setVolume(AudioEnvelopeController.START_FLOOR_GAIN, AudioEnvelopeController.START_FLOOR_GAIN)
                prepare()
            }
        }.getOrNull()

        if (player == null) {
            playFallbackAdhanChime()
            return
        }

        mediaPlayer = player
        attachLoudnessEnhancer(player)
        AudioEnvelopeController.applyInitialEnvelope(player, loudnessEnhancer)
        player.setOnCompletionListener { completed ->
            runCatching { completed.release() }
            if (mediaPlayer === completed) mediaPlayer = null
            stopPlaybackAndService(detachNotification = detachNotificationOnFinish)
        }
        player.setOnErrorListener { _, _, _ ->
            playFallbackAdhanChime()
            true
        }
        player.start()
        envelopeJob = AudioEnvelopeController.launchMediaPlayerCurve(
            scope = serviceScope,
            player = player,
            style = AudioCurveStyle.ADHAN,
            enhancer = loudnessEnhancer,
            peakGainMb = 900
        )
    }

    private fun playQuickIntroThenSpeak(label: String) {
        releaseMediaPlayerOnly()
        requestAudioFocus()
        _isPlaying.value = true
        _activeVoiceName.value = label
        activeUtteranceToken++
        scheduleSafetyTimeout(activeUtteranceToken, timeoutMs = 45_000L)

        if (tts == null && !ttsFailed) {
            waitingForTtsSpeak = true
            runCatching {
                tts = TextToSpeech(applicationContext, this)
            }.onFailure {
                ttsFailed = true
                waitingForTtsSpeak = false
            }
        }

        ensureAlarmVolumeAudible()
        val introPlayer = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(playbackAudioAttributes())
                val afd = resources.openRawResourceFd(R.raw.dhikr_chime)
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setVolume(AudioEnvelopeController.START_FLOOR_GAIN, AudioEnvelopeController.START_FLOOR_GAIN)
                prepare()
            }
        }.getOrNull()

        if (introPlayer == null) {
            waitingForTtsSpeak = true
            if (ttsReady) {
                if (!trySpeakAdhanOrAlert()) playFallbackAdhanChime()
            } else if (ttsFailed) {
                playFallbackAdhanChime()
            }
            return
        }

        waitingForTtsSpeak = true
        mediaPlayer = introPlayer
        introPlayer.setOnCompletionListener { completed ->
            runCatching { completed.release() }
            if (mediaPlayer === completed) mediaPlayer = null
            if (ttsReady) {
                waitingForTtsSpeak = false
                if (!trySpeakAdhanOrAlert()) {
                    playFallbackAdhanChime()
                }
            } else if (ttsFailed) {
                waitingForTtsSpeak = false
                playFallbackAdhanChime()
            }
        }
        introPlayer.setOnErrorListener { _, _, _ ->
            releaseMediaPlayerOnly()
            if (ttsReady) {
                waitingForTtsSpeak = false
                if (!trySpeakAdhanOrAlert()) {
                    playFallbackAdhanChime()
                }
            } else if (ttsFailed) {
                waitingForTtsSpeak = false
                playFallbackAdhanChime()
            }
            true
        }
        introPlayer.start()
        envelopeJob = AudioEnvelopeController.launchMediaPlayerCurve(
            scope = serviceScope,
            player = introPlayer,
            style = AudioCurveStyle.DHIKR_SALAWAT
        )
    }

    private fun playFallbackAdhanChime() {
        val fallbackRes = if (customSpokenText != null) {
            R.raw.dhikr_ibrahimiyah
        } else {
            pendingVoice.bundledResFor(pendingIsFajr && pendingUseDedicatedFajr)
        }
        val player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(playbackAudioAttributes())
                val afd = resources.openRawResourceFd(fallbackRes)
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setVolume(AudioEnvelopeController.START_FLOOR_GAIN, AudioEnvelopeController.START_FLOOR_GAIN)
                prepare()
            }
        }.getOrNull()

        if (player == null) {
            stopPlaybackAndService(detachNotification = detachNotificationOnFinish)
            return
        }

        mediaPlayer = player
        attachLoudnessEnhancer(player)
        AudioEnvelopeController.applyInitialEnvelope(player, loudnessEnhancer)
        player.setOnCompletionListener { completed ->
            runCatching { completed.release() }
            if (mediaPlayer === completed) mediaPlayer = null
            stopPlaybackAndService(detachNotification = detachNotificationOnFinish)
        }
        player.setOnErrorListener { _, _, _ ->
            stopPlaybackAndService(detachNotification = detachNotificationOnFinish)
            true
        }
        player.start()
        envelopeJob = AudioEnvelopeController.launchMediaPlayerCurve(
            scope = serviceScope,
            player = player,
            style = AudioCurveStyle.ADHAN,
            enhancer = loudnessEnhancer,
            peakGainMb = 900
        )
    }

    private fun playLocalMp3(file: File) {
        val player = MediaPlayer()
        mediaPlayer = player
        runCatching {
            player.setAudioAttributes(playbackAudioAttributes())
            player.setDataSource(file.absolutePath)
            player.setVolume(AudioEnvelopeController.START_FLOOR_GAIN, AudioEnvelopeController.START_FLOOR_GAIN)
            player.setOnPreparedListener { mp ->
                if (mediaPlayer === mp) {
                    attachLoudnessEnhancer(mp)
                    AudioEnvelopeController.applyInitialEnvelope(mp, loudnessEnhancer)
                    mp.start()
                    envelopeJob?.cancel()
                    envelopeJob = AudioEnvelopeController.launchMediaPlayerCurve(
                        scope = serviceScope,
                        player = mp,
                        style = AudioCurveStyle.ADHAN,
                        enhancer = loudnessEnhancer,
                        peakGainMb = 900
                    )
                }
            }
            player.setOnCompletionListener {
                stopPlaybackAndService(detachNotification = detachNotificationOnFinish)
            }
            player.setOnErrorListener { _, _, _ ->
                releaseMediaPlayerOnly()
                playBundledSheikhAdhan(pendingVoice, pendingIsFajr && pendingUseDedicatedFajr)
                true
            }
            player.prepareAsync()
        }.onFailure {
            releaseMediaPlayerOnly()
            playBundledSheikhAdhan(pendingVoice, pendingIsFajr && pendingUseDedicatedFajr)
        }
    }

    private fun streamOnlineAdhan(urls: List<String>, index: Int) {
        val url = urls.getOrNull(index) ?: run {
            playBundledSheikhAdhan(pendingVoice, pendingIsFajr && pendingUseDedicatedFajr)
            return
        }
        val player = MediaPlayer()
        mediaPlayer = player
        runCatching {
            player.setAudioAttributes(playbackAudioAttributes())
            player.setDataSource(url)
            player.setVolume(AudioEnvelopeController.START_FLOOR_GAIN, AudioEnvelopeController.START_FLOOR_GAIN)
            player.setOnPreparedListener { mp ->
                if (mediaPlayer === mp) {
                    attachLoudnessEnhancer(mp)
                    AudioEnvelopeController.applyInitialEnvelope(mp, loudnessEnhancer)
                    mp.start()
                    envelopeJob?.cancel()
                    envelopeJob = AudioEnvelopeController.launchMediaPlayerCurve(
                        scope = serviceScope,
                        player = mp,
                        style = AudioCurveStyle.ADHAN,
                        enhancer = loudnessEnhancer,
                        peakGainMb = 900
                    )
                }
            }
            player.setOnCompletionListener {
                stopPlaybackAndService(detachNotification = detachNotificationOnFinish)
            }
            player.setOnErrorListener { _, _, _ ->
                releaseMediaPlayerOnly()
                if (index + 1 < urls.size) {
                    streamOnlineAdhan(urls, index + 1)
                } else {
                    playBundledSheikhAdhan(pendingVoice, pendingIsFajr && pendingUseDedicatedFajr)
                }
                true
            }
            player.prepareAsync()
        }.onFailure {
            releaseMediaPlayerOnly()
            if (index + 1 < urls.size) {
                streamOnlineAdhan(urls, index + 1)
            } else {
                playBundledSheikhAdhan(pendingVoice, pendingIsFajr && pendingUseDedicatedFajr)
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val engine = tts ?: return
            val saRes = engine.setLanguage(Locale.forLanguageTag("ar-SA"))
            val supported = if (saRes == TextToSpeech.LANG_MISSING_DATA || saRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                val arRes = engine.setLanguage(Locale.forLanguageTag("ar"))
                arRes != TextToSpeech.LANG_MISSING_DATA && arRes != TextToSpeech.LANG_NOT_SUPPORTED
            } else {
                true
            }

            if (supported) {
                ttsReady = true
                ttsFailed = false
                engine.setSpeechRate(0.88f)
                engine.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit

                    override fun onDone(utteranceId: String?) {
                        serviceScope.launch {
                            val token = activeUtteranceToken
                            if (utteranceId == "miqat_adhan_synth_$token") {
                                val wavFile = pendingSynthesizedFile
                                if (wavFile != null && wavFile.exists() && wavFile.length() > 256L) {
                                    playSynthesizedAlertFile(wavFile)
                                } else {
                                    speakAdhanClausesFallback(token)
                                }
                            } else if (utteranceId == "miqat_adhan_$token") {
                                stopPlaybackAndService(detachNotification = detachNotificationOnFinish)
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        serviceScope.launch {
                            val token = activeUtteranceToken
                            if (utteranceId == "miqat_adhan_synth_$token") {
                                speakAdhanClausesFallback(token)
                            } else if (utteranceId == "miqat_adhan_$token") {
                                playFallbackAdhanChime()
                            }
                        }
                    }
                })
                if (waitingForTtsSpeak && mediaPlayer == null) {
                    waitingForTtsSpeak = false
                    if (!trySpeakAdhanOrAlert()) {
                        playFallbackAdhanChime()
                    }
                }
                return
            }
        }

        ttsReady = false
        ttsFailed = true
        if (waitingForTtsSpeak && mediaPlayer == null) {
            waitingForTtsSpeak = false
            playFallbackAdhanChime()
        }
    }

    private fun buildSpokenAlertText(): String =
        customSpokenText ?: buildString {
            append("الله أكبر، الله أكبر، أشهد أن لا إله إلا الله، ")
            append("أشهد أن محمداً رسول الله، حي على الصلاة، حي على الفلاح، ")
            if (pendingIsFajr) {
                append("الصلاة خير من النوم، الصلاة خير من النوم، ")
            }
            append("الله أكبر، الله أكبر، لا إله إلا الله. ")
            append("حان الآن موعد صلاة ")
            append(pendingPrayerName)
            append("، بعد إذنك سيب اللي في إيدك وقوم صلّي.")
        }

    private fun trySpeakAdhanOrAlert(): Boolean {
        val engine = tts
        if (!ttsReady || engine == null) return false
        ensureAlarmVolumeAudible()
        val spokenText = buildSpokenAlertText()
        val token = activeUtteranceToken
        val outFile = File(cacheDir, "miqat_alert_$token.wav")
        pendingSynthesizedFile?.let { runCatching { it.delete() } }
        pendingSynthesizedFile = outFile
        val synthParams = Bundle()
        val synthRes = runCatching {
            engine.synthesizeToFile(spokenText, synthParams, outFile, "miqat_adhan_synth_$token")
        }.getOrDefault(TextToSpeech.ERROR)
        if (synthRes == TextToSpeech.SUCCESS) {
            return true
        }
        return speakAdhanClausesFallback(token)
    }

    private fun playSynthesizedAlertFile(file: File) {
        releaseMediaPlayerOnly()
        val player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(playbackAudioAttributes())
                setDataSource(file.absolutePath)
                setVolume(AudioEnvelopeController.START_FLOOR_GAIN, AudioEnvelopeController.START_FLOOR_GAIN)
                prepare()
            }
        }.getOrNull()
        if (player == null) {
            runCatching { file.delete() }
            if (!speakAdhanClausesFallback(activeUtteranceToken)) {
                playFallbackAdhanChime()
            }
            return
        }
        mediaPlayer = player
        attachLoudnessEnhancer(player, 900)
        AudioEnvelopeController.applyInitialEnvelope(player, loudnessEnhancer)
        player.setOnCompletionListener { mp ->
            runCatching { mp.release() }
            if (mediaPlayer === mp) mediaPlayer = null
            runCatching { file.delete() }
            stopPlaybackAndService(detachNotification = detachNotificationOnFinish)
        }
        player.setOnErrorListener { _, _, _ ->
            runCatching { file.delete() }
            playFallbackAdhanChime()
            true
        }
        player.start()
        envelopeJob = AudioEnvelopeController.launchMediaPlayerCurve(
            scope = serviceScope,
            player = player,
            style = AudioCurveStyle.ADHAN,
            enhancer = loudnessEnhancer,
            peakGainMb = 900
        )
    }

    private fun speakAdhanClausesFallback(token: Long): Boolean {
        val engine = tts
        if (!ttsReady || engine == null || activeUtteranceToken != token) return false
        val clauses = AudioEnvelopeController.buildClauseCurveSegments(buildSpokenAlertText())
        if (clauses.isEmpty()) return false
        var allOk = true
        clauses.forEachIndexed { idx, clause ->
            val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val uid = if (idx == clauses.lastIndex) "miqat_adhan_$token" else "miqat_adhan_part_${token}_$idx"
            val params = Bundle().apply {
                putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_ALARM)
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, clause.volume)
            }
            runCatching {
                engine.setPitch(clause.pitchMultiplier)
                engine.setSpeechRate((0.88f * clause.rateMultiplier).coerceIn(0.65f, 1.15f))
            }
            if (engine.speak(clause.text, mode, params, uid) != TextToSpeech.SUCCESS) {
                allOk = false
            }
        }
        return allOk
    }

    private fun scheduleSafetyTimeout(token: Long, timeoutMs: Long) {
        safetyTimeoutJob?.cancel()
        safetyTimeoutJob = serviceScope.launch {
            delay(timeoutMs)
            if (activeUtteranceToken == token) {
                stopPlaybackAndService(detachNotification = detachNotificationOnFinish)
            }
        }
    }

    private fun playbackAudioAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    private fun ensureAlarmVolumeAudible() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            val maxAlarm = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val currentAlarm = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            val targetFloor = (maxAlarm * 0.85f).toInt().coerceAtLeast(1)
            if (currentAlarm < targetFloor) {
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetFloor, 0)
            }
        } catch (_: SecurityException) {
            // DND or system policy blocked programmatic volume change.
        }
    }

    private fun attachLoudnessEnhancer(player: MediaPlayer, targetGainMb: Int = 900) {
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = runCatching {
            LoudnessEnhancer(player.audioSessionId).apply {
                setTargetGain(targetGainMb)
                enabled = true
            }
        }.getOrNull()
    }

    private fun requestAudioFocus() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(playbackAudioAttributes())
                .build()
            audioFocusRequest = req
            audioManager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                null,
                AudioManager.STREAM_ALARM,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
            )
        }
    }

    private fun abandonAudioFocus() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
        }
    }

    private fun stopPlaybackAndService(detachNotification: Boolean) {
        _isPlaying.value = false
        _activeVoiceName.value = null
        releasePlayers()
        abandonAudioFocus()
        stopForeground(
            if (detachNotification) STOP_FOREGROUND_DETACH else STOP_FOREGROUND_REMOVE
        )
        stopSelf()
    }

    private fun releaseMediaPlayerOnly() {
        envelopeJob?.cancel()
        envelopeJob = null
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        pendingSynthesizedFile?.let { runCatching { it.delete() } }
        pendingSynthesizedFile = null
    }

    private fun releasePlayers() {
        safetyTimeoutJob?.cancel()
        safetyTimeoutJob = null
        releaseMediaPlayerOnly()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ttsReady = false
        waitingForTtsSpeak = false
    }

    override fun onDestroy() {
        _isPlaying.value = false
        _activeVoiceName.value = null
        releasePlayers()
        abandonAudioFocus()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY_ADHAN = "com.example.action.PLAY_ADHAN"
        const val ACTION_SPEAK_ALERT = "com.example.action.SPEAK_PRAYER_ALERT"
        const val ACTION_STOP = "com.example.action.STOP_ADHAN"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_PRAYER_TIME = "extra_prayer_time"
        const val EXTRA_ADHAN_VOICE = "extra_adhan_voice"
        const val EXTRA_IS_FAJR = "extra_is_fajr"
        const val EXTRA_USE_DEDICATED_FAJR = "extra_use_dedicated_fajr"
        const val EXTRA_RESPECT_SILENT_MODE = "extra_respect_silent_mode"
        const val EXTRA_OFFLINE_ONLY = "extra_offline_only"
        const val EXTRA_IS_MANUAL_TEST = "extra_is_manual_test"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_ALERT_TITLE = "extra_alert_title"
        const val EXTRA_ALERT_BODY = "extra_alert_body"
        const val EXTRA_SPOKEN_TEXT = "extra_spoken_text"

        private val _isPlaying = MutableStateFlow(false)
        val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

        private val _activeVoiceName = MutableStateFlow<String?>(null)
        val activeVoiceName: StateFlow<String?> = _activeVoiceName.asStateFlow()

        fun startAdhan(
            context: Context,
            prayerName: String,
            prayerTime: String,
            voice: AdhanVoice = AdhanVoice.MAKKAH_HARAM,
            isFajr: Boolean = false,
            useDedicatedFajrAdhan: Boolean = true,
            respectSilentMode: Boolean = false,
            offlineOnlyMode: Boolean = false,
            isManualTest: Boolean = false
        ) {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_PLAY_ADHAN
                putExtra(EXTRA_PRAYER_NAME, prayerName)
                putExtra(EXTRA_PRAYER_TIME, prayerTime)
                putExtra(EXTRA_ADHAN_VOICE, voice.name)
                putExtra(EXTRA_IS_FAJR, isFajr)
                putExtra(EXTRA_USE_DEDICATED_FAJR, useDedicatedFajrAdhan)
                putExtra(EXTRA_RESPECT_SILENT_MODE, respectSilentMode)
                putExtra(EXTRA_OFFLINE_ONLY, offlineOnlyMode)
                putExtra(EXTRA_IS_MANUAL_TEST, isManualTest)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun startVoiceAlert(
            context: Context,
            notificationId: Int,
            prayerName: String,
            alertTitle: String,
            alertBody: String,
            spokenText: String,
            respectSilentMode: Boolean = false,
            isManualTest: Boolean = false
        ) {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_SPEAK_ALERT
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(EXTRA_PRAYER_NAME, prayerName)
                putExtra(EXTRA_ALERT_TITLE, alertTitle)
                putExtra(EXTRA_ALERT_BODY, alertBody)
                putExtra(EXTRA_SPOKEN_TEXT, spokenText)
                putExtra(EXTRA_RESPECT_SILENT_MODE, respectSilentMode)
                putExtra(EXTRA_IS_MANUAL_TEST, isManualTest)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopAdhan(context: Context) {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
