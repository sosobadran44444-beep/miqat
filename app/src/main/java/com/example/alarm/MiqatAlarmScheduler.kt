package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.DhikrReminderEntity
import com.example.data.preferences.UserPreferencesState
import com.example.domain.model.DhikrVoiceProfile
import com.example.domain.model.PrayerType
import com.example.domain.prayer.PrayerTimesCalculator
import java.util.Calendar
import java.util.TimeZone

object MiqatAlarmScheduler {

    private const val MIDNIGHT_WIDGET_REQUEST_CODE = 5500
    private const val PRAYER_ALARM_BASE_REQUEST = 1000
    private const val PRE_ADHAN_ALARM_BASE_REQUEST = 2000
    private const val DHIKR_ALARM_BASE_REQUEST = 3000
    private const val DHIKR_WATCHDOG_JOB_ID = 9001
    private const val DHIKR_SCHEDULE_PREFS = "miqat_dhikr_schedule_state"

    fun scheduleAllPrayerAlarms(context: Context, prefs: UserPreferencesState) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val tz = TimeZone.getTimeZone(prefs.timeZoneId)
        val now = Calendar.getInstance(tz)

        val prayersToSchedule = listOf(
            PrayerType.FAJR,
            PrayerType.DHUHR,
            PrayerType.ASR,
            PrayerType.MAGHRIB,
            PrayerType.ISHA
        )

        val todayMinutes = PrayerTimesCalculator.applyOffsets(
            baseMinutes = PrayerTimesCalculator.calculateTimesMinutes(
                year = now.get(Calendar.YEAR),
                month = now.get(Calendar.MONTH) + 1,
                day = now.get(Calendar.DAY_OF_MONTH),
                latitude = prefs.latitude,
                longitude = prefs.longitude,
                timeZoneId = prefs.timeZoneId,
                method = prefs.calculationMethod,
                asrMethod = prefs.asrMethod
            ),
            offsets = prefs.prayerTimeOffsets
        )

        val tomorrow = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrowMinutes = PrayerTimesCalculator.applyOffsets(
            baseMinutes = PrayerTimesCalculator.calculateTimesMinutes(
                year = tomorrow.get(Calendar.YEAR),
                month = tomorrow.get(Calendar.MONTH) + 1,
                day = tomorrow.get(Calendar.DAY_OF_MONTH),
                latitude = prefs.latitude,
                longitude = prefs.longitude,
                timeZoneId = prefs.timeZoneId,
                method = prefs.calculationMethod,
                asrMethod = prefs.asrMethod
            ),
            offsets = prefs.prayerTimeOffsets
        )

        val nowMillis = System.currentTimeMillis()

        prayersToSchedule.forEachIndexed { index, prayerType ->
            val prayerRequestCode = PRAYER_ALARM_BASE_REQUEST + index
            val preRequestCode = PRE_ADHAN_ALARM_BASE_REQUEST + index

            val cancelExactIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = PrayerAlarmReceiver.ACTION_PRAYER_ALARM
                putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TYPE, prayerType.name)
            }
            val cancelExactPending = PendingIntent.getBroadcast(
                context,
                prayerRequestCode,
                cancelExactIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val cancelPreIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = PrayerAlarmReceiver.ACTION_PRE_ADHAN_ALARM
                putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TYPE, prayerType.name)
            }
            val cancelPrePending = PendingIntent.getBroadcast(
                context,
                preRequestCode,
                cancelPreIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val config = prefs.alertConfigFor(prayerType)
            if (!config.isPrayerAlarmActive()) {
                alarmManager.cancel(cancelExactPending)
                alarmManager.cancel(cancelPrePending)
                return@forEachIndexed
            }

            val todayMin = todayMinutes[prayerType] ?: return@forEachIndexed
            val tomMin = tomorrowMinutes[prayerType] ?: todayMin

            val todayTargetCal = buildCalendarForMinutes(now, todayMin)
            val tomorrowTargetCal = buildCalendarForMinutes(tomorrow, tomMin)

            // 1. Schedule exact prayer time alarm
            val exactTargetCal = if (todayTargetCal.timeInMillis > nowMillis + 5_000L) {
                todayTargetCal
            } else {
                tomorrowTargetCal
            }
            val exactFormattedTime = PrayerTimesCalculator.formatMinutesArabic12h(
                exactTargetCal.get(Calendar.HOUR_OF_DAY) * 60 + exactTargetCal.get(Calendar.MINUTE)
            )
            val fireExactIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = PrayerAlarmReceiver.ACTION_PRAYER_ALARM
                putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TYPE, prayerType.name)
                putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME, exactFormattedTime)
            }
            val fireExactPending = PendingIntent.getBroadcast(
                context,
                prayerRequestCode,
                fireExactIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleSafely(alarmManager, exactTargetCal.timeInMillis, fireExactPending)

            // 2. Schedule early pre-Adhan reminder (e.g., 5 / 10 / 15 minutes before)
            val preLeadMinutes = config.effectivePreAdhanMinutes(prefs.defaultPreAdhanMinutes)
            if (preLeadMinutes <= 0) {
                alarmManager.cancel(cancelPrePending)
            } else {
                val leadMillis = preLeadMinutes * 60_000L
                val todayPreMillis = todayTargetCal.timeInMillis - leadMillis
                val (preTriggerMillis, prePrayerFormattedTime) = if (todayPreMillis > nowMillis + 5_000L) {
                    todayPreMillis to PrayerTimesCalculator.formatMinutesArabic12h(todayMin)
                } else {
                    (tomorrowTargetCal.timeInMillis - leadMillis) to PrayerTimesCalculator.formatMinutesArabic12h(tomMin)
                }

                val firePreIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                    action = PrayerAlarmReceiver.ACTION_PRE_ADHAN_ALARM
                    putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TYPE, prayerType.name)
                    putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME, prePrayerFormattedTime)
                    putExtra(PrayerAlarmReceiver.EXTRA_PRE_ADHAN_MINUTES, preLeadMinutes)
                }
                val firePrePending = PendingIntent.getBroadcast(
                    context,
                    preRequestCode,
                    firePreIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                scheduleSafely(alarmManager, preTriggerMillis, firePrePending)
            }
        }

        scheduleMidnightWidgetRefresh(alarmManager, context, tz)
    }

    private fun buildCalendarForMinutes(baseDay: Calendar, minutesOfDay: Int): Calendar {
        return (baseDay.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, minutesOfDay / 60)
            set(Calendar.MINUTE, minutesOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    private fun scheduleMidnightWidgetRefresh(
        alarmManager: AlarmManager,
        context: Context,
        tz: TimeZone
    ) {
        val nextMidnight = Calendar.getInstance(tz).apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 1)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(PrayerAlarmReceiver.EXTRA_WIDGET_REFRESH_ONLY, true)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            MIDNIGHT_WIDGET_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleSafely(alarmManager, nextMidnight.timeInMillis, pending)
    }

    fun markDhikrFired(context: Context, dhikrId: Int) {
        context.getSharedPreferences(DHIKR_SCHEDULE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(lastFiredKey(dhikrId), System.currentTimeMillis())
            .apply()
    }

    fun scheduleDhikrReminder(context: Context, item: DhikrReminderEntity) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val requestCode = DHIKR_ALARM_BASE_REQUEST + item.id
        val intent = Intent(context, DhikrAlarmReceiver::class.java).apply {
            putExtra(DhikrAlarmReceiver.EXTRA_DHIKR_ID, item.id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prefs = context.getSharedPreferences(DHIKR_SCHEDULE_PREFS, Context.MODE_PRIVATE)
        if (!item.isEnabled) {
            alarmManager.cancel(pendingIntent)
            prefs.edit().remove(nextTriggerKey(item.id)).apply()
            return
        }

        val triggerAtMillis = computeNextTriggerMillis(item)
        prefs.edit().putLong(nextTriggerKey(item.id), triggerAtMillis).apply()
        scheduleSafely(alarmManager, triggerAtMillis, pendingIntent)
    }

    fun cancelDhikrReminder(context: Context, dhikrId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DhikrAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            DHIKR_ALARM_BASE_REQUEST + dhikrId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        context.getSharedPreferences(DHIKR_SCHEDULE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(nextTriggerKey(dhikrId))
            .apply()
    }

    fun scheduleAllDhikrReminders(context: Context, items: List<DhikrReminderEntity>) {
        items.forEach { scheduleDhikrReminder(context, it) }
    }

    /**
     * Preserves an already-upcoming interval trigger instead of resetting its countdown on every
     * app launch, while scheduling any missing/expired/new reminders.
     */
    fun ensureDhikrRemindersScheduled(context: Context, items: List<DhikrReminderEntity>) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val prefs = context.getSharedPreferences(DHIKR_SCHEDULE_PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()

        items.forEach { item ->
            if (!item.isEnabled) {
                cancelDhikrReminder(context, item.id)
                return@forEach
            }
            val requestCode = DHIKR_ALARM_BASE_REQUEST + item.id
            val intent = Intent(context, DhikrAlarmReceiver::class.java).apply {
                putExtra(DhikrAlarmReceiver.EXTRA_DHIKR_ID, item.id)
            }
            val existingPending = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            val savedNext = prefs.getLong(nextTriggerKey(item.id), 0L)
            if (existingPending != null && savedNext > now + 5_000L) {
                scheduleSafely(alarmManager, savedNext, existingPending)
            } else {
                scheduleDhikrReminder(context, item)
            }
        }
    }

    suspend fun recoverAndEnsureDhikrReminders(
        context: Context,
        items: List<DhikrReminderEntity>,
        voiceProfile: DhikrVoiceProfile
    ) {
        val prefs = context.getSharedPreferences(DHIKR_SCHEDULE_PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()

        for (item in items) {
            if (!item.isEnabled) {
                cancelDhikrReminder(context, item.id)
                continue
            }
            val savedNext = prefs.getLong(nextTriggerKey(item.id), 0L)
            val lastFired = prefs.getLong(lastFiredKey(item.id), 0L)
            val intervalMs = item.intervalMinutes.coerceAtLeast(1) * 60_000L

            val isOverdueInterval = item.scheduleType == DhikrReminderEntity.SCHEDULE_INTERVAL &&
                savedNext in 1L..now &&
                (now - lastFired) >= (intervalMs - 30_000L)

            if (isOverdueInterval) {
                markDhikrFired(context, item.id)
                scheduleDhikrReminder(context, item)
                if (item.voiceEnabled) {
                    DhikrPlaybackCoordinator.triggerVoiceReminder(context, item, voiceProfile)
                } else {
                    MiqatNotificationHelper.showDhikrNotification(
                        context = context,
                        dhikrId = item.id,
                        title = item.title,
                        dhikrText = item.dhikrText
                    )
                }
            } else {
                ensureDhikrRemindersScheduled(context, listOf(item))
            }
        }
    }

    fun scheduleDhikrWatchdogJob(context: Context) {
        val jobScheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        val alreadyPending = runCatching {
            jobScheduler.allPendingJobs.any { it.id == DHIKR_WATCHDOG_JOB_ID }
        }.getOrDefault(false)
        if (alreadyPending) return

        val component = ComponentName(context, DhikrWatchdogJobService::class.java)
        val jobInfo = JobInfo.Builder(DHIKR_WATCHDOG_JOB_ID, component)
            .setPeriodic(15 * 60_000L)
            .setPersisted(true)
            .build()
        runCatching { jobScheduler.schedule(jobInfo) }
    }

    private fun computeNextTriggerMillis(item: DhikrReminderEntity): Long {
        return if (item.scheduleType == DhikrReminderEntity.SCHEDULE_DAILY_TIME) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, item.dailyHour.coerceIn(0, 23))
                set(Calendar.MINUTE, item.dailyMinute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (cal.timeInMillis <= System.currentTimeMillis() + 5_000L) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            cal.timeInMillis
        } else {
            val intervalMs = item.intervalMinutes.coerceAtLeast(1) * 60_000L
            System.currentTimeMillis() + intervalMs
        }
    }

    private fun nextTriggerKey(dhikrId: Int) = "next_trigger_$dhikrId"
    private fun lastFiredKey(dhikrId: Int) = "last_fired_$dhikrId"

    private fun scheduleSafely(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }
}
