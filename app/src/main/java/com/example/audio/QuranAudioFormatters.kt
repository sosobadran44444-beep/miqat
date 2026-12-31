package com.example.audio

import java.util.Locale

object QuranAudioFormatters {

    val supportedSpeeds: List<Float> = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

    fun formatTimeMs(ms: Int): String {
        val totalSeconds = (ms.coerceAtLeast(0)) / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatRemainingSeconds(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun formatSpeedLabel(speed: Float): String {
        val formatted = String.format(Locale.US, "%.2f", speed)
            .trimEnd('0')
            .trimEnd('.')
        return "${formatted}×"
    }

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe >= 1024L * 1024L * 1024L -> {
                String.format(Locale.US, "%.2f جيجا", safe / (1024.0 * 1024.0 * 1024.0))
            }
            safe >= 1024L * 1024L -> {
                String.format(Locale.US, "%.1f ميجا", safe / (1024.0 * 1024.0))
            }
            safe >= 1024L -> {
                String.format(Locale.US, "%d كيلو", safe / 1024L)
            }
            else -> "$safe بايت"
        }
    }
}
