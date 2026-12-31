package com.example.domain.prayer

import java.util.Calendar
import kotlin.math.floor

object HijriDateHelper {

    private val arabicDays = listOf(
        "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    )

    private val hijriMonths = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private val gregorianMonthsArabic = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    fun dayOfWeekArabic(cal: Calendar): String =
        arabicDays[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]

    fun formatGregorianArabic(cal: Calendar): String {
        val dayOfWeek = dayOfWeekArabic(cal)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = gregorianMonthsArabic[cal.get(Calendar.MONTH).coerceIn(0, 11)]
        val year = cal.get(Calendar.YEAR)
        return "$dayOfWeek، $day $month $year م"
    }

    fun formatGregorianCompactArabic(cal: Calendar): String {
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = gregorianMonthsArabic[cal.get(Calendar.MONTH).coerceIn(0, 11)]
        val year = cal.get(Calendar.YEAR)
        return "$day $month $year م"
    }

    fun formatHijriArabic(cal: Calendar): String {
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)
        val (hDay, hMonth, hYear) = gregorianToHijri(day, month, year)
        val monthName = hijriMonths[(hMonth - 1).coerceIn(0, 11)]
        return "$hDay $monthName $hYear هـ"
    }

    private fun gregorianToHijri(day: Int, month: Int, year: Int): Triple<Int, Int, Int> {
        var m = month
        var y = year
        if (m < 3) {
            y -= 1
            m += 12
        }
        var a = floor(y / 100.0)
        var b = 2 - a + floor(a / 4.0)
        if (y < 1583) b = 0.0
        if (y == 1582) {
            if (m > 10) b = -10.0
            if (m == 10) {
                b = 0.0
                if (day > 4) b = -10.0
            }
        }
        val jd = floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524
        val iYear = 10631.0 / 30.0
        val epochAstro = 1948084.0
        val shift1 = 8.01 / 60.0

        var z = jd - epochAstro
        val cyc = floor(z / 10631.0)
        z -= 10631.0 * cyc
        val j = floor((z - shift1) / iYear)
        val iy = 30.0 * cyc + j
        z -= floor(j * iYear + shift1)
        var im = floor((z + 28.5001) / 29.5)
        if (im == 13.0) im = 12.0
        val id = z - floor(29.5001 * im - 29.0)

        return Triple(id.toInt().coerceIn(1, 30), im.toInt().coerceIn(1, 12), iy.toInt())
    }
}
