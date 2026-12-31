package com.example

import com.example.audio.QuranAudioFormatters
import com.example.audio.QuranAudioState
import com.example.domain.model.QuranReciter
import com.example.domain.model.QuranRepeatMode
import com.example.domain.model.QuranSleepTimerOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranAudioTest {

    @Test
    fun formatTimeMs_formatsMinutesAndHoursAndClampsNegative() {
        assertEquals("00:00", QuranAudioFormatters.formatTimeMs(-500))
        assertEquals("00:00", QuranAudioFormatters.formatTimeMs(0))
        assertEquals("00:09", QuranAudioFormatters.formatTimeMs(9_400))
        assertEquals("02:15", QuranAudioFormatters.formatTimeMs(135_000))
        assertEquals("1:01:05", QuranAudioFormatters.formatTimeMs(3_665_000))
    }

    @Test
    fun formatRemainingSeconds_formatsAndClampsNegative() {
        assertEquals("00:00", QuranAudioFormatters.formatRemainingSeconds(-12))
        assertEquals("00:45", QuranAudioFormatters.formatRemainingSeconds(45))
        assertEquals("15:00", QuranAudioFormatters.formatRemainingSeconds(900))
    }

    @Test
    fun formatSpeedLabel_matchesExpectedLabels() {
        assertEquals("1×", QuranAudioFormatters.formatSpeedLabel(1.0f))
        assertEquals("1.5×", QuranAudioFormatters.formatSpeedLabel(1.5f))
        assertEquals("2×", QuranAudioFormatters.formatSpeedLabel(2.0f))
        assertEquals("0.75×", QuranAudioFormatters.formatSpeedLabel(0.75f))
        assertEquals("1.25×", QuranAudioFormatters.formatSpeedLabel(1.25f))
        assertEquals(listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f), QuranAudioFormatters.supportedSpeeds)
    }

    @Test
    fun formatBytes_formatsByteKilobyteMegabyteAndGigabyte() {
        assertEquals("0 بايت", QuranAudioFormatters.formatBytes(-10L))
        assertEquals("512 بايت", QuranAudioFormatters.formatBytes(512L))
        assertEquals("2 كيلو", QuranAudioFormatters.formatBytes(2_048L))
        assertEquals("1.5 ميجا", QuranAudioFormatters.formatBytes((1.5 * 1024 * 1024).toLong()))
        assertEquals("1.25 جيجا", QuranAudioFormatters.formatBytes((1.25 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun audioStateKey_roundTripsAndRejectsInvalidKeys() {
        QuranReciter.entries.forEach { reciter ->
            val key = QuranAudioState.keyFor(114, reciter)
            val parsed = QuranAudioState.parseKey(key)
            assertEquals(reciter to 114, parsed)
        }
        assertNull(QuranAudioState.parseKey(""))
        assertNull(QuranAudioState.parseKey("INVALID_1"))
        assertNull(QuranAudioState.parseKey("ALAFASY_abc"))
        assertNull(QuranAudioState.parseKey("_1"))
    }

    @Test
    fun audioState_computesDownloadStatsAndQueueMembership() {
        val k1 = QuranAudioState.keyFor(1, QuranReciter.ALAFASY)
        val k2 = QuranAudioState.keyFor(112, QuranReciter.ALAFASY)
        val k3 = QuranAudioState.keyFor(1, QuranReciter.AS_SUDAIS)
        val queuedKey = QuranAudioState.keyFor(113, QuranReciter.ALAFASY)

        val state = QuranAudioState(
            downloadedSurahKeys = setOf(k1, k2, k3),
            downloadedSizesBytes = mapOf(k1 to 1_000L, k2 to 2_500L, k3 to 4_000L),
            downloadingSurahKey = QuranAudioState.keyFor(114, QuranReciter.ALAFASY),
            downloadQueueKeys = listOf(queuedKey)
        )

        assertTrue(state.isDownloaded(1, QuranReciter.ALAFASY))
        assertFalse(state.isDownloaded(2, QuranReciter.ALAFASY))
        assertTrue(state.isDownloading(114, QuranReciter.ALAFASY))
        assertTrue(state.isQueued(113, QuranReciter.ALAFASY))
        assertFalse(state.isQueued(114, QuranReciter.ALAFASY))
        assertEquals(2, state.downloadedCountFor(QuranReciter.ALAFASY))
        assertEquals(1, state.downloadedCountFor(QuranReciter.AS_SUDAIS))
        assertEquals(3_500L, state.storageBytesFor(QuranReciter.ALAFASY))
        assertEquals(4_000L, state.storageBytesFor(QuranReciter.AS_SUDAIS))
        assertEquals(7_500L, state.totalDownloadedBytes)
        assertEquals(2_500L, state.fileSizeBytes(112, QuranReciter.ALAFASY))
        assertEquals(0L, state.fileSizeBytes(3, QuranReciter.ALAFASY))
    }

    @Test
    fun repeatMode_cyclesInExpectedOrder() {
        assertEquals(QuranRepeatMode.REPEAT_SURAH, QuranRepeatMode.AUTO_NEXT.next())
        assertEquals(QuranRepeatMode.NONE, QuranRepeatMode.REPEAT_SURAH.next())
        assertEquals(QuranRepeatMode.AUTO_NEXT, QuranRepeatMode.NONE.next())
    }

    @Test
    fun sleepTimerOptions_haveExpectedDurations() {
        assertEquals(0, QuranSleepTimerOption.OFF.minutes)
        assertEquals(-1, QuranSleepTimerOption.END_OF_SURAH.minutes)
        assertTrue(QuranSleepTimerOption.MIN_15.minutes == 15)
        assertTrue(QuranSleepTimerOption.MIN_90.minutes == 90)
    }

    @Test
    fun reciters_areExpandedAndDistinctWithValidUrls() {
        val reciters = QuranReciter.entries
        assertEquals(10, reciters.size)
        assertEquals(reciters.size, reciters.map { it.islamicId }.toSet().size)
        assertEquals(reciters.size, reciters.map { it.mp3QuranUrlFormat }.toSet().size)
        assertEquals(reciters.size, reciters.map { it.everyAyahFolder }.toSet().size)

        reciters.forEach { reciter ->
            assertTrue(reciter.arabicName.isNotBlank())
            val primary = reciter.surahPrimaryUrl(18)
            val mirror = reciter.surahMirrorUrl(18)
            val ayahPrimary = reciter.ayahPrimaryUrl(2, 255)
            val ayahMirror = reciter.ayahAudioUrl(262)

            assertTrue(primary.startsWith("https://") && primary.contains("mp3quran.net") && primary.endsWith("018.mp3"))
            assertTrue(mirror.startsWith("https://cdn.islamic.network/quran/audio-surah/128/${reciter.islamicId}/18.mp3"))
            assertTrue(ayahPrimary.startsWith("https://everyayah.com/data/${reciter.everyAyahFolder}/002255.mp3"))
            assertTrue(ayahMirror.startsWith("https://cdn.islamic.network/quran/audio/128/${reciter.islamicId}/262.mp3"))
        }
    }
}
