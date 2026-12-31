package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alarm.AdhanPlaybackService
import com.example.alarm.MiqatNotificationHelper
import com.example.alarm.SalawatReminderScheduler
import com.example.audio.AdhanAudioManager
import com.example.audio.AdhanLibraryState
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserPreferencesState
import com.example.data.repository.PrayerTimesRepository
import com.example.domain.model.AccentColorOption
import com.example.domain.model.AdhanVoice
import com.example.domain.model.AppBackgroundStyle
import com.example.domain.model.AppThemePalette
import com.example.domain.model.AsrJuristicMethod
import com.example.domain.model.CalculationMethod
import com.example.domain.model.CityOption
import com.example.domain.model.ClockFontStyle
import com.example.domain.model.HomeClockStyle
import com.example.domain.model.HomeScreenLayoutStyle
import com.example.domain.model.MushafReadingMode
import com.example.domain.model.MushafSurfaceTheme
import com.example.domain.model.PrayerAlertConfig
import com.example.domain.model.PrayerType
import com.example.domain.model.WidgetClockShape
import com.example.domain.model.WidgetClockSize
import com.example.domain.model.WidgetThemeStyle
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.example.update.AppUpdateManagerRepository
import com.example.update.AppUpdateUiState
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.example.widget.MiqatWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val appContext: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val adhanAudioManager: AdhanAudioManager,
    private val appUpdateRepository: AppUpdateManagerRepository,
    private val prayerTimesRepository: PrayerTimesRepository? = null
) : ViewModel() {

    val preferences: StateFlow<UserPreferencesState> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferencesState())

    val isAdhanPlaying: StateFlow<Boolean> = AdhanPlaybackService.isPlaying
    val activeAdhanVoiceName: StateFlow<String?> = AdhanPlaybackService.activeVoiceName
    val adhanLibraryState: StateFlow<AdhanLibraryState> = adhanAudioManager.libraryState
    val appUpdateState: StateFlow<AppUpdateUiState> = appUpdateRepository.state

    private val _isRefreshingPrayerTimes = MutableStateFlow(false)
    val isRefreshingPrayerTimes: StateFlow<Boolean> = _isRefreshingPrayerTimes.asStateFlow()

    fun selectCity(city: CityOption) {
        viewModelScope.launch {
            preferencesRepository.setCity(city)
            MiqatWidgetProvider.updateAllWidgets(appContext)
        }
    }

    fun setCalculationMethod(method: CalculationMethod) {
        viewModelScope.launch {
            preferencesRepository.setCalculationMethod(method)
            MiqatWidgetProvider.updateAllWidgets(appContext)
        }
    }

    fun setAsrMethod(method: AsrJuristicMethod) {
        viewModelScope.launch {
            preferencesRepository.setAsrMethod(method)
            MiqatWidgetProvider.updateAllWidgets(appContext)
        }
    }

    fun setAdhanSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAdhanSoundEnabled(enabled)
        }
    }

    fun selectAdhanVoice(voice: AdhanVoice) {
        viewModelScope.launch {
            preferencesRepository.setSelectedAdhanVoice(voice)
        }
    }

    fun setUseDedicatedFajrAdhan(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setUseDedicatedFajrAdhan(enabled)
        }
    }

    fun setRespectSilentMode(respect: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setRespectSilentMode(respect)
        }
    }

    fun setDefaultPreAdhanMinutes(minutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setDefaultPreAdhanMinutes(minutes)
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

    fun updatePrayerAlertConfig(prayerType: PrayerType, config: PrayerAlertConfig) {
        viewModelScope.launch {
            preferencesRepository.updatePrayerAlertConfig(prayerType, config)
        }
    }

    fun previewAdhanVoice(voice: AdhanVoice) {
        val preferFajr = voice == AdhanVoice.FAJR_MAKKAH || voice == AdhanVoice.MISHARY_FAJR_SHORT
        adhanAudioManager.previewVoice(
            voice = voice,
            preferFajr = preferFajr,
            offlineOnlyMode = preferences.value.offlineOnlyMode
        )
    }

    fun stopAdhanVoicePreview() {
        adhanAudioManager.stopPreview()
    }

    fun downloadAdhanVoice(voice: AdhanVoice, onComplete: (Boolean, String) -> Unit) {
        adhanAudioManager.downloadVoice(voice, onComplete)
    }

    fun deleteDownloadedAdhanVoice(voice: AdhanVoice) {
        adhanAudioManager.deleteDownloadedVoice(voice)
    }

    fun clearAdhanLibraryError() {
        adhanAudioManager.clearError()
    }

    fun testAdhan() {
        val prefs = preferences.value
        adhanAudioManager.stopPreview()
        AdhanPlaybackService.startAdhan(
            context = appContext,
            prayerName = "الظهر",
            prayerTime = "12:15 م",
            voice = prefs.selectedAdhanVoice,
            isFajr = false,
            useDedicatedFajrAdhan = prefs.useDedicatedFajrAdhan,
            respectSilentMode = prefs.respectSilentMode,
            offlineOnlyMode = prefs.offlineOnlyMode,
            isManualTest = true
        )
    }

    fun testPreAdhanReminder() {
        val prefs = preferences.value
        val lead = prefs.defaultPreAdhanMinutes.takeIf { it > 0 } ?: 10
        adhanAudioManager.stopPreview()
        AdhanPlaybackService.startVoiceAlert(
            context = appContext,
            notificationId = MiqatNotificationHelper.PRE_ADHAN_NOTIFICATION_BASE_ID + 1,
            prayerName = "الظهر",
            alertTitle = "اقترب وقت صلاة الظهر",
            alertBody = "متبقٍ $lead دقائق على الأذان (12:15 م) • تهيّأ للوضوء والصلاة",
            spokenText = "تنبيه: متبقٍ $lead دقائق على صلاة الظهر، تهيأ للوضوء والصلاة.",
            respectSilentMode = prefs.respectSilentMode,
            isManualTest = true
        )
    }

    fun stopAdhan() {
        AdhanPlaybackService.stopAdhan(appContext)
    }

    fun setFontSize(sizeSp: Float) {
        viewModelScope.launch {
            preferencesRepository.setQuranFontSize(sizeSp)
        }
    }

    fun setMushafPageZoom(zoom: Float) {
        viewModelScope.launch {
            preferencesRepository.setMushafPageZoom(zoom)
        }
    }

    fun setMushafSurfaceTheme(theme: MushafSurfaceTheme) {
        viewModelScope.launch {
            preferencesRepository.setMushafSurfaceTheme(theme)
        }
    }

    fun setContinuousMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setContinuousMushafMode(enabled)
        }
    }

    fun setMushafReadingMode(mode: MushafReadingMode) {
        viewModelScope.launch {
            preferencesRepository.setMushafReadingMode(mode)
        }
    }

    fun setAppThemePalette(palette: AppThemePalette) {
        viewModelScope.launch {
            preferencesRepository.setAppThemePalette(palette)
        }
    }

    fun setAppAccentColor(accent: AccentColorOption) {
        viewModelScope.launch {
            preferencesRepository.setAppAccentColor(accent)
        }
    }

    fun setAppBackgroundStyle(style: AppBackgroundStyle) {
        viewModelScope.launch {
            preferencesRepository.setAppBackgroundStyle(style)
        }
    }

    fun applyThemePreset(preset: com.example.domain.model.ThemePresetCombo) {
        viewModelScope.launch {
            preferencesRepository.setAppThemePalette(preset.palette)
            preferencesRepository.setAppBackgroundStyle(preset.background)
            preferencesRepository.setAppAccentColor(preset.accent)
        }
    }

    fun setOfflineOnlyMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setOfflineOnlyMode(enabled)
        }
    }

    fun setWidgetTheme(theme: WidgetThemeStyle) {
        viewModelScope.launch {
            preferencesRepository.setWidgetTheme(theme)
            MiqatWidgetProvider.updateAllWidgets(appContext)
        }
    }

    fun setWidgetClockShape(shape: WidgetClockShape) {
        viewModelScope.launch {
            preferencesRepository.setWidgetClockShape(shape)
            MiqatWidgetProvider.updateAllWidgets(appContext)
        }
    }

    fun setWidgetUse24Hour(use24h: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setWidgetUse24Hour(use24h)
            MiqatWidgetProvider.updateAllWidgets(appContext)
        }
    }

    fun setWidgetShowHijriDate(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setWidgetShowHijriDate(show)
            MiqatWidgetProvider.updateAllWidgets(appContext)
        }
    }

    fun setWidgetShowGregorianDate(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setWidgetShowGregorianDate(show)
            MiqatWidgetProvider.updateAllWidgets(appContext)
        }
    }

    fun setWidgetShowPrayerStrip(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setWidgetShowPrayerStrip(show)
            MiqatWidgetProvider.updateAllWidgets(appContext)
        }
    }

    fun setWidgetShowCity(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setWidgetShowCity(show)
            MiqatWidgetProvider.updateAllWidgets(appContext)
        }
    }

    fun setWidgetClockSize(size: WidgetClockSize) {
        viewModelScope.launch {
            preferencesRepository.setWidgetClockSize(size)
            MiqatWidgetProvider.updateAllWidgets(appContext)
        }
    }

    fun setClockFontStyle(style: ClockFontStyle) {
        viewModelScope.launch {
            preferencesRepository.setClockFontStyle(style)
            MiqatWidgetProvider.updateAllWidgets(appContext)
        }
    }

    fun setHomeClockStyle(style: HomeClockStyle) {
        viewModelScope.launch {
            preferencesRepository.setHomeClockStyle(style)
        }
    }

    fun setShowClockSeconds(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setShowClockSeconds(show)
        }
    }

    fun setPrayerTimeOffset(type: PrayerType, offsetMinutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setPrayerTimeOffset(type, offsetMinutes)
            MiqatWidgetProvider.updateAllWidgets(appContext)
        }
    }

    fun resetAllPrayerOffsets() {
        viewModelScope.launch {
            preferencesRepository.resetAllPrayerOffsets()
            MiqatWidgetProvider.updateAllWidgets(appContext)
        }
    }

    fun refreshPrayerTimesNow(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val repo = prayerTimesRepository ?: run {
                MiqatWidgetProvider.updateAllWidgets(appContext)
                onResult("تمت مزامنة المواقيت المحلية")
                return@launch
            }
            _isRefreshingPrayerTimes.value = true
            try {
                val prefs = preferencesRepository.getCurrentPreferences()
                val outcome = repo.forceRefreshSchedule(prefs)
                onResult(outcome.statusMessage)
            } finally {
                _isRefreshingPrayerTimes.value = false
            }
        }
    }

    fun setHomeLayoutStyle(style: HomeScreenLayoutStyle) {
        viewModelScope.launch {
            preferencesRepository.setHomeLayoutStyle(style)
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        viewModelScope.launch {
            val prefs = preferencesRepository.getCurrentPreferences()
            appUpdateRepository.checkForUpdates(
                manual = manual,
                offlineOnlyMode = prefs.offlineOnlyMode,
                customFeedUrl = prefs.customUpdateFeedUrl
            )
        }
    }

    fun startPlayUpdate(
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        info: AppUpdateInfo,
        preferImmediate: Boolean = false
    ): Boolean = appUpdateRepository.startPlayUpdate(launcher, info, preferImmediate)

    fun completePlayUpdate() {
        appUpdateRepository.completePlayUpdate()
    }

    fun openReleaseUrl(url: String): Boolean = appUpdateRepository.openReleaseUrl(url)

    fun saveCustomUpdateFeedUrl(url: String, andCheckNow: Boolean = true) {
        viewModelScope.launch {
            preferencesRepository.setCustomUpdateFeedUrl(url)
            if (andCheckNow) {
                val prefs = preferencesRepository.getCurrentPreferences()
                appUpdateRepository.checkForUpdates(
                    manual = true,
                    offlineOnlyMode = prefs.offlineOnlyMode,
                    customFeedUrl = prefs.customUpdateFeedUrl
                )
            }
        }
    }

    fun markChangelogSeen(versionCode: Int) {
        viewModelScope.launch {
            preferencesRepository.markVersionChangelogSeen(versionCode)
        }
    }

    companion object {
        fun provideFactory(
            appContext: Context,
            preferencesRepository: UserPreferencesRepository,
            adhanAudioManager: AdhanAudioManager,
            appUpdateRepository: AppUpdateManagerRepository,
            prayerTimesRepository: PrayerTimesRepository? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(
                    appContext.applicationContext,
                    preferencesRepository,
                    adhanAudioManager,
                    appUpdateRepository,
                    prayerTimesRepository
                ) as T
            }
        }
    }
}
