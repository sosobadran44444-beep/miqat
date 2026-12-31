package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alarm.AdhanPlaybackService
import com.example.alarm.MiqatAlarmScheduler
import com.example.data.location.LocationHelper
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserPreferencesState
import com.example.data.repository.PrayerTimesRepository
import com.example.data.repository.WeatherRepository
import com.example.domain.model.BuiltInCities
import com.example.domain.model.CityOption
import com.example.domain.model.ClockFontStyle
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.HomeClockStyle
import com.example.domain.model.HomeScreenLayoutStyle
import com.example.domain.model.NearbyMosqueInfo
import com.example.domain.model.PrayerAlertConfig
import com.example.domain.model.PrayerType
import com.example.domain.model.WeatherInfo
import com.example.widget.MiqatWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PrayerUiState {
    data object Loading : PrayerUiState
    data class Ready(val schedule: DailyPrayerSchedule) : PrayerUiState
}

class PrayerViewModel(
    private val appContext: Context,
    private val prayerTimesRepository: PrayerTimesRepository,
    private val weatherRepository: WeatherRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val locationHelper: LocationHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow<PrayerUiState>(PrayerUiState.Loading)
    val uiState: StateFlow<PrayerUiState> = _uiState.asStateFlow()

    private val _weatherState = MutableStateFlow<WeatherInfo?>(null)
    val weatherState: StateFlow<WeatherInfo?> = _weatherState.asStateFlow()

    private val _isRefreshingWeather = MutableStateFlow(false)
    val isRefreshingWeather: StateFlow<Boolean> = _isRefreshingWeather.asStateFlow()

    private val _isRefreshingPrayerTimes = MutableStateFlow(false)
    val isRefreshingPrayerTimes: StateFlow<Boolean> = _isRefreshingPrayerTimes.asStateFlow()

    private val _nearbyMosques = MutableStateFlow<List<NearbyMosqueInfo>>(emptyList())
    val nearbyMosques: StateFlow<List<NearbyMosqueInfo>> = _nearbyMosques.asStateFlow()

    private val _isLoadingMosques = MutableStateFlow(false)
    val isLoadingMosques: StateFlow<Boolean> = _isLoadingMosques.asStateFlow()

    private var lastMosquesKey: String? = null

    private val _locationStatusMessage = MutableStateFlow<String?>(null)
    val locationStatusMessage: StateFlow<String?> = _locationStatusMessage.asStateFlow()

    val isAdhanPlaying: StateFlow<Boolean> = AdhanPlaybackService.isPlaying
    val activeAdhanVoiceName: StateFlow<String?> = AdhanPlaybackService.activeVoiceName

    val preferences: StateFlow<UserPreferencesState> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferencesState())

    val availableCities: List<CityOption> = BuiltInCities.cities

    init {
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collectLatest { prefs ->
                MiqatAlarmScheduler.scheduleAllPrayerAlarms(appContext, prefs)
                MiqatWidgetProvider.updateAllWidgets(appContext)
                launch {
                    _weatherState.value = weatherRepository.getWeatherForLocation(prefs, forceRefresh = false)
                }
                val mosqueKey = "${(prefs.latitude * 100).toInt()}_${(prefs.longitude * 100).toInt()}"
                if (!prefs.offlineOnlyMode && lastMosquesKey != mosqueKey) {
                    lastMosquesKey = mosqueKey
                    launch {
                        _isLoadingMosques.value = true
                        _nearbyMosques.value = locationHelper.findNearbyMosques(prefs.latitude, prefs.longitude)
                        _isLoadingMosques.value = false
                    }
                }
                while (true) {
                    val schedule = prayerTimesRepository.getScheduleForNow(prefs)
                    _uiState.value = PrayerUiState.Ready(schedule)
                    delay(1000L)
                }
            }
        }
    }

    fun refreshNearbyMosques() {
        viewModelScope.launch {
            val prefs = preferencesRepository.getCurrentPreferences()
            if (prefs.offlineOnlyMode) return@launch
            _isLoadingMosques.value = true
            _nearbyMosques.value = locationHelper.findNearbyMosques(prefs.latitude, prefs.longitude)
            _isLoadingMosques.value = false
        }
    }

    fun refreshWeather() {
        viewModelScope.launch {
            _isRefreshingWeather.value = true
            val prefs = preferencesRepository.getCurrentPreferences()
            _weatherState.value = weatherRepository.getWeatherForLocation(prefs, forceRefresh = true)
            _isRefreshingWeather.value = false
        }
    }

    fun selectCity(city: CityOption) {
        viewModelScope.launch {
            preferencesRepository.setCity(city)
            _locationStatusMessage.value = "تم تحديث المدينة إلى ${city.nameAr}"
        }
    }

    fun refreshLocationFromGps() {
        viewModelScope.launch {
            val detected = locationHelper.detectCurrentCity()
            if (detected != null) {
                preferencesRepository.setCity(detected)
                _locationStatusMessage.value = "تم تحديد موقعك: ${detected.nameAr}"
            } else {
                _locationStatusMessage.value = "تعذر الحصول على الموقع حالياً، يمكنك اختيار المدينة يدوياً"
            }
        }
    }

    fun toggleReminder(prayerType: PrayerType) {
        viewModelScope.launch {
            preferencesRepository.togglePrayerReminder(prayerType)
        }
    }

    fun updatePrayerAlertConfig(prayerType: PrayerType, config: PrayerAlertConfig) {
        viewModelScope.launch {
            preferencesRepository.updatePrayerAlertConfig(prayerType, config)
            _locationStatusMessage.value = "تم حفظ تنبيهات صلاة ${prayerType.arabicName}"
        }
    }

    fun refreshPrayerTimes() {
        viewModelScope.launch {
            _isRefreshingPrayerTimes.value = true
            try {
                val prefs = preferencesRepository.getCurrentPreferences()
                val outcome = prayerTimesRepository.forceRefreshSchedule(prefs)
                _uiState.value = PrayerUiState.Ready(outcome.schedule)
                _locationStatusMessage.value = outcome.statusMessage
            } finally {
                _isRefreshingPrayerTimes.value = false
            }
        }
    }

    fun setHomeClockStyle(style: HomeClockStyle) {
        viewModelScope.launch {
            preferencesRepository.setHomeClockStyle(style)
        }
    }

    fun setClockFontStyle(style: ClockFontStyle) {
        viewModelScope.launch {
            preferencesRepository.setClockFontStyle(style)
            MiqatWidgetProvider.updateAllWidgets(appContext)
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
        }
    }

    fun resetAllPrayerOffsets() {
        viewModelScope.launch {
            preferencesRepository.resetAllPrayerOffsets()
            _locationStatusMessage.value = "تمت إعادة ضبط الفوارق اليدوية للمواقيت إلى الصفر"
        }
    }

    fun setHomeLayoutStyle(style: HomeScreenLayoutStyle) {
        viewModelScope.launch {
            preferencesRepository.setHomeLayoutStyle(style)
        }
    }

    fun testAdhanNow() {
        val currentState = uiState.value
        val prefs = preferences.value
        val nextPrayer = (currentState as? PrayerUiState.Ready)?.schedule?.nextPrayer
        val nextName = if (currentState is PrayerUiState.Ready) {
            currentState.schedule.nextPrayerName
        } else {
            "الظهر"
        }
        val nextTime = if (currentState is PrayerUiState.Ready) {
            currentState.schedule.prayers.firstOrNull { it.isNext }?.formattedTime ?: ""
        } else {
            ""
        }
        AdhanPlaybackService.startAdhan(
            context = appContext,
            prayerName = nextName,
            prayerTime = nextTime,
            voice = prefs.selectedAdhanVoice,
            isFajr = nextPrayer == PrayerType.FAJR,
            useDedicatedFajrAdhan = prefs.useDedicatedFajrAdhan,
            respectSilentMode = prefs.respectSilentMode,
            offlineOnlyMode = prefs.offlineOnlyMode,
            isManualTest = true
        )
    }

    fun stopAdhanNow() {
        AdhanPlaybackService.stopAdhan(appContext)
    }

    fun clearStatusMessage() {
        _locationStatusMessage.value = null
    }

    companion object {
        fun provideFactory(
            appContext: Context,
            prayerTimesRepository: PrayerTimesRepository,
            weatherRepository: WeatherRepository,
            preferencesRepository: UserPreferencesRepository,
            locationHelper: LocationHelper
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return PrayerViewModel(
                    appContext.applicationContext,
                    prayerTimesRepository,
                    weatherRepository,
                    preferencesRepository,
                    locationHelper
                ) as T
            }
        }
    }
}
