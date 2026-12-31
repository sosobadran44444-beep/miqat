package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserPreferencesState
import com.example.domain.model.ClockFontStyle
import com.example.domain.model.PrayerType
import com.example.domain.model.WidgetClockShape
import com.example.domain.model.WidgetThemeStyle
import com.example.domain.prayer.HijriDateHelper
import com.example.domain.prayer.PrayerTimesCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

class MiqatWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(appContext).preferencesFlow.first()
                appWidgetIds.forEach { widgetId ->
                    val views = buildRemoteViews(appContext, prefs)
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, MiqatWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            CoroutineScope(Dispatchers.IO).launch {
                val prefs = UserPreferencesRepository(appContext).preferencesFlow.first()
                val views = buildRemoteViews(appContext, prefs)
                ids.forEach { id ->
                    manager.updateAppWidget(id, views)
                }
            }
        }

        private fun buildRemoteViews(
            context: Context,
            prefs: UserPreferencesState
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_miqat)

            val launchIntent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                900,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            // Apply widget theme background & colors
            val bgRes: Int
            val primaryTextColor: Int
            val secondaryTextColor: Int
            val accentColor: Int
            when (prefs.widgetTheme) {
                WidgetThemeStyle.ROYAL_INDIGO -> {
                    bgRes = R.drawable.widget_bg_royal_indigo
                    primaryTextColor = Color.WHITE
                    secondaryTextColor = Color.parseColor("#CCDFD8F5")
                    accentColor = Color.parseColor("#E8B954")
                }
                WidgetThemeStyle.EMERALD -> {
                    bgRes = R.drawable.widget_bg_emerald
                    primaryTextColor = Color.WHITE
                    secondaryTextColor = Color.parseColor("#CCF5EFE2")
                    accentColor = Color.parseColor("#E5BC6E")
                }
                WidgetThemeStyle.SAPPHIRE -> {
                    bgRes = R.drawable.widget_bg_sapphire
                    primaryTextColor = Color.WHITE
                    secondaryTextColor = Color.parseColor("#CCD3E4FA")
                    accentColor = Color.parseColor("#E6BA58")
                }
                WidgetThemeStyle.PLUM -> {
                    bgRes = R.drawable.widget_bg_plum
                    primaryTextColor = Color.WHITE
                    secondaryTextColor = Color.parseColor("#CCEAD8FA")
                    accentColor = Color.parseColor("#F0B87A")
                }
                WidgetThemeStyle.BRONZE -> {
                    bgRes = R.drawable.widget_bg_bronze
                    primaryTextColor = Color.WHITE
                    secondaryTextColor = Color.parseColor("#CCF5E0CC")
                    accentColor = Color.parseColor("#F4BD58")
                }
                WidgetThemeStyle.TURQUOISE -> {
                    bgRes = R.drawable.widget_bg_turquoise
                    primaryTextColor = Color.WHITE
                    secondaryTextColor = Color.parseColor("#CCCEEEF0")
                    accentColor = Color.parseColor("#E8C472")
                }
                WidgetThemeStyle.PARCHMENT -> {
                    bgRes = R.drawable.widget_bg_parchment
                    primaryTextColor = Color.parseColor("#141E1C")
                    secondaryTextColor = Color.parseColor("#4F5E59")
                    accentColor = Color.parseColor("#0B463F")
                }
                WidgetThemeStyle.MIDNIGHT -> {
                    bgRes = R.drawable.widget_bg_midnight
                    primaryTextColor = Color.WHITE
                    secondaryTextColor = Color.parseColor("#BFFFFFFF")
                    accentColor = Color.parseColor("#4BC4B2")
                }
            }

            views.setInt(R.id.widget_root, "setBackgroundResource", bgRes)
            views.setTextColor(R.id.widget_city_text, accentColor)
            views.setTextColor(R.id.widget_hijri_text, primaryTextColor)
            views.setTextColor(R.id.widget_gregorian_text, secondaryTextColor)
            views.setTextColor(R.id.widget_clock_ampm, accentColor)
            views.setTextColor(R.id.widget_next_prayer_badge, primaryTextColor)

            // Apply clock shape (Analog vs Digital / Arch / Circle / Octagon / Split / Neon / Minimal)
            when (prefs.widgetClockShape) {
                WidgetClockShape.ANALOG_CLASSIC -> {
                    views.setViewVisibility(R.id.widget_digital_container, View.GONE)
                    views.setViewVisibility(R.id.widget_analog_container, View.VISIBLE)
                }
                WidgetClockShape.DIGITAL_CLASSIC -> {
                    views.setViewVisibility(R.id.widget_digital_container, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_analog_container, View.GONE)
                    views.setInt(R.id.widget_digital_container, "setBackgroundResource", R.drawable.widget_clock_none)
                }
                WidgetClockShape.ARCH_DIGITAL -> {
                    views.setViewVisibility(R.id.widget_digital_container, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_analog_container, View.GONE)
                    views.setInt(R.id.widget_digital_container, "setBackgroundResource", R.drawable.widget_clock_arch_bg)
                }
                WidgetClockShape.CIRCULAR_DIAL -> {
                    views.setViewVisibility(R.id.widget_digital_container, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_analog_container, View.GONE)
                    views.setInt(R.id.widget_digital_container, "setBackgroundResource", R.drawable.widget_clock_circle_bg)
                }
                WidgetClockShape.OCTAGON_STAR -> {
                    views.setViewVisibility(R.id.widget_digital_container, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_analog_container, View.GONE)
                    views.setInt(R.id.widget_digital_container, "setBackgroundResource", R.drawable.widget_clock_octagon_bg)
                }
                WidgetClockShape.SPLIT_CARD -> {
                    views.setViewVisibility(R.id.widget_digital_container, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_analog_container, View.GONE)
                    views.setInt(R.id.widget_digital_container, "setBackgroundResource", R.drawable.widget_clock_split_bg)
                }
                WidgetClockShape.NEON_RING -> {
                    views.setViewVisibility(R.id.widget_digital_container, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_analog_container, View.GONE)
                    views.setInt(R.id.widget_digital_container, "setBackgroundResource", R.drawable.widget_clock_neon_bg)
                }
                WidgetClockShape.MINIMAL_BOLD -> {
                    views.setViewVisibility(R.id.widget_digital_container, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_analog_container, View.GONE)
                    views.setInt(R.id.widget_digital_container, "setBackgroundResource", R.drawable.widget_clock_minimal_bg)
                }
            }

            // Clock font + 12h vs 24h + size
            val allClockIds12 = listOf(
                R.id.widget_clock_12,
                R.id.widget_clock_12_orbitron,
                R.id.widget_clock_12_mono,
                R.id.widget_clock_12_space,
                R.id.widget_clock_12_cinzel,
                R.id.widget_clock_12_amiri,
                R.id.widget_clock_12_naskh,
                R.id.widget_clock_12_reem_kufi,
                R.id.widget_clock_12_tajawal,
                R.id.widget_clock_12_audiowide,
                R.id.widget_clock_12_rajdhani,
                R.id.widget_clock_12_bebas,
                R.id.widget_clock_12_chakra
            )
            val allClockIds24 = listOf(
                R.id.widget_clock_24,
                R.id.widget_clock_24_orbitron,
                R.id.widget_clock_24_mono,
                R.id.widget_clock_24_space,
                R.id.widget_clock_24_cinzel,
                R.id.widget_clock_24_amiri,
                R.id.widget_clock_24_naskh,
                R.id.widget_clock_24_reem_kufi,
                R.id.widget_clock_24_tajawal,
                R.id.widget_clock_24_audiowide,
                R.id.widget_clock_24_rajdhani,
                R.id.widget_clock_24_bebas,
                R.id.widget_clock_24_chakra
            )
            val (active12Id, active24Id) = when (prefs.clockFontStyle) {
                ClockFontStyle.ORBITRON_DIGITAL -> R.id.widget_clock_12_orbitron to R.id.widget_clock_24_orbitron
                ClockFontStyle.JETBRAINS_TECH -> R.id.widget_clock_12_mono to R.id.widget_clock_24_mono
                ClockFontStyle.SPACE_GEOMETRIC -> R.id.widget_clock_12_space to R.id.widget_clock_24_space
                ClockFontStyle.CINZEL_ROYAL -> R.id.widget_clock_12_cinzel to R.id.widget_clock_24_cinzel
                ClockFontStyle.CAIRO_MODERN -> R.id.widget_clock_12 to R.id.widget_clock_24
                ClockFontStyle.AMIRI_CLASSIC -> R.id.widget_clock_12_amiri to R.id.widget_clock_24_amiri
                ClockFontStyle.NASKH_ISLAMIC -> R.id.widget_clock_12_naskh to R.id.widget_clock_24_naskh
                ClockFontStyle.REEM_KUFI_ISLAMIC -> R.id.widget_clock_12_reem_kufi to R.id.widget_clock_24_reem_kufi
                ClockFontStyle.TAJAWAL_CLEAN -> R.id.widget_clock_12_tajawal to R.id.widget_clock_24_tajawal
                ClockFontStyle.AUDIOWIDE_FUTURISTIC -> R.id.widget_clock_12_audiowide to R.id.widget_clock_24_audiowide
                ClockFontStyle.RAJDHANI_CHRONO -> R.id.widget_clock_12_rajdhani to R.id.widget_clock_24_rajdhani
                ClockFontStyle.BEBAS_DISPLAY -> R.id.widget_clock_12_bebas to R.id.widget_clock_24_bebas
                ClockFontStyle.CHAKRA_SEGMENT -> R.id.widget_clock_12_chakra to R.id.widget_clock_24_chakra
            }

            allClockIds12.forEach { views.setViewVisibility(it, View.GONE) }
            allClockIds24.forEach { views.setViewVisibility(it, View.GONE) }

            views.setViewVisibility(R.id.widget_clock_ampm, View.VISIBLE)
            val activeClockViewId = active12Id
            views.setViewVisibility(activeClockViewId, View.VISIBLE)
            views.setTextColor(activeClockViewId, primaryTextColor)
            views.setTextViewTextSize(
                activeClockViewId,
                TypedValue.COMPLEX_UNIT_SP,
                prefs.widgetClockSize.spValue
            )

            // City & Dates
            views.setViewVisibility(
                R.id.widget_city_text,
                if (prefs.widgetShowCity) View.VISIBLE else View.GONE
            )
            views.setTextViewText(R.id.widget_city_text, prefs.cityName)

            val tz = TimeZone.getTimeZone(prefs.timeZoneId)
            val cal = Calendar.getInstance(tz)

            views.setViewVisibility(
                R.id.widget_hijri_text,
                if (prefs.widgetShowHijriDate) View.VISIBLE else View.GONE
            )
            views.setTextViewText(R.id.widget_hijri_text, HijriDateHelper.formatHijriArabic(cal))

            views.setViewVisibility(
                R.id.widget_gregorian_text,
                if (prefs.widgetShowGregorianDate) View.VISIBLE else View.GONE
            )
            views.setTextViewText(
                R.id.widget_gregorian_text,
                HijriDateHelper.formatGregorianArabic(cal)
            )

            // Prayer Times with optional manual offsets
            val timesMap = PrayerTimesCalculator.applyOffsets(
                baseMinutes = PrayerTimesCalculator.calculateTimesMinutes(
                    year = cal.get(Calendar.YEAR),
                    month = cal.get(Calendar.MONTH) + 1,
                    day = cal.get(Calendar.DAY_OF_MONTH),
                    latitude = prefs.latitude,
                    longitude = prefs.longitude,
                    timeZoneId = prefs.timeZoneId,
                    method = prefs.calculationMethod,
                    asrMethod = prefs.asrMethod
                ),
                offsets = prefs.prayerTimeOffsets
            )

            val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val ordered = listOf(
                PrayerType.FAJR,
                PrayerType.DHUHR,
                PrayerType.ASR,
                PrayerType.MAGHRIB,
                PrayerType.ISHA
            )
            val nextPrayer = ordered.firstOrNull { (timesMap[it] ?: 0) > nowMinutes } ?: PrayerType.FAJR
            val nextFormatted = PrayerTimesCalculator.formatMinutesArabic12h(timesMap[nextPrayer] ?: 0)
            views.setTextViewText(
                R.id.widget_next_prayer_badge,
                "القادمة: ${nextPrayer.arabicName} $nextFormatted"
            )

            views.setViewVisibility(
                R.id.widget_prayers_row,
                if (prefs.widgetShowPrayerStrip) View.VISIBLE else View.GONE
            )

            fun setSlot(labelId: Int, timeId: Int, type: PrayerType) {
                val mins = timesMap[type] ?: 0
                val isNext = type == nextPrayer
                views.setTextViewText(timeId, formatCompactTime(mins))
                views.setTextColor(labelId, if (isNext) accentColor else secondaryTextColor)
                views.setTextColor(timeId, if (isNext) accentColor else primaryTextColor)
            }

            setSlot(R.id.widget_label_fajr, R.id.widget_time_fajr, PrayerType.FAJR)
            setSlot(R.id.widget_label_dhuhr, R.id.widget_time_dhuhr, PrayerType.DHUHR)
            setSlot(R.id.widget_label_asr, R.id.widget_time_asr, PrayerType.ASR)
            setSlot(R.id.widget_label_maghrib, R.id.widget_time_maghrib, PrayerType.MAGHRIB)
            setSlot(R.id.widget_label_isha, R.id.widget_time_isha, PrayerType.ISHA)

            return views
        }

        private fun formatCompactTime(totalMinutes: Int): String {
            val wrapped = ((totalMinutes % 1440) + 1440) % 1440
            val h24 = wrapped / 60
            val m = wrapped % 60
            return PrayerTimesCalculator.formatCompact12h(h24, m)
        }
    }
}
