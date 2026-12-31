package com.example

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.alarm.BootCompletedReceiver
import com.example.alarm.DhikrPlaybackCoordinator
import com.example.alarm.MiqatAlarmScheduler
import com.example.alarm.MiqatNotificationHelper
import com.example.data.local.DhikrReminderEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SalawatBackgroundTest {

    @Test
    fun `isSalawatDhikr identifies Salawat titles and texts`() {
        assertTrue(
            DhikrPlaybackCoordinator.isSalawatDhikr(
                title = "الصلاة على النبي ﷺ",
                dhikrText = "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ"
            )
        )
        assertFalse(
            DhikrPlaybackCoordinator.isSalawatDhikr(
                title = "الاستغفار",
                dhikrText = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ"
            )
        )
    }

    @Test
    fun `ensureChannels creates Salawat voice fallback channel with primary recording`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        MiqatNotificationHelper.ensureChannels(context)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val salawatChannel = manager.getNotificationChannel(MiqatNotificationHelper.SALAWAT_VOICE_CHANNEL_ID)
        assertNotNull(salawatChannel)
        assertTrue(salawatChannel!!.sound.toString().contains(R.raw.dhikr_salawat_primary.toString()))
        assertNotNull(manager.getNotificationChannel(MiqatNotificationHelper.DHIKR_SILENT_VOICE_CHANNEL_ID))
    }

    @Test
    fun `BootCompletedReceiver supports boot, package replaced, and exact alarm state broadcasts`() {
        assertTrue(Intent.ACTION_BOOT_COMPLETED in BootCompletedReceiver.SUPPORTED_ACTIONS)
        assertTrue(Intent.ACTION_MY_PACKAGE_REPLACED in BootCompletedReceiver.SUPPORTED_ACTIONS)
        assertTrue(BootCompletedReceiver.ACTION_EXACT_ALARM_STATE_CHANGED in BootCompletedReceiver.SUPPORTED_ACTIONS)
    }

    @Test
    fun `ensureDhikrRemindersScheduled schedules Salawat and preserves existing trigger`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = Shadows.shadowOf(alarmManager)

        val salawat = DhikrReminderEntity(
            id = 1,
            title = "الصلاة على النبي ﷺ",
            dhikrText = "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
            isEnabled = true,
            scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
            intervalMinutes = 15,
            voiceEnabled = true
        )

        MiqatAlarmScheduler.ensureDhikrRemindersScheduled(context, listOf(salawat))
        val firstScheduled = shadowAlarmManager.scheduledAlarms.firstOrNull()
        assertNotNull(firstScheduled)

        val firstTriggerMs = firstScheduled!!.triggerAtMs
        MiqatAlarmScheduler.ensureDhikrRemindersScheduled(context, listOf(salawat))
        val secondTriggerMs = shadowAlarmManager.scheduledAlarms.first().triggerAtMs
        assertEquals(firstTriggerMs, secondTriggerMs)
    }
}
