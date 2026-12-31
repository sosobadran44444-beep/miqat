package com.example.data.repository

import android.content.Context
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserPreferencesState
import com.example.data.remote.WeatherApiService
import com.example.domain.model.WeatherInfo
import com.example.domain.model.WeatherSourceType
import com.example.util.NetworkUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

class WeatherRepository(
    private val appContext: Context,
    private val weatherApiService: WeatherApiService,
    private val preferencesRepository: UserPreferencesRepository
) {

    suspend fun getWeatherForLocation(
        prefs: UserPreferencesState,
        forceRefresh: Boolean = false
    ): WeatherInfo = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cachedForCity = prefs.cachedWeather?.takeIf { it.cityName == prefs.cityName }
        val isFreshCache = cachedForCity != null && (now - cachedForCity.updatedAtMillis) < CACHE_TTL_MS

        if (!forceRefresh && cachedForCity != null && isFreshCache) {
            return@withContext cachedForCity.copy(
                sourceType = if (prefs.offlineOnlyMode || !NetworkUtils.hasInternetConnection(appContext)) {
                    WeatherSourceType.CACHED_OFFLINE
                } else {
                    WeatherSourceType.LIVE_ONLINE
                }
            )
        }

        if (!prefs.offlineOnlyMode && NetworkUtils.hasInternetConnection(appContext)) {
            val remote = withTimeoutOrNull(4500L) {
                runCatching {
                    val resp = weatherApiService.getCurrentWeather(
                        latitude = prefs.latitude,
                        longitude = prefs.longitude
                    )
                    val cur = resp.current ?: return@runCatching null
                    val temp = (cur.temperature2m ?: return@runCatching null).roundToInt()
                    val feels = (cur.apparentTemperature ?: temp.toDouble()).roundToInt()
                    val high = resp.daily?.temperature2mMax?.firstOrNull()?.roundToInt() ?: (temp + 3)
                    val low = resp.daily?.temperature2mMin?.firstOrNull()?.roundToInt() ?: (temp - 5)
                    val code = cur.weatherCode ?: 0
                    val isDay = (cur.isDay ?: 1) == 1
                    WeatherInfo(
                        cityName = prefs.cityName,
                        temperatureC = temp,
                        feelsLikeC = feels,
                        highC = high,
                        lowC = low,
                        humidityPercent = cur.relativeHumidity2m ?: 45,
                        windSpeedKmh = (cur.windSpeed10m ?: 10.0).roundToInt(),
                        conditionArabic = mapWmoCodeToArabic(code, isDay),
                        weatherCode = code,
                        isDay = isDay,
                        sourceType = WeatherSourceType.LIVE_ONLINE,
                        updatedAtMillis = now
                    )
                }.getOrNull()
            }
            if (remote != null) {
                preferencesRepository.saveCachedWeather(remote)
                return@withContext remote
            }
        }

        if (cachedForCity != null) {
            return@withContext cachedForCity.copy(sourceType = WeatherSourceType.CACHED_OFFLINE)
        }

        buildOfflineClimateEstimate(prefs, now)
    }

    private fun buildOfflineClimateEstimate(
        prefs: UserPreferencesState,
        nowMillis: Long
    ): WeatherInfo {
        val tz = TimeZone.getTimeZone(prefs.timeZoneId)
        val cal = Calendar.getInstance(tz)
        val month = cal.get(Calendar.MONTH) + 1 // 1..12
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val isDay = hour in 6..18

        val absLat = abs(prefs.latitude)
        val annualMean = 30.5 - (absLat * 0.34)
        val seasonalAmp = if (absLat < 18.0) 3.5 else (6.5 + (absLat - 18.0) * 0.14).coerceAtMost(13.0)
        // Warmest around July (7.5) in northern hemisphere, Jan in southern hemisphere
        val phaseMonth = if (prefs.latitude >= 0.0) 7.5 else 1.5
        val seasonalOffset = seasonalAmp * cos(((month - phaseMonth) / 12.0) * 2.0 * PI)
        val diurnalOffset = -4.5 * cos(((hour - 14.5) / 24.0) * 2.0 * PI)

        val temp = (annualMean + seasonalOffset + diurnalOffset).roundToInt()
        val high = (annualMean + seasonalOffset + 5.0).roundToInt()
        val low = (annualMean + seasonalOffset - 5.5).roundToInt()
        val humidity = when {
            absLat > 42 -> 68
            month in 11..12 || month in 1..2 -> 56
            else -> 40
        }
        val weatherCode = if (absLat > 44 && (month in 11..12 || month in 1..3)) 2 else 0

        return WeatherInfo(
            cityName = prefs.cityName,
            temperatureC = temp,
            feelsLikeC = temp,
            highC = high,
            lowC = low,
            humidityPercent = humidity,
            windSpeedKmh = 12,
            conditionArabic = mapWmoCodeToArabic(weatherCode, isDay),
            weatherCode = weatherCode,
            isDay = isDay,
            sourceType = WeatherSourceType.OFFLINE_CLIMATE_ESTIMATE,
            updatedAtMillis = nowMillis
        )
    }

    private fun mapWmoCodeToArabic(code: Int, isDay: Boolean): String = when (code) {
        0 -> if (isDay) "سماء صافية" else "ليل صافٍ"
        1 -> if (isDay) "صافٍ غالباً" else "صافٍ غالباً"
        2 -> "غائم جزئياً"
        3 -> "غائم"
        45, 48 -> "ضباب خفيف"
        51, 53, 55, 56, 57 -> "رذاذ خفيف"
        61, 63, 65, 66, 67 -> "أمطار"
        71, 73, 75, 77 -> "ثلوج"
        80, 81, 82 -> "زخات مطر"
        85, 86 -> "زخات ثلجية"
        95, 96, 99 -> "عاصفة رعدية"
        else -> "أجواء معتدلة"
    }

    companion object {
        private const val CACHE_TTL_MS = 25 * 60 * 1000L
    }
}
