package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.QuranAudioManager
import com.example.audio.QuranAudioState
import com.example.data.local.BookmarkEntity
import com.example.data.local.SurahEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserPreferencesState
import com.example.data.repository.AyahSearchMatch
import com.example.data.repository.QuranRepository
import com.example.domain.model.QuranReciter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SurahFilter(val arabicLabel: String) {
    ALL("الكل"),
    DOWNLOADED("المحفوظة"),
    MECCAN("مكية"),
    MEDINAN("مدنية"),
    BOOKMARKS("المحفوظات")
}

data class QuranListUiState(
    val surahs: List<SurahEntity> = emptyList(),
    val ayahSearchResults: List<AyahSearchMatch> = emptyList(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: SurahFilter = SurahFilter.ALL,
    val lastReadSurahNumber: Int = 1,
    val lastReadSurahName: String = "سُورَةُ ٱلْفَاتِحَةِ",
    val lastReadAyahNumber: Int = 1,
    val lastPdfMushafPage: Int = 1,
    val selectedReciter: QuranReciter = QuranReciter.ALAFASY,
    val offlineOnlyMode: Boolean = false,
    val offlineAyahCount: Int = 0
)

class QuranListViewModel(
    private val quranRepository: QuranRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val quranAudioManager: QuranAudioManager
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedFilter = MutableStateFlow(SurahFilter.ALL)
    private val _ayahSearchResults = MutableStateFlow<List<AyahSearchMatch>>(emptyList())
    private var searchJob: Job? = null

    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    val selectedFilter: StateFlow<SurahFilter> = _selectedFilter.asStateFlow()
    val audioState: StateFlow<QuranAudioState> = quranAudioManager.audioState

    init {
        viewModelScope.launch {
            quranRepository.ensureSeeded()
            quranRepository.preloadAllSurahsOffline()
        }
    }

    val uiState: StateFlow<QuranListUiState> = combine(
        quranRepository.observeAllSurahs(),
        quranRepository.observeBookmarks(),
        preferencesRepository.preferencesFlow,
        _searchQuery,
        _selectedFilter,
        _ayahSearchResults,
        quranRepository.observeTotalAyahCount(),
        quranAudioManager.audioState
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allSurahs = values[0] as List<SurahEntity>
        @Suppress("UNCHECKED_CAST")
        val bookmarks = values[1] as List<BookmarkEntity>
        val prefs = values[2] as UserPreferencesState
        val query = values[3] as String
        val filter = values[4] as SurahFilter
        @Suppress("UNCHECKED_CAST")
        val ayahMatches = values[5] as List<AyahSearchMatch>
        val offlineAyahCount = values[6] as Int
        val currentAudio = values[7] as QuranAudioState

        val trimmed = query.trim()
        val normalizedQuery = QuranRepository.normalizeArabicForSearch(trimmed)
        val filteredSurahs = allSurahs.filter { surah ->
            val matchesFilter = when (filter) {
                SurahFilter.ALL -> true
                SurahFilter.DOWNLOADED -> currentAudio.isDownloaded(surah.number, prefs.quranReciter)
                SurahFilter.MECCAN -> surah.revelationType == "Meccan"
                SurahFilter.MEDINAN -> surah.revelationType == "Medinan"
                SurahFilter.BOOKMARKS -> false
            }
            val matchesQuery = trimmed.isEmpty() ||
                surah.searchName.contains(trimmed, ignoreCase = true) ||
                QuranRepository.normalizeArabicForSearch(surah.searchName).contains(normalizedQuery) ||
                surah.nameArabic.contains(trimmed, ignoreCase = true) ||
                surah.englishName.contains(trimmed, ignoreCase = true) ||
                surah.number.toString() == trimmed
            matchesFilter && matchesQuery
        }

        val lastSurahName = allSurahs.firstOrNull { it.number == prefs.lastReadSurahNumber }
            ?.nameArabic ?: "سُورَةُ ٱلْفَاتِحَةِ"

        QuranListUiState(
            surahs = filteredSurahs,
            ayahSearchResults = if (normalizedQuery.length >= 2) ayahMatches else emptyList(),
            bookmarks = bookmarks.filter { b ->
                trimmed.isEmpty() ||
                    b.surahNameArabic.contains(trimmed, ignoreCase = true) ||
                    b.ayahSnippet.contains(trimmed, ignoreCase = true)
            },
            searchQuery = query,
            selectedFilter = filter,
            lastReadSurahNumber = prefs.lastReadSurahNumber,
            lastReadSurahName = lastSurahName,
            lastReadAyahNumber = prefs.lastReadAyahNumber,
            lastPdfMushafPage = prefs.lastPdfMushafPage,
            selectedReciter = prefs.quranReciter,
            offlineOnlyMode = prefs.offlineOnlyMode,
            offlineAyahCount = offlineAyahCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = QuranListUiState()
    )

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        val normalized = QuranRepository.normalizeArabicForSearch(query)
        if (normalized.length < 2) {
            _ayahSearchResults.value = emptyList()
            return
        }
        searchJob = viewModelScope.launch {
            delay(180L)
            _ayahSearchResults.value = quranRepository.searchAyahsOffline(query, limit = 35)
        }
    }

    fun onFilterSelected(filter: SurahFilter) {
        _selectedFilter.value = filter
    }

    fun removeBookmark(surahNumber: Int, ayahNumber: Int) {
        viewModelScope.launch {
            quranRepository.removeBookmark(surahNumber, ayahNumber)
        }
    }

    fun playOrToggleSurah(surah: SurahEntity) {
        val current = audioState.value
        val state = uiState.value
        if (current.surahNumber == surah.number && (current.isPlaying || current.durationMs > 0 || current.isUsingOfflineTts)) {
            quranAudioManager.togglePlayPause()
        } else {
            viewModelScope.launch {
                val ayahs = quranRepository.getAyahsOfflineFirst(surah.number)
                quranAudioManager.playSurah(
                    surahNumber = surah.number,
                    surahNameArabic = surah.nameArabic,
                    reciter = state.selectedReciter,
                    ayahs = ayahs,
                    offlineOnlyMode = state.offlineOnlyMode
                )
            }
        }
    }

    fun playSurahByNumber(surahNumber: Int, reciter: QuranReciter) {
        viewModelScope.launch {
            preferencesRepository.setQuranReciter(reciter)
            val ayahs = quranRepository.getAyahsOfflineFirst(surahNumber)
            quranAudioManager.playSurah(
                surahNumber = surahNumber,
                surahNameArabic = "",
                reciter = reciter,
                ayahs = ayahs,
                offlineOnlyMode = uiState.value.offlineOnlyMode
            )
        }
    }

    fun downloadSurahAudio(surah: SurahEntity, onResult: (String) -> Unit) {
        val reciter = uiState.value.selectedReciter
        quranAudioManager.downloadSurahForOffline(
            surahNumber = surah.number,
            reciter = reciter
        ) { _, msg -> onResult(msg) }
    }

    fun enqueueBatchDownloads(surahNumbers: List<Int>, reciter: QuranReciter, onResult: (String) -> Unit) {
        quranAudioManager.enqueueBatchDownloads(surahNumbers, reciter, onResult)
    }

    fun cancelDownloads() {
        quranAudioManager.cancelActiveDownload()
    }

    fun deleteDownloadedSurah(surahNumber: Int, reciter: QuranReciter) {
        quranAudioManager.deleteDownloadedSurah(surahNumber, reciter)
    }

    fun deleteAllDownloadsForReciter(reciter: QuranReciter) {
        quranAudioManager.deleteAllDownloadsForReciter(reciter)
    }

    fun toggleAudioPlayPause() {
        quranAudioManager.togglePlayPause()
    }

    fun seekAudioTo(positionMs: Int) {
        quranAudioManager.seekTo(positionMs)
    }

    fun seekAudioRelative(deltaMs: Int) {
        quranAudioManager.seekRelative(deltaMs)
    }

    fun playNextSurah() {
        quranAudioManager.playNextSurah()
    }

    fun playPreviousSurah() {
        quranAudioManager.playPreviousSurah()
    }

    fun cycleRepeatMode() {
        quranAudioManager.cycleRepeatMode()
    }

    fun setPlaybackSpeed(speed: Float) {
        quranAudioManager.setPlaybackSpeed(speed)
    }

    fun setSleepTimer(option: com.example.domain.model.QuranSleepTimerOption) {
        quranAudioManager.setSleepTimer(option)
    }

    fun stopAudio() {
        quranAudioManager.stop()
    }

    fun selectReciter(reciter: QuranReciter) {
        viewModelScope.launch {
            preferencesRepository.setQuranReciter(reciter)
            val activeSurah = audioState.value.surahNumber
            val ayahs = if (activeSurah != null) {
                quranRepository.getAyahsOfflineFirst(activeSurah)
            } else {
                emptyList()
            }
            quranAudioManager.changeReciter(
                reciter = reciter,
                ayahs = ayahs,
                offlineOnlyMode = uiState.value.offlineOnlyMode
            )
        }
    }

    fun clearAudioError() {
        quranAudioManager.clearError()
    }

    companion object {
        fun provideFactory(
            quranRepository: QuranRepository,
            preferencesRepository: UserPreferencesRepository,
            quranAudioManager: QuranAudioManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return QuranListViewModel(quranRepository, preferencesRepository, quranAudioManager) as T
            }
        }
    }
}
