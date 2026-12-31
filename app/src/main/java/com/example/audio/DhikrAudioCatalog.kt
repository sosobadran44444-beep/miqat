package com.example.audio

import androidx.annotation.RawRes
import com.example.R

/**
 * Maps built-in Adhkar to bundled authentic Sheikh recitation MP3s (Sheikh Hamad Al-Durayhim)
 * and optional Hisn Al-Muslim HTTPS audio endpoints so Adhkar always play with a real human Sheikh voice.
 */
object DhikrAudioCatalog {

    data class Entry(
        val titleMatch: String,
        @RawRes val bundledRawRes: Int,
        val remoteUrl: String? = null
    )

    private val entries = listOf(
        Entry("الصلاة على النبي في الأولين", R.raw.dhikr_salawat_primary, "https://www.hisnmuslim.com/audio/ar/53.mp3"),
        Entry("صلاة الكمال والبركة", R.raw.dhikr_salawat_primary, "https://www.hisnmuslim.com/audio/ar/53.mp3"),
        Entry("الصلاة على النبي", R.raw.dhikr_salawat_primary, "https://www.hisnmuslim.com/audio/ar/53.mp3"),
        Entry("التسبيح والحمد", R.raw.dhikr_tasbih, "https://www.hisnmuslim.com/audio/ar/91.mp3"),
        Entry("التسبيح الخالص", R.raw.dhikr_tasbih, "https://www.hisnmuslim.com/audio/ar/91.mp3"),
        Entry("التسبيح عند الكرب", R.raw.dhikr_tawhid),
        Entry("الباقيات الصالحات", R.raw.dhikr_baqiyat, "https://www.hisnmuslim.com/audio/ar/69.mp3"),
        Entry("الاستغفار السريع", R.raw.dhikr_istighfar, "https://www.hisnmuslim.com/audio/ar/96.mp3"),
        Entry("الاستغفار", R.raw.dhikr_istighfar, "https://www.hisnmuslim.com/audio/ar/66.mp3"),
        Entry("كلمة التوحيد", R.raw.dhikr_tawhid, "https://www.hisnmuslim.com/audio/ar/92.mp3"),
        Entry("تهليل الملك الحق", R.raw.dhikr_tawhid, "https://www.hisnmuslim.com/audio/ar/92.mp3"),
        Entry("التهليل الخالص", R.raw.dhikr_tawhid, "https://www.hisnmuslim.com/audio/ar/92.mp3"),
        Entry("الصلاة الإبراهيمية", R.raw.dhikr_ibrahimiyah, "https://www.hisnmuslim.com/audio/ar/53.mp3"),
        Entry("سيد الاستغفار", R.raw.dhikr_sayyid_istighfar, "https://www.hisnmuslim.com/audio/ar/79.mp3"),
        Entry("تسبيح مضاعف الأجر", R.raw.dhikr_subhan_adad, "https://www.hisnmuslim.com/audio/ar/94.mp3"),
        Entry("التوكل على الله", R.raw.dhikr_hasbi_allah, "https://www.hisnmuslim.com/audio/ar/83.mp3"),
        Entry("الرضا بالله", R.raw.dhikr_rida, "https://www.hisnmuslim.com/audio/ar/87.mp3"),
        Entry("الاستعاذة من الشرور", R.raw.dhikr_bismillah_ladurr, "https://www.hisnmuslim.com/audio/ar/86.mp3"),
        Entry("التحصين بكلمات الله", R.raw.dhikr_kalimat_tammah, "https://www.hisnmuslim.com/audio/ar/99.mp3"),
        Entry("طلب صلاح الشأن", R.raw.dhikr_ya_hayyu, "https://www.hisnmuslim.com/audio/ar/88.mp3"),
        Entry("سؤال العلم والرزق", R.raw.dhikr_ilm_rizq, "https://www.hisnmuslim.com/audio/ar/95.mp3"),
        Entry("دعاء العافية", R.raw.dhikr_afiyah, "https://www.hisnmuslim.com/audio/ar/82.mp3"),
        Entry("أذكار الصباح", R.raw.dhikr_asbahna, "https://www.hisnmuslim.com/audio/ar/89.mp3"),
        Entry("أذكار المساء", R.raw.dhikr_asbahna, "https://www.hisnmuslim.com/audio/ar/77.mp3"),
        Entry("التحميد الكثير", R.raw.dhikr_baqiyat, "https://www.hisnmuslim.com/audio/ar/69.mp3"),
        Entry("الحمد والشكر الدائم", R.raw.dhikr_baqiyat),
        Entry("الحمد على الطعام", R.raw.dhikr_baqiyat),
        Entry("التكبير والتسبيح", R.raw.dhikr_tasbih, "https://www.hisnmuslim.com/audio/ar/91.mp3"),
        Entry("دعاء تفريج الكرب", R.raw.dhikr_hasbi_allah, "https://www.hisnmuslim.com/audio/ar/122.mp3"),
        Entry("كنز من كنوز الجنة", R.raw.dhikr_tawhid),
        Entry("دعاء المعونة", R.raw.dhikr_kalimat_tammah),
        Entry("سؤال الجنة والنجاة", R.raw.dhikr_ilm_rizq),
        Entry("المغفرة الشاملة", R.raw.dhikr_sayyid_istighfar),
        Entry("دعاء تفريج الهم", R.raw.dhikr_hasbi_allah),
        Entry("دعاء حسن العاقبة", R.raw.dhikr_afiyah),
        Entry("شكر الله على نعمه", R.raw.dhikr_rida),
        Entry("دعاء العفو والعافية", R.raw.dhikr_afiyah),
        Entry("كفارة المجلس", R.raw.dhikr_istighfar),
        Entry("دعاء حفظ النعم", R.raw.dhikr_bismillah_ladurr),
        Entry("دعاء الخروج من المنزل", R.raw.dhikr_bismillah_ladurr),
        Entry("دعاء دخول المسجد", R.raw.dhikr_kalimat_tammah),
        Entry("دعاء الخروج من المسجد", R.raw.dhikr_ilm_rizq),
        Entry("دعاء النوم والسكينة", R.raw.dhikr_kalimat_tammah),
        Entry("دعاء الاستيقاظ من النوم", R.raw.dhikr_asbahna),
        Entry("دعاء الركوب والسفر", R.raw.dhikr_ya_hayyu),
        Entry("ثبات القلب على الدين", R.raw.dhikr_ya_hayyu),
        Entry("سؤال الهدى والتقى", R.raw.dhikr_ilm_rizq),
        Entry("كفالة الرزق الحلال", R.raw.dhikr_ilm_rizq),
        Entry("جوامع الدعاء", R.raw.dhikr_rida),
        Entry("دعاء شرح الصدر", R.raw.dhikr_ya_hayyu),
        Entry("دعاء الذرية الصالحة", R.raw.dhikr_rida),
        Entry("دعاء الثبات والاستقامة", R.raw.dhikr_ya_hayyu),
        Entry("دعاء سعة الصدر", R.raw.dhikr_ilm_rizq),
        Entry("دعاء الرحمة والمغفرة", R.raw.dhikr_istighfar)
    )

    @RawRes
    fun resolveBundledRaw(title: String, dhikrText: String): Int? {
        val cleanTitle = title.trim()
        entries.firstOrNull { cleanTitle.contains(it.titleMatch) }?.let { return it.bundledRawRes }

        return when {
            dhikrText.contains("صل") && dhikrText.contains("إبراهيم") -> R.raw.dhikr_ibrahimiyah
            dhikrText.contains("صل") && (dhikrText.contains("محمد") || dhikrText.contains("النبي")) -> R.raw.dhikr_salawat_primary
            dhikrText.contains("أنت ربي") -> R.raw.dhikr_sayyid_istighfar
            dhikrText.contains("عدد خلقه") -> R.raw.dhikr_subhan_adad
            dhikrText.contains("سبحان الله وبحمده") || dhikrText.contains("سبحان الله العظيم") -> R.raw.dhikr_tasbih
            dhikrText.contains("والحمد لله") && dhikrText.contains("والله أكبر") -> R.raw.dhikr_baqiyat
            dhikrText.contains("أستغفر الله") || dhikrText.contains("اغفر") -> R.raw.dhikr_istighfar
            dhikrText.contains("وحده لا شريك له") || dhikrText.contains("الملك الحق") -> R.raw.dhikr_tawhid
            dhikrText.contains("حسبي الله") -> R.raw.dhikr_hasbi_allah
            dhikrText.contains("رضيت بالله") -> R.raw.dhikr_rida
            dhikrText.contains("لا يضر مع اسمه") -> R.raw.dhikr_bismillah_ladurr
            dhikrText.contains("يا حي يا قيوم") || dhikrText.contains("مقلب القلوب") -> R.raw.dhikr_ya_hayyu
            dhikrText.contains("عافني في بدني") || dhikrText.contains("عفو") -> R.raw.dhikr_afiyah
            dhikrText.contains("علماً نافعاً") || dhikrText.contains("بحلالك") -> R.raw.dhikr_ilm_rizq
            dhikrText.contains("أصبحنا") || dhikrText.contains("أمسينا") -> R.raw.dhikr_asbahna
            dhikrText.contains("كلمات الله التامات") -> R.raw.dhikr_kalimat_tammah
            else -> null
        }
    }

    fun resolveRemoteUrl(title: String, dhikrText: String): String? {
        val cleanTitle = title.trim()
        return entries.firstOrNull { cleanTitle.contains(it.titleMatch) }?.remoteUrl
    }

    @RawRes
    fun fallbackSheikhRecitation(): Int = R.raw.dhikr_ibrahimiyah
}
