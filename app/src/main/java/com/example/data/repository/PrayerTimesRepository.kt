package com.example.data.repository

import android.content.Context
import com.example.alarm.MiqatAlarmScheduler
import com.example.data.preferences.UserPreferencesState
import com.example.data.remote.AladhanApiService
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.PrayerTimeItem
import com.example.domain.model.PrayerType
import com.example.domain.prayer.HijriDateHelper
import com.example.domain.prayer.PrayerTimesCalculator
import com.example.util.NetworkUtils
import com.example.widget.MiqatWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

data class RefreshPrayerTimesOutcome(
    val schedule: DailyPrayerSchedule,
    val syncedFromNetwork: Boolean,
    val statusMessage: String
)

class PrayerTimesRepository(
    private val appContext: Context,
    private val aladhanApiService: AladhanApiService
) {

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val diskPrefs by lazy {
        appContext.getSharedPreferences("miqat_prayer_sync_cache", Context.MODE_PRIVATE)
    }

    private data class CacheKey(
        val dateKey: String,
        val latRounded: Int,
        val lngRounded: Int,
        val methodId: Int,
        val schoolId: Int,
        val timeZoneId: String
    ) {
        fun storageId(): String =
            "${dateKey}_${latRounded}_${lngRounded}_${methodId}_${schoolId}_${timeZoneId}"
    }

    private data class CachedDayTimings(
        val minutesMap: Map<PrayerType, Int>,
        val hijriArabic: String?,
        val isFromNetwork: Boolean,
        val syncedAtMillis: Long
    )

    @Volatile
    private var cachedKey: CacheKey? = null

    @Volatile
    private var cachedDayTimings: CachedDayTimings? = null

    private val networkAttemptedKeys = ConcurrentHashMap.newKeySet<CacheKey>()

    suspend fun getScheduleForNow(prefs: UserPreferencesState): DailyPrayerSchedule {
        val tz = TimeZone.getTimeZone(prefs.timeZoneId)
        val cal = Calendar.getInstance(tz)
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val dateKey = String.format(Locale.US, "%02d-%02d-%04d", day, month, year)

        val key = CacheKey(
            dateKey = dateKey,
            latRounded = (prefs.latitude * 100).toInt(),
            lngRounded = (prefs.longitude * 100).toInt(),
            methodId = prefs.calculationMethod.id,
            schoolId = prefs.asrMethod.id,
            timeZoneId = prefs.timeZoneId
        )

        val dayData = if (cachedKey == key && cachedDayTimings != null) {
            cachedDayTimings!!
        } else {
            val diskCached = loadFromDisk(key)
            if (diskCached != null) {
                cachedKey = key
                cachedDayTimings = diskCached
                diskCached
            } else {
                val localMap = PrayerTimesCalculator.calculateTimesMinutes(
                    year = year,
                    month = month,
                    day = day,
                    latitude = prefs.latitude,
                    longitude = prefs.longitude,
                    timeZoneId = prefs.timeZoneId,
                    method = prefs.calculationMethod,
                    asrMethod = prefs.asrMethod
                )
                val localTimings = CachedDayTimings(
                    minutesMap = localMap,
                    hijriArabic = null,
                    isFromNetwork = false,
                    syncedAtMillis = System.currentTimeMillis()
                )
                cachedKey = key
                cachedDayTimings = localTimings
                triggerBackgroundSyncIfOnline(key, dateKey, prefs)
                localTimings
            }
        }

        return buildSchedule(cal, dayData, prefs)
    }

    suspend fun forceRefreshSchedule(prefs: UserPreferencesState): RefreshPrayerTimesOutcome =
        withContext(Dispatchers.IO) {
            val tz = TimeZone.getTimeZone(prefs.timeZoneId)
            val cal = Calendar.getInstance(tz)
            val year = cal.get(Calendar.YEAR)
            val month = cal.get(Calendar.MONTH) + 1
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val dateKey = String.format(Locale.US, "%02d-%02d-%04d", day, month, year)

            val key = CacheKey(
                dateKey = dateKey,
                latRounded = (prefs.latitude * 100).toInt(),
                lngRounded = (prefs.longitude * 100).toInt(),
                methodId = prefs.calculationMethod.id,
                schoolId = prefs.asrMethod.id,
                timeZoneId = prefs.timeZoneId
            )

            val onlineResult = if (!prefs.offlineOnlyMode && NetworkUtils.hasInternetConnection(appContext)) {
                fetchRemoteTimings(dateKey, prefs)
            } else {
                null
            }

            val finalTimings: CachedDayTimings
            val syncedOnline: Boolean
            val message: String

            if (onlineResult != null) {
                finalTimings = onlineResult
                syncedOnline = true
                saveToDisk(key, onlineResult)
                message = "تم تحديث مواقيت الصلاة لمدينة ${prefs.cityName} بدقة"
            } else {
                val localMap = PrayerTimesCalculator.calculateTimesMinutes(
                    year = year,
                    month = month,
                    day = day,
                    latitude = prefs.latitude,
                    longitude = prefs.longitude,
                    timeZoneId = prefs.timeZoneId,
                    method = prefs.calculationMethod,
                    asrMethod = prefs.asrMethod
                )
                finalTimings = CachedDayTimings(
                    minutesMap = localMap,
                    hijriArabic = null,
                    isFromNetwork = false,
                    syncedAtMillis = System.currentTimeMillis()
                )
                syncedOnline = false
                message = if (prefs.offlineOnlyMode || !NetworkUtils.hasInternetConnection(appContext)) {
                    "تم تحديث المواقيت بالحساب الفلكي المحلي (وضع بدون إنترنت)"
                } else {
                    "تم تحديث المواقيت فلكياً؛ تعذر الوصول لخادم المزامنة حالياً"
                }
            }

            cachedKey = key
            cachedDayTimings = finalTimings

            runCatching {
                MiqatAlarmScheduler.scheduleAllPrayerAlarms(appContext, prefs)
                MiqatWidgetProvider.updateAllWidgets(appContext)
            }

            RefreshPrayerTimesOutcome(
                schedule = buildSchedule(Calendar.getInstance(tz), finalTimings, prefs),
                syncedFromNetwork = syncedOnline,
                statusMessage = message
            )
        }

    private fun buildSchedule(
        cal: Calendar,
        dayData: CachedDayTimings,
        prefs: UserPreferencesState
    ): DailyPrayerSchedule {
        val adjustedMinutesMap = PrayerTimesCalculator.applyOffsets(
            baseMinutes = dayData.minutesMap,
            offsets = prefs.prayerTimeOffsets
        )

        val nowSecondsOfDay =
            cal.get(Calendar.HOUR_OF_DAY) * 3600 +
                cal.get(Calendar.MINUTE) * 60 +
                cal.get(Calendar.SECOND)

        val orderedPrayers = listOf(
            PrayerType.FAJR,
            PrayerType.SUNRISE,
            PrayerType.DHUHR,
            PrayerType.ASR,
            PrayerType.MAGHRIB,
            PrayerType.ISHA
        )

        val nextPrayerType = orderedPrayers.firstOrNull { type ->
            val mins = adjustedMinutesMap[type] ?: 0
            mins * 60 > nowSecondsOfDay
        } ?: PrayerType.FAJR

        val nextTargetMinutes = adjustedMinutesMap[nextPrayerType] ?: 0
        val nextIdx = orderedPrayers.indexOf(nextPrayerType)
        val prevPrayerType = orderedPrayers[(nextIdx - 1 + orderedPrayers.size) % orderedPrayers.size]
        val prevTargetMinutes = adjustedMinutesMap[prevPrayerType] ?: 0

        val diffSeconds = if (nextTargetMinutes * 60 > nowSecondsOfDay) {
            nextTargetMinutes * 60 - nowSecondsOfDay
        } else {
            (24 * 3600 - nowSecondsOfDay) + nextTargetMinutes * 60
        }

        val intervalProgress = PrayerTimesCalculator.calculatePrayerIntervalProgress(
            prevSecondsOfDay = prevTargetMinutes * 60,
            nextSecondsOfDay = nextTargetMinutes * 60,
            nowSecondsOfDay = nowSecondsOfDay
        )

        val h = diffSeconds / 3600
        val m = (diffSeconds % 3600) / 60
        val s = diffSeconds % 60
        val countdown = String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
        val remainingMinutes = (diffSeconds / 60).coerceAtLeast(1)

        val items = orderedPrayers.map { type ->
            val mins = adjustedMinutesMap[type] ?: 0
            val cfg = prefs.alertConfigFor(type)
            PrayerTimeItem(
                type = type,
                timeMinutesOfDay = mins,
                formattedTime = PrayerTimesCalculator.formatMinutesArabic12h(mins),
                isNext = type == nextPrayerType,
                reminderEnabled = cfg.isPrayerAlarmActive(),
                alertConfig = cfg
            )
        }

        val hijri = dayData.hijriArabic ?: HijriDateHelper.formatHijriArabic(cal)
        val gregorian = HijriDateHelper.formatGregorianCompactArabic(cal)
        val dayOfWeek = HijriDateHelper.dayOfWeekArabic(cal)

        return DailyPrayerSchedule(
            cityName = prefs.cityName,
            countryName = prefs.countryName,
            latitude = prefs.latitude,
            longitude = prefs.longitude,
            hijriDateArabic = hijri,
            gregorianDateArabic = gregorian,
            dayOfWeekArabic = dayOfWeek,
            prayers = items,
            nextPrayer = nextPrayerType,
            nextPrayerName = nextPrayerType.arabicName,
            countdownText = countdown,
            remainingMinutes = remainingMinutes,
            intervalProgress = intervalProgress,
            isFromNetwork = dayData.isFromNetwork,
            lastSyncedEpochMs = dayData.syncedAtMillis
        )
    }

    private fun triggerBackgroundSyncIfOnline(
        key: CacheKey,
        dateKey: String,
        prefs: UserPreferencesState
    ) {
        if (prefs.offlineOnlyMode) return
        if (!NetworkUtils.hasInternetConnection(appContext)) return
        if (!networkAttemptedKeys.add(key)) return

        syncScope.launch {
            val remote = fetchRemoteTimings(dateKey, prefs)
            if (remote != null && cachedKey == key) {
                cachedDayTimings = remote
                saveToDisk(key, remote)
                runCatching {
                    MiqatAlarmScheduler.scheduleAllPrayerAlarms(appContext, prefs)
                    MiqatWidgetProvider.updateAllWidgets(appContext)
                }
            }
        }
    }

    private suspend fun fetchRemoteTimings(
        dateKey: String,
        prefs: UserPreferencesState
    ): CachedDayTimings? = withTimeoutOrNull(5000L) {
        runCatching {
            val response = aladhanApiService.getTimings(
                dateDdMmYyyy = dateKey,
                latitude = prefs.latitude,
                longitude = prefs.longitude,
                method = prefs.calculationMethod.id,
                school = prefs.asrMethod.id,
                timeZoneId = prefs.timeZoneId
            )
            val data = response.data ?: return@runCatching null
            val timings = data.timings
            val parsedMap = mapOf(
                PrayerType.FAJR to (PrayerTimesCalculator.parseApiTimeToMinutes(timings.fajr) ?: return@runCatching null),
                PrayerType.SUNRISE to (PrayerTimesCalculator.parseApiTimeToMinutes(timings.sunrise) ?: return@runCatching null),
                PrayerType.DHUHR to (PrayerTimesCalculator.parseApiTimeToMinutes(timings.dhuhr) ?: return@runCatching null),
                PrayerType.ASR to (PrayerTimesCalculator.parseApiTimeToMinutes(timings.asr) ?: return@runCatching null),
                PrayerType.MAGHRIB to (PrayerTimesCalculator.parseApiTimeToMinutes(timings.maghrib) ?: return@runCatching null),
                PrayerType.ISHA to (PrayerTimesCalculator.parseApiTimeToMinutes(timings.isha) ?: return@runCatching null)
            )
            val hijriStr = data.date?.hijri?.let { h ->
                val d = h.day?.trimStart('0').orEmpty()
                val mAr = h.month?.ar.orEmpty()
                val y = h.year.orEmpty()
                if (d.isNotEmpty() && mAr.isNotEmpty() && y.isNotEmpty()) "$d $mAr $y هـ" else null
            }
            CachedDayTimings(
                minutesMap = parsedMap,
                hijriArabic = hijriStr,
                isFromNetwork = true,
                syncedAtMillis = System.currentTimeMillis()
            )
        }.getOrNull()
    }

    private fun saveToDisk(key: CacheKey, timings: CachedDayTimings) {
        runCatching {
            val json = JSONObject().apply {
                put("key", key.storageId())
                put("syncedAt", timings.syncedAtMillis)
                put("hijri", timings.hijriArabic ?: "")
                PrayerType.entries.forEach { t ->
                    put(t.name, timings.minutesMap[t] ?: 0)
                }
            }
            diskPrefs.edit().putString("latest_network_timings", json.toString()).apply()
        }
    }

    private fun loadFromDisk(key: CacheKey): CachedDayTimings? = runCatching {
        val raw = diskPrefs.getString("latest_network_timings", null) ?: return null
        val json = JSONObject(raw)
        if (json.optString("key") != key.storageId()) return null
        val map = PrayerType.entries.associateWith { t ->
            if (!json.has(t.name)) return null
            json.getInt(t.name)
        }
        val hijri = json.optString("hijri").takeIf { it.isNotBlank() }
        val syncedAt = json.optLong("syncedAt", 0L)
        CachedDayTimings(
            minutesMap = map,
            hijriArabic = hijri,
            isFromNetwork = true,
            syncedAtMillis = syncedAt
        )
    }.getOrNull()
}
