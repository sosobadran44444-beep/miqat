package com.example.domain.prayer

import com.example.domain.model.AsrJuristicMethod
import com.example.domain.model.CalculationMethod
import com.example.domain.model.PrayerType
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object PrayerTimesCalculator {

    private const val KAABA_LAT = 21.422487
    private const val KAABA_LNG = 39.826206

    fun calculateTimesMinutes(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double,
        longitude: Double,
        timeZoneId: String,
        method: CalculationMethod,
        asrMethod: AsrJuristicMethod
    ): Map<PrayerType, Int> {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val cal = Calendar.getInstance(tz).apply {
            set(year, month - 1, day, 12, 0, 0)
        }
        val tzOffsetHours = tz.getOffset(cal.timeInMillis) / 3600000.0

        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)

        val fajrHours = computePrayerTime(
            angle = method.fajrAngle,
            timeGuess = 5.0 / 24.0,
            jd = jd,
            lat = latitude,
            ccw = true
        )
        val sunriseHours = computePrayerTime(
            angle = 0.833,
            timeGuess = 6.0 / 24.0,
            jd = jd,
            lat = latitude,
            ccw = true
        )
        val dhuhrHours = computeMidDay(5.0 / 24.0, jd)
        val asrHours = computeAsr(asrMethod.shadowFactor, 13.0 / 24.0, jd, latitude)
        val maghribHours = computePrayerTime(
            angle = 0.833,
            timeGuess = 18.0 / 24.0,
            jd = jd,
            lat = latitude,
            ccw = false
        )
        val ishaHours = if (method.ishaMinutesAfterMaghrib != null) {
            maghribHours + method.ishaMinutesAfterMaghrib / 60.0
        } else {
            computePrayerTime(
                angle = method.ishaAngle,
                timeGuess = 19.0 / 24.0,
                jd = jd,
                lat = latitude,
                ccw = false
            )
        }

        val adjust = tzOffsetHours - longitude / 15.0

        return mapOf(
            PrayerType.FAJR to hoursToMinutes(fajrHours + adjust),
            PrayerType.SUNRISE to hoursToMinutes(sunriseHours + adjust),
            PrayerType.DHUHR to hoursToMinutes(dhuhrHours + adjust),
            PrayerType.ASR to hoursToMinutes(asrHours + adjust),
            PrayerType.MAGHRIB to hoursToMinutes(maghribHours + adjust),
            PrayerType.ISHA to hoursToMinutes(ishaHours + adjust)
        )
    }

    fun applyOffsets(
        baseMinutes: Map<PrayerType, Int>,
        offsets: Map<PrayerType, Int>
    ): Map<PrayerType, Int> {
        if (offsets.isEmpty()) return baseMinutes
        return baseMinutes.mapValues { (type, mins) ->
            val delta = (offsets[type] ?: 0).coerceIn(-30, 30)
            (((mins + delta) % 1440) + 1440) % 1440
        }
    }

    fun formatMinutesArabic12h(totalMinutes: Int): String {
        val wrapped = ((totalMinutes % 1440) + 1440) % 1440
        val hour24 = wrapped / 60
        val minute = wrapped % 60
        return formatHourMinuteArabic12h(hour24, minute)
    }

    fun formatHourMinuteArabic12h(hour24: Int, minute: Int): String {
        val normalizedHour = ((hour24 % 24) + 24) % 24
        val normalizedMin = ((minute % 60) + 60) % 60
        val period = if (normalizedHour < 12) "ص" else "م"
        val hour12 = to12Hour(normalizedHour)
        return String.format(java.util.Locale.US, "%02d:%02d %s", hour12, normalizedMin, period)
    }

    fun formatCompact12h(hour24: Int, minute: Int): String {
        val normalizedHour = ((hour24 % 24) + 24) % 24
        val normalizedMin = ((minute % 60) + 60) % 60
        val hour12 = to12Hour(normalizedHour)
        return String.format(java.util.Locale.US, "%02d:%02d", hour12, normalizedMin)
    }

    fun to12Hour(hour24: Int): Int {
        val wrapped = ((hour24 % 24) + 24) % 24
        return when {
            wrapped == 0 -> 12
            wrapped > 12 -> wrapped - 12
            else -> wrapped
        }
    }

    fun parseApiTimeToMinutes(rawTime: String): Int? {
        val clean = rawTime.substringBefore(" ").trim()
        val parts = clean.split(":")
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        return h * 60 + m
    }

    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        val phiK = Math.toRadians(KAABA_LAT)
        val lambdaK = Math.toRadians(KAABA_LNG)
        val phi = Math.toRadians(latitude)
        val lambda = Math.toRadians(longitude)
        val deltaLambda = lambdaK - lambda
        val y = sin(deltaLambda)
        val x = cos(phi) * tan(phiK) - sin(phi) * cos(deltaLambda)
        val bearingDeg = Math.toDegrees(atan2(y, x))
        return (bearingDeg + 360.0) % 360.0
    }

    fun calculateDistanceToKaabaKm(latitude: Double, longitude: Double): Int {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(KAABA_LAT - latitude)
        val dLng = Math.toRadians(KAABA_LNG - longitude)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(latitude)) * cos(Math.toRadians(KAABA_LAT)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (earthRadiusKm * c).roundToInt()
    }

    fun formatQiblaCardinalArabic(bearingDeg: Double): String {
        val normalized = ((bearingDeg % 360.0) + 360.0) % 360.0
        val directions = listOf(
            "شمال", "شمال شرق", "شرق", "جنوب شرق",
            "جنوب", "جنوب غرب", "غرب", "شمال غرب"
        )
        val index = (((normalized + 22.5) % 360.0) / 45.0).toInt().coerceIn(0, 7)
        return directions[index]
    }

    fun calculatePrayerIntervalProgress(
        prevSecondsOfDay: Int,
        nextSecondsOfDay: Int,
        nowSecondsOfDay: Int
    ): Float {
        val totalSpan = if (nextSecondsOfDay > prevSecondsOfDay) {
            nextSecondsOfDay - prevSecondsOfDay
        } else {
            (24 * 3600 - prevSecondsOfDay) + nextSecondsOfDay
        }.coerceAtLeast(1)

        val elapsed = if (nowSecondsOfDay >= prevSecondsOfDay) {
            if (nextSecondsOfDay > prevSecondsOfDay || nowSecondsOfDay < 24 * 3600) {
                nowSecondsOfDay - prevSecondsOfDay
            } else 0
        } else {
            (24 * 3600 - prevSecondsOfDay) + nowSecondsOfDay
        }
        return (elapsed.toFloat() / totalSpan.toFloat()).coerceIn(0.04f, 0.98f)
    }

    private fun hoursToMinutes(hours: Double): Int {
        val normalized = ((hours % 24.0) + 24.0) % 24.0
        return (normalized * 60.0).roundToInt() % 1440
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = darcsin(dsin(e) * dsin(l))
        return decl to eqt
    }

    private fun computeMidDay(t: Double, jd: Double): Double {
        val (_, eqt) = sunPosition(jd + t)
        return fixHour(12.0 - eqt)
    }

    private fun computePrayerTime(
        angle: Double,
        timeGuess: Double,
        jd: Double,
        lat: Double,
        ccw: Boolean
    ): Double {
        val (decl, _) = sunPosition(jd + timeGuess)
        val noon = computeMidDay(timeGuess, jd)
        val num = -dsin(angle) - dsin(decl) * dsin(lat)
        val den = dcos(decl) * dcos(lat)
        val ratio = (num / den).coerceIn(-1.0, 1.0)
        val t = (1.0 / 15.0) * darccos(ratio)
        return noon + if (ccw) -t else t
    }

    private fun computeAsr(factor: Int, timeGuess: Double, jd: Double, lat: Double): Double {
        val (decl, _) = sunPosition(jd + timeGuess)
        val angle = -darccot(factor + dtan(abs(lat - decl)))
        return computePrayerTime(angle, timeGuess, jd, lat, ccw = false)
    }

    private fun dsin(d: Double) = sin(d * PI / 180.0)
    private fun dcos(d: Double) = cos(d * PI / 180.0)
    private fun dtan(d: Double) = tan(d * PI / 180.0)
    private fun darcsin(x: Double) = asin(x.coerceIn(-1.0, 1.0)) * 180.0 / PI
    private fun darccos(x: Double) = acos(x.coerceIn(-1.0, 1.0)) * 180.0 / PI
    private fun darctan2(y: Double, x: Double) = atan2(y, x) * 180.0 / PI
    private fun darccot(x: Double) = atan(1.0 / x) * 180.0 / PI

    private fun fixAngle(a: Double): Double {
        val res = a - 360.0 * floor(a / 360.0)
        return if (res < 0) res + 360.0 else res
    }

    private fun fixHour(a: Double): Double {
        val res = a - 24.0 * floor(a / 24.0)
        return if (res < 0) res + 24.0 else res
    }
}
