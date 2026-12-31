package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alarm.DhikrVoiceService
import com.example.alarm.MiqatAlarmScheduler
import com.example.alarm.MiqatNotificationHelper
import com.example.alarm.SalawatReminderScheduler
import com.example.data.local.DhikrReminderEntity
import com.example.data.local.HadithCategory
import com.example.data.local.HadithData
import com.example.data.local.HadithItem
import com.example.data.local.ProphetEraCategory
import com.example.data.local.ProphetStoriesData
import com.example.data.local.ProphetStoryItem
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.DhikrRepository
import com.example.domain.model.DhikrVoiceProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AdhkarTab {
    ADHKAR_TASBIH,
    HADITH_SHARIF,
    PROPHET_STORIES
}

private data class HadithUiSlice(
    val selectedTab: AdhkarTab,
    val selectedCategory: HadithCategory,
    val searchQuery: String,
    val favoriteIds: Set<Int>,
    val showFavoritesOnly: Boolean
)

private data class ProphetUiSlice(
    val selectedCategory: ProphetEraCategory,
    val searchQuery: String,
    val favoriteIds: Set<Int>,
    val showFavoritesOnly: Boolean
)

data class DhikrUiState(
    val selectedTab: AdhkarTab = AdhkarTab.ADHKAR_TASBIH,
    val items: List<DhikrReminderEntity> = emptyList(),
    val activeTasbihItem: DhikrReminderEntity? = null,
    val activeIndex: Int = 0,
    val totalTasbihCount: Int = 0,
    val autoRotateOnTap: Boolean = true,
    val speakOnTap: Boolean = false,
    val selectedVoiceProfile: DhikrVoiceProfile = DhikrVoiceProfile.SALAWAT_PRIMARY_RECORDING,
    val isSpeakingVoice: Boolean = false,
    val activeVoiceTitle: String? = null,
    val salawatReminderEnabled: Boolean = false,
    val salawatReminderIntervalMinutes: Int = SalawatReminderScheduler.DEFAULT_INTERVAL_MINUTES,
    val filteredHadiths: List<HadithItem> = HadithData.allHadiths,
    val totalHadithCount: Int = HadithData.allHadiths.size,
    val selectedHadithCategory: HadithCategory = HadithCategory.ALL,
    val hadithSearchQuery: String = "",
    val favoriteHadithIds: Set<Int> = emptySet(),
    val showFavoriteHadithsOnly: Boolean = false,
    val filteredProphetStories: List<ProphetStoryItem> = ProphetStoriesData.allStories,
    val totalProphetStoriesCount: Int = ProphetStoriesData.allStories.size,
    val selectedProphetCategory: ProphetEraCategory = ProphetEraCategory.ALL,
    val prophetSearchQuery: String = "",
    val favoriteProphetIds: Set<Int> = emptySet(),
    val showFavoriteProphetsOnly: Boolean = false
)

class DhikrViewModel(
    private val appContext: Context,
    private val dhikrRepository: DhikrRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val selectedTab = MutableStateFlow(AdhkarTab.ADHKAR_TASBIH)
    private val selectedTasbihId = MutableStateFlow<Int?>(null)
    private val autoRotateOnTap = MutableStateFlow(true)
    private val speakOnTap = MutableStateFlow(false)

    private val selectedHadithCategory = MutableStateFlow(HadithCategory.ALL)
    private val hadithSearchQuery = MutableStateFlow("")
    private val favoriteHadithIds = MutableStateFlow<Set<Int>>(emptySet())
    private val showFavoriteHadithsOnly = MutableStateFlow(false)

    private val selectedProphetCategory = MutableStateFlow(ProphetEraCategory.ALL)
    private val prophetSearchQuery = MutableStateFlow("")
    private val favoriteProphetIds = MutableStateFlow<Set<Int>>(emptySet())
    private val showFavoriteProphetsOnly = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            dhikrRepository.ensureSeeded()
            val items = dhikrRepository.getAllDhikrOnce()
            MiqatAlarmScheduler.ensureDhikrRemindersScheduled(appContext, items)
            MiqatAlarmScheduler.scheduleDhikrWatchdogJob(appContext)
        }
    }

    private val hadithUiSlice = combine(
        selectedTab,
        selectedHadithCategory,
        hadithSearchQuery,
        favoriteHadithIds,
        showFavoriteHadithsOnly
    ) { tab, category, query, favorites, favOnly ->
        HadithUiSlice(
            selectedTab = tab,
            selectedCategory = category,
            searchQuery = query,
            favoriteIds = favorites,
            showFavoritesOnly = favOnly
        )
    }

    private val prophetUiSlice = combine(
        selectedProphetCategory,
        prophetSearchQuery,
        favoriteProphetIds,
        showFavoriteProphetsOnly
    ) { category, query, favorites, favOnly ->
        ProphetUiSlice(
            selectedCategory = category,
            searchQuery = query,
            favoriteIds = favorites,
            showFavoritesOnly = favOnly
        )
    }

    private val voiceState = combine(
        DhikrVoiceService.isSpeaking,
        DhikrVoiceService.activeTitle,
        preferencesRepository.preferencesFlow
    ) { speaking, title, prefs ->
        VoiceAndSalawatSlice(
            isSpeaking = speaking,
            activeTitle = title,
            voiceProfile = prefs.dhikrVoiceProfile,
            salawatEnabled = prefs.salawatReminderEnabled,
            salawatIntervalMinutes = prefs.salawatReminderIntervalMinutes
        )
    }

    private val dhikrControlState = combine(
        selectedTasbihId,
        autoRotateOnTap,
        speakOnTap,
        voiceState
    ) { selectedId, autoRotate, speakTap, slice ->
        Quadruple(selectedId, autoRotate, speakTap, slice)
    }

    val uiState: StateFlow<DhikrUiState> = combine(
        dhikrRepository.observeAllDhikr(),
        dhikrControlState,
        hadithUiSlice,
        prophetUiSlice
    ) { items, controls, hadithSlice, prophetSlice ->
        val (selectedId, autoRotate, speakTap, voiceSlice) = controls
        val activeIndexRaw = items.indexOfFirst { it.id == selectedId }.let { idx ->
            if (idx >= 0) idx else 0
        }
        val active = items.getOrNull(activeIndexRaw)

        val cleanQuery = hadithSlice.searchQuery.trim()
        val filteredHadiths = HadithData.allHadiths.filter { hadith ->
            val matchesCategory = hadithSlice.selectedCategory == HadithCategory.ALL ||
                hadith.category == hadithSlice.selectedCategory
            val matchesFavorite = !hadithSlice.showFavoritesOnly ||
                hadith.id in hadithSlice.favoriteIds
            val matchesQuery = cleanQuery.isEmpty() ||
                hadith.title.contains(cleanQuery, ignoreCase = true) ||
                hadith.text.contains(cleanQuery, ignoreCase = true) ||
                hadith.narrator.contains(cleanQuery, ignoreCase = true) ||
                hadith.benefit.contains(cleanQuery, ignoreCase = true) ||
                hadith.story.contains(cleanQuery, ignoreCase = true) ||
                hadith.source.contains(cleanQuery, ignoreCase = true)
            matchesCategory && matchesFavorite && matchesQuery
        }

        val cleanProphetQuery = prophetSlice.searchQuery.trim()
        val filteredProphets = ProphetStoriesData.allStories.filter { story ->
            val matchesCategory = prophetSlice.selectedCategory == ProphetEraCategory.ALL ||
                story.eraGroup == prophetSlice.selectedCategory
            val matchesFavorite = !prophetSlice.showFavoritesOnly ||
                story.id in prophetSlice.favoriteIds
            val matchesQuery = cleanProphetQuery.isEmpty() ||
                story.prophetName.contains(cleanProphetQuery, ignoreCase = true) ||
                story.title.contains(cleanProphetQuery, ignoreCase = true) ||
                story.quranVerse.contains(cleanProphetQuery, ignoreCase = true) ||
                story.summary.contains(cleanProphetQuery, ignoreCase = true) ||
                story.fullStory.contains(cleanProphetQuery, ignoreCase = true) ||
                story.keyLessons.contains(cleanProphetQuery, ignoreCase = true)
            matchesCategory && matchesFavorite && matchesQuery
        }

        DhikrUiState(
            selectedTab = hadithSlice.selectedTab,
            items = items,
            activeTasbihItem = active,
            activeIndex = if (items.isEmpty()) 0 else activeIndexRaw + 1,
            totalTasbihCount = items.sumOf { it.tasbihCount },
            autoRotateOnTap = autoRotate,
            speakOnTap = speakTap,
            selectedVoiceProfile = voiceSlice.voiceProfile,
            isSpeakingVoice = voiceSlice.isSpeaking,
            activeVoiceTitle = voiceSlice.activeTitle,
            salawatReminderEnabled = voiceSlice.salawatEnabled,
            salawatReminderIntervalMinutes = voiceSlice.salawatIntervalMinutes,
            filteredHadiths = filteredHadiths,
            totalHadithCount = HadithData.allHadiths.size,
            selectedHadithCategory = hadithSlice.selectedCategory,
            hadithSearchQuery = hadithSlice.searchQuery,
            favoriteHadithIds = hadithSlice.favoriteIds,
            showFavoriteHadithsOnly = hadithSlice.showFavoritesOnly,
            filteredProphetStories = filteredProphets,
            totalProphetStoriesCount = ProphetStoriesData.allStories.size,
            selectedProphetCategory = prophetSlice.selectedCategory,
            prophetSearchQuery = prophetSlice.searchQuery,
            favoriteProphetIds = prophetSlice.favoriteIds,
            showFavoriteProphetsOnly = prophetSlice.showFavoritesOnly
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DhikrUiState()
    )

    fun onTabSelected(tab: AdhkarTab) {
        selectedTab.value = tab
    }

    fun onHadithCategorySelected(category: HadithCategory) {
        selectedHadithCategory.value = category
    }

    fun onHadithSearchChanged(query: String) {
        hadithSearchQuery.value = query
    }

    fun toggleShowFavoriteHadithsOnly() {
        showFavoriteHadithsOnly.value = !showFavoriteHadithsOnly.value
    }

    fun clearHadithFilters() {
        selectedHadithCategory.value = HadithCategory.ALL
        hadithSearchQuery.value = ""
        showFavoriteHadithsOnly.value = false
    }

    fun toggleHadithFavorite(id: Int) {
        val current = favoriteHadithIds.value
        favoriteHadithIds.value = if (id in current) current - id else current + id
    }

    fun speakHadith(hadith: HadithItem) {
        val voiceProfile = uiState.value.selectedVoiceProfile
        runCatching {
            DhikrVoiceService.speakDhikr(
                context = appContext,
                dhikrId = HADITH_VOICE_ID_OFFSET + hadith.id,
                title = hadith.title,
                dhikrText = "عن ${hadith.narrator}، قال رسول الله صلى الله عليه وسلم: ${hadith.text}",
                isReminder = false,
                voiceProfile = voiceProfile
            )
        }
    }

    fun onProphetCategorySelected(category: ProphetEraCategory) {
        selectedProphetCategory.value = category
    }

    fun onProphetSearchChanged(query: String) {
        prophetSearchQuery.value = query
    }

    fun toggleShowFavoriteProphetsOnly() {
        showFavoriteProphetsOnly.value = !showFavoriteProphetsOnly.value
    }

    fun clearProphetFilters() {
        selectedProphetCategory.value = ProphetEraCategory.ALL
        prophetSearchQuery.value = ""
        showFavoriteProphetsOnly.value = false
    }

    fun toggleProphetFavorite(id: Int) {
        val current = favoriteProphetIds.value
        favoriteProphetIds.value = if (id in current) current - id else current + id
    }

    fun speakProphetStory(story: ProphetStoryItem) {
        val voiceProfile = uiState.value.selectedVoiceProfile
        runCatching {
            DhikrVoiceService.speakDhikr(
                context = appContext,
                dhikrId = PROPHET_VOICE_ID_OFFSET + story.id,
                title = story.prophetName,
                dhikrText = "${story.prophetName}، ${story.title}. ${story.fullStory} العبرة المستفادة: ${story.keyLessons}",
                isReminder = false,
                voiceProfile = voiceProfile
            )
        }
    }

    fun selectDhikrVoiceProfile(profile: DhikrVoiceProfile) {
        viewModelScope.launch {
            preferencesRepository.setDhikrVoiceProfile(profile)
        }
    }

    fun setSalawatReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val interval = preferencesRepository.getCurrentPreferences().salawatReminderIntervalMinutes
            preferencesRepository.setSalawatReminderEnabled(enabled)
            SalawatReminderScheduler.sync(appContext, enabled, interval)
        }
    }

    fun setSalawatReminderIntervalMinutes(minutes: Int) {
        viewModelScope.launch {
            val safeMinutes = SalawatReminderScheduler.normalizeIntervalMinutes(minutes)
            val enabled = preferencesRepository.getCurrentPreferences().salawatReminderEnabled
            preferencesRepository.setSalawatReminderIntervalMinutes(safeMinutes)
            if (enabled) {
                SalawatReminderScheduler.schedule(appContext, safeMinutes)
            }
        }
    }

    fun previewDhikrVoiceProfile(profile: DhikrVoiceProfile) {
        selectDhikrVoiceProfile(profile)
        runCatching {
            DhikrVoiceService.speakDhikr(
                context = appContext,
                dhikrId = 1,
                title = profile.arabicName,
                dhikrText = "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
                isReminder = false,
                voiceProfile = profile
            )
        }
    }

    fun selectForTasbih(id: Int) {
        selectedTasbihId.value = id
    }

    fun selectNextTasbih() {
        val state = uiState.value
        val items = state.items
        if (items.size <= 1) return
        val currentIdx = items.indexOfFirst { it.id == state.activeTasbihItem?.id }.coerceAtLeast(0)
        selectedTasbihId.value = items[(currentIdx + 1) % items.size].id
    }

    fun selectPreviousTasbih() {
        val state = uiState.value
        val items = state.items
        if (items.size <= 1) return
        val currentIdx = items.indexOfFirst { it.id == state.activeTasbihItem?.id }.coerceAtLeast(0)
        selectedTasbihId.value = items[(currentIdx - 1 + items.size) % items.size].id
    }

    fun toggleAutoRotateOnTap() {
        autoRotateOnTap.value = !autoRotateOnTap.value
    }

    fun toggleSpeakOnTap() {
        speakOnTap.value = !speakOnTap.value
    }

    fun incrementActiveTasbih() {
        val state = uiState.value
        val active = state.activeTasbihItem ?: return
        val items = state.items

        val nextItem = if (state.autoRotateOnTap && items.size > 1) {
            val idx = items.indexOfFirst { it.id == active.id }.coerceAtLeast(0)
            items[(idx + 1) % items.size]
        } else {
            active
        }

        if (nextItem.id != active.id) {
            selectedTasbihId.value = nextItem.id
        }

        if (state.speakOnTap) {
            speakDhikrNow(nextItem)
        }

        viewModelScope.launch {
            dhikrRepository.incrementTasbih(active.id)
        }
    }

    fun resetActiveTasbih() {
        val active = uiState.value.activeTasbihItem ?: return
        viewModelScope.launch {
            dhikrRepository.resetTasbih(active.id)
        }
    }

    fun toggleReminder(item: DhikrReminderEntity) {
        viewModelScope.launch {
            val updated = item.copy(isEnabled = !item.isEnabled)
            dhikrRepository.saveDhikr(updated)
            MiqatAlarmScheduler.scheduleDhikrReminder(appContext, updated)
        }
    }

    fun updateSchedule(
        item: DhikrReminderEntity,
        scheduleType: String,
        intervalMinutes: Int,
        dailyHour: Int,
        dailyMinute: Int,
        voiceEnabled: Boolean
    ) {
        viewModelScope.launch {
            val updated = item.copy(
                isEnabled = true,
                scheduleType = scheduleType,
                intervalMinutes = intervalMinutes,
                dailyHour = dailyHour,
                dailyMinute = dailyMinute,
                voiceEnabled = voiceEnabled
            )
            dhikrRepository.saveDhikr(updated)
            MiqatAlarmScheduler.scheduleDhikrReminder(appContext, updated)
        }
    }

    fun addCustomDhikr(
        title: String,
        dhikrText: String,
        scheduleType: String,
        intervalMinutes: Int,
        dailyHour: Int,
        dailyMinute: Int,
        voiceEnabled: Boolean
    ) {
        val cleanTitle = title.trim().ifEmpty { "ذكر مخصص" }
        val cleanText = dhikrText.trim()
        if (cleanText.isEmpty()) return

        viewModelScope.launch {
            val saved = dhikrRepository.saveDhikr(
                DhikrReminderEntity(
                    title = cleanTitle,
                    dhikrText = cleanText,
                    isEnabled = true,
                    scheduleType = scheduleType,
                    intervalMinutes = intervalMinutes,
                    dailyHour = dailyHour,
                    dailyMinute = dailyMinute,
                    isCustom = true,
                    voiceEnabled = voiceEnabled
                )
            )
            selectedTasbihId.value = saved.id
            MiqatAlarmScheduler.scheduleDhikrReminder(appContext, saved)
        }
    }

    fun deleteCustomDhikr(item: DhikrReminderEntity) {
        viewModelScope.launch {
            MiqatAlarmScheduler.cancelDhikrReminder(appContext, item.id)
            dhikrRepository.deleteCustomDhikr(item.id)
        }
    }

    fun speakDhikrNow(item: DhikrReminderEntity) {
        val voiceProfile = uiState.value.selectedVoiceProfile
        runCatching {
            DhikrVoiceService.speakDhikr(
                context = appContext,
                dhikrId = item.id,
                title = item.title,
                dhikrText = item.dhikrText,
                isReminder = false,
                voiceProfile = voiceProfile
            )
        }
    }

    fun stopDhikrVoice() {
        runCatching {
            DhikrVoiceService.stopSpeaking(appContext)
        }
    }

    fun testDhikrNotification(item: DhikrReminderEntity) {
        val voiceProfile = uiState.value.selectedVoiceProfile
        if (item.voiceEnabled) {
            runCatching {
                DhikrVoiceService.speakDhikr(
                    context = appContext,
                    dhikrId = item.id,
                    title = item.title,
                    dhikrText = item.dhikrText,
                    isReminder = true,
                    voiceProfile = voiceProfile
                )
            }.onFailure {
                MiqatNotificationHelper.showVoiceFallbackNotification(
                    context = appContext,
                    dhikrId = item.id,
                    title = item.title,
                    dhikrText = item.dhikrText,
                    isSalawat = com.example.alarm.DhikrPlaybackCoordinator.isSalawatDhikr(
                        item.title,
                        item.dhikrText
                    )
                )
            }
        } else {
            MiqatNotificationHelper.showDhikrNotification(
                context = appContext,
                dhikrId = item.id,
                title = item.title,
                dhikrText = item.dhikrText
            )
        }
    }

    private data class VoiceAndSalawatSlice(
        val isSpeaking: Boolean,
        val activeTitle: String?,
        val voiceProfile: DhikrVoiceProfile,
        val salawatEnabled: Boolean,
        val salawatIntervalMinutes: Int
    )

    private data class Quadruple<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )

    companion object {
        private const val HADITH_VOICE_ID_OFFSET = 1000
        private const val PROPHET_VOICE_ID_OFFSET = 2000

        fun provideFactory(
            appContext: Context,
            dhikrRepository: DhikrRepository,
            preferencesRepository: UserPreferencesRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DhikrViewModel(
                    appContext = appContext.applicationContext,
                    dhikrRepository = dhikrRepository,
                    preferencesRepository = preferencesRepository
                ) as T
            }
        }
    }
}
