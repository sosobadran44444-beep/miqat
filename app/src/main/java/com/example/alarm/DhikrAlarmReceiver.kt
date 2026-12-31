package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.example.di.AppContainer
import com.example.domain.model.DhikrVoiceProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DhikrAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val dhikrId = intent.getIntExtra(EXTRA_DHIKR_ID, -1)
        if (dhikrId <= 0) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "miqat:dhikr_alarm_wake"
        )?.apply {
            setReferenceCounted(false)
            runCatching { acquire(14_000L) }
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                MiqatNotificationHelper.ensureChannels(appContext)
                val container = AppContainer(appContext)
                container.dhikrRepository.ensureSeeded()
                val item = container.dhikrRepository.getDhikrById(dhikrId)
                val voiceProfile = runCatching {
                    container.preferencesRepository.preferencesFlow.first().dhikrVoiceProfile
                }.getOrDefault(DhikrVoiceProfile.SALAWAT_PRIMARY_RECORDING)
                if (item != null && item.isEnabled) {
                    // Record firing & schedule the next reminder BEFORE starting audio so the chain never breaks.
                    MiqatAlarmScheduler.markDhikrFired(appContext, item.id)
                    MiqatAlarmScheduler.scheduleDhikrReminder(appContext, item)
                    if (item.voiceEnabled) {
                        DhikrPlaybackCoordinator.triggerVoiceReminder(
                            context = appContext,
                            item = item,
                            voiceProfile = voiceProfile
                        )
                    } else {
                        MiqatNotificationHelper.showDhikrNotification(
                            context = appContext,
                            dhikrId = item.id,
                            title = item.title,
                            dhikrText = item.dhikrText
                        )
                    }
                }
            } finally {
                runCatching {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                }
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_DHIKR_ID = "extra_dhikr_id"
    }
}
