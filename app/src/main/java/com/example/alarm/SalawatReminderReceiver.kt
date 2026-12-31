package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class SalawatReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SALAWAT_REMINDER) return
        MiqatNotificationHelper.notifySalawatReminder(context.applicationContext)
    }

    companion object {
        const val ACTION_SALAWAT_REMINDER = "com.example.alarm.ACTION_SALAWAT_REMINDER"
    }
}
