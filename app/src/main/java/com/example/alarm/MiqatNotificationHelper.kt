package com.example.alarm

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.text.HtmlCompat
import com.example.MainActivity
import com.example.R

object MiqatNotificationHelper {

    const val ADHAN_CHANNEL_ID = "miqat_adhan_channel_v3"
    const val PRAYER_TONE_CHANNEL_ID = "miqat_prayer_tone_channel_v2"
    const val PRE_ADHAN_CHANNEL_ID = "miqat_pre_adhan_channel_v3"
    const val DHIKR_CHANNEL_ID = "miqat_dhikr_channel_v3"
    const val SALAWAT_VOICE_CHANNEL_ID = "miqat_salawat_voice_channel_v1"
    const val DHIKR_SILENT_VOICE_CHANNEL_ID = "miqat_dhikr_voice_silent_v1"
    const val SALAWAT_REMINDER_CHANNEL_ID = "miqat_salawat_reminder_channel_v2"
    const val QURAN_AUDIO_CHANNEL_ID = "miqat_quran_audio_channel_v1"

    fun resolvePhoneAlarmUri(context: Context, fallbackRawRes: Int = R.raw.adhan_chime): Uri {
        val defaultAlarm = runCatching {
            RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        }.getOrNull()
        return defaultAlarm ?: "android.resource://${context.packageName}/$fallbackRawRes".toUri()
    }

    const val ADHAN_NOTIFICATION_ID = 7001
    const val PRE_ADHAN_NOTIFICATION_BASE_ID = 7200
    const val DHIKR_NOTIFICATION_BASE_ID = 8000
    const val SALAWAT_REMINDER_NOTIFICATION_ID = 8900
    const val QURAN_AUDIO_NOTIFICATION_ID = 9001

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (manager.getNotificationChannel(ADHAN_CHANNEL_ID) == null) {
            val adhanChannel = NotificationChannel(
                ADHAN_CHANNEL_ID,
                "مواقيت الصلاة والأذان",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات دخول وقت الصلاة والأذان"
                setSound(null, null)
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(adhanChannel)
        }

        if (manager.getNotificationChannel(PRAYER_TONE_CHANNEL_ID) == null) {
            val alarmToneUri = resolvePhoneAlarmUri(context, R.raw.adhan_chime)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val toneChannel = NotificationChannel(
                PRAYER_TONE_CHANNEL_ID,
                "إشعارات الصلاة بنغمة المنبه",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيه نغمة منبه الهاتف عند دخول وقت الصلاة"
                setSound(alarmToneUri, audioAttrs)
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(toneChannel)
        }

        if (manager.getNotificationChannel(PRE_ADHAN_CHANNEL_ID) == null) {
            val preAlarmUri = "android.resource://${context.packageName}/${R.raw.dhikr_chime}".toUri()
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val preChannel = NotificationChannel(
                PRE_ADHAN_CHANNEL_ID,
                "التنبيه المبكر قبل الأذان (قناة المنبه)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيه بنغمة هادئة قبل دخول وقت الصلاة للاستعداد والوضوء عبر قناة المنبه"
                setSound(preAlarmUri, audioAttrs)
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(preChannel)
        }

        if (manager.getNotificationChannel(DHIKR_CHANNEL_ID) == null) {
            val dhikrChimeUri = "android.resource://${context.packageName}/${R.raw.dhikr_chime}".toUri()
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val dhikrChannel = NotificationChannel(
                DHIKR_CHANNEL_ID,
                "إشعارات الأذكار (نغمة هادئة)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات الأذكار المجدولة بدون نغمة رنين الهاتف"
                setSound(dhikrChimeUri, audioAttrs)
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(dhikrChannel)
        }

        if (manager.getNotificationChannel(SALAWAT_VOICE_CHANNEL_ID) == null) {
            val salawatVoiceUri = "android.resource://${context.packageName}/${R.raw.dhikr_salawat_primary}".toUri()
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val salawatChannel = NotificationChannel(
                SALAWAT_VOICE_CHANNEL_ID,
                "الصلاة على النبي ﷺ (صوت التنبيه)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "نطق «صلِّ على النبي ﷺ» عبر قناة المنبه حتى عند إغلاق التطبيق"
                setSound(salawatVoiceUri, audioAttrs)
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(salawatChannel)
        }

        if (manager.getNotificationChannel(DHIKR_SILENT_VOICE_CHANNEL_ID) == null) {
            val silentVoiceChannel = NotificationChannel(
                DHIKR_SILENT_VOICE_CHANNEL_ID,
                "نطق الأذكار والصلاة على النبي",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "إشعار صامت أثناء نطق الذكر بصوت مسموع عبر قناة المنبه بدون رنين"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(silentVoiceChannel)
        }

        if (manager.getNotificationChannel(SALAWAT_REMINDER_CHANNEL_ID) == null) {
            val salawatReminderUri =
                "android.resource://${context.packageName}/${R.raw.salawat_reminder}".toUri()
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val salawatReminderChannel = NotificationChannel(
                SALAWAT_REMINDER_CHANNEL_ID,
                "تنبيه الصلاة على النبي",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "تذكير دوري بالصلاة على نبينا محمد ﷺ"
                setSound(salawatReminderUri, audioAttrs)
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(salawatReminderChannel)
        }

        if (manager.getNotificationChannel(QURAN_AUDIO_CHANNEL_ID) == null) {
            val quranAudioChannel = NotificationChannel(
                QURAN_AUDIO_CHANNEL_ID,
                "مشغّل تلاوات القرآن الكريم",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "أزرار التحكم في تشغيل التلاوة في الخلفية وعلى شاشة القفل"
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(quranAudioChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasExactAlarmPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun createExactAlarmSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = "package:${context.packageName}".toUri()
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        } else {
            createAppNotificationSettingsIntent(context)
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun createBatteryOptimizationSettingsIntent(context: Context): Intent {
        val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return if (batteryIntent.resolveActivity(context.packageManager) != null) {
            batteryIntent
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = "package:${context.packageName}".toUri()
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        }
    }

    fun isChannelAudible(context: Context, channelId: String): Boolean {
        if (!hasNotificationPermission(context)) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        if (!manager.areNotificationsEnabled()) return false
        val channel = manager.getNotificationChannel(channelId) ?: return true
        return channel.importance >= NotificationManager.IMPORTANCE_DEFAULT && channel.sound != null
    }

    fun createAppNotificationSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = "package:${context.packageName}".toUri()
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        }
    }

    fun isDeviceSilentOrVibrate(context: Context): Boolean {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL
    }

    fun buildAdhanNotification(
        context: Context,
        prayerName: String,
        prayerTime: String,
        withStopAction: Boolean,
        voiceLabel: String? = null,
        channelId: String = ADHAN_CHANNEL_ID,
        silent: Boolean = false
    ): Notification {
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val boldReminder = HtmlCompat.fromHtml(
            "<b>بعد إذنك سيب اللي في إيدك وقوم صلّي ♥</b>",
            HtmlCompat.FROM_HTML_MODE_LEGACY
        )
        val timeSuffix = if (prayerTime.isNotBlank()) " ($prayerTime)" else ""
        val voiceSuffix = if (!voiceLabel.isNullOrBlank()) " • $voiceLabel" else ""
        val subtitleText = "حان الآن موعد أذان $prayerName$timeSuffix$voiceSuffix"
        val bigStyleBody = HtmlCompat.fromHtml(
            "<b>بعد إذنك سيب اللي في إيدك وقوم صلّي ♥</b><br/>$subtitleText",
            HtmlCompat.FROM_HTML_MODE_LEGACY
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(boldReminder)
            .setContentText(subtitleText)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(boldReminder)
                    .bigText(bigStyleBody)
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(openPending)
            .setSilent(silent)
            .setAutoCancel(!withStopAction)

        if (withStopAction) {
            val stopIntent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = AdhanPlaybackService.ACTION_STOP
            }
            val stopPending = PendingIntent.getService(
                context,
                101,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                android.R.drawable.ic_media_pause,
                "إيقاف الأذان",
                stopPending
            )
        }

        return builder.build()
    }

    fun showPrayerNotificationOnly(
        context: Context,
        prayerName: String,
        prayerTime: String,
        respectSilentMode: Boolean = false,
        useToneChannel: Boolean = true
    ) {
        if (!hasNotificationPermission(context)) return
        val silentNow = respectSilentMode && isDeviceSilentOrVibrate(context)
        val channel = if (useToneChannel && !silentNow) PRAYER_TONE_CHANNEL_ID else ADHAN_CHANNEL_ID
        val notification = buildAdhanNotification(
            context = context,
            prayerName = prayerName,
            prayerTime = prayerTime,
            withStopAction = false,
            channelId = channel,
            silent = silentNow
        )
        postNotificationSafely(context, ADHAN_NOTIFICATION_ID, notification)
    }

    fun showPreAdhanNotification(
        context: Context,
        prayerIndex: Int,
        prayerName: String,
        prayerTime: String,
        minutesBefore: Int,
        respectSilentMode: Boolean = false
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            300 + prayerIndex,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeSuffix = if (prayerTime.isNotBlank()) " ($prayerTime)" else ""
        val title = "اقترب وقت صلاة $prayerName"
        val body = "متبقٍ $minutesBefore دقائق على الأذان$timeSuffix • تهيّأ للوضوء والصلاة"
        val silentNow = respectSilentMode && isDeviceSilentOrVibrate(context)

        val notification = NotificationCompat.Builder(context, PRE_ADHAN_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(openPending)
            .setSilent(silentNow)
            .setAutoCancel(true)
            .build()

        postNotificationSafely(context, PRE_ADHAN_NOTIFICATION_BASE_ID + prayerIndex, notification)
    }

    fun buildVoiceAlertNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        withStopAction: Boolean = true
    ): Notification {
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            500 + notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = if (withStopAction) DHIKR_SILENT_VOICE_CHANNEL_ID else PRE_ADHAN_CHANNEL_ID
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(openPending)
            .setSilent(withStopAction)
            .setAutoCancel(!withStopAction)

        if (withStopAction) {
            val stopIntent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = AdhanPlaybackService.ACTION_STOP
            }
            val stopPending = PendingIntent.getService(
                context,
                600 + notificationId,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                android.R.drawable.ic_media_pause,
                "إيقاف الصوت",
                stopPending
            )
        }

        return builder.build()
    }

    fun buildDhikrNotification(
        context: Context,
        dhikrId: Int,
        title: String,
        dhikrText: String,
        withStopAction: Boolean = false,
        overrideChannelId: String? = null
    ): Notification {
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            200 + dhikrId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // When DhikrVoiceService starts in foreground (withStopAction == true), keep the
        // notification silent so the notification channel never plays a phone ringtone over speech.
        val channelId = overrideChannelId ?: if (withStopAction) DHIKR_SILENT_VOICE_CHANNEL_ID else DHIKR_CHANNEL_ID
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("تذكير الذكر • $title")
            .setContentText(dhikrText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(dhikrText))
            .setPriority(if (withStopAction) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(openPending)
            .setSilent(withStopAction)
            .setAutoCancel(!withStopAction)

        if (withStopAction) {
            val stopIntent = Intent(context, DhikrVoiceService::class.java).apply {
                action = DhikrVoiceService.ACTION_STOP
            }
            val stopPending = PendingIntent.getService(
                context,
                400 + dhikrId,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                android.R.drawable.ic_media_pause,
                "إيقاف الصوت",
                stopPending
            )
        }

        return builder.build()
    }

    fun showDhikrNotification(context: Context, dhikrId: Int, title: String, dhikrText: String) {
        if (!hasNotificationPermission(context)) return
        val notification = buildDhikrNotification(
            context = context,
            dhikrId = dhikrId,
            title = title,
            dhikrText = dhikrText,
            withStopAction = false
        )
        postNotificationSafely(context, DHIKR_NOTIFICATION_BASE_ID + dhikrId, notification)
    }

    fun showVoiceFallbackNotification(
        context: Context,
        dhikrId: Int,
        title: String,
        dhikrText: String,
        isSalawat: Boolean
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return
        val channelId = if (isSalawat) SALAWAT_VOICE_CHANNEL_ID else DHIKR_CHANNEL_ID
        val notification = buildDhikrNotification(
            context = context,
            dhikrId = dhikrId,
            title = title,
            dhikrText = dhikrText,
            withStopAction = false,
            overrideChannelId = channelId
        )
        postNotificationSafely(context, DHIKR_NOTIFICATION_BASE_ID + dhikrId, notification)
    }

    fun notifySalawatReminder(context: Context) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            SALAWAT_REMINDER_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val salawatReminderUri =
            "android.resource://${context.packageName}/${R.raw.salawat_reminder}".toUri()
        val message = "اللهم صلِّ على نبينا محمد"
        val notification = NotificationCompat.Builder(context, SALAWAT_REMINDER_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(message)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setSound(salawatReminderUri)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE)
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .build()

        postNotificationSafely(context, SALAWAT_REMINDER_NOTIFICATION_ID, notification)
    }

    private fun postNotificationSafely(
        context: Context,
        notificationId: Int,
        notification: Notification
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission may have been revoked concurrently.
        }
    }
}
