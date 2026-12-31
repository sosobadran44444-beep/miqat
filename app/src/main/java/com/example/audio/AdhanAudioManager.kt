package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.R
import com.example.alarm.MiqatNotificationHelper
import com.example.domain.model.AdhanVoice
import com.example.util.NetworkUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

data class AdhanLibraryState(
    val downloadedVoiceIds: Set<String> = emptySet(),
    val downloadingVoiceId: String? = null,
    val previewingVoiceId: String? = null,
    val isPreviewBuffering: Boolean = false,
    val errorMessage: String? = null
) {
    fun isDownloaded(voice: AdhanVoice): Boolean =
        voice.isBundledOfflineOnly || voice.name in downloadedVoiceIds

    fun isDownloading(voice: AdhanVoice): Boolean =
        downloadingVoiceId == voice.name

    fun isPreviewing(voice: AdhanVoice): Boolean =
        previewingVoiceId == voice.name
}

class AdhanAudioManager(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var downloadJob: Job? = null
    private var envelopeJob: Job? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsFailed = false
    private var pendingTtsVoice: AdhanVoice? = null
    private var pendingTtsFajr = false
    private var previewToken: Long = 0L

    private val _libraryState = MutableStateFlow(
        AdhanLibraryState(downloadedVoiceIds = scanDownloadedVoices(appContext))
    )
    val libraryState: StateFlow<AdhanLibraryState> = _libraryState.asStateFlow()

    fun refreshDownloadedVoices() {
        _libraryState.value = _libraryState.value.copy(
            downloadedVoiceIds = scanDownloadedVoices(appContext)
        )
    }

    fun previewVoice(
        voice: AdhanVoice,
        preferFajr: Boolean = false,
        offlineOnlyMode: Boolean = false
    ) {
        if (_libraryState.value.previewingVoiceId == voice.name) {
            stopPreview()
            return
        }

        stopPreview()
        requestAudioFocus()

        if (voice.isBundledOfflineOnly) {
            playOfflineVoicePreview(voice, preferFajr)
            return
        }

        val cached = getOfflineFile(appContext, voice, preferFajr)
        if (cached != null) {
            playLocalPreviewFile(voice, cached)
            return
        }

        if (offlineOnlyMode || !NetworkUtils.hasInternetConnection(appContext)) {
            playOfflineVoicePreview(voice, preferFajr)
            return
        }

        val urls = voice.streamCandidates(preferFajr)
        streamPreviewWithFallback(voice, urls, index = 0, preferFajr = preferFajr)
    }

    fun stopPreview() {
        previewToken++
        pendingTtsVoice = null
        releasePlayer()
        abandonAudioFocus()
        _libraryState.value = _libraryState.value.copy(
            previewingVoiceId = null,
            isPreviewBuffering = false
        )
    }

    fun downloadVoice(
        voice: AdhanVoice,
        onComplete: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        if (voice.isBundledOfflineOnly) {
            onComplete(true, "الأذان الصوتي المدمج متاح دائماً بدون تحميل أو إنترنت")
            return
        }
        val mainTarget = primaryVoiceFile(appContext, voice)
        if (mainTarget.exists() && mainTarget.length() > 2048L) {
            refreshDownloadedVoices()
            onComplete(true, "صوت ${voice.arabicName} محفوظ بالفعل للعمل بدون نت")
            return
        }
        if (!NetworkUtils.hasInternetConnection(appContext)) {
            onComplete(false, "يلزم اتصال بالإنترنت لتحميل تسجيل المؤذن؛ الصوت المدمج يعمل دائماً بدون نت")
            return
        }
        if (downloadJob?.isActive == true) {
            onComplete(false, "جاري تحميل صوت مؤذن آخر حالياً")
            return
        }

        _libraryState.value = _libraryState.value.copy(
            downloadingVoiceId = voice.name,
            errorMessage = null
        )
        downloadJob = scope.launch {
            val ok = withContext(Dispatchers.IO) {
                val mainOk = downloadFromCandidateUrls(
                    urls = listOfNotNull(
                        voice.primaryUrl.takeIf { it.isNotBlank() },
                        voice.mirrorUrl.takeIf { it.isNotBlank() }
                    ),
                    targetFile = mainTarget
                )
                if (mainOk && voice.fajrUrl.isNotBlank() && voice.fajrUrl != voice.primaryUrl) {
                    val fajrTarget = fajrVoiceFile(appContext, voice)
                    downloadFromCandidateUrls(listOf(voice.fajrUrl), fajrTarget)
                }
                mainOk
            }
            _libraryState.value = _libraryState.value.copy(
                downloadingVoiceId = null,
                downloadedVoiceIds = scanDownloadedVoices(appContext)
            )
            if (ok) {
                onComplete(true, "تم حفظ ${voice.arabicName} للعمل بدون إنترنت")
            } else {
                onComplete(false, "تعذر تحميل ملف الأذان؛ تأكد من الاتصال وحاول مجدداً")
            }
        }
    }

    fun deleteDownloadedVoice(voice: AdhanVoice) {
        if (voice.isBundledOfflineOnly) return
        if (_libraryState.value.previewingVoiceId == voice.name) {
            stopPreview()
        }
        primaryVoiceFile(appContext, voice).let { if (it.exists()) it.delete() }
        fajrVoiceFile(appContext, voice).let { if (it.exists()) it.delete() }
        refreshDownloadedVoices()
    }

    fun clearError() {
        _libraryState.value = _libraryState.value.copy(errorMessage = null)
    }

    private fun playOfflineVoicePreview(voice: AdhanVoice, preferFajr: Boolean) {
        val currentToken = ++previewToken
        pendingTtsVoice = null
        pendingTtsFajr = preferFajr

        _libraryState.value = _libraryState.value.copy(
            previewingVoiceId = voice.name,
            isPreviewBuffering = false,
            errorMessage = null
        )

        if (voice.usesPhoneAlarmRingtone) {
            val alarmUri = MiqatNotificationHelper.resolvePhoneAlarmUri(appContext, R.raw.adhan_chime)
            val alarmPlayer = runCatching {
                MediaPlayer().apply {
                    setAudioAttributes(alarmAudioAttributes())
                    setDataSource(appContext, alarmUri)
                    setVolume(AudioEnvelopeController.START_FLOOR_GAIN, AudioEnvelopeController.START_FLOOR_GAIN)
                    prepare()
                }
            }.getOrNull()
            if (alarmPlayer != null) {
                mediaPlayer = alarmPlayer
                attachLoudnessEnhancer(alarmPlayer)
                AudioEnvelopeController.applyInitialEnvelope(alarmPlayer, loudnessEnhancer)
                alarmPlayer.setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (mediaPlayer === mp) mediaPlayer = null
                    if (previewToken == currentToken) stopPreview()
                }
                alarmPlayer.setOnErrorListener { _, _, _ ->
                    if (previewToken == currentToken) {
                        releasePlayer()
                        playBundledChimePreviewFallback(voice, currentToken)
                    }
                    true
                }
                alarmPlayer.start()
                envelopeJob = AudioEnvelopeController.launchMediaPlayerCurve(
                    scope = scope,
                    player = alarmPlayer,
                    style = AudioCurveStyle.ADHAN,
                    enhancer = loudnessEnhancer,
                    peakGainMb = 900
                )
                return
            }
        }

        val bundledRes = voice.bundledResFor(preferFajr)
        val player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(alarmAudioAttributes())
                val afd = appContext.resources.openRawResourceFd(bundledRes)
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setVolume(AudioEnvelopeController.START_FLOOR_GAIN, AudioEnvelopeController.START_FLOOR_GAIN)
                prepare()
            }
        }.getOrNull()

        if (player == null) {
            playBundledChimePreviewFallback(voice, currentToken)
            return
        }

        mediaPlayer = player
        attachLoudnessEnhancer(player)
        AudioEnvelopeController.applyInitialEnvelope(player, loudnessEnhancer)
        player.setOnCompletionListener { mp ->
            runCatching { mp.release() }
            if (mediaPlayer === mp) mediaPlayer = null
            if (previewToken == currentToken) stopPreview()
        }
        player.setOnErrorListener { _, _, _ ->
            if (previewToken == currentToken) {
                releasePlayer()
                playBundledChimePreviewFallback(voice, currentToken)
            }
            true
        }
        player.start()
        envelopeJob = AudioEnvelopeController.launchMediaPlayerCurve(
            scope = scope,
            player = player,
            style = AudioCurveStyle.ADHAN,
            enhancer = loudnessEnhancer,
            peakGainMb = 900
        )
    }

    private fun ensureTtsInitialized(token: Long) {
        if (tts != null || ttsFailed) return
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                scope.launch {
                    if (status == TextToSpeech.SUCCESS) {
                        val engine = tts ?: return@launch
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
                            engine.setAudioAttributes(alarmAudioAttributes())
                            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                                override fun onStart(utteranceId: String?) = Unit
                                override fun onDone(utteranceId: String?) {
                                    scope.launch {
                                        if (utteranceId == "adhan_preview_$previewToken") {
                                            stopPreview()
                                        }
                                    }
                                }
                                @Deprecated("Deprecated in Java")
                                override fun onError(utteranceId: String?) {
                                    scope.launch {
                                        if (utteranceId == "adhan_preview_$previewToken") {
                                            stopPreview()
                                        }
                                    }
                                }
                            })
                            val pending = pendingTtsVoice
                            if (pending != null && mediaPlayer == null && previewToken == token) {
                                if (!speakVoicePreview(pending, pendingTtsFajr, token)) {
                                    playBundledChimePreviewFallback(pending, token)
                                }
                            }
                            return@launch
                        }
                    }
                    ttsReady = false
                    ttsFailed = true
                    val pending = pendingTtsVoice
                    if (pending != null && mediaPlayer == null && previewToken == token) {
                        playBundledChimePreviewFallback(pending, token)
                    }
                }
            }
        }.onFailure {
            ttsFailed = true
        }
    }

    private fun speakVoicePreview(voice: AdhanVoice, preferFajr: Boolean, token: Long): Boolean {
        val engine = tts
        if (!ttsReady || engine == null) return false
        val spoken = buildString {
            append("معاينة ")
            append(voice.arabicName)
            append(". الله أكبر، الله أكبر، أشهد أن لا إله إلا الله، ")
            append("أشهد أن محمداً رسول الله، حي على الصلاة، حي على الفلاح، ")
            if (preferFajr) {
                append("الصلاة خير من النوم، ")
            }
            append("الله أكبر، الله أكبر، لا إله إلا الله.")
        }
        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_ALARM)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        val res = engine.speak(spoken, TextToSpeech.QUEUE_FLUSH, params, "adhan_preview_$token")
        return res == TextToSpeech.SUCCESS
    }

    private fun playBundledChimePreviewFallback(voice: AdhanVoice, token: Long) {
        if (previewToken != token) return
        _libraryState.value = _libraryState.value.copy(
            previewingVoiceId = voice.name,
            isPreviewBuffering = false,
            errorMessage = null
        )
        val fallbackRes = voice.bundledResFor(pendingTtsFajr)
        val player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(alarmAudioAttributes())
                val afd = appContext.resources.openRawResourceFd(fallbackRes)
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setVolume(AudioEnvelopeController.START_FLOOR_GAIN, AudioEnvelopeController.START_FLOOR_GAIN)
                prepare()
            }
        }.getOrNull()
        if (player == null) {
            stopPreview()
            return
        }
        player.setOnCompletionListener {
            if (previewToken == token) stopPreview()
        }
        player.setOnErrorListener { _, _, _ ->
            if (previewToken == token) stopPreview()
            true
        }
        mediaPlayer = player
        attachLoudnessEnhancer(player)
        AudioEnvelopeController.applyInitialEnvelope(player, loudnessEnhancer)
        player.start()
        envelopeJob = AudioEnvelopeController.launchMediaPlayerCurve(
            scope = scope,
            player = player,
            style = AudioCurveStyle.ADHAN,
            enhancer = loudnessEnhancer,
            peakGainMb = 900
        )
    }

    private fun playLocalPreviewFile(voice: AdhanVoice, file: File) {
        _libraryState.value = _libraryState.value.copy(
            previewingVoiceId = voice.name,
            isPreviewBuffering = true,
            errorMessage = null
        )
        val player = MediaPlayer()
        mediaPlayer = player
        runCatching {
            player.setAudioAttributes(alarmAudioAttributes())
            player.setDataSource(file.absolutePath)
            player.setVolume(AudioEnvelopeController.START_FLOOR_GAIN, AudioEnvelopeController.START_FLOOR_GAIN)
            player.setOnPreparedListener { mp ->
                if (mediaPlayer !== mp) return@setOnPreparedListener
                attachLoudnessEnhancer(mp)
                AudioEnvelopeController.applyInitialEnvelope(mp, loudnessEnhancer)
                mp.start()
                envelopeJob?.cancel()
                envelopeJob = AudioEnvelopeController.launchMediaPlayerCurve(
                    scope = scope,
                    player = mp,
                    style = AudioCurveStyle.ADHAN,
                    enhancer = loudnessEnhancer,
                    peakGainMb = 900
                )
                _libraryState.value = _libraryState.value.copy(
                    previewingVoiceId = voice.name,
                    isPreviewBuffering = false
                )
            }
            player.setOnCompletionListener { mp ->
                if (mediaPlayer === mp) stopPreview()
            }
            player.setOnErrorListener { mp, _, _ ->
                if (mediaPlayer === mp) {
                    releasePlayer()
                    playOfflineVoicePreview(voice, preferFajr = false)
                }
                true
            }
            player.prepareAsync()
        }.onFailure {
            playOfflineVoicePreview(voice, preferFajr = false)
        }
    }

    private fun streamPreviewWithFallback(
        voice: AdhanVoice,
        urls: List<String>,
        index: Int,
        preferFajr: Boolean
    ) {
        val url = urls.getOrNull(index) ?: run {
            playOfflineVoicePreview(voice, preferFajr)
            return
        }
        _libraryState.value = _libraryState.value.copy(
            previewingVoiceId = voice.name,
            isPreviewBuffering = true,
            errorMessage = null
        )
        val player = MediaPlayer()
        mediaPlayer = player
        runCatching {
            player.setAudioAttributes(alarmAudioAttributes())
            player.setDataSource(url)
            player.setVolume(AudioEnvelopeController.START_FLOOR_GAIN, AudioEnvelopeController.START_FLOOR_GAIN)
            player.setOnPreparedListener { mp ->
                if (mediaPlayer !== mp) return@setOnPreparedListener
                attachLoudnessEnhancer(mp)
                AudioEnvelopeController.applyInitialEnvelope(mp, loudnessEnhancer)
                mp.start()
                envelopeJob?.cancel()
                envelopeJob = AudioEnvelopeController.launchMediaPlayerCurve(
                    scope = scope,
                    player = mp,
                    style = AudioCurveStyle.ADHAN,
                    enhancer = loudnessEnhancer,
                    peakGainMb = 900
                )
                _libraryState.value = _libraryState.value.copy(
                    previewingVoiceId = voice.name,
                    isPreviewBuffering = false
                )
            }
            player.setOnCompletionListener { mp ->
                if (mediaPlayer === mp) stopPreview()
            }
            player.setOnErrorListener { mp, _, _ ->
                if (mediaPlayer !== mp) return@setOnErrorListener true
                releasePlayer()
                if (index + 1 < urls.size) {
                    streamPreviewWithFallback(voice, urls, index + 1, preferFajr)
                } else {
                    playOfflineVoicePreview(voice, preferFajr)
                }
                true
            }
            player.prepareAsync()
        }.onFailure {
            releasePlayer()
            if (index + 1 < urls.size) {
                streamPreviewWithFallback(voice, urls, index + 1, preferFajr)
            } else {
                playOfflineVoicePreview(voice, preferFajr)
            }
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

    private fun releasePlayer() {
        envelopeJob?.cancel()
        envelopeJob = null
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        runCatching { tts?.stop() }
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.reset() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }

    private fun alarmAudioAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    private fun requestAudioFocus() {
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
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
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
        }
    }

    companion object {
        private const val ADHAN_DIR = "adhan_voices"

        private fun voiceDir(context: Context): File {
            val dir = File(context.filesDir, ADHAN_DIR)
            if (!dir.exists()) dir.mkdirs()
            return dir
        }

        fun primaryVoiceFile(context: Context, voice: AdhanVoice): File =
            File(voiceDir(context), "${voice.name.lowercase()}.mp3")

        fun fajrVoiceFile(context: Context, voice: AdhanVoice): File =
            File(voiceDir(context), "${voice.name.lowercase()}_fajr.mp3")

        fun getOfflineFile(context: Context, voice: AdhanVoice, preferFajr: Boolean): File? {
            if (voice.isBundledOfflineOnly) return null
            if (preferFajr) {
                val fajr = fajrVoiceFile(context, voice)
                if (fajr.exists() && fajr.length() > 2048L) return fajr
            }
            val main = primaryVoiceFile(context, voice)
            return if (main.exists() && main.length() > 2048L) main else null
        }

        fun scanDownloadedVoices(context: Context): Set<String> {
            val dir = File(context.filesDir, ADHAN_DIR)
            if (!dir.exists()) return emptySet()
            return AdhanVoice.entries
                .filter { voice ->
                    !voice.isBundledOfflineOnly &&
                        primaryVoiceFile(context, voice).let { it.exists() && it.length() > 2048L }
                }
                .map { it.name }
                .toSet()
        }

        private val downloadClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(45, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        }

        private fun downloadFromCandidateUrls(urls: List<String>, targetFile: File): Boolean {
            val tempFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
            for (urlStr in urls) {
                try {
                    val request = Request.Builder()
                        .url(urlStr)
                        .header("User-Agent", "Mozilla/5.0 (Android; Mobile) ShawamilAlAman/1.0")
                        .build()
                    downloadClient.newCall(request).execute().use { response ->
                        val contentType = response.header("Content-Type").orEmpty().lowercase(Locale.US)
                        val isErrorPage = contentType.contains("text/html") ||
                            contentType.contains("application/xml") ||
                            contentType.contains("text/plain")
                        if (response.isSuccessful && !isErrorPage) {
                            response.body?.byteStream()?.use { input ->
                                FileOutputStream(tempFile).use { output ->
                                    input.copyTo(output, bufferSize = 16 * 1024)
                                }
                            }
                            if (tempFile.length() > 4096L) {
                                if (targetFile.exists()) targetFile.delete()
                                if (tempFile.renameTo(targetFile)) {
                                    return true
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                    if (tempFile.exists()) tempFile.delete()
                }
            }
            if (tempFile.exists()) tempFile.delete()
            return false
        }
    }
}
