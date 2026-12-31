package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.di.AppContainer
import com.example.widget.MiqatWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) {
            return
        }
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                MiqatNotificationHelper.ensureChannels(appContext)
                val container = AppContainer(appContext)
                container.dhikrRepository.ensureSeeded()
                val prefs = container.preferencesRepository.preferencesFlow.first()
                val dhikrList = container.dhikrRepository.getAllDhikrOnce()
                MiqatAlarmScheduler.scheduleAllPrayerAlarms(appContext, prefs)
                MiqatAlarmScheduler.scheduleAllDhikrReminders(appContext, dhikrList)
                SalawatReminderScheduler.sync(
                    appContext,
                    prefs.salawatReminderEnabled,
                    prefs.salawatReminderIntervalMinutes
                )
                MiqatAlarmScheduler.scheduleDhikrWatchdogJob(appContext)
                MiqatWidgetProvider.updateAllWidgets(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_EXACT_ALARM_STATE_CHANGED =
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"

        val SUPPORTED_ACTIONS: Set<String> = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.intent.action.TIME_SET",
            "android.intent.action.QUICKBOOT_POWERON",
            "com.htc.intent.action.QUICKBOOT_POWERON",
            ACTION_EXACT_ALARM_STATE_CHANGED
        )
    }
}
