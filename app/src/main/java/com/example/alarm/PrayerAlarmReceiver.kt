package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.model.PrayerAlertMode
import com.example.domain.model.PrayerType
import com.example.widget.MiqatWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val action = intent.action
        val isWidgetOnly = intent.getBooleanExtra(EXTRA_WIDGET_REFRESH_ONLY, false)
        val prayerTypeName = intent.getStringExtra(EXTRA_PRAYER_TYPE)
        val prayerTime = intent.getStringExtra(EXTRA_PRAYER_TIME).orEmpty()
        val preMinutes = intent.getIntExtra(EXTRA_PRE_ADHAN_MINUTES, 0)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(appContext).preferencesFlow.first()
                val prayerType = prayerTypeName?.let { name ->
                    PrayerType.entries.firstOrNull { it.name == name }
                }

                if (!isWidgetOnly && prayerType != null) {
                    val alertCfg = prefs.alertConfigFor(prayerType)
                    val isSilentNow = prefs.respectSilentMode &&
                        MiqatNotificationHelper.isDeviceSilentOrVibrate(appContext)

                    if (action == ACTION_PRE_ADHAN_ALARM) {
                        val effectiveLead = if (preMinutes > 0) preMinutes else alertCfg.effectivePreAdhanMinutes(prefs.defaultPreAdhanMinutes)
                        if (alertCfg.isPrayerAlarmActive() && effectiveLead > 0) {
                            val idx = listOf(
                                PrayerType.FAJR,
                                PrayerType.DHUHR,
                                PrayerType.ASR,
                                PrayerType.MAGHRIB,
                                PrayerType.ISHA
                            ).indexOf(prayerType).coerceAtLeast(0)
                            val title = "اقترب وقت صلاة ${prayerType.arabicName}"
                            val timeSuffix = if (prayerTime.isNotBlank()) " ($prayerTime)" else ""
                            val body = "متبقٍ $effectiveLead دقائق على الأذان$timeSuffix • تهيّأ للوضوء والصلاة"
                            if (!isSilentNow) {
                                runCatching {
                                    AdhanPlaybackService.startVoiceAlert(
                                        context = appContext,
                                        notificationId = MiqatNotificationHelper.PRE_ADHAN_NOTIFICATION_BASE_ID + idx,
                                        prayerName = prayerType.arabicName,
                                        alertTitle = title,
                                        alertBody = body,
                                        spokenText = "تنبيه: متبقٍ $effectiveLead دقائق على صلاة ${prayerType.arabicName}، تهيأ للوضوء والصلاة.",
                                        respectSilentMode = prefs.respectSilentMode,
                                        isManualTest = false
                                    )
                                }.onFailure {
                                    MiqatNotificationHelper.showPreAdhanNotification(
                                        context = appContext,
                                        prayerIndex = idx,
                                        prayerName = prayerType.arabicName,
                                        prayerTime = prayerTime,
                                        minutesBefore = effectiveLead,
                                        respectSilentMode = prefs.respectSilentMode
                                    )
                                }
                            } else {
                                MiqatNotificationHelper.showPreAdhanNotification(
                                    context = appContext,
                                    prayerIndex = idx,
                                    prayerName = prayerType.arabicName,
                                    prayerTime = prayerTime,
                                    minutesBefore = effectiveLead,
                                    respectSilentMode = prefs.respectSilentMode
                                )
                            }
                        }
                    } else if (alertCfg.isPrayerAlarmActive()) {
                        if (alertCfg.alertMode == PrayerAlertMode.FULL_ADHAN &&
                            prefs.adhanSoundEnabled &&
                            !isSilentNow
                        ) {
                            runCatching {
                                AdhanPlaybackService.startAdhan(
                                    context = appContext,
                                    prayerName = prayerType.arabicName,
                                    prayerTime = prayerTime,
                                    voice = prefs.selectedAdhanVoice,
                                    isFajr = prayerType == PrayerType.FAJR,
                                    useDedicatedFajrAdhan = prefs.useDedicatedFajrAdhan,
                                    respectSilentMode = prefs.respectSilentMode,
                                    offlineOnlyMode = prefs.offlineOnlyMode,
                                    isManualTest = false
                                )
                            }.onFailure {
                                MiqatNotificationHelper.showPrayerNotificationOnly(
                                    context = appContext,
                                    prayerName = prayerType.arabicName,
                                    prayerTime = prayerTime,
                                    respectSilentMode = prefs.respectSilentMode,
                                    useToneChannel = true
                                )
                            }
                        } else if (!isSilentNow) {
                            val timeSuffix = if (prayerTime.isNotBlank()) " ($prayerTime)" else ""
                            runCatching {
                                AdhanPlaybackService.startVoiceAlert(
                                    context = appContext,
                                    notificationId = MiqatNotificationHelper.ADHAN_NOTIFICATION_ID,
                                    prayerName = prayerType.arabicName,
                                    alertTitle = "بعد إذنك سيب اللي في إيدك وقوم صلّي ♥",
                                    alertBody = "حان الآن موعد صلاة ${prayerType.arabicName}$timeSuffix",
                                    spokenText = "حان الآن موعد صلاة ${prayerType.arabicName}، بعد إذنك سيب اللي في إيدك وقوم صلّي.",
                                    respectSilentMode = prefs.respectSilentMode,
                                    isManualTest = false
                                )
                            }.onFailure {
                                MiqatNotificationHelper.showPrayerNotificationOnly(
                                    context = appContext,
                                    prayerName = prayerType.arabicName,
                                    prayerTime = prayerTime,
                                    respectSilentMode = prefs.respectSilentMode,
                                    useToneChannel = true
                                )
                            }
                        } else {
                            MiqatNotificationHelper.showPrayerNotificationOnly(
                                context = appContext,
                                prayerName = prayerType.arabicName,
                                prayerTime = prayerTime,
                                respectSilentMode = prefs.respectSilentMode,
                                useToneChannel = false
                            )
                        }
                    }
                }

                MiqatAlarmScheduler.scheduleAllPrayerAlarms(appContext, prefs)
                MiqatWidgetProvider.updateAllWidgets(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_PRAYER_ALARM = "com.example.action.PRAYER_ALARM"
        const val ACTION_PRE_ADHAN_ALARM = "com.example.action.PRE_ADHAN_ALARM"
        const val EXTRA_PRAYER_TYPE = "extra_prayer_type"
        const val EXTRA_PRAYER_TIME = "extra_prayer_time"
        const val EXTRA_PRE_ADHAN_MINUTES = "extra_pre_adhan_minutes"
        const val EXTRA_WIDGET_REFRESH_ONLY = "extra_widget_refresh_only"
    }
}
