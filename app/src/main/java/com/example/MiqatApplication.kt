package com.example

import android.app.Application
import com.example.alarm.MiqatAlarmScheduler
import com.example.alarm.MiqatNotificationHelper
import com.example.alarm.SalawatReminderScheduler
import com.example.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MiqatApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        MiqatNotificationHelper.ensureChannels(this)
        appScope.launch {
            runCatching {
                val container = AppContainer(this@MiqatApplication)
                container.dhikrRepository.ensureSeeded()
                val dhikrList = container.dhikrRepository.getAllDhikrOnce()
                val prefs = container.preferencesRepository.getCurrentPreferences()
                MiqatAlarmScheduler.ensureDhikrRemindersScheduled(this@MiqatApplication, dhikrList)
                SalawatReminderScheduler.sync(
                    this@MiqatApplication,
                    prefs.salawatReminderEnabled,
                    prefs.salawatReminderIntervalMinutes
                )
                MiqatAlarmScheduler.scheduleAllPrayerAlarms(this@MiqatApplication, prefs)
                MiqatAlarmScheduler.scheduleDhikrWatchdogJob(this@MiqatApplication)
            }
        }
    }
}
