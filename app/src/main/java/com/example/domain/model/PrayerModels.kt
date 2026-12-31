package com.example.domain.model

import androidx.annotation.RawRes
import com.example.R

enum class PrayerType(val arabicName: String) {
    FAJR("الفجر"),
    SUNRISE("الشروق"),
    DHUHR("الظهر"),
    ASR("العصر"),
    MAGHRIB("المغرب"),
    ISHA("العشاء")
}

enum class CalculationMethod(
    val id: Int,
    val arabicName: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaMinutesAfterMaghrib: Int? = null
) {
    UMM_AL_QURA(4, "تقويم أم القرى - مكة المكرمة", 18.5, 0.0, 90),
    MWL(3, "رابطة العالم الإسلامي", 18.0, 17.0, null),
    EGYPT(5, "الهيئة المصرية العامة للمساحة", 19.5, 17.5, null),
    DUBAI(16, "الإمارات العربية المتحدة", 18.2, 18.2, null),
    KUWAIT(9, "وزارة الأوقاف - الكويت", 18.0, 17.5, null),
    QATAR(10, "تقويم قطر الرسمي", 18.0, 0.0, 90),
    GULF(8, "منطقة الخليج", 19.5, 0.0, 90),
    JORDAN(23, "وزارة الأوقاف - الأردن", 18.0, 18.0, null),
    MOROCCO(21, "وزارة الأوقاف - المغرب", 19.0, 17.0, null),
    ALGERIA(19, "وزارة الشؤون الدينية - الجزائر", 18.0, 17.0, null),
    TUNISIA(18, "الجمهورية التونسية", 18.0, 18.0, null),
    TURKEY(13, "رئاسة الشؤون الدينية - تركيا", 18.0, 17.0, null),
    SINGAPORE(11, "سنغافورة وماليزيا (JAKIM)", 20.0, 18.0, null),
    ISNA(2, "الجمعية الإسلامية لأمريكا الشمالية", 15.0, 15.0, null),
    KARACHI(1, "جامعة العلوم الإسلامية بكراتشي", 18.0, 18.0, null);

    companion object {
        fun fromId(id: Int): CalculationMethod =
            entries.firstOrNull { it.id == id } ?: UMM_AL_QURA
    }
}

enum class AsrJuristicMethod(
    val id: Int,
    val arabicName: String,
    val shadowFactor: Int
) {
    SHAFI(0, "الجمهور (الشافعي والمالكي والحنبلي)", 1),
    HANAFI(1, "المذهب الحنفي", 2);

    companion object {
        fun fromId(id: Int): AsrJuristicMethod =
            entries.firstOrNull { it.id == id } ?: SHAFI
    }
}

enum class MushafSurfaceTheme(val arabicName: String) {
    DEFAULT("تلقائي"),
    PARCHMENT("ورقي دافئ"),
    NIGHT("ليلي مريح")
}

enum class MushafReadingMode(
    val arabicName: String,
    val shortLabel: String,
    val subtitle: String
) {
    PAGE_FLIP(
        arabicName = "تقليب الصفحات (أفقي)",
        shortLabel = "تقليب",
        subtitle = "سحب جانبي صفحة بصفحة كالمصحف الورقي"
    ),
    VERTICAL_FEED(
        arabicName = "التمرير المتصل (كالفيسبوك)",
        shortLabel = "متصل",
        subtitle = "تمرير عمودي متواصل لأسفل بسلاسة بين الصفحات"
    );

    companion object {
        fun fromName(name: String?): MushafReadingMode =
            entries.firstOrNull { it.name == name } ?: PAGE_FLIP
    }
}

enum class QuranReciter(
    val arabicName: String,
    val islamicId: String,
    val mp3QuranUrlFormat: String,
    val everyAyahFolder: String
) {
    ALAFASY(
        arabicName = "مشاري راشد العفاسي",
        islamicId = "ar.alafasy",
        mp3QuranUrlFormat = "https://server8.mp3quran.net/afs/%03d.mp3",
        everyAyahFolder = "Alafasy_128kbps"
    ),
    ABDUL_BASIT(
        arabicName = "عبد الباسط عبد الصمد",
        islamicId = "ar.abdulbasitmurattal",
        mp3QuranUrlFormat = "https://server7.mp3quran.net/basit/%03d.mp3",
        everyAyahFolder = "Abdul_Basit_Murattal_64kbps"
    ),
    AL_HUSARY(
        arabicName = "محمود خليل الحصري",
        islamicId = "ar.husary",
        mp3QuranUrlFormat = "https://server13.mp3quran.net/husr/%03d.mp3",
        everyAyahFolder = "Husary_64kbps"
    ),
    AL_MINSHAWI(
        arabicName = "محمد صديق المنشاوي",
        islamicId = "ar.minshawi",
        mp3QuranUrlFormat = "https://server10.mp3quran.net/minsh/%03d.mp3",
        everyAyahFolder = "Minshawy_Murattal_128kbps"
    ),
    MAHER_AL_MUAIQLY(
        arabicName = "ماهر المعيقلي",
        islamicId = "ar.mahermuaiqly",
        mp3QuranUrlFormat = "https://server12.mp3quran.net/maher/%03d.mp3",
        everyAyahFolder = "MaherAlMuaiqly128kbps"
    ),
    AS_SUDAIS(
        arabicName = "عبد الرحمن السديس",
        islamicId = "ar.abdurrahmaansudais",
        mp3QuranUrlFormat = "https://server11.mp3quran.net/sds/%03d.mp3",
        everyAyahFolder = "Abdurrahmaan_As-Sudais_64kbps"
    ),
    ASH_SHURAIM(
        arabicName = "سعود الشريم",
        islamicId = "ar.saoodshuraym",
        mp3QuranUrlFormat = "https://server7.mp3quran.net/shur/%03d.mp3",
        everyAyahFolder = "Shuraym_64kbps"
    ),
    SAAD_AL_GHAMDI(
        arabicName = "سعد الغامدي",
        islamicId = "ar.saadalghamdi",
        mp3QuranUrlFormat = "https://server7.mp3quran.net/s_gmd/%03d.mp3",
        everyAyahFolder = "Ghamadi_40kbps"
    ),
    AL_AJMY(
        arabicName = "أحمد بن علي العجمي",
        islamicId = "ar.ahmedajamy",
        mp3QuranUrlFormat = "https://server10.mp3quran.net/ajm/%03d.mp3",
        everyAyahFolder = "ahmed_ibn_ali_al_ajamy_128kbps"
    ),
    YASSER_AL_DOSARI(
        arabicName = "ياسر الدوسري",
        islamicId = "ar.yasseraldossari",
        mp3QuranUrlFormat = "https://server11.mp3quran.net/yasser/%03d.mp3",
        everyAyahFolder = "Dussary_128kbps"
    );

    fun surahPrimaryUrl(surahNumber: Int): String =
        String.format(java.util.Locale.US, mp3QuranUrlFormat, surahNumber)

    fun surahMirrorUrl(surahNumber: Int): String =
        "https://cdn.islamic.network/quran/audio-surah/128/$islamicId/$surahNumber.mp3"

    fun ayahPrimaryUrl(surahNumber: Int, ayahInSurah: Int): String =
        String.format(
            java.util.Locale.US,
            "https://everyayah.com/data/%s/%03d%03d.mp3",
            everyAyahFolder,
            surahNumber,
            ayahInSurah
        )

    fun ayahAudioUrl(globalAyahNumber: Int): String =
        "https://cdn.islamic.network/quran/audio/128/$islamicId/$globalAyahNumber.mp3"

    companion object {
        fun fromName(name: String?): QuranReciter =
            entries.firstOrNull { it.name == name } ?: ALAFASY
    }
}

enum class QuranRepeatMode(val arabicLabel: String) {
    AUTO_NEXT("تشغيل متتالي"),
    REPEAT_SURAH("تكرار السورة"),
    NONE("إيقاف بعد السورة");

    fun next(): QuranRepeatMode = when (this) {
        AUTO_NEXT -> REPEAT_SURAH
        REPEAT_SURAH -> NONE
        NONE -> AUTO_NEXT
    }
}

enum class QuranSleepTimerOption(val arabicLabel: String, val minutes: Int) {
    OFF("إيقاف المؤقت", 0),
    MIN_15("١٥ دقيقة", 15),
    MIN_30("٣٠ دقيقة", 30),
    MIN_45("٤٥ دقيقة", 45),
    MIN_60("٦٠ دقيقة", 60),
    MIN_90("٩٠ دقيقة", 90),
    END_OF_SURAH("نهاية السورة", -1)
}

enum class ThemeCategory(val arabicName: String) {
    DARK_LUXURY("داكن فاخر"),
    MODERN_SLEEK("مودرن عصري"),
    LIGHT_DAYLIGHT("فاتح نهاري")
}

enum class AppThemePalette(
    val arabicName: String,
    val backgroundHex: Long,
    val surfaceHex: Long,
    val surfaceVariantHex: Long,
    val primaryHex: Long,
    val accentHex: Long,
    val activeCardStartHex: Long,
    val activeCardEndHex: Long,
    val isLight: Boolean = false,
    val category: ThemeCategory = ThemeCategory.DARK_LUXURY
) {
    ROYAL_TWILIGHT(
        arabicName = "ليلة المسجد الملكية",
        backgroundHex = 0xFF13102B,
        surfaceHex = 0xFF1F1A42,
        surfaceVariantHex = 0xFF2B2459,
        primaryHex = 0xFFE8B954,
        accentHex = 0xFFF5CE75,
        activeCardStartHex = 0xFF8A4E4B,
        activeCardEndHex = 0xFF5D3546,
        category = ThemeCategory.DARK_LUXURY
    ),
    NOOR_OBSIDIAN(
        arabicName = "أوبسيديان مودرن",
        backgroundHex = 0xFF090B10,
        surfaceHex = 0xFF131722,
        surfaceVariantHex = 0xFF1E2434,
        primaryHex = 0xFFF3C669,
        accentHex = 0xFF38BDF8,
        activeCardStartHex = 0xFF2A324B,
        activeCardEndHex = 0xFF171C2B,
        category = ThemeCategory.MODERN_SLEEK
    ),
    SAPPHIRE_NIGHT(
        arabicName = "ياقوت الليل",
        backgroundHex = 0xFF0A1429,
        surfaceHex = 0xFF132242,
        surfaceVariantHex = 0xFF1C3059,
        primaryHex = 0xFFE6BA58,
        accentHex = 0xFF63B3ED,
        activeCardStartHex = 0xFF28527A,
        activeCardEndHex = 0xFF1A365D,
        category = ThemeCategory.DARK_LUXURY
    ),
    MASJID_EMERALD(
        arabicName = "زمرد الحرم",
        backgroundHex = 0xFF07221B,
        surfaceHex = 0xFF0D352A,
        surfaceVariantHex = 0xFF154738,
        primaryHex = 0xFFE8BD5E,
        accentHex = 0xFFF5CE75,
        activeCardStartHex = 0xFF3E4A24,
        activeCardEndHex = 0xFF233B27,
        category = ThemeCategory.DARK_LUXURY
    ),
    MAKKAH_KISWAH(
        arabicName = "كسوة الكعبة",
        backgroundHex = 0xFF0A0908,
        surfaceHex = 0xFF171411,
        surfaceVariantHex = 0xFF262018,
        primaryHex = 0xFFF5C85B,
        accentHex = 0xFFFFDF8A,
        activeCardStartHex = 0xFF5C4318,
        activeCardEndHex = 0xFF33240C,
        category = ThemeCategory.DARK_LUXURY
    ),
    CYBER_TEAL(
        arabicName = "تييل نيون مودرن",
        backgroundHex = 0xFF07131A,
        surfaceHex = 0xFF0E222E,
        surfaceVariantHex = 0xFF163445,
        primaryHex = 0xFF2DD4BF,
        accentHex = 0xFF5EEAD4,
        activeCardStartHex = 0xFF115E59,
        activeCardEndHex = 0xFF0B3B39,
        category = ThemeCategory.MODERN_SLEEK
    ),
    CARBON_EMERALD(
        arabicName = "كربون زمردي",
        backgroundHex = 0xFF0D1113,
        surfaceHex = 0xFF161D20,
        surfaceVariantHex = 0xFF212B30,
        primaryHex = 0xFF34D399,
        accentHex = 0xFF6EE7B7,
        activeCardStartHex = 0xFF185A46,
        activeCardEndHex = 0xFF0F3B2E,
        category = ThemeCategory.MODERN_SLEEK
    ),
    NILE_AZURE(
        arabicName = "أزرق النيل",
        backgroundHex = 0xFF071526,
        surfaceHex = 0xFF0F243D,
        surfaceVariantHex = 0xFF183659,
        primaryHex = 0xFF38BDF8,
        accentHex = 0xFFFBBF24,
        activeCardStartHex = 0xFF1D4ED8,
        activeCardEndHex = 0xFF1E3A8A,
        category = ThemeCategory.MODERN_SLEEK
    ),
    AL_AQSA_DOME(
        arabicName = "قبة الصخرة",
        backgroundHex = 0xFF0A192E,
        surfaceHex = 0xFF132A4A,
        surfaceVariantHex = 0xFF1D3E6B,
        primaryHex = 0xFFF4C44E,
        accentHex = 0xFF60A5FA,
        activeCardStartHex = 0xFF29568F,
        activeCardEndHex = 0xFF17365E,
        category = ThemeCategory.DARK_LUXURY
    ),
    MADINAH_OLIVE(
        arabicName = "زيتون المدينة",
        backgroundHex = 0xFF101912,
        surfaceHex = 0xFF1B291E,
        surfaceVariantHex = 0xFF273B2B,
        primaryHex = 0xFFD9C077,
        accentHex = 0xFF84CC16,
        activeCardStartHex = 0xFF3A5A32,
        activeCardEndHex = 0xFF23381E,
        category = ThemeCategory.DARK_LUXURY
    ),
    ANDALUSIAN_PLUM(
        arabicName = "أرجواني أندلسي",
        backgroundHex = 0xFF1D0E2B,
        surfaceHex = 0xFF2D1942,
        surfaceVariantHex = 0xFF3E2459,
        primaryHex = 0xFFF0B87A,
        accentHex = 0xFFD98CE0,
        activeCardStartHex = 0xFF7B3B63,
        activeCardEndHex = 0xFF542446,
        category = ThemeCategory.DARK_LUXURY
    ),
    MIDNIGHT_ROSE(
        arabicName = "ورد الليل العصري",
        backgroundHex = 0xFF180E18,
        surfaceHex = 0xFF271728,
        surfaceVariantHex = 0xFF39213B,
        primaryHex = 0xFFFB7185,
        accentHex = 0xFFFDA4AF,
        activeCardStartHex = 0xFF88294B,
        activeCardEndHex = 0xFF591930,
        category = ThemeCategory.MODERN_SLEEK
    ),
    LAVENDER_MIST(
        arabicName = "خزامى هادئة",
        backgroundHex = 0xFF131126,
        surfaceHex = 0xFF1F1C3B,
        surfaceVariantHex = 0xFF2D2954,
        primaryHex = 0xFFC084FC,
        accentHex = 0xFFE9D5FF,
        activeCardStartHex = 0xFF5B3B8C,
        activeCardEndHex = 0xFF3C2561,
        category = ThemeCategory.MODERN_SLEEK
    ),
    AMBER_SUNSET(
        arabicName = "عنبر الغروب",
        backgroundHex = 0xFF1F120B,
        surfaceHex = 0xFF311E14,
        surfaceVariantHex = 0xFF452B1D,
        primaryHex = 0xFFF4BD58,
        accentHex = 0xFFE88D5A,
        activeCardStartHex = 0xFF8B4B24,
        activeCardEndHex = 0xFF5F3017,
        category = ThemeCategory.DARK_LUXURY
    ),
    QURTUBA_COPPER(
        arabicName = "نحاس قرطبة",
        backgroundHex = 0xFF1C130F,
        surfaceHex = 0xFF2B1E18,
        surfaceVariantHex = 0xFF3D2B22,
        primaryHex = 0xFFE69D6B,
        accentHex = 0xFFF5C79B,
        activeCardStartHex = 0xFF7D482C,
        activeCardEndHex = 0xFF522D1A,
        category = ThemeCategory.DARK_LUXURY
    ),
    DESERT_SAFFRON(
        arabicName = "زعفران الصحراء",
        backgroundHex = 0xFF1F160A,
        surfaceHex = 0xFF302312,
        surfaceVariantHex = 0xFF44321B,
        primaryHex = 0xFFFBBF24,
        accentHex = 0xFFFDE68A,
        activeCardStartHex = 0xFF855A18,
        activeCardEndHex = 0xFF593B0E,
        category = ThemeCategory.DARK_LUXURY
    ),
    DAMASCUS_TURQUOISE(
        arabicName = "فيروز دمشقي",
        backgroundHex = 0xFF082026,
        surfaceHex = 0xFF10313A,
        surfaceVariantHex = 0xFF184450,
        primaryHex = 0xFFE8C472,
        accentHex = 0xFF4AD0D0,
        activeCardStartHex = 0xFF196470,
        activeCardEndHex = 0xFF10454E,
        category = ThemeCategory.MODERN_SLEEK
    ),
    GRANADA_RUBY(
        arabicName = "عقيق غرناطة",
        backgroundHex = 0xFF230C14,
        surfaceHex = 0xFF361521,
        surfaceVariantHex = 0xFF4A1F2F,
        primaryHex = 0xFFEBC06E,
        accentHex = 0xFFF07B93,
        activeCardStartHex = 0xFF8C2D45,
        activeCardEndHex = 0xFF5E1B2D,
        category = ThemeCategory.DARK_LUXURY
    ),
    CELESTIAL_SLATE(
        arabicName = "فلكي رمادي",
        backgroundHex = 0xFF11161F,
        surfaceHex = 0xFF1C2331,
        surfaceVariantHex = 0xFF283245,
        primaryHex = 0xFFE3C076,
        accentHex = 0xFF8AA8D6,
        activeCardStartHex = 0xFF384B6E,
        activeCardEndHex = 0xFF26334D,
        category = ThemeCategory.MODERN_SLEEK
    ),
    MADINAH_DAWN(
        arabicName = "فجر المدينة (فاتح)",
        backgroundHex = 0xFFF8F4EC,
        surfaceHex = 0xFFFFFDF9,
        surfaceVariantHex = 0xFFECE5D8,
        primaryHex = 0xFF241D52,
        accentHex = 0xFFC5902D,
        activeCardStartHex = 0xFF2B225E,
        activeCardEndHex = 0xFF1B153E,
        isLight = true,
        category = ThemeCategory.LIGHT_DAYLIGHT
    ),
    MARBLE_PEARL(
        arabicName = "لؤلؤة الرخام (فاتح)",
        backgroundHex = 0xFFF3F7F6,
        surfaceHex = 0xFFFFFFFF,
        surfaceVariantHex = 0xFFE2ECEA,
        primaryHex = 0xFF0B4D42,
        accentHex = 0xFFC59234,
        activeCardStartHex = 0xFF0E5A4D,
        activeCardEndHex = 0xFF083A31,
        isLight = true,
        category = ThemeCategory.LIGHT_DAYLIGHT
    ),
    SILK_SAND(
        arabicName = "رمال الحرير (فاتح)",
        backgroundHex = 0xFFFBF6EE,
        surfaceHex = 0xFFFFFCF7,
        surfaceVariantHex = 0xFFF0E4D2,
        primaryHex = 0xFF7C4D1E,
        accentHex = 0xFFB7791F,
        activeCardStartHex = 0xFF8C5824,
        activeCardEndHex = 0xFF5E3A16,
        isLight = true,
        category = ThemeCategory.LIGHT_DAYLIGHT
    ),
    SKY_DAYLIGHT(
        arabicName = "سماء الضحى (فاتح)",
        backgroundHex = 0xFFF0F6FC,
        surfaceHex = 0xFFFFFFFF,
        surfaceVariantHex = 0xFFDFECFA,
        primaryHex = 0xFF0F4C81,
        accentHex = 0xFF1D6FA5,
        activeCardStartHex = 0xFF125B9A,
        activeCardEndHex = 0xFF0B3C66,
        isLight = true,
        category = ThemeCategory.LIGHT_DAYLIGHT
    ),
    ROSE_ALABASTER(
        arabicName = "مرمر وردي (فاتح)",
        backgroundHex = 0xFFFCF4F6,
        surfaceHex = 0xFFFFFFFF,
        surfaceVariantHex = 0xFFF4E1E6,
        primaryHex = 0xFF7D2440,
        accentHex = 0xFFB85D78,
        activeCardStartHex = 0xFF8E2B4B,
        activeCardEndHex = 0xFF611A31,
        isLight = true,
        category = ThemeCategory.LIGHT_DAYLIGHT
    );

    companion object {
        fun fromName(name: String?): AppThemePalette =
            entries.firstOrNull { it.name == name } ?: ROYAL_TWILIGHT
    }
}

data class ThemePresetCombo(
    val id: String,
    val title: String,
    val subtitle: String,
    val palette: AppThemePalette,
    val background: AppBackgroundStyle,
    val accent: AccentColorOption
)

object CuratedThemePresets {
    val combos = listOf(
        ThemePresetCombo(
            id = "royal_sky",
            title = "السماء الملكية",
            subtitle = "ليلة ملكية + سماء حية",
            palette = AppThemePalette.ROYAL_TWILIGHT,
            background = AppBackgroundStyle.REALISTIC_LIVING_SKY,
            accent = AccentColorOption.ROYAL_GOLD
        ),
        ThemePresetCombo(
            id = "modern_obsidian",
            title = "أوبسيديان مودرن",
            subtitle = "داكن فائق الأناقة + أضواء حديثة",
            palette = AppThemePalette.NOOR_OBSIDIAN,
            background = AppBackgroundStyle.GLASS_AURORA_MESH,
            accent = AccentColorOption.ROYAL_GOLD
        ),
        ThemePresetCombo(
            id = "haram_emerald",
            title = "نسيم الحرم الزمردي",
            subtitle = "زمردي روحاني + زخرفة إسلامية ذهبية",
            palette = AppThemePalette.MASJID_EMERALD,
            background = AppBackgroundStyle.EMERALD_SANCTUARY,
            accent = AccentColorOption.ROYAL_GOLD
        ),
        ThemePresetCombo(
            id = "cyber_zen",
            title = "مودرن فيروزي",
            subtitle = "تييل عصري + موج حريري",
            palette = AppThemePalette.CYBER_TEAL,
            background = AppBackgroundStyle.MINIMAL_ZEN_SILK,
            accent = AccentColorOption.TURQUOISE
        ),
        ThemePresetCombo(
            id = "kiswah_gold",
            title = "كسوة الكعبة",
            subtitle = "أسود مخملي + فوانيس ذهبية",
            palette = AppThemePalette.MAKKAH_KISWAH,
            background = AppBackgroundStyle.FLOATING_LANTERNS,
            accent = AccentColorOption.AMBER
        ),
        ThemePresetCombo(
            id = "daylight_marble",
            title = "صباح الرخام",
            subtitle = "مظهر نهاري ناصع + إشراقة النور",
            palette = AppThemePalette.SKY_DAYLIGHT,
            background = AppBackgroundStyle.DAYLIGHT_SUNBEAMS,
            accent = AccentColorOption.SAPPHIRE
        )
    )
}

enum class AccentColorOption(
    val arabicName: String,
    val colorHex: Long?
) {
    PALETTE_DEFAULT("تلقائي", null),
    ROYAL_GOLD("ذهبي ملكي", 0xFFE8B954),
    AMBER("كهرمان دافئ", 0xFFF59E0B),
    COPPER_ROSE("نحاسي وردي", 0xFFD9776C),
    TURQUOISE("فيروزي", 0xFF2DD4BF),
    EMERALD("زمردي", 0xFF34D399),
    SAPPHIRE("ياقوتي", 0xFF60A5FA),
    AMETHYST("أرجواني", 0xFFC084FC),
    CRIMSON("عقيقي", 0xFFF43F5E),
    CORAL("مرجاني", 0xFFFB7185),
    OLIVE("زيتوني", 0xFFA3E635),
    PEARL("فضي لؤلؤي", 0xFFE2E8F0);

    companion object {
        fun fromName(name: String?): AccentColorOption =
            entries.firstOrNull { it.name == name } ?: PALETTE_DEFAULT
    }
}

enum class WidgetThemeStyle(val arabicName: String, val previewColorHex: Long) {
    ROYAL_INDIGO("نيلي ملكي", 0xFF1F1A42),
    EMERALD("زمردي", 0xFF0B463F),
    SAPPHIRE("ياقوتي", 0xFF132242),
    PLUM("أرجواني", 0xFF2D1942),
    BRONZE("عنبر برونزي", 0xFF311E14),
    TURQUOISE("فيروزي", 0xFF10313A),
    PARCHMENT("ورقي ذهبي", 0xFFFAF4E6),
    MIDNIGHT("ليلي داكن", 0xFF0B1218)
}

enum class WidgetClockShape(val arabicName: String) {
    DIGITAL_CLASSIC("ساعة رقمية"),
    ANALOG_CLASSIC("ساعة عقارب"),
    ARCH_DIGITAL("ساعة محراب مقوّسة"),
    CIRCULAR_DIAL("ساعة دائرية"),
    OCTAGON_STAR("نجمة ثمانية"),
    SPLIT_CARD("لوحات مقسومة"),
    NEON_RING("حلقة مضيئة"),
    MINIMAL_BOLD("عصرية بارزة");

    companion object {
        fun fromName(name: String?): WidgetClockShape =
            entries.firstOrNull { it.name == name } ?: DIGITAL_CLASSIC
    }
}

enum class WidgetClockSize(val arabicName: String, val spValue: Float) {
    COMPACT("متوسط", 26f),
    LARGE("كبير", 32f),
    EXTRA_LARGE("بارز", 38f)
}

enum class AppBackgroundStyle(
    val arabicName: String,
    val primaryPreviewHex: Long,
    val secondaryPreviewHex: Long
) {
    REALISTIC_LIVING_SKY("السماء الحية (شمس وقمر)", 0xFF1A4B7C, 0xFFF7C95E),
    GLASS_AURORA_MESH("أضواء زجاجية حديثة", 0xFF101D36, 0xFF38BDF8),
    MINIMAL_ZEN_SILK("موج حريري هادئ", 0xFF0D252C, 0xFF2DD4BF),
    FLOATING_LANTERNS("فوانيس روحانية", 0xFF19120B, 0xFFF5C85B),
    DAYLIGHT_SUNBEAMS("إشراقة النور (نهاري)", 0xFF1C5B8F, 0xFFFDE68A),
    TWILIGHT_MOSQUE("شفق المسجد والنجوم", 0xFF1F1A42, 0xFFE8B954),
    CELESTIAL_AURORA("شفق سماوي متحرك", 0xFF0E294B, 0xFF4BC4B2),
    KAABA_GOLDEN_RAYS("أنوار ذهبية مشرقة", 0xFF23170A, 0xFFF5CE75),
    DESERT_DUNES_MOON("كثبان وهلال الليل", 0xFF281A38, 0xFFE88D5A),
    ISLAMIC_GEOMETRY_FLOW("زخرفة هندسية حية", 0xFF132C28, 0xFF4AD0D0),
    DAWN_CLOUDS("سحب الفجر الهادئة", 0xFF1D2847, 0xFFF0B87A),
    RAINY_BLESSING("غيث الرحمة والسكينة", 0xFF0D1E2E, 0xFF63B3ED),
    SEA_REFLECTION_NIGHT("أمواج الليل المقمرة", 0xFF091B33, 0xFFE3C076),
    MEDINA_GREEN_DOME("نسيم القبة الخضراء", 0xFF08261E, 0xFF34D399),
    EMERALD_SANCTUARY("زمردي الحرم الفاخر", 0xFF092A21, 0xFFE8BD5E),
    ROYAL_CONSTELLATION("أبراج الفلك الملكية", 0xFF151230, 0xFFC084FC);

    companion object {
        fun fromName(name: String?): AppBackgroundStyle =
            entries.firstOrNull { it.name == name } ?: REALISTIC_LIVING_SKY
    }
}

enum class ClockFontStyle(
    val arabicName: String,
    val subtitle: String,
    val sampleText: String
) {
    ORBITRON_DIGITAL("رقمي عصري", "Orbitron", "12:45"),
    JETBRAINS_TECH("تقني هندسي", "JetBrains", "12:45"),
    SPACE_GEOMETRIC("هندسي أنيق", "Space", "12:45"),
    CINZEL_ROYAL("ملكي كلاسيكي", "Cinzel", "12:45"),
    CAIRO_MODERN("القاهرة الحديث", "Cairo", "١٢:٤٥"),
    AMIRI_CLASSIC("الأميري التراثي", "Amiri", "١٢:٤٥"),
    NASKH_ISLAMIC("النسخ الإسلامي", "Naskh", "١٢:٤٥"),
    REEM_KUFI_ISLAMIC("الكوفي المودرن", "Reem Kufi", "١٢:٤٥"),
    TAJAWAL_CLEAN("تجوال الصافي", "Tajawal", "١٢:٤٥"),
    AUDIOWIDE_FUTURISTIC("أوديو مستقبلية", "Audiowide", "12:45"),
    RAJDHANI_CHRONO("راجدهاني الدقيق", "Rajdhani", "12:45"),
    BEBAS_DISPLAY("بيباس البارز", "Bebas Neue", "12:45"),
    CHAKRA_SEGMENT("شاكرا الرقمي", "Chakra", "12:45");

    companion object {
        fun fromName(name: String?): ClockFontStyle =
            entries.firstOrNull { it.name == name } ?: ORBITRON_DIGITAL
    }
}

enum class HomeClockStyle(
    val arabicName: String,
    val subtitle: String
) {
    ROYAL_MANDALA_DIAL(
        arabicName = "الدائرة الملكية المزخرفة",
        subtitle = "حلقة ذهبية مضيئة وزخرفة إسلامية مع الساعة والعد التنازلي"
    ),
    ANALOG_LUXURY_WATCH(
        arabicName = "ساعة العقارب الفاخرة",
        subtitle = "عقارب حقيقية متحركة للساعات والدقائق والثواني بدقة"
    ),
    MIHRAB_ARCH_SANCTUARY(
        arabicName = "ساعة المحراب الأندلسي",
        subtitle = "إطار محراب مقوّس مضيء يجمع الوقت الحالي وموعد الأذان"
    ),
    NEON_DIGITAL_CHRONO(
        arabicName = "الساعة الرقمية المضيئة",
        subtitle = "أرقام كبيرة بارزة بإطار مضيء وعرض فوري للثواني"
    ),
    SPLIT_FLAP_RETRO(
        arabicName = "لوحات الساعة الكلاسيكية",
        subtitle = "بطاقات رقمية منفصلة للساعات والدقائق والثواني بأسلوب فخم"
    ),
    SOLAR_HORIZON_ARC(
        arabicName = "ساعة مسار الشمس والقمر",
        subtitle = "قوس أفق يوضح موقع الشمس أو القمر خلال اليوم حتى الأذان"
    ),
    OCTAGONAL_KHATAM_STAR(
        arabicName = "ساعة النجمة الثمانية",
        subtitle = "إطار نجمة ربع الحزب الهندسية بتفاصيل ذهبية متوهجة"
    ),
    DUAL_RADIAL_GAUGE(
        arabicName = "الميقات الدائري المزدوج",
        subtitle = "حلقتان متداخلتان لمتابعة مرور الثواني وتقدّم وقت الصلاة"
    ),
    CALLIGRAPHY_MEDALLION(
        arabicName = "الرصيعة الذهبية التراثية",
        subtitle = "ميدالية زخرفية مذهّبة بخط تراثي روحاني أنيق"
    ),
    MINIMAL_EDGE_TYPOGRAPHY(
        arabicName = "الساعة العصرية الصافية",
        subtitle = "تصميم واسع ونظيف يركّز على وضوح الوقت والعد التنازلي"
    );

    companion object {
        fun fromName(name: String?): HomeClockStyle =
            entries.firstOrNull { it.name == name } ?: ROYAL_MANDALA_DIAL
    }
}

enum class HomeScreenLayoutStyle(
    val arabicName: String,
    val subtitle: String
) {
    ROYAL_DIAL(
        arabicName = "الشكل الملكي (الدائرة)",
        subtitle = "الدائرة المضيئة والعد التنازلي مع قائمة المواقيت المتدرجة"
    ),
    COMPACT_GRID(
        arabicName = "الشبكة العصرية المضغوطة",
        subtitle = "عرض كل الصلوات الست في بطاقات متجاورة بصفحة واحدة"
    ),
    TIMELINE_CARDS(
        arabicName = "التفصيلي الواضح (خط كبير)",
        subtitle = "خطوط كبيرة واضحة ومسار اليوم مع بطاقات بارزة وسهلة القراءة"
    ),
    MINIMAL_ZEN(
        arabicName = "الشكل الهادئ البسيط",
        subtitle = "تركيز نقي على الصلاة القادمة والمصحف والقبلة دون ازدحام"
    );

    companion object {
        fun fromName(name: String?): HomeScreenLayoutStyle =
            entries.firstOrNull { it.name == name } ?: ROYAL_DIAL
    }
}

enum class SkyPhase(
    val arabicLabel: String,
    val isDaylight: Boolean
) {
    DAWN("الفجر والشروق", isDaylight = false),
    MORNING("الصباح والضحى", isDaylight = true),
    DHUHR("الظهر والشمس ساطعة", isDaylight = true),
    ASR("العصر والأصيل", isDaylight = true),
    MAGHRIB("المغرب والغروب", isDaylight = false),
    NIGHT("الليل والقمر", isDaylight = false)
}

object SkyTimeResolver {
    fun resolvePhase(hourFloat: Float): SkyPhase {
        val h = ((hourFloat % 24f) + 24f) % 24f
        return when {
            h in 4.5f..6.49f -> SkyPhase.DAWN
            h in 6.5f..11.49f -> SkyPhase.MORNING
            h in 11.5f..15.24f -> SkyPhase.DHUHR
            h in 15.25f..17.49f -> SkyPhase.ASR
            h in 17.5f..18.99f -> SkyPhase.MAGHRIB
            else -> SkyPhase.NIGHT
        }
    }

    /** Normalized [0f..1f] progress along the daytime sun arc (sunrise 5:30 -> sunset 18:30). */
    fun sunArcProgress(hourFloat: Float): Float {
        val h = ((hourFloat % 24f) + 24f) % 24f
        return ((h - 5.2f) / 13.5f).coerceIn(0f, 1f)
    }

    /** Normalized [0f..1f] progress along the night moon arc (sunset 18:00 -> dawn 05:30). */
    fun moonArcProgress(hourFloat: Float): Float {
        val h = ((hourFloat % 24f) + 24f) % 24f
        val shifted = if (h >= 18f) h - 18f else h + 6f
        return (shifted / 11.5f).coerceIn(0f, 1f)
    }
}

enum class WeatherSourceType(val badgeText: String) {
    LIVE_ONLINE("محدّث عبر الأرصاد"),
    CACHED_OFFLINE("محفوظ للعمل بدون نت"),
    OFFLINE_CLIMATE_ESTIMATE("تقدير مناخي محلي (بدون نت)")
}

data class WeatherInfo(
    val cityName: String,
    val temperatureC: Int,
    val feelsLikeC: Int,
    val highC: Int,
    val lowC: Int,
    val humidityPercent: Int,
    val windSpeedKmh: Int,
    val conditionArabic: String,
    val weatherCode: Int,
    val isDay: Boolean,
    val sourceType: WeatherSourceType,
    val updatedAtMillis: Long
)

data class CityOption(
    val nameAr: String,
    val countryAr: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
)

enum class PrayerAlertMode(
    val arabicName: String,
    val shortLabel: String
) {
    FULL_ADHAN("أذان كامل وصوت مسموع", "أذان كامل"),
    NOTIFICATION_ONLY("إشعار وتنبيه صوتي", "تنبيه صوتي"),
    SILENT("كتم التنبيه", "صامت");

    companion object {
        fun fromName(name: String?): PrayerAlertMode =
            entries.firstOrNull { it.name == name } ?: FULL_ADHAN
    }
}

data class PrayerAlertConfig(
    val enabled: Boolean = true,
    val alertMode: PrayerAlertMode = PrayerAlertMode.FULL_ADHAN,
    val preAdhanMinutesOverride: Int? = null
) {
    fun effectivePreAdhanMinutes(defaultMinutes: Int): Int =
        if (!enabled || alertMode == PrayerAlertMode.SILENT) {
            0
        } else {
            (preAdhanMinutesOverride ?: defaultMinutes).coerceIn(0, 60)
        }

    fun isPrayerAlarmActive(): Boolean = enabled && alertMode != PrayerAlertMode.SILENT

    fun encode(): String = "${enabled}|${alertMode.name}|${preAdhanMinutesOverride ?: -1}"

    companion object {
        fun decode(raw: String?): PrayerAlertConfig {
            if (raw.isNullOrBlank()) return PrayerAlertConfig()
            val parts = raw.split("|")
            val enabled = parts.getOrNull(0)?.toBooleanStrictOrNull() ?: true
            val mode = PrayerAlertMode.fromName(parts.getOrNull(1))
            val preRaw = parts.getOrNull(2)?.toIntOrNull() ?: -1
            return PrayerAlertConfig(
                enabled = enabled,
                alertMode = mode,
                preAdhanMinutesOverride = if (preRaw >= 0) preRaw else null
            )
        }
    }
}

enum class AdhanVoice(
    val arabicName: String,
    val muezzinName: String,
    val description: String,
    val primaryUrl: String,
    val mirrorUrl: String,
    val fajrUrl: String,
    @RawRes val bundledRawResId: Int,
    val isBundledOfflineOnly: Boolean = false,
    val usesPhoneAlarmRingtone: Boolean = false
) {
    CUSTOM_CAIRO_ADHAN(
        arabicName = "الأذان الكلاسيكي الخاشع (الصوت المضاف ١)",
        muezzinName = "تسجيل أذان مدمج أصيل • يعمل دائماً بدون نت",
        description = "الصوت المضاف للأذان بنبرة كلاسيكية روحانية عبر قناة منبه الهاتف",
        primaryUrl = "",
        mirrorUrl = "",
        fajrUrl = "",
        bundledRawResId = R.raw.adhan_custom_cairo,
        isBundledOfflineOnly = true
    ),
    CUSTOM_HARAM_ADHAN(
        arabicName = "أذان الحرم المهيب (الصوت المضاف ٢)",
        muezzinName = "تسجيل أذان مدمج نقي • يعمل دائماً بدون نت",
        description = "الصوت المضاف للأذان بنبرة مهيبة وصافية عبر قناة منبه الهاتف",
        primaryUrl = "",
        mirrorUrl = "",
        fajrUrl = "",
        bundledRawResId = R.raw.adhan_custom_haram,
        isBundledOfflineOnly = true
    ),
    MAKKAH_HARAM(
        arabicName = "أذان المسجد الحرام",
        muezzinName = "مكة المكرمة • الحرم المكي",
        description = "الأذان المكي الكامل الأصيل بصوت الحرم المكي الشريف",
        primaryUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Makkah.mp3",
        mirrorUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Ibrahim%20Al-Arkani.mp3",
        fajrUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Al-fajer%20-%20Malek%20chebae.mp3",
        bundledRawResId = R.raw.adhan_makkah_full
    ),
    MADINAH_HARAM_CLASSIC(
        arabicName = "أذان المسجد النبوي الشريف",
        muezzinName = "المدينة المنورة • الحرم النبوي",
        description = "أذان الحرم النبوي الشريف بنبرة خاشعة مهيبة",
        primaryUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Madina.mp3",
        mirrorUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Makkah.mp3",
        fajrUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Al-fajer%20-%20Malek%20chebae.mp3",
        bundledRawResId = R.raw.adhan_makkah_full
    ),
    MADINAH_NABAWI(
        arabicName = "أذان الشيخ ناصر القطامي",
        muezzinName = "الشيخ ناصر القطامي",
        description = "أذان كامل خاشع بصوت الشيخ ناصر القطامي",
        primaryUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Nasser%20Alqatami.mp3",
        mirrorUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Hamad%20Deghreri.mp3",
        fajrUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Al-fajer%20-%20Malek%20chebae.mp3",
        bundledRawResId = R.raw.adhan_qatami_full
    ),
    MISHARY_ALAFASY(
        arabicName = "أذان مشاري راشد العفاسي",
        muezzinName = "الشيخ مشاري العفاسي",
        description = "أذان كامل عذب ومؤثر بصوت الشيخ مشاري راشد العفاسي",
        primaryUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Mishary%20Alafasi.mp3",
        mirrorUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Makkah.mp3",
        fajrUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Al-fajer%20-%20Malek%20chebae.mp3",
        bundledRawResId = R.raw.adhan_afasy_full
    ),
    FAJR_MAKKAH(
        arabicName = "أذان الفجر الكامل (الصلاة خير من النوم)",
        muezzinName = "الشيخ مالك شيبة",
        description = "أذان فجر كامل خاشع بصيغة (الصلاة خير من النوم)",
        primaryUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Al-fajer%20-%20Malek%20chebae.mp3",
        mirrorUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Makkah.mp3",
        fajrUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Al-fajer%20-%20Malek%20chebae.mp3",
        bundledRawResId = R.raw.adhan_fajr_full
    ),
    MISHARY_FAJR_SHORT(
        arabicName = "أذان الشيخ عبد الباسط عبد الصمد",
        muezzinName = "الشيخ عبد الباسط عبد الصمد",
        description = "الأذان الكامل الأصيل بصوت الشيخ عبد الباسط عبد الصمد رحمه الله",
        primaryUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Abed%20Albase6.mp3",
        mirrorUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Mohammad%20Ref3at.mp3",
        fajrUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Al-fajer%20-%20Malek%20chebae.mp3",
        bundledRawResId = R.raw.adhan_abdulbasit_full
    ),
    MOHAMMAD_REFAAT(
        arabicName = "أذان الشيخ محمد رفعت",
        muezzinName = "الشيخ محمد رفعت (التراث المصري)",
        description = "أذان روحاني عريق بصوت الشيخ محمد رفعت رحمه الله",
        primaryUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Mohammad%20Ref3at.mp3",
        mirrorUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Abed%20Albase6.mp3",
        fajrUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Al-fajer%20-%20Malek%20chebae.mp3",
        bundledRawResId = R.raw.adhan_abdulbasit_full
    ),
    HAMAD_DEGHRERI(
        arabicName = "أذان الشيخ حمد الدغريري",
        muezzinName = "الشيخ حمد الدغريري",
        description = "أذان عذب بصوت واضح ورخيم عبر قناة منبه الهاتف",
        primaryUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Hamad%20Deghreri.mp3",
        mirrorUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Nasser%20Alqatami.mp3",
        fajrUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Al-fajer%20-%20Malek%20chebae.mp3",
        bundledRawResId = R.raw.adhan_qatami_full
    ),
    IBRAHIM_ARKANI(
        arabicName = "أذان الشيخ إبراهيم الأركاني",
        muezzinName = "الشيخ إبراهيم الأركاني",
        description = "أذان حجازي مؤثر يجمع بين الخشوع وقوة الأداء",
        primaryUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Ibrahim%20Al-Arkani.mp3",
        mirrorUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Makkah.mp3",
        fajrUrl = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/Athan%20Al-fajer%20-%20Malek%20chebae.mp3",
        bundledRawResId = R.raw.adhan_makkah_full
    ),
    BUILTIN_CHIME_VOICE(
        arabicName = "الأذان الكامل المدمج (بدون نت)",
        muezzinName = "أذان الحرم المكي الكامل مدمج",
        description = "أذان كامل بصوت الشيخ يعمل دائماً فوراً بدون إنترنت على منبه الهاتف",
        primaryUrl = "",
        mirrorUrl = "",
        fajrUrl = "",
        bundledRawResId = R.raw.adhan_makkah_full,
        isBundledOfflineOnly = true
    ),
    MASJID_ALARM_CHIME(
        arabicName = "نغمة منبه المسجد الروحانية (بدون نت)",
        muezzinName = "نغمة منبه هادئة وعالية الوضوح",
        description = "نغمة منبه صافية مخصصة لتنبيهات الصلاة عبر قناة المنبه",
        primaryUrl = "",
        mirrorUrl = "",
        fajrUrl = "",
        bundledRawResId = R.raw.adhan_chime,
        isBundledOfflineOnly = true
    ),
    PHONE_ALARM_RINGTONE(
        arabicName = "نغمة منبه الهاتف الرسمية",
        muezzinName = "نغمة المنبه المختارة في جهازك",
        description = "يستخدم نغمة منبه الهاتف الافتراضية مباشرة على قناة المنبه",
        primaryUrl = "",
        mirrorUrl = "",
        fajrUrl = "",
        bundledRawResId = R.raw.adhan_chime,
        isBundledOfflineOnly = true,
        usesPhoneAlarmRingtone = true
    );

    fun bundledResFor(preferFajr: Boolean): Int = when {
        this == MASJID_ALARM_CHIME || this == PHONE_ALARM_RINGTONE -> R.raw.adhan_chime
        this == CUSTOM_CAIRO_ADHAN || this == CUSTOM_HARAM_ADHAN -> bundledRawResId
        preferFajr -> R.raw.adhan_fajr_full
        else -> bundledRawResId
    }

    fun streamCandidates(preferFajr: Boolean): List<String> {
        if (isBundledOfflineOnly) return emptyList()
        return buildList {
            if (preferFajr && fajrUrl.isNotBlank()) add(fajrUrl)
            if (primaryUrl.isNotBlank()) add(primaryUrl)
            if (mirrorUrl.isNotBlank()) add(mirrorUrl)
        }.distinct()
    }

    companion object {
        fun fromName(name: String?): AdhanVoice =
            entries.firstOrNull { it.name == name } ?: MAKKAH_HARAM
    }
}

enum class SalawatSpeechStyle {
    STANDARD,
    IBRAHIMIYAH,
    MUHAMMADIYAH
}

enum class DhikrVoiceProfile(
    val arabicName: String,
    val subtitle: String,
    val pitch: Float,
    val speechRate: Float,
    val preferBundledSheikh: Boolean = false,
    val playSoftChimeIntro: Boolean = false,
    val repeatWithContrastPitch: Boolean = false,
    val salawatStyle: SalawatSpeechStyle = SalawatSpeechStyle.STANDARD,
    val gainMb: Int = 1200,
    val deviceVoiceSlot: Int = 0,
    @RawRes val bundledAudioResId: Int? = null
) {
    SALAWAT_PRIMARY_RECORDING(
        arabicName = "الصوت الرئيسي (يا أخي صلِّ على النبي ﷺ)",
        subtitle = "الصوت الرئيسي المضاف للتنبيه بالصلاة على النبي ﷺ بصوت واضح ومرتفع عبر المنبه",
        pitch = 1.00f,
        speechRate = 0.95f,
        preferBundledSheikh = true,
        gainMb = 1450,
        deviceVoiceSlot = 0,
        bundledAudioResId = R.raw.dhikr_salawat_primary
    ),
    CLEAR_ALARM_LOUD(
        arabicName = "صوت المنبه المباشر المرتفع",
        subtitle = "نطق صريح ومباشر بصوت مرتفع وواضح على قناة المنبه بدون أي عدد",
        pitch = 1.00f,
        speechRate = 0.92f,
        gainMb = 1400,
        deviceVoiceSlot = 0
    ),
    DEEP_IMAM_VOICE(
        arabicName = "صوت الإمام العميق الوقور",
        subtitle = "نبرة رجولية عميقة ومتأنية بخشوع (صوت غليظ هادئ)",
        pitch = 0.68f,
        speechRate = 0.78f,
        gainMb = 1350,
        deviceVoiceSlot = 1
    ),
    BRIGHT_MORNING_VOICE(
        arabicName = "الصوت الصافي المشرق",
        subtitle = "نبرة عالية مشرقة ونشطة لوضوح تام في الصباح والعمل",
        pitch = 1.24f,
        speechRate = 1.06f,
        gainMb = 1350,
        deviceVoiceSlot = 2
    ),
    MADINAH_SERENE_TONE(
        arabicName = "نبرة الحرم الهادئة المتأنية",
        subtitle = "قراءة بطيئة خاشعة تبعث على الطمأنينة والسكينة",
        pitch = 0.80f,
        speechRate = 0.70f,
        gainMb = 1300,
        deviceVoiceSlot = 3
    ),
    SALAWAT_IBRAHIMIYAH_VOICE(
        arabicName = "صوت الصلاة الإبراهيمية الكاملة",
        subtitle = "يقرأ الصيغة الإبراهيمية كاملة بنبرة متزنة على قناة المنبه",
        pitch = 0.88f,
        speechRate = 0.85f,
        salawatStyle = SalawatSpeechStyle.IBRAHIMIYAH,
        gainMb = 1350,
        deviceVoiceSlot = 4
    ),
    SALAWAT_MUHAMMADIYAH_VOICE(
        arabicName = "صوت صلاة الكمال والبركة",
        subtitle = "يقرأ «اللهم صلِّ وسلِّم وبارك على سيدنا محمد وعلى آله وصحبه»",
        pitch = 1.12f,
        speechRate = 0.84f,
        salawatStyle = SalawatSpeechStyle.MUHAMMADIYAH,
        gainMb = 1350,
        deviceVoiceSlot = 5
    ),
    SONOROUS_DUAL_ECHO_VOICE(
        arabicName = "صوت المنشد الرخيم (ترديد مزدوج)",
        subtitle = "يقرأ الذكر بنبرة عميقة ثم يردده بنبرة أعلى للخشوع دون أي عداد",
        pitch = 0.74f,
        speechRate = 0.88f,
        repeatWithContrastPitch = true,
        gainMb = 1400,
        deviceVoiceSlot = 6
    ),
    SOFT_CHIME_PLUS_DHIKR(
        arabicName = "نغمة خشوع لطيفة + نطق الذكر",
        subtitle = "تنبيه نغمة هادئة جداً (ليست رنين هاتف) يتلوها الذكر بصوت عالٍ",
        pitch = 1.06f,
        speechRate = 0.96f,
        playSoftChimeIntro = true,
        gainMb = 1350,
        deviceVoiceSlot = 7
    ),
    SHEIKH_HISN_BUNDLED(
        arabicName = "تلاوة الشيخ المسجلة (بدون نت)",
        subtitle = "تسجيل بشري مدمج نقي خالٍ تماماً من الأرقام أو التكرار",
        pitch = 0.95f,
        speechRate = 0.90f,
        preferBundledSheikh = true,
        gainMb = 1250,
        deviceVoiceSlot = 0
    ),
    QUICK_HERALD_VOICE(
        arabicName = "صوت التنبيه الحاسم السريع",
        subtitle = "إلقاء سريع مرتفع وواضح جداً للتنبيه أثناء القيادة أو العمل",
        pitch = 1.18f,
        speechRate = 1.14f,
        gainMb = 1450,
        deviceVoiceSlot = 8
    );

    companion object {
        fun fromName(name: String?): DhikrVoiceProfile = when (name) {
            null -> SALAWAT_PRIMARY_RECORDING
            "SALAWAT_LOUD_HERALD" -> QUICK_HERALD_VOICE
            "ALARM_TONE_PLUS_DHIKR" -> SOFT_CHIME_PLUS_DHIKR
            "MAKKAH_SANCTUARY_TONE" -> SALAWAT_IBRAHIMIYAH_VOICE
            "FAJR_REVERENT_VOICE" -> SALAWAT_MUHAMMADIYAH_VOICE
            "WARM_RECITER_VOICE" -> DEEP_IMAM_VOICE
            "QUICK_REMINDER_VOICE" -> BRIGHT_MORNING_VOICE
            "SONOROUS_SCHOLAR_VOICE" -> SONOROUS_DUAL_ECHO_VOICE
            else -> entries.firstOrNull { it.name == name } ?: SALAWAT_PRIMARY_RECORDING
        }
    }
}

data class PrayerTimeItem(
    val type: PrayerType,
    val timeMinutesOfDay: Int,
    val formattedTime: String,
    val isNext: Boolean,
    val reminderEnabled: Boolean,
    val alertConfig: PrayerAlertConfig = PrayerAlertConfig(enabled = reminderEnabled)
)

data class DailyPrayerSchedule(
    val cityName: String,
    val countryName: String,
    val latitude: Double,
    val longitude: Double,
    val hijriDateArabic: String,
    val gregorianDateArabic: String,
    val dayOfWeekArabic: String = "",
    val prayers: List<PrayerTimeItem>,
    val nextPrayer: PrayerType?,
    val nextPrayerName: String,
    val countdownText: String,
    val remainingMinutes: Int = 0,
    val intervalProgress: Float = 0.5f,
    val isFromNetwork: Boolean,
    val lastSyncedEpochMs: Long = 0L
)

data class NearbyMosqueInfo(
    val name: String,
    val distanceMeters: Int,
    val latitude: Double,
    val longitude: Double
)

object BuiltInCities {
    val cities: List<CityOption>
        get() = com.example.data.location.BuiltInCitiesData.allRegions
}
