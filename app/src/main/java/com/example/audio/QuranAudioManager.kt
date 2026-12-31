package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.local.AyahEntity
import com.example.data.local.QuranSeedData
import com.example.domain.model.QuranReciter
import com.example.domain.model.QuranRepeatMode
import com.example.domain.model.QuranSleepTimerOption
import com.example.util.NetworkUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

data class QuranDownloadTask(
    val surahNumber: Int,
    val reciter: QuranReciter
) {
    val key: String get() = QuranAudioState.keyFor(surahNumber, reciter)
}

data class QuranAudioState(
    val surahNumber: Int? = null,
    val surahNameArabic: String = "",
    val reciter: QuranReciter = QuranReciter.ALAFASY,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val activeAyahNumber: Int? = null,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: QuranRepeatMode = QuranRepeatMode.AUTO_NEXT,
    val sleepTimerOption: QuranSleepTimerOption = QuranSleepTimerOption.OFF,
    val sleepTimerRemainingSec: Int = 0,
    val isPlayingOfflineFile: Boolean = false,
    val isUsingOfflineTts: Boolean = false,
    val downloadedSurahKeys: Set<String> = emptySet(),
    val downloadedSizesBytes: Map<String, Long> = emptyMap(),
    val downloadingSurahKey: String? = null,
    val downloadProgress: Float = 0f,
    val downloadQueueKeys: List<String> = emptyList(),
    val errorMessage: String? = null
) {
    val isActive: Boolean
        get() = surahNumber != null && (isPlaying || isBuffering || durationMs > 0 || isUsingOfflineTts)

    val totalDownloadedBytes: Long
        get() = downloadedSizesBytes.values.sum()

    fun isDownloaded(surahNumber: Int, reciter: QuranReciter): Boolean =
        keyFor(surahNumber, reciter) in downloadedSurahKeys

    fun isDownloading(surahNumber: Int, reciter: QuranReciter): Boolean =
        downloadingSurahKey == keyFor(surahNumber, reciter)

    fun isQueued(surahNumber: Int, reciter: QuranReciter): Boolean =
        keyFor(surahNumber, reciter) in downloadQueueKeys

    fun fileSizeBytes(surahNumber: Int, reciter: QuranReciter): Long =
        downloadedSizesBytes[keyFor(surahNumber, reciter)] ?: 0L

    fun downloadedCountFor(reciter: QuranReciter): Int {
        val prefix = "${reciter.name}_"
        return downloadedSurahKeys.count { it.startsWith(prefix) }
    }

    fun storageBytesFor(reciter: QuranReciter): Long {
        val prefix = "${reciter.name}_"
        return downloadedSizesBytes.entries
            .filter { it.key.startsWith(prefix) }
            .sumOf { it.value }
    }

    companion object {
        fun keyFor(surahNumber: Int, reciter: QuranReciter): String =
            "${reciter.name}_$surahNumber"

        fun parseKey(key: String): Pair<QuranReciter, Int>? {
            val splitIdx = key.lastIndexOf('_')
            if (splitIdx <= 0 || splitIdx >= key.lastIndex) return null
            val reciterName = key.substring(0, splitIdx)
            val surahNum = key.substring(splitIdx + 1).toIntOrNull() ?: return null
            val reciter = QuranReciter.entries.firstOrNull { it.name == reciterName } ?: return null
            return reciter to surahNum
        }
    }
}

class QuranAudioManager(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var downloadWorkerJob: Job? = null
    private var activeHttpCall: Call? = null
    private var sleepTimerJob: Job? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var wasPausedByTransientFocus = false
    private var isDucked = false

    private val downloadQueue = ArrayDeque<Pair<QuranDownloadTask, (Boolean, String) -> Unit>>()

    private var tts: TextToSpeech? = null
    private var ttsInitialized = false
    private var ttsPaused = false
    private var ttsAyahIndex = 0
    private var ttsPendingStart = false

    private var cachedAyahPlaylist: List<AyahEntity> = emptyList()
    private var ayahPlaylistIndex: Int = -1
    private var currentSurahNumber: Int = 1
    private var currentSurahName: String = ""
    private var currentReciter: QuranReciter = QuranReciter.ALAFASY
    private var currentPlaybackSpeed: Float = 1.0f
    private var currentRepeatMode: QuranRepeatMode = QuranRepeatMode.AUTO_NEXT
    private var isSingleAyahMode: Boolean = false
    private var currentOfflineOnlyMode: Boolean = false

    private val initialScan = scanDownloadedSurahsWithSizes()
    private val _audioState = MutableStateFlow(
        QuranAudioState(
            downloadedSurahKeys = initialScan.keys,
            downloadedSizesBytes = initialScan
        )
    )
    val audioState: StateFlow<QuranAudioState> = _audioState.asStateFlow()

    init {
        QuranPlaybackService.attachManager(this)
    }

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                wasPausedByTransientFocus = false
                if (_audioState.value.isPlaying) {
                    togglePlayPause()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (_audioState.value.isPlaying) {
                    wasPausedByTransientFocus = true
                    togglePlayPause()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                isDucked = true
                runCatching { mediaPlayer?.setVolume(0.25f, 0.25f) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                if (isDucked) {
                    isDucked = false
                    runCatching { mediaPlayer?.setVolume(1.0f, 1.0f) }
                }
                if (wasPausedByTransientFocus && !_audioState.value.isPlaying && _audioState.value.surahNumber != null) {
                    wasPausedByTransientFocus = false
                    togglePlayPause()
                }
            }
        }
    }

    fun refreshDownloadedSurahs() {
        val scanned = scanDownloadedSurahsWithSizes()
        _audioState.value = _audioState.value.copy(
            downloadedSurahKeys = scanned.keys,
            downloadedSizesBytes = scanned
        )
    }

    fun playSurah(
        surahNumber: Int,
        surahNameArabic: String,
        reciter: QuranReciter,
        ayahs: List<AyahEntity> = emptyList(),
        offlineOnlyMode: Boolean = false
    ) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val resolvedName = surahNameArabic.ifBlank {
            QuranSeedData.allSurahs.getOrNull(safeSurah - 1)?.nameArabic ?: "سورة $safeSurah"
        }
        currentSurahNumber = safeSurah
        currentSurahName = resolvedName
        currentReciter = reciter
        cachedAyahPlaylist = ayahs
        ayahPlaylistIndex = -1
        isSingleAyahMode = false
        currentOfflineOnlyMode = offlineOnlyMode
        wasPausedByTransientFocus = false

        val localFile = surahAudioFile(safeSurah, reciter)
        if (localFile.exists() && localFile.length() > 1024L) {
            startLocalFilePlayback(localFile, safeSurah, resolvedName, reciter)
            return
        }

        if (offlineOnlyMode || !NetworkUtils.hasInternetConnection(appContext)) {
            if (ayahs.isNotEmpty()) {
                startOfflineTtsPlaylist(ayahs, startIndex = 0, activeSingleAyah = false)
            } else {
                _audioState.value = _audioState.value.copy(
                    surahNumber = safeSurah,
                    surahNameArabic = resolvedName,
                    reciter = reciter,
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "لا يوجد اتصال؛ حمّل السورة مسبقاً للاستماع بدون نت"
                )
            }
            return
        }

        val candidateUrls = listOf(
            reciter.surahPrimaryUrl(safeSurah),
            reciter.surahMirrorUrl(safeSurah)
        )
        startUrlWithFallback(
            urls = candidateUrls,
            urlIndex = 0,
            activeAyah = null,
            allowAyahFallback = ayahs.isNotEmpty()
        )
    }

    fun playNextSurah() {
        val current = _audioState.value.surahNumber ?: currentSurahNumber
        val next = if (current >= 114) 1 else current + 1
        val nextMeta = QuranSeedData.allSurahs.getOrNull(next - 1) ?: return
        playSurah(
            surahNumber = nextMeta.number,
            surahNameArabic = nextMeta.nameArabic,
            reciter = currentReciter,
            ayahs = emptyList(),
            offlineOnlyMode = currentOfflineOnlyMode
        )
    }

    fun playPreviousSurah() {
        val current = _audioState.value.surahNumber ?: currentSurahNumber
        // If already > 5 seconds into the Surah, restart the current Surah first.
        if (!_audioState.value.isUsingOfflineTts && _audioState.value.positionMs > 5_000) {
            seekTo(0)
            return
        }
        val prev = if (current <= 1) 114 else current - 1
        val prevMeta = QuranSeedData.allSurahs.getOrNull(prev - 1) ?: return
        playSurah(
            surahNumber = prevMeta.number,
            surahNameArabic = prevMeta.nameArabic,
            reciter = currentReciter,
            ayahs = emptyList(),
            offlineOnlyMode = currentOfflineOnlyMode
        )
    }

    fun playSingleAyah(
        surahNumber: Int,
        surahNameArabic: String,
        ayah: AyahEntity,
        reciter: QuranReciter,
        offlineOnlyMode: Boolean = false
    ) {
        currentSurahNumber = surahNumber
        currentSurahName = surahNameArabic
        currentReciter = reciter
        cachedAyahPlaylist = listOf(ayah)
        ayahPlaylistIndex = -1
        isSingleAyahMode = true
        currentOfflineOnlyMode = offlineOnlyMode

        if (offlineOnlyMode || !NetworkUtils.hasInternetConnection(appContext)) {
            startOfflineTtsPlaylist(listOf(ayah), startIndex = 0, activeSingleAyah = true)
            return
        }

        startUrlWithFallback(
            urls = listOf(
                reciter.ayahPrimaryUrl(ayah.surahNumber, ayah.numberInSurah),
                reciter.ayahAudioUrl(ayah.numberGlobal)
            ),
            urlIndex = 0,
            activeAyah = ayah.numberInSurah,
            allowAyahFallback = false
        )
    }

    fun downloadSurahForOffline(
        surahNumber: Int,
        reciter: QuranReciter,
        onComplete: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val key = QuranAudioState.keyFor(safeSurah, reciter)
        val targetFile = surahAudioFile(safeSurah, reciter)
        if (targetFile.exists() && targetFile.length() > 1024L) {
            refreshDownloadedSurahs()
            onComplete(true, "التلاوة محفوظة بالفعل للاستماع بدون نت")
            return
        }
        if (!NetworkUtils.hasInternetConnection(appContext)) {
            onComplete(false, "يلزم اتصال بالإنترنت لتحميل التلاوة أول مرة")
            return
        }
        if (_audioState.value.downloadingSurahKey == key ||
            downloadQueue.any { it.first.key == key }
        ) {
            onComplete(false, "السورة مضافة بالفعل لقائمة التحميل")
            return
        }

        downloadQueue.addLast(QuranDownloadTask(safeSurah, reciter) to onComplete)
        _audioState.value = _audioState.value.copy(
            downloadQueueKeys = downloadQueue.map { it.first.key }
        )
        processNextDownloadInQueue()
    }

    fun enqueueBatchDownloads(
        surahNumbers: List<Int>,
        reciter: QuranReciter,
        onSummary: (String) -> Unit = {}
    ) {
        if (!NetworkUtils.hasInternetConnection(appContext)) {
            onSummary("يلزم اتصال بالإنترنت لبدء التحميل الجماعي")
            return
        }
        var addedCount = 0
        for (sNum in surahNumbers.distinct()) {
            val safe = sNum.coerceIn(1, 114)
            val key = QuranAudioState.keyFor(safe, reciter)
            val target = surahAudioFile(safe, reciter)
            val alreadyExists = target.exists() && target.length() > 1024L
            val alreadyActive = _audioState.value.downloadingSurahKey == key
            val alreadyQueued = downloadQueue.any { it.first.key == key }
            if (!alreadyExists && !alreadyActive && !alreadyQueued) {
                downloadQueue.addLast(QuranDownloadTask(safe, reciter) to { _, _ -> })
                addedCount++
            }
        }
        _audioState.value = _audioState.value.copy(
            downloadQueueKeys = downloadQueue.map { it.first.key }
        )
        if (addedCount > 0) {
            onSummary("تمت إضافة $addedCount سورة إلى قائمة التحميل")
            processNextDownloadInQueue()
        } else {
            onSummary("جميع السور المختارة محفوظة بالفعل أو قيد التحميل")
        }
    }

    fun cancelActiveDownload() {
        downloadQueue.clear()
        runCatching { activeHttpCall?.cancel() }
        activeHttpCall = null
        downloadWorkerJob?.cancel()
        downloadWorkerJob = null
        val scanned = scanDownloadedSurahsWithSizes()
        _audioState.value = _audioState.value.copy(
            downloadingSurahKey = null,
            downloadProgress = 0f,
            downloadQueueKeys = emptyList(),
            downloadedSurahKeys = scanned.keys,
            downloadedSizesBytes = scanned
        )
    }

    private fun processNextDownloadInQueue() {
        if (downloadWorkerJob?.isActive == true) return
        val nextEntry = downloadQueue.removeFirstOrNull() ?: run {
            _audioState.value = _audioState.value.copy(
                downloadingSurahKey = null,
                downloadProgress = 0f,
                downloadQueueKeys = emptyList()
            )
            return
        }
        val (task, callback) = nextEntry
        val targetFile = surahAudioFile(task.surahNumber, task.reciter)
        _audioState.value = _audioState.value.copy(
            downloadingSurahKey = task.key,
            downloadProgress = 0f,
            downloadQueueKeys = downloadQueue.map { it.first.key }
        )

        downloadWorkerJob = scope.launch {
            var ok = false
            try {
                ok = withContext(Dispatchers.IO) {
                    val urls = listOf(
                        task.reciter.surahPrimaryUrl(task.surahNumber),
                        task.reciter.surahMirrorUrl(task.surahNumber)
                    )
                    downloadFromCandidateUrls(urls, targetFile) { progress ->
                        _audioState.value = _audioState.value.copy(downloadProgress = progress)
                    }
                }
            } catch (_: CancellationException) {
                ok = false
            }

            val scanned = scanDownloadedSurahsWithSizes()
            _audioState.value = _audioState.value.copy(
                downloadingSurahKey = null,
                downloadProgress = 0f,
                downloadQueueKeys = downloadQueue.map { it.first.key },
                downloadedSurahKeys = scanned.keys,
                downloadedSizesBytes = scanned
            )

            if (ok) {
                val surahName = QuranSeedData.allSurahs.getOrNull(task.surahNumber - 1)?.nameArabic
                    ?: "السورة"
                callback(true, "تم حفظ $surahName للاستماع بدون نت")
            } else {
                callback(false, "تعذر تحميل ملف التلاوة؛ تحقق من الاتصال وحاول مجدداً")
            }

            downloadWorkerJob = null
            if (downloadQueue.isNotEmpty()) {
                processNextDownloadInQueue()
            }
        }
    }

    fun deleteDownloadedSurah(surahNumber: Int, reciter: QuranReciter) {
        val f = surahAudioFile(surahNumber, reciter)
        if (f.exists()) f.delete()
        refreshDownloadedSurahs()
    }

    fun deleteAllDownloadsForReciter(reciter: QuranReciter) {
        val dir = File(appContext.filesDir, "quran_audio/${reciter.islamicId}")
        if (dir.exists()) {
            dir.listFiles()?.forEach { it.delete() }
        }
        refreshDownloadedSurahs()
    }

    fun togglePlayPause() {
        if (_audioState.value.isUsingOfflineTts) {
            if (_audioState.value.isPlaying) {
                ttsPaused = true
                runCatching { tts?.stop() }
                _audioState.value = _audioState.value.copy(isPlaying = false)
                syncForegroundService()
            } else if (cachedAyahPlaylist.isNotEmpty()) {
                ttsPaused = false
                startOfflineTtsPlaylist(
                    ayahs = cachedAyahPlaylist,
                    startIndex = ttsAyahIndex.coerceIn(0, cachedAyahPlaylist.lastIndex),
                    activeSingleAyah = isSingleAyahMode
                )
            }
            return
        }

        val player = mediaPlayer
        if (player == null) {
            val activeSurah = _audioState.value.surahNumber ?: return
            playSurah(
                surahNumber = activeSurah,
                surahNameArabic = _audioState.value.surahNameArabic,
                reciter = _audioState.value.reciter,
                ayahs = cachedAyahPlaylist,
                offlineOnlyMode = currentOfflineOnlyMode
            )
            return
        }
        runCatching {
            if (player.isPlaying) {
                player.pause()
                stopProgressTicker()
                _audioState.value = _audioState.value.copy(
                    isPlaying = false,
                    positionMs = player.currentPosition
                )
            } else {
                requestAudioFocus()
                applySpeedToPlayer(player, currentPlaybackSpeed)
                player.start()
                startProgressTicker()
                _audioState.value = _audioState.value.copy(isPlaying = true)
            }
            syncForegroundService()
        }
    }

    fun seekTo(positionMs: Int) {
        if (_audioState.value.isUsingOfflineTts) return
        val player = mediaPlayer ?: return
        runCatching {
            val maxDur = player.duration.coerceAtLeast(0)
            val clamped = positionMs.coerceIn(0, maxDur)
            player.seekTo(clamped)
            _audioState.value = _audioState.value.copy(positionMs = clamped)
            syncForegroundService()
        }
    }

    fun seekRelative(deltaMs: Int) {
        if (_audioState.value.isUsingOfflineTts) return
        val player = mediaPlayer ?: return
        runCatching {
            val target = (player.currentPosition + deltaMs).coerceIn(0, player.duration.coerceAtLeast(0))
            player.seekTo(target)
            _audioState.value = _audioState.value.copy(positionMs = target)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 2.0f)
        currentPlaybackSpeed = clamped
        _audioState.value = _audioState.value.copy(playbackSpeed = clamped)
        mediaPlayer?.let { applySpeedToPlayer(it, clamped) }
        runCatching { tts?.setSpeechRate((0.90f * clamped).coerceIn(0.55f, 1.85f)) }
        syncForegroundService()
    }

    fun cyclePlaybackSpeed() {
        val speeds = QuranAudioFormatters.supportedSpeeds
        val idx = speeds.indexOfFirst { kotlin.math.abs(it - currentPlaybackSpeed) < 0.05f }
        val next = speeds[(idx + 1) % speeds.size]
        setPlaybackSpeed(next)
    }

    fun setRepeatMode(mode: QuranRepeatMode) {
        currentRepeatMode = mode
        _audioState.value = _audioState.value.copy(repeatMode = mode)
    }

    fun cycleRepeatMode() {
        setRepeatMode(currentRepeatMode.next())
    }

    fun setSleepTimer(option: QuranSleepTimerOption) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        if (option == QuranSleepTimerOption.OFF) {
            _audioState.value = _audioState.value.copy(
                sleepTimerOption = QuranSleepTimerOption.OFF,
                sleepTimerRemainingSec = 0
            )
            return
        }
        if (option == QuranSleepTimerOption.END_OF_SURAH) {
            _audioState.value = _audioState.value.copy(
                sleepTimerOption = QuranSleepTimerOption.END_OF_SURAH,
                sleepTimerRemainingSec = 0
            )
            return
        }

        val totalSeconds = option.minutes * 60
        _audioState.value = _audioState.value.copy(
            sleepTimerOption = option,
            sleepTimerRemainingSec = totalSeconds
        )
        sleepTimerJob = scope.launch {
            var remaining = totalSeconds
            while (isActive && remaining > 0) {
                delay(1000L)
                remaining--
                _audioState.value = _audioState.value.copy(sleepTimerRemainingSec = remaining)
            }
            if (isActive && remaining <= 0) {
                _audioState.value = _audioState.value.copy(
                    sleepTimerOption = QuranSleepTimerOption.OFF,
                    sleepTimerRemainingSec = 0
                )
                if (_audioState.value.isPlaying) {
                    togglePlayPause()
                }
            }
        }
    }

    fun changeReciter(
        reciter: QuranReciter,
        ayahs: List<AyahEntity> = cachedAyahPlaylist,
        offlineOnlyMode: Boolean = false
    ) {
        val activeSurah = _audioState.value.surahNumber
        val wasPlayingOrBuffering = _audioState.value.isPlaying || _audioState.value.isBuffering
        currentReciter = reciter
        if (activeSurah != null && wasPlayingOrBuffering) {
            playSurah(
                surahNumber = activeSurah,
                surahNameArabic = currentSurahName,
                reciter = reciter,
                ayahs = ayahs,
                offlineOnlyMode = offlineOnlyMode
            )
        } else {
            _audioState.value = _audioState.value.copy(reciter = reciter)
        }
    }

    fun clearError() {
        _audioState.value = _audioState.value.copy(errorMessage = null)
    }

    fun stop(stopService: Boolean = true) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        wasPausedByTransientFocus = false
        releaseInternal()
        abandonAudioFocus()
        val scanned = scanDownloadedSurahsWithSizes()
        _audioState.value = QuranAudioState(
            reciter = currentReciter,
            playbackSpeed = currentPlaybackSpeed,
            repeatMode = currentRepeatMode,
            downloadedSurahKeys = scanned.keys,
            downloadedSizesBytes = scanned,
            downloadingSurahKey = _audioState.value.downloadingSurahKey,
            downloadProgress = _audioState.value.downloadProgress,
            downloadQueueKeys = _audioState.value.downloadQueueKeys
        )
        if (stopService) {
            QuranPlaybackService.stopService(appContext)
        }
    }

    private fun startLocalFilePlayback(
        localFile: File,
        surahNumber: Int,
        surahNameArabic: String,
        reciter: QuranReciter
    ) {
        releaseInternal()
        requestAudioFocus()

        _audioState.value = _audioState.value.copy(
            surahNumber = surahNumber,
            surahNameArabic = surahNameArabic,
            reciter = reciter,
            isPlaying = false,
            isBuffering = true,
            activeAyahNumber = null,
            positionMs = 0,
            durationMs = 0,
            isPlayingOfflineFile = true,
            isUsingOfflineTts = false,
            errorMessage = null
        )
        syncForegroundService()

        val player = MediaPlayer()
        mediaPlayer = player
        runCatching {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            player.setDataSource(localFile.absolutePath)
            player.setOnPreparedListener { prepared ->
                if (mediaPlayer !== prepared) return@setOnPreparedListener
                applySpeedToPlayer(prepared, currentPlaybackSpeed)
                prepared.start()
                startProgressTicker()
                _audioState.value = _audioState.value.copy(
                    isBuffering = false,
                    isPlaying = true,
                    durationMs = prepared.duration.coerceAtLeast(0),
                    positionMs = 0,
                    isPlayingOfflineFile = true,
                    isUsingOfflineTts = false,
                    errorMessage = null
                )
                syncForegroundService()
            }
            player.setOnCompletionListener { mp ->
                if (mediaPlayer !== mp) return@setOnCompletionListener
                handleSurahCompleted()
            }
            player.setOnErrorListener { mp, _, _ ->
                if (mediaPlayer !== mp) return@setOnErrorListener true
                releaseInternal()
                abandonAudioFocus()
                if (cachedAyahPlaylist.isNotEmpty()) {
                    startOfflineTtsPlaylist(cachedAyahPlaylist, startIndex = 0, activeSingleAyah = false)
                } else {
                    _audioState.value = _audioState.value.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "تعذر تشغيل الملف المحفوظ"
                    )
                    syncForegroundService()
                }
                true
            }
            player.prepareAsync()
        }.onFailure {
            releaseInternal()
            abandonAudioFocus()
        }
    }

    private fun startUrlWithFallback(
        urls: List<String>,
        urlIndex: Int,
        activeAyah: Int?,
        allowAyahFallback: Boolean
    ) {
        releaseInternal()
        requestAudioFocus()

        _audioState.value = _audioState.value.copy(
            surahNumber = currentSurahNumber,
            surahNameArabic = currentSurahName,
            reciter = currentReciter,
            isPlaying = false,
            isBuffering = true,
            activeAyahNumber = activeAyah,
            positionMs = 0,
            durationMs = 0,
            isPlayingOfflineFile = false,
            isUsingOfflineTts = false,
            errorMessage = null
        )
        syncForegroundService()

        val url = urls.getOrNull(urlIndex) ?: run {
            if (allowAyahFallback && cachedAyahPlaylist.isNotEmpty()) {
                ayahPlaylistIndex = 0
                playNextAyahInSequence()
            } else if (cachedAyahPlaylist.isNotEmpty()) {
                startOfflineTtsPlaylist(cachedAyahPlaylist, startIndex = 0, activeSingleAyah = isSingleAyahMode)
            } else {
                abandonAudioFocus()
                _audioState.value = _audioState.value.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "تعذر تشغيل التلاوة؛ تأكد من الاتصال بالإنترنت"
                )
                syncForegroundService()
            }
            return
        }

        val player = MediaPlayer()
        mediaPlayer = player
        runCatching {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            player.setDataSource(url)
            player.setOnPreparedListener { prepared ->
                if (mediaPlayer !== prepared) return@setOnPreparedListener
                applySpeedToPlayer(prepared, currentPlaybackSpeed)
                prepared.start()
                startProgressTicker()
                _audioState.value = _audioState.value.copy(
                    isBuffering = false,
                    isPlaying = true,
                    durationMs = prepared.duration.coerceAtLeast(0),
                    positionMs = 0,
                    errorMessage = null
                )
                syncForegroundService()
            }
            player.setOnCompletionListener {
                if (mediaPlayer !== it) return@setOnCompletionListener
                if (!isSingleAyahMode && ayahPlaylistIndex >= 0) {
                    ayahPlaylistIndex++
                    if (ayahPlaylistIndex < cachedAyahPlaylist.size) {
                        playNextAyahInSequence()
                        return@setOnCompletionListener
                    }
                }
                handleSurahCompleted()
            }
            player.setOnErrorListener { mp, _, _ ->
                if (mediaPlayer !== mp) return@setOnErrorListener true
                if (urlIndex + 1 < urls.size) {
                    startUrlWithFallback(urls, urlIndex + 1, activeAyah, allowAyahFallback)
                } else if (allowAyahFallback && cachedAyahPlaylist.isNotEmpty()) {
                    ayahPlaylistIndex = 0
                    playNextAyahInSequence()
                } else if (cachedAyahPlaylist.isNotEmpty()) {
                    startOfflineTtsPlaylist(cachedAyahPlaylist, startIndex = 0, activeSingleAyah = isSingleAyahMode)
                } else {
                    releaseInternal()
                    abandonAudioFocus()
                    _audioState.value = _audioState.value.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "تعذر تشغيل التلاوة؛ تأكد من الاتصال بالإنترنت"
                    )
                    syncForegroundService()
                }
                true
            }
            player.prepareAsync()
        }.onFailure {
            if (urlIndex + 1 < urls.size) {
                startUrlWithFallback(urls, urlIndex + 1, activeAyah, allowAyahFallback)
            } else if (cachedAyahPlaylist.isNotEmpty()) {
                startOfflineTtsPlaylist(cachedAyahPlaylist, startIndex = 0, activeSingleAyah = isSingleAyahMode)
            } else {
                releaseInternal()
                abandonAudioFocus()
                _audioState.value = _audioState.value.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "تعذر تشغيل التلاوة؛ تأكد من الاتصال بالإنترنت"
                )
                syncForegroundService()
            }
        }
    }

    private fun handleSurahCompleted() {
        stopProgressTicker()
        if (_audioState.value.sleepTimerOption == QuranSleepTimerOption.END_OF_SURAH) {
            _audioState.value = _audioState.value.copy(
                isPlaying = false,
                isBuffering = false,
                positionMs = 0,
                sleepTimerOption = QuranSleepTimerOption.OFF,
                sleepTimerRemainingSec = 0
            )
            abandonAudioFocus()
            syncForegroundService()
            return
        }

        if (isSingleAyahMode) {
            abandonAudioFocus()
            _audioState.value = _audioState.value.copy(
                isPlaying = false,
                isBuffering = false,
                activeAyahNumber = null,
                positionMs = 0
            )
            syncForegroundService()
            return
        }

        when (currentRepeatMode) {
            QuranRepeatMode.REPEAT_SURAH -> {
                val player = mediaPlayer
                if (player != null) {
                    runCatching {
                        player.seekTo(0)
                        applySpeedToPlayer(player, currentPlaybackSpeed)
                        player.start()
                        startProgressTicker()
                        _audioState.value = _audioState.value.copy(
                            isPlaying = true,
                            isBuffering = false,
                            positionMs = 0
                        )
                        syncForegroundService()
                        return
                    }
                }
                playSurah(currentSurahNumber, currentSurahName, currentReciter, cachedAyahPlaylist, currentOfflineOnlyMode)
            }
            QuranRepeatMode.AUTO_NEXT -> {
                if (currentSurahNumber < 114) {
                    playNextSurah()
                } else {
                    abandonAudioFocus()
                    _audioState.value = _audioState.value.copy(
                        isPlaying = false,
                        isBuffering = false,
                        positionMs = 0
                    )
                    syncForegroundService()
                }
            }
            QuranRepeatMode.NONE -> {
                abandonAudioFocus()
                _audioState.value = _audioState.value.copy(
                    isPlaying = false,
                    isBuffering = false,
                    activeAyahNumber = null,
                    positionMs = 0
                )
                syncForegroundService()
            }
        }
    }

    private fun applySpeedToPlayer(player: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val wasPlaying = player.isPlaying
                val params = player.playbackParams
                params.speed = speed.coerceIn(0.75f, 2.0f)
                player.playbackParams = params
                if (!wasPlaying) {
                    // Android MediaPlayer may auto-start when setting playbackParams while paused
                    player.pause()
                }
            }
        }
    }

    private fun startOfflineTtsPlaylist(
        ayahs: List<AyahEntity>,
        startIndex: Int,
        activeSingleAyah: Boolean
    ) {
        releaseInternal()
        requestAudioFocus()
        cachedAyahPlaylist = ayahs
        isSingleAyahMode = activeSingleAyah
        ttsAyahIndex = startIndex.coerceIn(0, (ayahs.size - 1).coerceAtLeast(0))
        ttsPaused = false

        val currentAyah = ayahs.getOrNull(ttsAyahIndex) ?: return
        _audioState.value = _audioState.value.copy(
            surahNumber = currentSurahNumber,
            surahNameArabic = currentSurahName,
            reciter = currentReciter,
            isPlaying = true,
            isBuffering = !ttsInitialized,
            activeAyahNumber = currentAyah.numberInSurah,
            positionMs = ttsAyahIndex,
            durationMs = ayahs.size.coerceAtLeast(1),
            isPlayingOfflineFile = false,
            isUsingOfflineTts = true,
            errorMessage = null
        )
        syncForegroundService()

        if (tts == null) {
            ttsPendingStart = true
            tts = TextToSpeech(appContext) { status ->
                scope.launch {
                    if (status == TextToSpeech.SUCCESS) {
                        val arLocale = Locale.forLanguageTag("ar-SA")
                        val langResult = tts?.setLanguage(arLocale)
                        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                            tts?.setLanguage(Locale.forLanguageTag("ar"))
                        }
                        tts?.setSpeechRate((0.90f * currentPlaybackSpeed).coerceIn(0.55f, 1.85f))
                        ttsInitialized = true
                        setupTtsListener()
                        if (ttsPendingStart && !ttsPaused) {
                            ttsPendingStart = false
                            speakAyahAtIndex(ttsAyahIndex)
                        }
                    } else {
                        ttsInitialized = false
                        ttsPendingStart = false
                        abandonAudioFocus()
                        _audioState.value = _audioState.value.copy(
                            isPlaying = false,
                            isBuffering = false,
                            isUsingOfflineTts = false,
                            errorMessage = "الاستماع المحلي غير متاح على هذا الجهاز؛ قم بتحميل التلاوة مسبقاً"
                        )
                        syncForegroundService()
                    }
                }
            }
        } else if (ttsInitialized) {
            setupTtsListener()
            speakAyahAtIndex(ttsAyahIndex)
        }
    }

    private fun setupTtsListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit

            override fun onDone(utteranceId: String?) {
                scope.launch {
                    if (ttsPaused || !_audioState.value.isUsingOfflineTts) return@launch
                    val nextIdx = ttsAyahIndex + 1
                    if (!isSingleAyahMode && nextIdx < cachedAyahPlaylist.size) {
                        ttsAyahIndex = nextIdx
                        speakAyahAtIndex(nextIdx)
                    } else {
                        abandonAudioFocus()
                        _audioState.value = _audioState.value.copy(
                            isPlaying = false,
                            isBuffering = false,
                            activeAyahNumber = null,
                            positionMs = 0
                        )
                        syncForegroundService()
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                scope.launch {
                    abandonAudioFocus()
                    _audioState.value = _audioState.value.copy(
                        isPlaying = false,
                        isBuffering = false,
                        isUsingOfflineTts = false,
                        errorMessage = "تعذر تشغيل النطق المحلي"
                    )
                    syncForegroundService()
                }
            }
        })
    }

    private fun speakAyahAtIndex(index: Int) {
        val ayah = cachedAyahPlaylist.getOrNull(index) ?: return
        _audioState.value = _audioState.value.copy(
            isBuffering = false,
            isPlaying = true,
            activeAyahNumber = ayah.numberInSurah,
            positionMs = index + 1,
            durationMs = cachedAyahPlaylist.size.coerceAtLeast(1),
            isUsingOfflineTts = true
        )
        tts?.speak(
            ayah.textUthmani,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "ayah_${ayah.surahNumber}_${ayah.numberInSurah}"
        )
    }

    private fun playNextAyahInSequence() {
        val ayah = cachedAyahPlaylist.getOrNull(ayahPlaylistIndex) ?: run {
            stop()
            return
        }
        startUrlWithFallback(
            urls = listOf(
                currentReciter.ayahPrimaryUrl(ayah.surahNumber, ayah.numberInSurah),
                currentReciter.ayahAudioUrl(ayah.numberGlobal)
            ),
            urlIndex = 0,
            activeAyah = ayah.numberInSurah,
            allowAyahFallback = false
        )
    }

    private fun startProgressTicker() {
        stopProgressTicker()
        progressJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer
                if (player != null && runCatching { player.isPlaying }.getOrDefault(false)) {
                    val pos = runCatching { player.currentPosition }.getOrDefault(0)
                    val dur = runCatching { player.duration }.getOrDefault(0).coerceAtLeast(0)
                    _audioState.value = _audioState.value.copy(
                        positionMs = pos,
                        durationMs = dur
                    )
                }
                delay(250L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun releaseInternal() {
        stopProgressTicker()
        ttsPaused = true
        ttsPendingStart = false
        runCatching { tts?.stop() }
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.reset() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }

    private fun syncForegroundService() {
        QuranPlaybackService.sync(appContext, this)
    }

    private fun surahAudioFile(surahNumber: Int, reciter: QuranReciter): File {
        val dir = File(appContext.filesDir, "quran_audio/${reciter.islamicId}")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$surahNumber.mp3")
    }

    private fun scanDownloadedSurahsWithSizes(): Map<String, Long> {
        val root = File(appContext.filesDir, "quran_audio")
        if (!root.exists()) return emptyMap()
        val found = mutableMapOf<String, Long>()
        QuranReciter.entries.forEach { reciter ->
            val dir = File(root, reciter.islamicId)
            dir.listFiles()?.forEach { file ->
                if (file.name.endsWith(".mp3") && file.length() > 1024L) {
                    val num = file.name.removeSuffix(".mp3").toIntOrNull()
                    if (num != null) {
                        found[QuranAudioState.keyFor(num, reciter)] = file.length()
                    }
                }
            }
        }
        return found
    }

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private fun downloadFromCandidateUrls(
        urls: List<String>,
        targetFile: File,
        onProgress: (Float) -> Unit
    ): Boolean {
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        for (urlStr in urls) {
            try {
                val request = Request.Builder()
                    .url(urlStr)
                    .header("User-Agent", "Mozilla/5.0 (Android; Mobile) ShawamilAlAman/1.0")
                    .build()
                val call = downloadClient.newCall(request)
                activeHttpCall = call
                call.execute().use { response ->
                    val contentType = response.header("Content-Type").orEmpty().lowercase(Locale.US)
                    val isErrorPage = contentType.contains("text/html") ||
                        contentType.contains("application/xml") ||
                        contentType.contains("text/plain")
                    if (response.isSuccessful && !isErrorPage) {
                        val body = response.body ?: return@use
                        val totalBytes = body.contentLength()
                        var copied = 0L
                        var lastReported = -1
                        body.byteStream().use { input ->
                            FileOutputStream(tempFile).use { output ->
                                val buffer = ByteArray(16 * 1024)
                                var read = input.read(buffer)
                                while (read >= 0) {
                                    output.write(buffer, 0, read)
                                    copied += read
                                    if (totalBytes > 0L) {
                                        val pct = ((copied * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                        if (pct != lastReported) {
                                            lastReported = pct
                                            onProgress(pct / 100f)
                                        }
                                    }
                                    read = input.read(buffer)
                                }
                            }
                        }
                        if (tempFile.length() > 2048L) {
                            if (targetFile.exists()) targetFile.delete()
                            if (tempFile.renameTo(targetFile)) {
                                onProgress(1f)
                                activeHttpCall = null
                                return true
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                if (tempFile.exists()) tempFile.delete()
            } finally {
                activeHttpCall = null
            }
        }
        if (tempFile.exists()) tempFile.delete()
        return false
    }

    private fun requestAudioFocus() {
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
            audioFocusRequest = req
            audioManager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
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
            audioManager.abandonAudioFocus(focusChangeListener)
        }
    }
}
