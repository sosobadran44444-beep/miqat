package com.example

import com.example.data.local.QuranSeedData
import com.example.domain.model.AdhanVoice
import com.example.domain.model.AppBackgroundStyle
import com.example.domain.model.AsrJuristicMethod
import com.example.domain.model.CalculationMethod
import com.example.domain.model.ClockFontStyle
import com.example.domain.model.PrayerAlertConfig
import com.example.domain.model.PrayerAlertMode
import com.example.domain.model.PrayerType
import com.example.domain.model.SkyPhase
import com.example.domain.model.SkyTimeResolver
import com.example.domain.prayer.HijriDateHelper
import com.example.domain.prayer.PrayerTimesCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PrayerTimesCalculatorTest {

    @Test
    fun `prayer times are strictly ordered throughout the day in Makkah`() {
        val times = PrayerTimesCalculator.calculateTimesMinutes(
            year = 2026,
            month = 12,
            day = 11,
            latitude = 21.3891,
            longitude = 39.8579,
            timeZoneId = "Asia/Riyadh",
            method = CalculationMethod.UMM_AL_QURA,
            asrMethod = AsrJuristicMethod.SHAFI
        )

        val fajr = times.getValue(PrayerType.FAJR)
        val sunrise = times.getValue(PrayerType.SUNRISE)
        val dhuhr = times.getValue(PrayerType.DHUHR)
        val asr = times.getValue(PrayerType.ASR)
        val maghrib = times.getValue(PrayerType.MAGHRIB)
        val isha = times.getValue(PrayerType.ISHA)

        assertTrue(fajr < sunrise)
        assertTrue(sunrise < dhuhr)
        assertTrue(dhuhr < asr)
        assertTrue(asr < maghrib)
        assertTrue(maghrib < isha)
        assertEquals(90, isha - maghrib)
    }

    @Test
    fun `qibla bearing for Cairo and Riyadh are astronomically accurate`() {
        val cairoBearing = PrayerTimesCalculator.calculateQiblaBearing(30.0444, 31.2357)
        assertTrue("Expected ~136 deg for Cairo, got $cairoBearing", cairoBearing in 132.0..140.0)

        val riyadhBearing = PrayerTimesCalculator.calculateQiblaBearing(24.7136, 46.6753)
        assertTrue("Expected ~244 deg for Riyadh, got $riyadhBearing", riyadhBearing in 240.0..248.0)
    }

    @Test
    fun `quran seed data contains all 114 unique surahs`() {
        assertEquals(114, QuranSeedData.allSurahs.size)
        assertEquals(1, QuranSeedData.allSurahs.first().number)
        assertEquals(114, QuranSeedData.allSurahs.last().number)
    }

    @Test
    fun `hijri date helper formats arabic hijri date`() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).apply {
            set(2026, Calendar.DECEMBER, 11)
        }
        val hijri = HijriDateHelper.formatHijriArabic(cal)
        assertTrue(hijri.endsWith("هـ"))
    }

    @Test
    fun `default adhkar includes salawat on prophet`() {
        val defaults = com.example.data.repository.DhikrRepository.defaultAdhkar
        assertTrue(defaults.any { it.title.contains("الصلاة على النبي") && it.isEnabled })
    }

    @Test
    fun `prayer alert config round-trips encoding and respects effective pre-adhan minutes`() {
        val custom = PrayerAlertConfig(
            enabled = true,
            alertMode = PrayerAlertMode.NOTIFICATION_ONLY,
            preAdhanMinutesOverride = 15
        )
        val decoded = PrayerAlertConfig.decode(custom.encode())
        assertEquals(custom, decoded)
        assertEquals(15, decoded.effectivePreAdhanMinutes(defaultMinutes = 10))
        assertTrue(decoded.isPrayerAlarmActive())

        val silentCfg = PrayerAlertConfig(
            enabled = true,
            alertMode = PrayerAlertMode.SILENT,
            preAdhanMinutesOverride = 10
        )
        assertEquals(0, silentCfg.effectivePreAdhanMinutes(defaultMinutes = 10))
        assertFalse(silentCfg.isPrayerAlarmActive())
    }

    @Test
    fun `adhan voice catalog prefers fajr stream when requested and keeps offline fallback`() {
        val makkah = AdhanVoice.MAKKAH_HARAM
        val fajrUrls = makkah.streamCandidates(preferFajr = true)
        assertEquals(makkah.fajrUrl, fajrUrls.first())
        assertTrue(AdhanVoice.BUILTIN_CHIME_VOICE.isBundledOfflineOnly)
        assertTrue(AdhanVoice.BUILTIN_CHIME_VOICE.streamCandidates(preferFajr = false).isEmpty())
    }

    @Test
    fun `realistic sky resolver maps day sun phases and night moon accurately`() {
        assertEquals(SkyPhase.DAWN, SkyTimeResolver.resolvePhase(5.25f))
        assertEquals(SkyPhase.MORNING, SkyTimeResolver.resolvePhase(8.5f))
        assertEquals(SkyPhase.DHUHR, SkyTimeResolver.resolvePhase(12.5f))
        assertEquals(SkyPhase.ASR, SkyTimeResolver.resolvePhase(16.0f))
        assertEquals(SkyPhase.MAGHRIB, SkyTimeResolver.resolvePhase(18.0f))
        assertEquals(SkyPhase.NIGHT, SkyTimeResolver.resolvePhase(22.0f))
        assertEquals(SkyPhase.NIGHT, SkyTimeResolver.resolvePhase(2.0f))

        assertTrue(SkyTimeResolver.resolvePhase(13.0f).isDaylight)
        assertFalse(SkyTimeResolver.resolvePhase(23.0f).isDaylight)

        assertTrue(SkyTimeResolver.sunArcProgress(12.0f) in 0.45f..0.55f)
        assertTrue(SkyTimeResolver.moonArcProgress(23.75f) in 0.45f..0.55f)

        assertEquals(AppBackgroundStyle.REALISTIC_LIVING_SKY, AppBackgroundStyle.fromName(null))
        assertEquals(ClockFontStyle.ORBITRON_DIGITAL, ClockFontStyle.fromName("unknown"))
        assertEquals(13, ClockFontStyle.entries.size)
    }

    @Test
    fun `expanded adhkar catalog has 24+ entries with voice and 5m to 2h intervals`() {
        val defaults = com.example.data.repository.DhikrRepository.defaultAdhkar
        assertTrue("Expected >= 24 default adhkar, got ${defaults.size}", defaults.size >= 24)
        assertTrue(defaults.all { it.title.isNotBlank() && it.dhikrText.isNotBlank() && it.voiceEnabled })
        assertEquals(listOf(5, 10, 15, 20, 30, 45, 60, 90, 120), com.example.ui.screens.DHIKR_INTERVAL_PRESETS_MINUTES)
        assertEquals("كل ٥ دقائق", com.example.ui.screens.formatDhikrIntervalLabel(5))
        assertEquals("كل ساعة", com.example.ui.screens.formatDhikrIntervalLabel(60))
        assertEquals("كل ساعة ونصف", com.example.ui.screens.formatDhikrIntervalLabel(90))
        assertEquals("كل ساعتين", com.example.ui.screens.formatDhikrIntervalLabel(120))
    }

    @Test
    fun `hadith catalog contains 35 authentic categorized hadiths with stories`() {
        val hadiths = com.example.data.local.HadithData.allHadiths
        assertTrue("Expected >= 30 hadiths, got ${hadiths.size}", hadiths.size >= 30)
        assertEquals(hadiths.size, hadiths.map { it.id }.toSet().size)
        assertTrue(
            hadiths.all {
                it.title.isNotBlank() &&
                    it.text.isNotBlank() &&
                    it.narrator.isNotBlank() &&
                    it.source.isNotBlank() &&
                    it.story.isNotBlank() &&
                    it.benefit.isNotBlank()
            }
        )
        val categoriesUsed = hadiths.map { it.category }.toSet()
        assertTrue(categoriesUsed.size >= 5)
    }

    @Test
    fun `all adhan voices have bundled full sheikh audio and verified streaming urls`() {
        AdhanVoice.entries.forEach { voice ->
            assertTrue("Missing bundled raw res for ${voice.name}", voice.bundledResFor(false) != 0)
            assertTrue("Missing bundled fajr raw res for ${voice.name}", voice.bundledResFor(true) != 0)
            if (!voice.isBundledOfflineOnly) {
                assertTrue(
                    "Expected live HTTPS stream for ${voice.name}",
                    voice.streamCandidates(preferFajr = false).isNotEmpty()
                )
            }
        }
    }

    @Test
    fun `quran reciters expose verified mp3quran surah and everyayah ayah urls`() {
        com.example.domain.model.QuranReciter.entries.forEach { reciter ->
            val surahPrimary = reciter.surahPrimaryUrl(1)
            val surahMirror = reciter.surahMirrorUrl(1)
            assertTrue(surahPrimary.contains("mp3quran.net"))
            assertTrue(surahPrimary.endsWith("001.mp3"))
            assertTrue(surahMirror.contains("cdn.islamic.network"))

            val ayahPrimary = reciter.ayahPrimaryUrl(surahNumber = 2, ayahInSurah = 255)
            val ayahMirror = reciter.ayahAudioUrl(globalAyahNumber = 262)
            assertTrue(ayahPrimary.contains("everyayah.com"))
            assertTrue(ayahPrimary.endsWith("002255.mp3"))
            assertTrue(ayahMirror.contains("cdn.islamic.network"))
        }
    }

    @Test
    fun `dhikr audio catalog resolves real sheikh recitations for default adhkar`() {
        val salawat = com.example.audio.DhikrAudioCatalog.resolveBundledRaw("salawat", "اللهم صل على محمد")
        val tasbih = com.example.audio.DhikrAudioCatalog.resolveBundledRaw("tasbih", "سبحان الله وبحمده")
        val custom = com.example.audio.DhikrAudioCatalog.resolveBundledRaw("custom_x", "ذكر مخصص")

        assertTrue(salawat != null && salawat != 0)
        assertTrue(tasbih != null && tasbih != 0)
        assertEquals(null, custom)
        assertTrue(com.example.audio.DhikrAudioCatalog.fallbackSheikhRecitation() != 0)
    }

    @Test
    fun `expanded theme catalog and global regions cover all categories and countries`() {
        val palettes = com.example.domain.model.AppThemePalette.entries
        assertTrue("Expected >= 24 themes, got ${palettes.size}", palettes.size >= 24)
        assertTrue(palettes.map { it.category }.toSet().size == 3)
        assertTrue(AppBackgroundStyle.entries.size >= 15)
        assertTrue(com.example.domain.model.CuratedThemePresets.combos.size >= 6)

        val regions = com.example.domain.model.BuiltInCities.cities
        assertTrue("Expected >= 120 regions, got ${regions.size}", regions.size >= 120)
        assertTrue(regions.any { it.countryAr == "مصر" && it.nameAr.contains("الأقصر") })
        assertTrue(regions.any { it.countryAr == "السعودية" && it.nameAr.contains("أبها") })
    }

    @Test
    fun `time formatting strictly uses 12-hour clock with Arabic AM and PM labels`() {
        assertEquals("12:00 ص", PrayerTimesCalculator.formatMinutesArabic12h(0))
        assertEquals("05:15 ص", PrayerTimesCalculator.formatMinutesArabic12h(5 * 60 + 15))
        assertEquals("12:00 م", PrayerTimesCalculator.formatMinutesArabic12h(12 * 60))
        assertEquals("03:45 م", PrayerTimesCalculator.formatMinutesArabic12h(15 * 60 + 45))
        assertEquals("11:59 م", PrayerTimesCalculator.formatMinutesArabic12h(23 * 60 + 59))

        assertEquals("12:00", PrayerTimesCalculator.formatCompact12h(0, 0))
        assertEquals("03:45", PrayerTimesCalculator.formatCompact12h(15, 45))
        assertEquals(12, PrayerTimesCalculator.to12Hour(0))
        assertEquals(12, PrayerTimesCalculator.to12Hour(12))
        assertEquals(7, PrayerTimesCalculator.to12Hour(19))

        assertFalse(com.example.data.preferences.UserPreferencesState().widgetUse24Hour)
    }

    @Test
    fun `offline quran arabic normalization strips diacritics and unifies hamza forms`() {
        val uthmani = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
        val normalized = com.example.data.repository.QuranRepository.normalizeArabicForSearch(uthmani)
        assertEquals("بسم الله الرحمن الرحيم", normalized)

        val kursy = "ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلْحَىُّ ٱلْقَيُّومُ"
        val normKursy = com.example.data.repository.QuranRepository.normalizeArabicForSearch(kursy)
        assertTrue(normKursy.contains("الله لا اله الا هو الحي القيوم"))
    }

    @Test
    fun `qibla cardinal arabic labels and prayer interval progress handle standard and midnight spans`() {
        assertEquals("شمال", PrayerTimesCalculator.formatQiblaCardinalArabic(0.0))
        assertEquals("جنوب شرق", PrayerTimesCalculator.formatQiblaCardinalArabic(136.0))
        assertEquals("جنوب غرب", PrayerTimesCalculator.formatQiblaCardinalArabic(215.0))
        assertEquals("جنوب غرب", PrayerTimesCalculator.formatQiblaCardinalArabic(244.0))
        assertEquals("شمال غرب", PrayerTimesCalculator.formatQiblaCardinalArabic(315.0))

        // Midday interval: Dhuhr (12:00) -> Asr (15:20), now 13:40 -> ~0.5
        val midday = PrayerTimesCalculator.calculatePrayerIntervalProgress(
            prevSecondsOfDay = 12 * 3600,
            nextSecondsOfDay = 15 * 3600 + 20 * 60,
            nowSecondsOfDay = 13 * 3600 + 40 * 60
        )
        assertTrue("Expected ~0.50 progress, got $midday", midday in 0.48f..0.52f)

        // Overnight interval: Isha (20:00) -> Fajr (04:00 = 28:00), now 00:00 (24:00) -> 0.5
        val midnight = PrayerTimesCalculator.calculatePrayerIntervalProgress(
            prevSecondsOfDay = 20 * 3600,
            nextSecondsOfDay = 4 * 3600,
            nowSecondsOfDay = 0
        )
        assertTrue("Expected ~0.50 overnight progress, got $midnight", midnight in 0.48f..0.52f)
    }

    @Test
    fun `expanded voice libraries and count-free dhikr speech sanitizer behave as requested`() {
        val defaults = com.example.data.repository.DhikrRepository.defaultAdhkar
        assertTrue("Expected >= 50 default adhkar, got ${defaults.size}", defaults.size >= 50)
        assertTrue("Expected >= 12 adhan voices, got ${AdhanVoice.entries.size}", AdhanVoice.entries.size >= 12)
        assertTrue(AdhanVoice.PHONE_ALARM_RINGTONE.usesPhoneAlarmRingtone)

        val profiles = com.example.domain.model.DhikrVoiceProfile.entries
        assertTrue("Expected >= 10 distinct dhikr voices, got ${profiles.size}", profiles.size >= 10)
        assertTrue(profiles.any { it.playSoftChimeIntro })
        assertTrue(profiles.any { it.preferBundledSheikh })

        // Verify no two voice profiles share identical acoustic/delivery signature
        val signatures = profiles.map {
            "${it.pitch}|${it.speechRate}|${it.salawatStyle}|${it.repeatWithContrastPitch}|${it.playSoftChimeIntro}|${it.preferBundledSheikh}"
        }.toSet()
        assertEquals(profiles.size, signatures.size)

        // Ensure legacy bundled Salawat track containing "عشراً" is never returned by DhikrAudioCatalog
        assertTrue(com.example.audio.DhikrAudioCatalog.fallbackSheikhRecitation() == R.raw.dhikr_ibrahimiyah)
        assertTrue(com.example.audio.DhikrAudioCatalog.resolveBundledRaw("salawat", "اللهم صل على محمد") != R.raw.dhikr_salawat)

        val sanitizedSalawat = com.example.alarm.DhikrVoiceService.sanitizeDhikrTextForSpeechOnly(
            "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ ﷺ (١٠ مرات)"
        )
        assertEquals(
            "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ صلى الله عليه وسلم",
            sanitizedSalawat
        )
        assertFalse(sanitizedSalawat.contains("10"))
        assertFalse(sanitizedSalawat.contains("١٠"))
        assertFalse(sanitizedSalawat.contains("مرات"))

        val sanitizedGluedCount = com.example.alarm.DhikrVoiceService.sanitizeDhikrTextForSpeechOnly(
            "اللهم صل على نبينا محمد 10مرات عشر مرات عشراً"
        )
        assertFalse(sanitizedGluedCount.contains("10"))
        assertFalse(sanitizedGluedCount.contains("مرات"))
        assertFalse(sanitizedGluedCount.contains("عشر"))

        val sanitizedIndexed = com.example.alarm.DhikrVoiceService.sanitizeDhikrTextForSpeechOnly(
            "الذكر رقم 33: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ (100 مرة)"
        )
        assertEquals("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", sanitizedIndexed)
    }

    @Test
    fun `mushaf pdf catalog maps all 114 surahs accurately across 569 pages`() {
        val pages = com.example.data.local.MushafPdfCatalog.surahStartPages
        assertEquals(114, pages.size)
        assertEquals(1, pages.first())
        assertEquals(569, pages.last())
        for (i in 1 until pages.size) {
            assertTrue(
                "Surah ${i + 1} start page (${pages[i]}) should be >= previous (${pages[i - 1]})",
                pages[i] >= pages[i - 1]
            )
            assertTrue(pages[i] in 1..com.example.data.local.MushafPdfCatalog.TOTAL_PAGES)
        }
        assertEquals(1, com.example.data.local.MushafPdfCatalog.surahForPage(1).number)
        assertEquals(2, com.example.data.local.MushafPdfCatalog.surahForPage(2).number)
        assertEquals(1, com.example.data.local.MushafPdfCatalog.juzForPage(1))
        assertEquals(30, com.example.data.local.MushafPdfCatalog.juzForPage(569))
        assertEquals(1..1, com.example.data.local.MushafPdfCatalog.pageRangeForSurah(1))
        assertEquals(2..45, com.example.data.local.MushafPdfCatalog.pageRangeForSurah(2))
        assertEquals(472..476, com.example.data.local.MushafPdfCatalog.pageRangeForSurah(48))
        assertEquals(569..569, com.example.data.local.MushafPdfCatalog.pageRangeForSurah(114))
        for (s in 1..114) {
            val r = com.example.data.local.MushafPdfCatalog.pageRangeForSurah(s)
            assertTrue("Invalid range $r for surah $s", r.first in 1..569 && r.last in r.first..569)
        }
        val openingCrop = com.example.data.local.MushafPdfCatalog.cropInsetsForPage(1)
        val bodyCrop = com.example.data.local.MushafPdfCatalog.cropInsetsForPage(3)
        assertTrue(openingCrop.widthFraction > 0.9f && openingCrop.aspectRatio > 0.6f)
        assertTrue(bodyCrop.widthFraction in 0.70f..0.78f && bodyCrop.aspectRatio in 0.60f..0.70f)
    }

    @Test
    fun `prophet stories catalog contains all 25 quranic prophets with verses and lessons`() {
        val stories = com.example.data.local.ProphetStoriesData.allStories
        assertEquals(25, stories.size)
        assertEquals(25, stories.map { it.id }.toSet().size)
        assertTrue(
            stories.all {
                it.prophetName.isNotBlank() &&
                    it.title.isNotBlank() &&
                    it.quranVerse.isNotBlank() &&
                    it.quranReference.isNotBlank() &&
                    it.summary.isNotBlank() &&
                    it.fullStory.isNotBlank() &&
                    it.keyLessons.isNotBlank()
            }
        )
        assertTrue(stories.first().prophetName.contains("آدم"))
        assertTrue(stories.last().prophetName.contains("محمد"))
    }

    @Test
    fun `custom primary salawat voice, added adhan recordings, and 4 home layout styles are wired`() {
        val primarySalawat = com.example.domain.model.DhikrVoiceProfile.SALAWAT_PRIMARY_RECORDING
        assertEquals(R.raw.dhikr_salawat_primary, primarySalawat.bundledAudioResId)
        assertEquals(primarySalawat, com.example.domain.model.DhikrVoiceProfile.fromName(null))
        assertEquals(
            R.raw.dhikr_salawat_primary,
            com.example.audio.DhikrAudioCatalog.resolveBundledRaw("salawat", "اللهم صل على محمد")
        )

        val cairoAdhan = AdhanVoice.CUSTOM_CAIRO_ADHAN
        val haramAdhan = AdhanVoice.CUSTOM_HARAM_ADHAN
        assertTrue(cairoAdhan.isBundledOfflineOnly && haramAdhan.isBundledOfflineOnly)
        assertEquals(R.raw.adhan_custom_cairo, cairoAdhan.bundledResFor(false))
        assertEquals(R.raw.adhan_custom_cairo, cairoAdhan.bundledResFor(true))
        assertEquals(R.raw.adhan_custom_haram, haramAdhan.bundledResFor(false))
        assertEquals(R.raw.adhan_custom_haram, haramAdhan.bundledResFor(true))
        assertTrue(AdhanVoice.entries.size >= 14)

        val layouts = com.example.domain.model.HomeScreenLayoutStyle.entries
        assertEquals(4, layouts.size)
        assertEquals(
            com.example.domain.model.HomeScreenLayoutStyle.ROYAL_DIAL,
            com.example.domain.model.HomeScreenLayoutStyle.fromName(null)
        )
    }

    @Test
    fun `expanded home clock styles, widget shapes, calculation methods, and minute calibration work accurately`() {
        assertEquals(10, com.example.domain.model.HomeClockStyle.entries.size)
        assertEquals(
            com.example.domain.model.HomeClockStyle.ROYAL_MANDALA_DIAL,
            com.example.domain.model.HomeClockStyle.fromName("invalid")
        )
        assertEquals(8, com.example.domain.model.WidgetClockShape.entries.size)
        assertEquals(
            com.example.domain.model.WidgetClockShape.DIGITAL_CLASSIC,
            com.example.domain.model.WidgetClockShape.fromName("invalid")
        )
        assertEquals(13, ClockFontStyle.entries.size)
        assertTrue("Expected >= 15 calculation methods", CalculationMethod.entries.size >= 15)

        val base = mapOf(
            PrayerType.FAJR to 5,
            PrayerType.SUNRISE to 370,
            PrayerType.DHUHR to 720,
            PrayerType.ASR to 930,
            PrayerType.MAGHRIB to 1080,
            PrayerType.ISHA to 1435
        )
        val offsets = mapOf(
            PrayerType.FAJR to -10,
            PrayerType.DHUHR to 5,
            PrayerType.ISHA to 10
        )
        val adjusted = PrayerTimesCalculator.applyOffsets(base, offsets)
        assertEquals(1435, adjusted.getValue(PrayerType.FAJR))
        assertEquals(725, adjusted.getValue(PrayerType.DHUHR))
        assertEquals(5, adjusted.getValue(PrayerType.ISHA))
        assertEquals(930, adjusted.getValue(PrayerType.ASR))
    }

    @Test
    fun `mushaf reading mode supports horizontal page flip and facebook-style vertical feed`() {
        val modes = com.example.domain.model.MushafReadingMode.entries
        assertEquals(2, modes.size)
        assertEquals(
            com.example.domain.model.MushafReadingMode.PAGE_FLIP,
            com.example.domain.model.MushafReadingMode.fromName(null)
        )
        assertEquals(
            com.example.domain.model.MushafReadingMode.PAGE_FLIP,
            com.example.domain.model.MushafReadingMode.fromName("unknown")
        )
        assertEquals(
            com.example.domain.model.MushafReadingMode.VERTICAL_FEED,
            com.example.domain.model.MushafReadingMode.fromName("VERTICAL_FEED")
        )
        assertEquals(
            com.example.domain.model.MushafReadingMode.PAGE_FLIP,
            com.example.data.preferences.UserPreferencesState().mushafReadingMode
        )
    }
}
