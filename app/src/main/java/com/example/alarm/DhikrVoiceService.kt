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
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.AudioCurveStyle
import com.example.audio.AudioEnvelopeController
import com.example.audio.DhikrAudioCatalog
import com.example.domain.model.DhikrVoiceProfile
import com.example.domain.model.SalawatSpeechStyle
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

class DhikrVoiceService : Service(), TextToSpeech.OnInitListener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsFailed = false
    private var waitingForTts = false
    private var audioFocusRequest: AudioFocusRequest? = null
    private var playbackWakeLock: PowerManager.WakeLock? = null
    private var safetyTimeoutJob: Job? = null
    private var alarmIntroCutoffJob: Job? = null
    private var envelopeJob: Job? = null
    private var pendingSynthesizedFile: File? = null

    private var pendingDhikrId: Int = 1
    private var pendingTitle: String = "ذكر الله"
    private var pendingText: String = "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ"
    private var pendingVoiceProfile: DhikrVoiceProfile = DhikrVoiceProfile.SALAWAT_PRIMARY_RECORDING
    private var currentIsReminder: Boolean = false
    private var activeUtteranceToken: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopCleanly(detachNotification = false)
            return START_NOT_STICKY
        }

        val dhikrId = intent?.getIntExtra(EXTRA_DHIKR_ID, 1) ?: 1
        val title = intent?.getStringExtra(EXTRA_DHIKR_TITLE) ?: "تذكير الذكر"
        val dhikrText = intent?.getStringExtra(EXTRA_DHIKR_TEXT)
            ?: "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ"
        val isReminder = intent?.getBooleanExtra(EXTRA_IS_REMINDER, false) ?: false
        val profile = DhikrVoiceProfile.fromName(intent?.getStringExtra(EXTRA_DHIKR_VOICE_PROFILE))

        pendingDhikrId = dhikrId
        pendingTitle = title
        pendingText = dhikrText
        pendingVoiceProfile = profile
        currentIsReminder = isReminder

        val notification = MiqatNotificationHelper.buildDhikrNotification(
            context = this,
            dhikrId = dhikrId,
            title = title,
            dhikrText = dhikrText,
            withStopAction = true
        )

        val notifId = if (isReminder) {
            MiqatNotificationHelper.DHIKR_NOTIFICATION_BASE_ID + dhikrId
        } else {
            DHIKR_VOICE_NOTIFICATION_ID
        }

        val startedFg = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    notifId,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(notifId, notification)
            }
        }.isSuccess

        if (!startedFg) {
            MiqatNotificationHelper.showVoiceFallbackNotification(
                context = this,
                dhikrId = dhikrId,
                title = title,
                dhikrText = dhikrText,
                isSalawat = isSalawatRequest()
            )
            stopSelf()
            return START_NOT_STICKY
        }

        acquirePlaybackWakeLock()
        beginVoicePlayback()
        return START_NOT_STICKY
    }

    private fun isSalawatRequest(): Boolean {
        val combined = "$pendingTitle $pendingText"
        return combined.contains("صل") &&
            (combined.contains("محمد") || combined.contains("النبي") || combined.contains("ﷺ"))
    }

    private fun effectiveGainMb(): Int {
        val base = pendingVoiceProfile.gainMb
        return if (isSalawatRequest()) maxOf(base, 1450) else base
    }

    private fun beginVoicePlayback() {
        releaseMediaPlayerOnly()
        alarmIntroCutoffJob?.cancel()
        alarmIntroCutoffJob = null

        val salawat = isSalawatRequest()
        ensureAlarmVolumeAudible(isSalawat = salawat || pendingVoiceProfile == DhikrVoiceProfile.QUICK_HERALD_VOICE)
        requestAudioFocus()
        _isSpeaking.value = true
        _activeTitle.value = pendingTitle
        activeUtteranceToken++
        val token = activeUtteranceToken
        scheduleSafetyTimeout(token)

        val isHadith = pendingDhikrId >= HADITH_VOICE_ID_OFFSET

        if (salawat && pendingVoiceProfile.bundledAudioResId != null) {
            playBundledSheikhRes(pendingVoiceProfile.bundledAudioResId!!)
            return
        }

        if (pendingVoiceProfile.preferBundledSheikh && !isHadith) {
            val bundledSheikhRes = DhikrAudioCatalog.resolveBundledRaw(pendingTitle, pendingText)
                ?: DhikrAudioCatalog.fallbackSheikhRecitation()
            playBundledSheikhRes(bundledSheikhRes)
            return
        }

        if (pendingVoiceProfile.playSoftChimeIntro) {
            playSoftChimeIntroThenSpeak(token)
            return
        }

        startSpeechOnlyFlow()
    }

    private fun startSpeechOnlyFlow() {
        if (tts == null && !ttsFailed) {
            waitingForTts = true
            runCatching {
                tts = TextToSpeech(applicationContext, this)
            }.onFailure {
                ttsFailed = true
                waitingForTts = false
            }
        }

        if (ttsReady) {
            waitingForTts = false
            if (!speakPendingTextOnly()) {
                playFallbackSheikhRecitation()
            }
        } else if (ttsFailed) {
            playFallbackSheikhRecitation()
        } else {
            waitingForTts = true
        }
    }

    private fun playSoftChimeIntroThenSpeak(token: Long) {
        if (tts == null && !ttsFailed) {
            runCatching {
                tts = TextToSpeech(applicationContext, this)
            }.onFailure {
                ttsFailed = true
            }
        }

        // Gentle spiritual chime on ALARM stream — never phone call/alarm ringtone
        val introPlayer = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(alarmAudioAttributes())
                val afd = resources.openRawResourceFd(R.raw.dhikr_chime)
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setVolume(AudioEnvelopeController.START_FLOOR_GAIN, AudioEnvelopeController.START_FLOOR_GAIN)
                prepare()
            }
        }.getOrNull()

        if (introPlayer == null) {
            startSpeechOnlyFlow()
            return
        }

        mediaPlayer = introPlayer
        attachLoudnessEnhancer(introPlayer, 600)
        AudioEnvelopeController.applyInitialEnvelope(introPlayer, loudnessEnhancer)
        waitingForTts = true

        val transitionToSpeech: () -> Unit = {
            if (activeUtteranceToken == token) {
                alarmIntroCutoffJob?.cancel()
                alarmIntroCutoffJob = null
                releaseMediaPlayerOnly()
                startSpeechOnlyFlow()
            }
        }

        introPlayer.setOnCompletionListener { mp ->
            runCatching { mp.release() }
            if (mediaPlayer === mp) mediaPlayer = null
            transitionToSpeech()
        }
        introPlayer.setOnErrorListener { _, _, _ ->
            transitionToSpeech()
            true
        }
        introPlayer.start()
        envelopeJob = AudioEnvelopeController.launchMediaPlayerCurve(
            scope = serviceScope,
            player = introPlayer,
            style = AudioCurveStyle.DHIKR_SALAWAT,
            enhancer = loudnessEnhancer,
            peakGainMb = 600
        )

        alarmIntroCutoffJob = serviceScope.launch {
            delay(1700L)
            transitionToSpeech()
        }
    }

    private fun playBundledSheikhRes(rawResId: Int) {
        val player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(alarmAudioAttributes())
                val afd = resources.openRawResourceFd(rawResId)
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setVolume(AudioEnvelopeController.START_FLOOR_GAIN, AudioEnvelopeController.START_FLOOR_GAIN)
                prepare()
            }
        }.getOrNull()

        if (player == null) {
            stopCleanly(detachNotification = currentIsReminder)
            return
        }
        mediaPlayer = player
        val peakGain = effectiveGainMb()
        attachLoudnessEnhancer(player, peakGain)
        AudioEnvelopeController.applyInitialEnvelope(player, loudnessEnhancer)
        player.setOnCompletionListener { mp ->
            runCatching { mp.release() }
            if (mediaPlayer === mp) mediaPlayer = null
            stopCleanly(detachNotification = currentIsReminder)
        }
        player.setOnErrorListener { _, _, _ ->
            stopCleanly(detachNotification = currentIsReminder)
            true
        }
        player.start()
        envelopeJob = AudioEnvelopeController.launchMediaPlayerCurve(
            scope = serviceScope,
            player = player,
            style = AudioCurveStyle.DHIKR_SALAWAT,
            enhancer = loudnessEnhancer,
            peakGainMb = peakGain
        )
    }

    private fun playFallbackSheikhRecitation() {
        val resId = DhikrAudioCatalog.resolveBundledRaw(pendingTitle, pendingText)
            ?: DhikrAudioCatalog.fallbackSheikhRecitation()
        playBundledSheikhRes(resId)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val engine = tts ?: return
            val saResult = engine.setLanguage(Locale.forLanguageTag("ar-SA"))
            val supported = if (saResult == TextToSpeech.LANG_MISSING_DATA || saResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                val arResult = engine.setLanguage(Locale.forLanguageTag("ar"))
                arResult != TextToSpeech.LANG_MISSING_DATA && arResult != TextToSpeech.LANG_NOT_SUPPORTED
            } else {
                true
            }

            if (supported) {
                ttsReady = true
                ttsFailed = false
                engine.setAudioAttributes(alarmAudioAttributes())
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit

                    override fun onDone(utteranceId: String?) {
                        serviceScope.launch {
                            val token = activeUtteranceToken
                            when (utteranceId) {
                                "dhikr_synth_${token}_echo1" -> {
                                    val wavFile = pendingSynthesizedFile
                                    if (wavFile != null && wavFile.exists() && wavFile.length() > 256L) {
                                        playSynthesizedSpeechFile(wavFile, token, nextIsSecondEcho = true)
                                    } else {
                                        speakDirectTtsWithClauseCurve(token, isSecondEcho = false)
                                    }
                                }
                                "dhikr_synth_$token" -> {
                                    val wavFile = pendingSynthesizedFile
                                    if (wavFile != null && wavFile.exists() && wavFile.length() > 256L) {
                                        playSynthesizedSpeechFile(wavFile, token, nextIsSecondEcho = false)
                                    } else {
                                        speakDirectTtsWithClauseCurve(token, isSecondEcho = false)
                                    }
                                }
                                "dhikr_${token}_echo1" -> speakSecondContrastEcho(token)
                                "dhikr_$token" -> stopCleanly(detachNotification = currentIsReminder)
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        serviceScope.launch {
                            val token = activeUtteranceToken
                            when (utteranceId) {
                                "dhikr_synth_${token}_echo1" -> {
                                    if (!speakDirectTtsWithClauseCurve(token, isSecondEcho = false)) {
                                        playFallbackSheikhRecitation()
                                    }
                                }
                                "dhikr_synth_$token" -> {
                                    if (!speakDirectTtsWithClauseCurve(token, isSecondEcho = false)) {
                                        playFallbackSheikhRecitation()
                                    }
                                }
                                "dhikr_$token", "dhikr_${token}_echo1" -> playFallbackSheikhRecitation()
                            }
                        }
                    }
                })
                if (waitingForTts && mediaPlayer == null) {
                    waitingForTts = false
                    if (!speakPendingTextOnly()) {
                        playFallbackSheikhRecitation()
                    }
                }
                return
            }
        }

        ttsReady = false
        ttsFailed = true
        if (waitingForTts && mediaPlayer == null) {
            waitingForTts = false
            playFallbackSheikhRecitation()
        }
    }

    private fun applyVoiceProfileToTts(
        engine: TextToSpeech,
        profile: DhikrVoiceProfile,
        pitchOverride: Float? = null,
        rateOverride: Float? = null
    ) {
        val allArabicVoices = runCatching {
            engine.voices
                ?.filter { voice ->
                    voice.locale?.language?.startsWith("ar", ignoreCase = true) == true
                }
                .orEmpty()
        }.getOrDefault(emptyList())

        val localArabic = allArabicVoices
            .filter { !it.isNetworkConnectionRequired }
            .sortedBy { it.name }

        val candidateVoices = if (localArabic.size > 1) {
            localArabic
        } else if (NetworkUtils.hasInternetConnection(applicationContext) && allArabicVoices.size > 1) {
            // Put local voice first, followed by distinct online Arabic speakers so each slot differs genuinely
            (localArabic + allArabicVoices.filter { it.isNetworkConnectionRequired }.sortedBy { it.name }).distinctBy { it.name }
        } else {
            localArabic
        }

        if (candidateVoices.isNotEmpty()) {
            val chosen = candidateVoices[profile.deviceVoiceSlot % candidateVoices.size]
            runCatching { engine.voice = chosen }
        }
        runCatching {
            engine.setPitch(pitchOverride ?: profile.pitch)
            engine.setSpeechRate(rateOverride ?: profile.speechRate)
            engine.setAudioAttributes(alarmAudioAttributes())
        }
    }

    private fun resolveEffectiveSpokenText(profile: DhikrVoiceProfile): String {
        val rawEffective = if (isSalawatRequest()) {
            when (profile.salawatStyle) {
                SalawatSpeechStyle.IBRAHIMIYAH ->
                    "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ"
                SalawatSpeechStyle.MUHAMMADIYAH ->
                    "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى سَيِّدِنَا مُحَمَّدٍ وَعَلَى آلِهِ وَصَحْبِهِ أَجْمَعِينَ"
                SalawatSpeechStyle.STANDARD -> pendingText
            }
        } else {
            pendingText
        }
        return sanitizeDhikrTextForSpeechOnly(rawEffective)
    }

    private fun speakSecondContrastEcho(token: Long) {
        val engine = tts
        if (engine == null || !ttsReady || activeUtteranceToken != token) {
            stopCleanly(detachNotification = currentIsReminder)
            return
        }
        val speechText = resolveEffectiveSpokenText(pendingVoiceProfile)
        if (speechText.isBlank()) {
            stopCleanly(detachNotification = currentIsReminder)
            return
        }
        val echoPitch = (pendingVoiceProfile.pitch * 1.40f).coerceIn(0.95f, 1.32f)
        val echoRate = (pendingVoiceProfile.speechRate * 0.94f).coerceIn(0.70f, 1.10f)
        applyVoiceProfileToTts(
            engine = engine,
            profile = pendingVoiceProfile,
            pitchOverride = echoPitch,
            rateOverride = echoRate
        )
        val outFile = File(cacheDir, "dhikr_tts_${token}_echo2.wav")
        pendingSynthesizedFile?.let { runCatching { it.delete() } }
        pendingSynthesizedFile = outFile
        val synthRes = runCatching {
            engine.synthesizeToFile(speechText, Bundle(), outFile, "dhikr_synth_$token")
        }.getOrDefault(TextToSpeech.ERROR)
        if (synthRes != TextToSpeech.SUCCESS) {
            if (!speakDirectTtsWithClauseCurve(token, isSecondEcho = true)) {
                stopCleanly(detachNotification = currentIsReminder)
            }
        }
    }

    private fun speakPendingTextOnly(): Boolean {
        val engine = tts ?: return false
        if (!ttsReady) return false

        val salawat = isSalawatRequest()
        ensureAlarmVolumeAudible(isSalawat = salawat || pendingVoiceProfile == DhikrVoiceProfile.QUICK_HERALD_VOICE)
        applyVoiceProfileToTts(engine, pendingVoiceProfile)

        // Strictly speak ONLY the dhikr text itself — never counts, indices, or chapter numbers.
        val speechText = resolveEffectiveSpokenText(pendingVoiceProfile)
        if (speechText.isBlank()) return false

        val token = activeUtteranceToken
        val synthId = if (pendingVoiceProfile.repeatWithContrastPitch) {
            "dhikr_synth_${token}_echo1"
        } else {
            "dhikr_synth_$token"
        }
        val outFile = File(cacheDir, "dhikr_tts_$token.wav")
        pendingSynthesizedFile?.let { runCatching { it.delete() } }
        pendingSynthesizedFile = outFile
        val synthRes = runCatching {
            engine.synthesizeToFile(speechText, Bundle(), outFile, synthId)
        }.getOrDefault(TextToSpeech.ERROR)
        if (synthRes == TextToSpeech.SUCCESS) {
            return true
        }
        return speakDirectTtsWithClauseCurve(token, isSecondEcho = false)
    }

    private fun playSynthesizedSpeechFile(
        file: File,
        token: Long,
        nextIsSecondEcho: Boolean
    ) {
        if (activeUtteranceToken != token) {
            runCatching { file.delete() }
            return
        }
        releaseMediaPlayerOnly()
        val player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(alarmAudioAttributes())
                setDataSource(file.absolutePath)
                setVolume(AudioEnvelopeController.START_FLOOR_GAIN, AudioEnvelopeController.START_FLOOR_GAIN)
                prepare()
            }
        }.getOrNull()

        if (player == null) {
            runCatching { file.delete() }
            if (!speakDirectTtsWithClauseCurve(token, isSecondEcho = nextIsSecondEcho)) {
                playFallbackSheikhRecitation()
            }
            return
        }

        mediaPlayer = player
        val peakGain = effectiveGainMb()
        attachLoudnessEnhancer(player, peakGain)
        AudioEnvelopeController.applyInitialEnvelope(player, loudnessEnhancer)
        player.setOnCompletionListener { mp ->
            runCatching { mp.release() }
            if (mediaPlayer === mp) mediaPlayer = null
            runCatching { file.delete() }
            if (activeUtteranceToken == token) {
                if (nextIsSecondEcho) {
                    speakSecondContrastEcho(token)
                } else {
                    stopCleanly(detachNotification = currentIsReminder)
                }
            }
        }
        player.setOnErrorListener { _, _, _ ->
            runCatching { file.delete() }
            playFallbackSheikhRecitation()
            true
        }
        player.start()
        envelopeJob = AudioEnvelopeController.launchMediaPlayerCurve(
            scope = serviceScope,
            player = player,
            style = AudioCurveStyle.DHIKR_SALAWAT,
            enhancer = loudnessEnhancer,
            peakGainMb = peakGain
        )
    }

    private fun speakDirectTtsWithClauseCurve(
        token: Long,
        isSecondEcho: Boolean
    ): Boolean {
        val engine = tts ?: return false
        if (!ttsReady || activeUtteranceToken != token) return false
        val speechText = resolveEffectiveSpokenText(pendingVoiceProfile)
        if (speechText.isBlank()) return false

        val basePitch = if (isSecondEcho) {
            (pendingVoiceProfile.pitch * 1.40f).coerceIn(0.95f, 1.32f)
        } else {
            pendingVoiceProfile.pitch
        }
        val baseRate = if (isSecondEcho) {
            (pendingVoiceProfile.speechRate * 0.94f).coerceIn(0.70f, 1.10f)
        } else {
            pendingVoiceProfile.speechRate
        }
        val finalUtteranceId = if (!isSecondEcho && pendingVoiceProfile.repeatWithContrastPitch) {
            "dhikr_${token}_echo1"
        } else {
            "dhikr_$token"
        }
        val clauses = AudioEnvelopeController.buildClauseCurveSegments(speechText)
        if (clauses.isEmpty()) return false

        var allOk = true
        clauses.forEachIndexed { idx, clause ->
            val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val uid = if (idx == clauses.lastIndex) finalUtteranceId else "dhikr_part_${token}_$idx"
            applyVoiceProfileToTts(
                engine = engine,
                profile = pendingVoiceProfile,
                pitchOverride = (basePitch * clause.pitchMultiplier).coerceIn(0.58f, 1.42f),
                rateOverride = (baseRate * clause.rateMultiplier).coerceIn(0.60f, 1.25f)
            )
            val params = Bundle().apply {
                putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_ALARM)
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, clause.volume)
            }
            if (engine.speak(clause.text, mode, params, uid) != TextToSpeech.SUCCESS) {
                allOk = false
            }
        }
        return allOk
    }

    private fun scheduleSafetyTimeout(token: Long) {
        safetyTimeoutJob?.cancel()
        safetyTimeoutJob = serviceScope.launch {
            delay(60_000L)
            if (activeUtteranceToken == token) {
                stopCleanly(detachNotification = currentIsReminder)
            }
        }
    }

    private fun alarmAudioAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    private fun ensureAlarmVolumeAudible(isSalawat: Boolean) {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            val maxAlarm = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val currentAlarm = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            val floorRatio = if (isSalawat) 0.95f else 0.85f
            val targetFloor = (maxAlarm * floorRatio).toInt().coerceAtLeast(1)
            if (currentAlarm < targetFloor) {
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetFloor, 0)
            }
        } catch (_: SecurityException) {
            // Device DND settings may forbid programmatic volume raise.
        }
    }

    private fun attachLoudnessEnhancer(player: MediaPlayer, targetGainMb: Int) {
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
                .setAudioAttributes(alarmAudioAttributes())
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

    private fun releaseAllAudio() {
        alarmIntroCutoffJob?.cancel()
        alarmIntroCutoffJob = null
        safetyTimeoutJob?.cancel()
        safetyTimeoutJob = null
        releaseMediaPlayerOnly()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ttsReady = false
        waitingForTts = false
    }

    private fun acquirePlaybackWakeLock() {
        releasePlaybackWakeLock()
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        playbackWakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "miqat:dhikr_voice_service"
        ).apply {
            setReferenceCounted(false)
            runCatching { acquire(65_000L) }
        }
    }

    private fun releasePlaybackWakeLock() {
        runCatching {
            if (playbackWakeLock?.isHeld == true) {
                playbackWakeLock?.release()
            }
        }
        playbackWakeLock = null
    }

    private fun stopCleanly(detachNotification: Boolean) {
        _isSpeaking.value = false
        _activeTitle.value = null
        releaseAllAudio()
        abandonAudioFocus()
        releasePlaybackWakeLock()
        stopForeground(
            if (detachNotification) STOP_FOREGROUND_DETACH else STOP_FOREGROUND_REMOVE
        )
        stopSelf()
    }

    override fun onDestroy() {
        _isSpeaking.value = false
        _activeTitle.value = null
        releaseAllAudio()
        abandonAudioFocus()
        releasePlaybackWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_SPEAK_DHIKR = "com.example.action.SPEAK_DHIKR"
        const val ACTION_STOP = "com.example.action.STOP_DHIKR_VOICE"
        const val EXTRA_DHIKR_ID = "extra_dhikr_id"
        const val EXTRA_DHIKR_TITLE = "extra_dhikr_title"
        const val EXTRA_DHIKR_TEXT = "extra_dhikr_text"
        const val EXTRA_IS_REMINDER = "extra_is_reminder"
        const val EXTRA_DHIKR_VOICE_PROFILE = "extra_dhikr_voice_profile"
        private const val DHIKR_VOICE_NOTIFICATION_ID = 8999
        private const val HADITH_VOICE_ID_OFFSET = 1000

        private val PAREN_COUNT_REGEX = Regex("\\([^)]*(?:مرة|مرات|عشراً|عشر|[0-9\\u0660-\\u0669\\u06F0-\\u06F9]+)[^)]*\\)")
        private val WRITTEN_COUNT_REGEX = Regex(
            "(?:ثلاثاً|ثلاث|أربعاً|أربع|خمساً|خمس|سبعاً|سبع|عشراً|عشر|مائة|مئة|ألف)\\s*(?:مرات|مرة)?(?=$|[\\s\\p{P}])|مرة\\s+واحدة|(?:^|(?<=[\\s\\p{P}])|[0-9\\u0660-\\u0669\\u06F0-\\u06F9]+\\s*)(?:مرات|مرة)(?=$|[\\s\\p{P}])"
        )
        private val ANY_DIGITS_REGEX = Regex("[0-9\\u0660-\\u0669\\u06F0-\\u06F9]+")
        private val INDEX_PREFIX_REGEX = Regex("^\\s*(?:الذكر\\s*رقم|رقم)\\s*")
        private val MULTI_SPACE_REGEX = Regex("\\s+")

        /**
         * Strips repetition counts, digits, and numbering labels so TTS recites
         * strictly the pure Dhikr text only (never announcing counts or numbers like "10 مرات").
         */
        fun sanitizeDhikrTextForSpeechOnly(rawText: String): String {
            return rawText
                .replace("ﷺ", " صلى الله عليه وسلم ")
                .replace(PAREN_COUNT_REGEX, " ")
                .replace(WRITTEN_COUNT_REGEX, " ")
                .replace(ANY_DIGITS_REGEX, " ")
                .replace(INDEX_PREFIX_REGEX, "")
                .replace("•", " ")
                .replace(MULTI_SPACE_REGEX, " ")
                .trim()
                .trim('-', ':', '•', '/', '،', '.')
                .trim()
        }

        private val _isSpeaking = MutableStateFlow(false)
        val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

        private val _activeTitle = MutableStateFlow<String?>(null)
        val activeTitle: StateFlow<String?> = _activeTitle.asStateFlow()

        fun speakDhikr(
            context: Context,
            dhikrId: Int,
            title: String,
            dhikrText: String,
            isReminder: Boolean = false,
            voiceProfile: DhikrVoiceProfile = DhikrVoiceProfile.SALAWAT_PRIMARY_RECORDING
        ) {
            val intent = Intent(context, DhikrVoiceService::class.java).apply {
                action = ACTION_SPEAK_DHIKR
                putExtra(EXTRA_DHIKR_ID, dhikrId)
                putExtra(EXTRA_DHIKR_TITLE, title)
                putExtra(EXTRA_DHIKR_TEXT, dhikrText)
                putExtra(EXTRA_IS_REMINDER, isReminder)
                putExtra(EXTRA_DHIKR_VOICE_PROFILE, voiceProfile.name)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopSpeaking(context: Context) {
            val intent = Intent(context, DhikrVoiceService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
