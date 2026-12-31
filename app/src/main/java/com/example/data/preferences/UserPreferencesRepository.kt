package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AccentColorOption
import com.example.domain.model.AdhanVoice
import com.example.domain.model.AppBackgroundStyle
import com.example.domain.model.AppThemePalette
import com.example.domain.model.AsrJuristicMethod
import com.example.domain.model.CalculationMethod
import com.example.domain.model.CityOption
import com.example.domain.model.ClockFontStyle
import com.example.domain.model.DhikrVoiceProfile
import com.example.domain.model.HomeClockStyle
import com.example.domain.model.HomeScreenLayoutStyle
import com.example.domain.model.MushafReadingMode
import com.example.domain.model.MushafSurfaceTheme
import com.example.domain.model.PrayerAlertConfig
import com.example.domain.model.PrayerAlertMode
import com.example.domain.model.PrayerType
import com.example.domain.model.QuranReciter
import com.example.domain.model.WeatherInfo
import com.example.domain.model.WeatherSourceType
import com.example.domain.model.WidgetClockShape
import com.example.domain.model.WidgetClockSize
import com.example.domain.model.WidgetThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "miqat_prefs")

data class UserPreferencesState(
    val cityName: String = "القاهرة",
    val countryName: String = "مصر",
    val latitude: Double = 30.0444,
    val longitude: Double = 31.2357,
    val timeZoneId: String = "Africa/Cairo",
    val calculationMethod: CalculationMethod = CalculationMethod.EGYPT,
    val asrMethod: AsrJuristicMethod = AsrJuristicMethod.SHAFI,
    val enabledReminders: Set<String> = setOf(
        PrayerType.FAJR.name,
        PrayerType.DHUHR.name,
        PrayerType.ASR.name,
        PrayerType.MAGHRIB.name,
        PrayerType.ISHA.name
    ),
    val adhanSoundEnabled: Boolean = true,
    val selectedAdhanVoice: AdhanVoice = AdhanVoice.MAKKAH_HARAM,
    val dhikrVoiceProfile: DhikrVoiceProfile = DhikrVoiceProfile.SALAWAT_PRIMARY_RECORDING,
    val useDedicatedFajrAdhan: Boolean = true,
    val respectSilentMode: Boolean = false,
    val defaultPreAdhanMinutes: Int = 10,
    val salawatReminderEnabled: Boolean = false,
    val salawatReminderIntervalMinutes: Int = 60,
    val perPrayerConfigs: Map<PrayerType, PrayerAlertConfig> = defaultPerPrayerConfigs(),
    val quranFontSizeSp: Float = 24f,
    val isContinuousMushafMode: Boolean = true,
    val mushafReadingMode: MushafReadingMode = MushafReadingMode.PAGE_FLIP,
    val mushafSurfaceTheme: MushafSurfaceTheme = MushafSurfaceTheme.DEFAULT,
    val lastReadSurahNumber: Int = 1,
    val lastReadAyahNumber: Int = 1,
    val lastPdfMushafPage: Int = 1,
    val mushafPageZoom: Float = 1.0f,
    val quranReciter: QuranReciter = QuranReciter.ALAFASY,
    val appThemePalette: AppThemePalette = AppThemePalette.MASJID_EMERALD,
    val appAccentColor: AccentColorOption = AccentColorOption.PALETTE_DEFAULT,
    val appBackgroundStyle: AppBackgroundStyle = AppBackgroundStyle.EMERALD_SANCTUARY,
    val clockFontStyle: ClockFontStyle = ClockFontStyle.ORBITRON_DIGITAL,
    val homeClockStyle: HomeClockStyle = HomeClockStyle.ROYAL_MANDALA_DIAL,
    val showClockSeconds: Boolean = true,
    val prayerTimeOffsets: Map<PrayerType, Int> = emptyMap(),
    val homeLayoutStyle: HomeScreenLayoutStyle = HomeScreenLayoutStyle.ROYAL_DIAL,
    val offlineOnlyMode: Boolean = false,
    val cachedWeather: WeatherInfo? = null,
    val widgetTheme: WidgetThemeStyle = WidgetThemeStyle.ROYAL_INDIGO,
    val widgetClockShape: WidgetClockShape = WidgetClockShape.DIGITAL_CLASSIC,
    val widgetUse24Hour: Boolean = false,
    val widgetShowHijriDate: Boolean = true,
    val widgetShowGregorianDate: Boolean = true,
    val widgetShowPrayerStrip: Boolean = true,
    val widgetShowCity: Boolean = true,
    val widgetClockSize: WidgetClockSize = WidgetClockSize.LARGE,
    val lastSeenVersionCode: Int = 0,
    val customUpdateFeedUrl: String = "",
    val lastUpdateCheckEpochMs: Long = 0L
) {
    fun alertConfigFor(prayerType: PrayerType): PrayerAlertConfig =
        perPrayerConfigs[prayerType] ?: PrayerAlertConfig(
            enabled = prayerType.name in enabledReminders,
            alertMode = if (adhanSoundEnabled) PrayerAlertMode.FULL_ADHAN else PrayerAlertMode.NOTIFICATION_ONLY
        )

    companion object {
        val alertablePrayers: List<PrayerType> = listOf(
            PrayerType.FAJR,
            PrayerType.DHUHR,
            PrayerType.ASR,
            PrayerType.MAGHRIB,
            PrayerType.ISHA
        )

        fun defaultPerPrayerConfigs(): Map<PrayerType, PrayerAlertConfig> =
            alertablePrayers.associateWith { PrayerAlertConfig() }
    }
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val CITY_NAME = stringPreferencesKey("city_name")
        val COUNTRY_NAME = stringPreferencesKey("country_name")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val TIMEZONE_ID = stringPreferencesKey("timezone_id")
        val CALC_METHOD_ID = intPreferencesKey("calc_method_id")
        val ASR_METHOD_ID = intPreferencesKey("asr_method_id")
        val REMINDERS = stringSetPreferencesKey("enabled_reminders")
        val ADHAN_SOUND_ENABLED = booleanPreferencesKey("adhan_sound_enabled")
        val SELECTED_ADHAN_VOICE = stringPreferencesKey("selected_adhan_voice")
        val DHIKR_VOICE_PROFILE = stringPreferencesKey("dhikr_voice_profile")
        val USE_DEDICATED_FAJR_ADHAN = booleanPreferencesKey("use_dedicated_fajr_adhan")
        val RESPECT_SILENT_MODE = booleanPreferencesKey("respect_silent_mode")
        val DEFAULT_PRE_ADHAN_MINUTES = intPreferencesKey("default_pre_adhan_minutes")
        val SALAWAT_REMINDER_ENABLED = booleanPreferencesKey("salawat_reminder_enabled")
        val SALAWAT_REMINDER_INTERVAL_MINUTES = intPreferencesKey("salawat_reminder_interval_minutes")
        fun prayerConfigKey(type: PrayerType) = stringPreferencesKey("prayer_cfg_${type.name.lowercase()}")

        val QURAN_FONT_SIZE = floatPreferencesKey("quran_font_size")
        val CONTINUOUS_MUSHAF = booleanPreferencesKey("continuous_mushaf")
        val MUSHAF_READING_MODE = stringPreferencesKey("mushaf_reading_mode")
        val MUSHAF_THEME = stringPreferencesKey("mushaf_theme")
        val LAST_SURAH = intPreferencesKey("last_surah")
        val LAST_AYAH = intPreferencesKey("last_ayah")
        val LAST_PDF_MUSHAF_PAGE = intPreferencesKey("last_pdf_mushaf_page")
        val MUSHAF_PAGE_ZOOM = floatPreferencesKey("mushaf_page_zoom")
        val MUSHAF_ZOOM_RESET_V2 = booleanPreferencesKey("mushaf_zoom_reset_v2")
        val QURAN_RECITER = stringPreferencesKey("quran_reciter")

        val APP_THEME_PALETTE = stringPreferencesKey("app_theme_palette")
        val APP_ACCENT_COLOR = stringPreferencesKey("app_accent_color")
        val APP_BACKGROUND_STYLE = stringPreferencesKey("app_background_style")
        val CLOCK_FONT_STYLE = stringPreferencesKey("clock_font_style")
        val HOME_CLOCK_STYLE = stringPreferencesKey("home_clock_style")
        val SHOW_CLOCK_SECONDS = booleanPreferencesKey("show_clock_seconds")
        fun prayerOffsetKey(type: PrayerType) = intPreferencesKey("prayer_offset_${type.name.lowercase()}")
        val HOME_LAYOUT_STYLE = stringPreferencesKey("home_layout_style")
        val OFFLINE_ONLY_MODE = booleanPreferencesKey("offline_only_mode")

        val CACHED_WEATHER_CITY = stringPreferencesKey("cached_weather_city")
        val CACHED_WEATHER_TEMP = intPreferencesKey("cached_weather_temp")
        val CACHED_WEATHER_FEELS = intPreferencesKey("cached_weather_feels")
        val CACHED_WEATHER_HIGH = intPreferencesKey("cached_weather_high")
        val CACHED_WEATHER_LOW = intPreferencesKey("cached_weather_low")
        val CACHED_WEATHER_HUMIDITY = intPreferencesKey("cached_weather_humidity")
        val CACHED_WEATHER_WIND = intPreferencesKey("cached_weather_wind")
        val CACHED_WEATHER_CODE = intPreferencesKey("cached_weather_code")
        val CACHED_WEATHER_CONDITION = stringPreferencesKey("cached_weather_condition")
        val CACHED_WEATHER_IS_DAY = booleanPreferencesKey("cached_weather_is_day")
        val CACHED_WEATHER_UPDATED_AT = longPreferencesKey("cached_weather_updated_at")

        val WIDGET_THEME = stringPreferencesKey("widget_theme")
        val WIDGET_CLOCK_SHAPE = stringPreferencesKey("widget_clock_shape")
        val WIDGET_USE_24H = booleanPreferencesKey("widget_use_24h")
        val WIDGET_SHOW_HIJRI = booleanPreferencesKey("widget_show_hijri")
        val WIDGET_SHOW_GREGORIAN = booleanPreferencesKey("widget_show_gregorian")
        val WIDGET_SHOW_PRAYERS = booleanPreferencesKey("widget_show_prayers")
        val WIDGET_SHOW_CITY = booleanPreferencesKey("widget_show_city")
        val WIDGET_CLOCK_SIZE = stringPreferencesKey("widget_clock_size")
        val LAST_SEEN_VERSION_CODE = intPreferencesKey("last_seen_version_code")
        val CUSTOM_UPDATE_FEED_URL = stringPreferencesKey("custom_update_feed_url")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
    }

    val preferencesFlow: Flow<UserPreferencesState> = context.dataStore.data.map { prefs ->
        val defaultReminders = setOf(
            PrayerType.FAJR.name,
            PrayerType.DHUHR.name,
            PrayerType.ASR.name,
            PrayerType.MAGHRIB.name,
            PrayerType.ISHA.name
        )
        val rawEnabledReminders = prefs[Keys.REMINDERS] ?: defaultReminders
        val globalAdhanEnabled = prefs[Keys.ADHAN_SOUND_ENABLED] ?: true

        val prayerConfigs = UserPreferencesState.alertablePrayers.associateWith { prayerType ->
            val encoded = prefs[Keys.prayerConfigKey(prayerType)]
            if (encoded != null) {
                PrayerAlertConfig.decode(encoded)
            } else {
                PrayerAlertConfig(
                    enabled = prayerType.name in rawEnabledReminders,
                    alertMode = if (globalAdhanEnabled) {
                        PrayerAlertMode.FULL_ADHAN
                    } else {
                        PrayerAlertMode.NOTIFICATION_ONLY
                    },
                    preAdhanMinutesOverride = null
                )
            }
        }
        val activeReminderNames = prayerConfigs
            .filterValues { it.isPrayerAlarmActive() }
            .keys
            .map { it.name }
            .toSet()

        val cachedWeatherCity = prefs[Keys.CACHED_WEATHER_CITY]
        val cachedWeatherTemp = prefs[Keys.CACHED_WEATHER_TEMP]
        val cachedWeather = if (cachedWeatherCity != null && cachedWeatherTemp != null) {
            WeatherInfo(
                cityName = cachedWeatherCity,
                temperatureC = cachedWeatherTemp,
                feelsLikeC = prefs[Keys.CACHED_WEATHER_FEELS] ?: cachedWeatherTemp,
                highC = prefs[Keys.CACHED_WEATHER_HIGH] ?: (cachedWeatherTemp + 3),
                lowC = prefs[Keys.CACHED_WEATHER_LOW] ?: (cachedWeatherTemp - 4),
                humidityPercent = prefs[Keys.CACHED_WEATHER_HUMIDITY] ?: 45,
                windSpeedKmh = prefs[Keys.CACHED_WEATHER_WIND] ?: 10,
                conditionArabic = prefs[Keys.CACHED_WEATHER_CONDITION] ?: "مستقر",
                weatherCode = prefs[Keys.CACHED_WEATHER_CODE] ?: 0,
                isDay = prefs[Keys.CACHED_WEATHER_IS_DAY] ?: true,
                sourceType = WeatherSourceType.CACHED_OFFLINE,
                updatedAtMillis = prefs[Keys.CACHED_WEATHER_UPDATED_AT] ?: 0L
            )
        } else null

        UserPreferencesState(
            cityName = prefs[Keys.CITY_NAME] ?: "القاهرة",
            countryName = prefs[Keys.COUNTRY_NAME] ?: "مصر",
            latitude = prefs[Keys.LATITUDE] ?: 30.0444,
            longitude = prefs[Keys.LONGITUDE] ?: 31.2357,
            timeZoneId = prefs[Keys.TIMEZONE_ID] ?: "Africa/Cairo",
            calculationMethod = CalculationMethod.fromId(prefs[Keys.CALC_METHOD_ID] ?: 5),
            asrMethod = AsrJuristicMethod.fromId(prefs[Keys.ASR_METHOD_ID] ?: 0),
            enabledReminders = activeReminderNames,
            adhanSoundEnabled = globalAdhanEnabled,
            selectedAdhanVoice = AdhanVoice.fromName(prefs[Keys.SELECTED_ADHAN_VOICE]),
            dhikrVoiceProfile = DhikrVoiceProfile.fromName(prefs[Keys.DHIKR_VOICE_PROFILE]),
            useDedicatedFajrAdhan = prefs[Keys.USE_DEDICATED_FAJR_ADHAN] ?: true,
            respectSilentMode = prefs[Keys.RESPECT_SILENT_MODE] ?: false,
            defaultPreAdhanMinutes = prefs[Keys.DEFAULT_PRE_ADHAN_MINUTES] ?: 10,
            salawatReminderEnabled = prefs[Keys.SALAWAT_REMINDER_ENABLED] ?: false,
            salawatReminderIntervalMinutes = (prefs[Keys.SALAWAT_REMINDER_INTERVAL_MINUTES] ?: 60).let {
                if (it in setOf(15, 30, 60)) it else 60
            },
            perPrayerConfigs = prayerConfigs,
            quranFontSizeSp = prefs[Keys.QURAN_FONT_SIZE] ?: 24f,
            isContinuousMushafMode = prefs[Keys.CONTINUOUS_MUSHAF] ?: true,
            mushafReadingMode = MushafReadingMode.fromName(prefs[Keys.MUSHAF_READING_MODE]),
            mushafSurfaceTheme = prefs[Keys.MUSHAF_THEME]?.let { name ->
                MushafSurfaceTheme.entries.firstOrNull { it.name == name }
            } ?: MushafSurfaceTheme.DEFAULT,
            lastReadSurahNumber = prefs[Keys.LAST_SURAH] ?: 1,
            lastReadAyahNumber = prefs[Keys.LAST_AYAH] ?: 1,
            lastPdfMushafPage = (prefs[Keys.LAST_PDF_MUSHAF_PAGE] ?: 1).coerceIn(1, 569),
            mushafPageZoom = if (prefs[Keys.MUSHAF_ZOOM_RESET_V2] == true) {
                (prefs[Keys.MUSHAF_PAGE_ZOOM] ?: 1.0f).coerceIn(1f, 2.6f)
            } else {
                1.0f
            },
            quranReciter = QuranReciter.fromName(prefs[Keys.QURAN_RECITER]),
            appThemePalette = prefs[Keys.APP_THEME_PALETTE]?.let { AppThemePalette.fromName(it) }
                ?: AppThemePalette.MASJID_EMERALD,
            appAccentColor = AccentColorOption.fromName(prefs[Keys.APP_ACCENT_COLOR]),
            appBackgroundStyle = prefs[Keys.APP_BACKGROUND_STYLE]?.let { AppBackgroundStyle.fromName(it) }
                ?: AppBackgroundStyle.EMERALD_SANCTUARY,
            clockFontStyle = ClockFontStyle.fromName(prefs[Keys.CLOCK_FONT_STYLE]),
            homeClockStyle = HomeClockStyle.fromName(prefs[Keys.HOME_CLOCK_STYLE]),
            showClockSeconds = prefs[Keys.SHOW_CLOCK_SECONDS] ?: true,
            prayerTimeOffsets = PrayerType.entries.associateWith { type ->
                (prefs[Keys.prayerOffsetKey(type)] ?: 0).coerceIn(-30, 30)
            }.filterValues { it != 0 },
            homeLayoutStyle = HomeScreenLayoutStyle.fromName(prefs[Keys.HOME_LAYOUT_STYLE]),
            offlineOnlyMode = prefs[Keys.OFFLINE_ONLY_MODE] ?: false,
            cachedWeather = cachedWeather,
            widgetTheme = prefs[Keys.WIDGET_THEME]?.let { name ->
                WidgetThemeStyle.entries.firstOrNull { it.name == name }
            } ?: WidgetThemeStyle.ROYAL_INDIGO,
            widgetClockShape = WidgetClockShape.fromName(prefs[Keys.WIDGET_CLOCK_SHAPE]),
            widgetUse24Hour = false,
            widgetShowHijriDate = prefs[Keys.WIDGET_SHOW_HIJRI] ?: true,
            widgetShowGregorianDate = prefs[Keys.WIDGET_SHOW_GREGORIAN] ?: true,
            widgetShowPrayerStrip = prefs[Keys.WIDGET_SHOW_PRAYERS] ?: true,
            widgetShowCity = prefs[Keys.WIDGET_SHOW_CITY] ?: true,
            widgetClockSize = prefs[Keys.WIDGET_CLOCK_SIZE]?.let { name ->
                WidgetClockSize.entries.firstOrNull { it.name == name }
            } ?: WidgetClockSize.LARGE,
            lastSeenVersionCode = prefs[Keys.LAST_SEEN_VERSION_CODE] ?: 0,
            customUpdateFeedUrl = prefs[Keys.CUSTOM_UPDATE_FEED_URL] ?: "",
            lastUpdateCheckEpochMs = prefs[Keys.LAST_UPDATE_CHECK_MS] ?: 0L
        )
    }

    suspend fun getCurrentPreferences(): UserPreferencesState = preferencesFlow.first()

    suspend fun setCity(city: CityOption) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CITY_NAME] = city.nameAr
            prefs[Keys.COUNTRY_NAME] = city.countryAr
            prefs[Keys.LATITUDE] = city.latitude
            prefs[Keys.LONGITUDE] = city.longitude
            prefs[Keys.TIMEZONE_ID] = city.timeZoneId
        }
    }

    suspend fun setCalculationMethod(method: CalculationMethod) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CALC_METHOD_ID] = method.id
        }
    }

    suspend fun setAsrMethod(method: AsrJuristicMethod) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ASR_METHOD_ID] = method.id
        }
    }

    suspend fun togglePrayerReminder(prayerType: PrayerType) {
        context.dataStore.edit { prefs ->
            val currentReminders = prefs[Keys.REMINDERS] ?: UserPreferencesState.alertablePrayers.map { it.name }.toSet()
            val existingCfg = prefs[Keys.prayerConfigKey(prayerType)]?.let { PrayerAlertConfig.decode(it) }
                ?: PrayerAlertConfig(enabled = prayerType.name in currentReminders)
            val newEnabled = !existingCfg.isPrayerAlarmActive()
            val newMode = if (newEnabled && existingCfg.alertMode == PrayerAlertMode.SILENT) {
                PrayerAlertMode.FULL_ADHAN
            } else {
                existingCfg.alertMode
            }
            val updatedCfg = existingCfg.copy(enabled = newEnabled, alertMode = newMode)
            prefs[Keys.prayerConfigKey(prayerType)] = updatedCfg.encode()

            prefs[Keys.REMINDERS] = if (updatedCfg.isPrayerAlarmActive()) {
                currentReminders + prayerType.name
            } else {
                currentReminders - prayerType.name
            }
        }
    }

    suspend fun updatePrayerAlertConfig(prayerType: PrayerType, config: PrayerAlertConfig) {
        context.dataStore.edit { prefs ->
            val normalized = if (config.alertMode == PrayerAlertMode.SILENT) {
                config.copy(enabled = false)
            } else {
                config
            }
            prefs[Keys.prayerConfigKey(prayerType)] = normalized.encode()
            val currentReminders = prefs[Keys.REMINDERS] ?: UserPreferencesState.alertablePrayers.map { it.name }.toSet()
            prefs[Keys.REMINDERS] = if (normalized.isPrayerAlarmActive()) {
                currentReminders + prayerType.name
            } else {
                currentReminders - prayerType.name
            }
        }
    }

    suspend fun setAdhanSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ADHAN_SOUND_ENABLED] = enabled
        }
    }

    suspend fun setSelectedAdhanVoice(voice: AdhanVoice) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SELECTED_ADHAN_VOICE] = voice.name
        }
    }

    suspend fun setDhikrVoiceProfile(profile: DhikrVoiceProfile) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DHIKR_VOICE_PROFILE] = profile.name
        }
    }

    suspend fun setUseDedicatedFajrAdhan(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USE_DEDICATED_FAJR_ADHAN] = enabled
        }
    }

    suspend fun setRespectSilentMode(respect: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.RESPECT_SILENT_MODE] = respect
        }
    }

    suspend fun setDefaultPreAdhanMinutes(minutes: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_PRE_ADHAN_MINUTES] = minutes.coerceIn(0, 60)
        }
    }

    suspend fun setSalawatReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SALAWAT_REMINDER_ENABLED] = enabled
        }
    }

    suspend fun setSalawatReminderIntervalMinutes(minutes: Int) {
        val safeMinutes = if (minutes in setOf(15, 30, 60)) minutes else 60
        context.dataStore.edit { prefs ->
            prefs[Keys.SALAWAT_REMINDER_INTERVAL_MINUTES] = safeMinutes
        }
    }

    suspend fun setQuranFontSize(sizeSp: Float) {
        context.dataStore.edit { prefs ->
            prefs[Keys.QURAN_FONT_SIZE] = sizeSp.coerceIn(18f, 38f)
        }
    }

    suspend fun setContinuousMushafMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CONTINUOUS_MUSHAF] = enabled
        }
    }

    suspend fun setMushafSurfaceTheme(theme: MushafSurfaceTheme) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MUSHAF_THEME] = theme.name
        }
    }

    suspend fun setMushafReadingMode(mode: MushafReadingMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MUSHAF_READING_MODE] = mode.name
        }
    }

    suspend fun saveLastReadPosition(surahNumber: Int, ayahNumber: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SURAH] = surahNumber
            prefs[Keys.LAST_AYAH] = ayahNumber
        }
    }

    suspend fun saveLastPdfMushafPage(page: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_PDF_MUSHAF_PAGE] = page.coerceIn(1, 569)
        }
    }

    suspend fun setMushafPageZoom(zoom: Float) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MUSHAF_PAGE_ZOOM] = zoom.coerceIn(1f, 2.6f)
        }
    }

    suspend fun resetMushafZoomV1IfNeeded() {
        context.dataStore.edit { prefs ->
            if (prefs[Keys.MUSHAF_ZOOM_RESET_V2] != true) {
                prefs[Keys.MUSHAF_PAGE_ZOOM] = 1.0f
                prefs[Keys.MUSHAF_ZOOM_RESET_V2] = true
            }
        }
    }

    suspend fun setQuranReciter(reciter: QuranReciter) {
        context.dataStore.edit { prefs ->
            prefs[Keys.QURAN_RECITER] = reciter.name
        }
    }

    suspend fun setAppThemePalette(palette: AppThemePalette) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_THEME_PALETTE] = palette.name
        }
    }

    suspend fun setAppAccentColor(accent: AccentColorOption) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_ACCENT_COLOR] = accent.name
        }
    }

    suspend fun setAppBackgroundStyle(style: AppBackgroundStyle) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_BACKGROUND_STYLE] = style.name
        }
    }

    suspend fun setOfflineOnlyMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.OFFLINE_ONLY_MODE] = enabled
        }
    }

    suspend fun saveCachedWeather(info: WeatherInfo) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CACHED_WEATHER_CITY] = info.cityName
            prefs[Keys.CACHED_WEATHER_TEMP] = info.temperatureC
            prefs[Keys.CACHED_WEATHER_FEELS] = info.feelsLikeC
            prefs[Keys.CACHED_WEATHER_HIGH] = info.highC
            prefs[Keys.CACHED_WEATHER_LOW] = info.lowC
            prefs[Keys.CACHED_WEATHER_HUMIDITY] = info.humidityPercent
            prefs[Keys.CACHED_WEATHER_WIND] = info.windSpeedKmh
            prefs[Keys.CACHED_WEATHER_CODE] = info.weatherCode
            prefs[Keys.CACHED_WEATHER_CONDITION] = info.conditionArabic
            prefs[Keys.CACHED_WEATHER_IS_DAY] = info.isDay
            prefs[Keys.CACHED_WEATHER_UPDATED_AT] = info.updatedAtMillis
        }
    }

    suspend fun setWidgetTheme(theme: WidgetThemeStyle) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WIDGET_THEME] = theme.name
        }
    }

    suspend fun setWidgetClockShape(shape: WidgetClockShape) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WIDGET_CLOCK_SHAPE] = shape.name
        }
    }

    suspend fun setWidgetUse24Hour(@Suppress("UNUSED_PARAMETER") use24Hour: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WIDGET_USE_24H] = false
        }
    }

    suspend fun setWidgetShowHijriDate(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WIDGET_SHOW_HIJRI] = show
        }
    }

    suspend fun setWidgetShowGregorianDate(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WIDGET_SHOW_GREGORIAN] = show
        }
    }

    suspend fun setWidgetShowPrayerStrip(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WIDGET_SHOW_PRAYERS] = show
        }
    }

    suspend fun setWidgetShowCity(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WIDGET_SHOW_CITY] = show
        }
    }

    suspend fun setWidgetClockSize(size: WidgetClockSize) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WIDGET_CLOCK_SIZE] = size.name
        }
    }

    suspend fun setClockFontStyle(style: ClockFontStyle) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CLOCK_FONT_STYLE] = style.name
        }
    }

    suspend fun setHomeClockStyle(style: HomeClockStyle) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HOME_CLOCK_STYLE] = style.name
        }
    }

    suspend fun setShowClockSeconds(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHOW_CLOCK_SECONDS] = show
        }
    }

    suspend fun setPrayerTimeOffset(type: PrayerType, offsetMinutes: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.prayerOffsetKey(type)] = offsetMinutes.coerceIn(-30, 30)
        }
    }

    suspend fun resetAllPrayerOffsets() {
        context.dataStore.edit { prefs ->
            PrayerType.entries.forEach { type ->
                prefs.remove(Keys.prayerOffsetKey(type))
            }
        }
    }

    suspend fun setHomeLayoutStyle(style: HomeScreenLayoutStyle) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HOME_LAYOUT_STYLE] = style.name
        }
    }

    suspend fun markVersionChangelogSeen(versionCode: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SEEN_VERSION_CODE] = versionCode
        }
    }

    suspend fun setCustomUpdateFeedUrl(url: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CUSTOM_UPDATE_FEED_URL] = url.trim()
        }
    }

    suspend fun saveLastUpdateCheckTime(epochMs: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_UPDATE_CHECK_MS] = epochMs
        }
    }
}
