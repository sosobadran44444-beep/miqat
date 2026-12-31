package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

object SalawatReminderScheduler {

    val ALLOWED_INTERVALS_MINUTES: List<Int> = listOf(15, 30, 60)
    const val DEFAULT_INTERVAL_MINUTES: Int = 60
    private const val REQUEST_CODE: Int = 4100

    fun normalizeIntervalMinutes(minutes: Int): Int =
        if (minutes in ALLOWED_INTERVALS_MINUTES) minutes else DEFAULT_INTERVAL_MINUTES

    fun schedule(context: Context, intervalMinutes: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val safeMinutes = normalizeIntervalMinutes(intervalMinutes)
        val intervalMillis = safeMinutes * 60_000L
        val pendingIntent = buildPendingIntent(context)
        alarmManager.cancel(pendingIntent)
        val triggerAtMillis = System.currentTimeMillis() + intervalMillis
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            intervalMillis,
            pendingIntent
        )
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context))
    }

    fun sync(context: Context, enabled: Boolean, intervalMinutes: Int) {
        if (enabled) {
            schedule(context, intervalMinutes)
        } else {
            cancel(context)
        }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, SalawatReminderReceiver::class.java).apply {
            action = SalawatReminderReceiver.ACTION_SALAWAT_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
