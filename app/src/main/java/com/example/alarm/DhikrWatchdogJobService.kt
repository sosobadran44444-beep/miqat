package com.example.alarm

import android.app.job.JobParameters
import android.app.job.JobService
import com.example.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class DhikrWatchdogJobService : JobService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        val appContext = applicationContext
        activeJob?.cancel()
        activeJob = serviceScope.launch {
            try {
                MiqatNotificationHelper.ensureChannels(appContext)
                val container = AppContainer(appContext)
                container.dhikrRepository.ensureSeeded()
                val dhikrList = container.dhikrRepository.getAllDhikrOnce()
                val prefs = container.preferencesRepository.getCurrentPreferences()
                MiqatAlarmScheduler.recoverAndEnsureDhikrReminders(
                    context = appContext,
                    items = dhikrList,
                    voiceProfile = prefs.dhikrVoiceProfile
                )
                MiqatAlarmScheduler.scheduleAllPrayerAlarms(appContext, prefs)
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        return true
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
