package com.example.data.repository

import com.example.data.local.DhikrDao
import com.example.data.local.DhikrReminderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class DhikrRepository(
    private val dhikrDao: DhikrDao
) {
    private val seedMutex = Mutex()
    private var seededInSession = false

    fun observeAllDhikr(): Flow<List<DhikrReminderEntity>> = dhikrDao.observeAllDhikr()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (seededInSession) return@withContext
        seedMutex.withLock {
            if (seededInSession) return@withLock
            val existing = dhikrDao.getAllDhikrOnce()
            if (existing.isEmpty()) {
                dhikrDao.insertAll(defaultAdhkar)
            } else {
                val existingTitles = existing.map { it.title }.toSet()
                val missing = defaultAdhkar.filter { it.title !in existingTitles }
                if (missing.isNotEmpty()) {
                    dhikrDao.insertAll(missing)
                }
                existing.filter { !it.isCustom }.forEach { row ->
                    val cleaned = row.dhikrText
                        .replace(Regex("\\s*\\([^)]*(?:مرة|مرات|[0-9\\u0660-\\u0669]+)[^)]*\\)"), "")
                        .replace(Regex("\\s*(?:ثلاث|عشر|عشراً|مائة|مئة|[0-9\\u0660-\\u0669]+)\\s*(?:مرات|مرة)\\b"), "")
                        .trim()
                    if (cleaned.isNotBlank() && cleaned != row.dhikrText) {
                        dhikrDao.update(row.copy(dhikrText = cleaned))
                    }
                }
            }
            seededInSession = true
        }
    }

    suspend fun getAllDhikrOnce(): List<DhikrReminderEntity> = withContext(Dispatchers.IO) {
        ensureSeeded()
        dhikrDao.getAllDhikrOnce()
    }

    suspend fun getDhikrById(id: Int): DhikrReminderEntity? = withContext(Dispatchers.IO) {
        dhikrDao.getDhikrById(id)
    }

    suspend fun saveDhikr(item: DhikrReminderEntity): DhikrReminderEntity = withContext(Dispatchers.IO) {
        if (item.id == 0) {
            val insertedId = dhikrDao.insert(item).toInt()
            item.copy(id = insertedId)
        } else {
            dhikrDao.update(item)
            item
        }
    }

    suspend fun deleteCustomDhikr(id: Int) = withContext(Dispatchers.IO) {
        dhikrDao.deleteById(id)
    }

    suspend fun incrementTasbih(id: Int) = withContext(Dispatchers.IO) {
        dhikrDao.incrementTasbih(id)
    }

    suspend fun resetTasbih(id: Int) = withContext(Dispatchers.IO) {
        dhikrDao.resetTasbih(id)
    }

    companion object {
        val defaultAdhkar = listOf(
            DhikrReminderEntity(
                title = "الصلاة على النبي ﷺ",
                dhikrText = "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
                isEnabled = true,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 15,
                dailyHour = 9,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "التسبيح والحمد",
                dhikrText = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 30,
                dailyHour = 10,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "الباقيات الصالحات",
                dhikrText = "سُبْحَانَ اللَّهِ وَالْحَمْدُ لِلَّهِ وَلَا إِلَهَ إِلَّا اللَّهُ وَاللَّهُ أَكْبَرُ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 60,
                dailyHour = 12,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "الاستغفار",
                dhikrText = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ الَّذِي لَا إِلَهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ وَأَتُوبُ إِلَيْهِ",
                isEnabled = true,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 30,
                dailyHour = 14,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "كلمة التوحيد",
                dhikrText = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 45,
                dailyHour = 11,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "كنز من كنوز الجنة",
                dhikrText = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ الْعَلِيِّ الْعَظِيمِ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 120,
                dailyHour = 20,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "الصلاة الإبراهيمية",
                dhikrText = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 60,
                dailyHour = 13,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "صلاة الكمال والبركة على النبي",
                dhikrText = "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى سَيِّدِنَا مُحَمَّدٍ وَعَلَى آلِهِ وَصَحْبِهِ أَجْمَعِينَ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 20,
                dailyHour = 10,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "الصلاة على النبي في الأولين والآخرين",
                dhikrText = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ فِي الْأَوَّلِينَ وَفِي الْآخِرِينَ وَفِي الْمَلَأِ الْأَعْلَى إِلَى يَوْمِ الدِّينِ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 45,
                dailyHour = 15,
                dailyMinute = 15,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "سيد الاستغفار",
                dhikrText = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ خَلَقْتَنِي وَأَنَا عَبْدُكَ وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_DAILY_TIME,
                intervalMinutes = 60,
                dailyHour = 7,
                dailyMinute = 15,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "تسبيح مضاعف الأجر",
                dhikrText = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 60,
                dailyHour = 8,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "التوكل على الله",
                dhikrText = "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 90,
                dailyHour = 15,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء تفريج الكرب",
                dhikrText = "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 45,
                dailyHour = 16,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "الرضا بالله",
                dhikrText = "رَضِيتُ بِاللَّهِ رَبّاً، وَبِالْإِسْلَامِ دِيناً، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيّاً",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_DAILY_TIME,
                intervalMinutes = 120,
                dailyHour = 7,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "الاستعاذة من الشرور",
                dhikrText = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_DAILY_TIME,
                intervalMinutes = 120,
                dailyHour = 6,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "طلب صلاح الشأن",
                dhikrText = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 60,
                dailyHour = 11,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء المعونة",
                dhikrText = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 60,
                dailyHour = 14,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "سؤال العلم والرزق",
                dhikrText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْماً نَافِعاً، وَرِزْقاً طَيِّباً، وَعَمَلاً مُتَقَبَّلاً",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_DAILY_TIME,
                intervalMinutes = 120,
                dailyHour = 8,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء العافية",
                dhikrText = "اللَّهُمَّ عَافِنِي فِي بَدَنِي، اللَّهُمَّ عَافِنِي فِي سَمْعِي، اللَّهُمَّ عَافِنِي فِي بَصَرِي، لَا إِلَهَ إِلَّا أَنْتَ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 120,
                dailyHour = 18,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "سؤال الجنة والنجاة",
                dhikrText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْجَنَّةَ وَأَعُوذُ بِكَ مِنَ النَّارِ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 90,
                dailyHour = 19,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "التحميد الكثير",
                dhikrText = "الْحَمْدُ لِلَّهِ حَمْداً كَثِيراً طَيِّباً مُبَارَكاً فِيهِ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 30,
                dailyHour = 12,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "التكبير والتسبيح",
                dhikrText = "اللَّهُ أَكْبَرُ كَبِيراً، وَالْحَمْدُ لِلَّهِ كَثِيراً، وَسُبْحَانَ اللَّهِ بُكْرَةً وَأَصِيلاً",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 45,
                dailyHour = 15,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "المغفرة الشاملة",
                dhikrText = "اللَّهُمَّ اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ وَالْمُؤْمِنَاتِ الْأَحْيَاءِ مِنْهُمْ وَالْأَمْوَاتِ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 60,
                dailyHour = 21,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء تفريج الهم",
                dhikrText = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَأَعُوذُ بِكَ مِنَ الْعَجْزِ وَالْكَسَلِ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 120,
                dailyHour = 16,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء حسن العاقبة",
                dhikrText = "اللَّهُمَّ أَحْسِنْ عَاقِبَتَنَا فِي الْأُمُورِ كُلِّهَا، وَأَجِرْنَا مِنْ خِزْيِ الدُّنْيَا وَعَذَابِ الْآخِرَةِ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 120,
                dailyHour = 22,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "أذكار الصباح",
                dhikrText = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ لَا إِلَهَ إِلَّا هُوَ وَحْدَهُ لَا شَرِيكَ لَهُ",
                isEnabled = true,
                scheduleType = DhikrReminderEntity.SCHEDULE_DAILY_TIME,
                intervalMinutes = 60,
                dailyHour = 7,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "أذكار المساء",
                dhikrText = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ لَا إِلَهَ إِلَّا هُوَ وَحْدَهُ لَا شَرِيكَ لَهُ",
                isEnabled = true,
                scheduleType = DhikrReminderEntity.SCHEDULE_DAILY_TIME,
                intervalMinutes = 60,
                dailyHour = 17,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "الاستغفار السريع",
                dhikrText = "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 10,
                dailyHour = 9,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "التسبيح الخالص",
                dhikrText = "سُبْحَانَ اللَّهِ الْعَظِيمِ وَبِحَمْدِهِ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 15,
                dailyHour = 10,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "تهليل الملك الحق المبين",
                dhikrText = "لَا إِلَهَ إِلَّا اللَّهُ الْمَلِكُ الْحَقُّ الْمُبِينُ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 30,
                dailyHour = 11,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "ثبات القلب على الدين",
                dhikrText = "يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 45,
                dailyHour = 13,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "سؤال الهدى والتقى والعفاف",
                dhikrText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى وَالتُّقَى وَالْعَفَافَ وَالْغِنَى",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 60,
                dailyHour = 9,
                dailyMinute = 45,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "كفالة الرزق الحلال",
                dhikrText = "اللَّهُمَّ اكْفِنِي بِحَلَالِكَ عَنْ حَرَامِكَ، وَأَغْنِنِي بِفَضْلِكَ عَمَّنْ سِوَاكَ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 60,
                dailyHour = 10,
                dailyMinute = 15,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "جوامع الدعاء في الدنيا والآخرة",
                dhikrText = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 45,
                dailyHour = 14,
                dailyMinute = 15,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء العفو والعافية",
                dhikrText = "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 30,
                dailyHour = 21,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء الخروج من المنزل",
                dhikrText = "بِسْمِ اللَّهِ، تَوَكَّلْتُ عَلَى اللَّهِ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_DAILY_TIME,
                intervalMinutes = 120,
                dailyHour = 8,
                dailyMinute = 15,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء دخول المسجد",
                dhikrText = "اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 120,
                dailyHour = 12,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء الخروج من المسجد",
                dhikrText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 120,
                dailyHour = 12,
                dailyMinute = 15,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء النوم والسكينة",
                dhikrText = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_DAILY_TIME,
                intervalMinutes = 120,
                dailyHour = 22,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء الاستيقاظ من النوم",
                dhikrText = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_DAILY_TIME,
                intervalMinutes = 120,
                dailyHour = 5,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء الركوب والسفر",
                dhikrText = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 120,
                dailyHour = 9,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "التحصين بكلمات الله التامات",
                dhikrText = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_DAILY_TIME,
                intervalMinutes = 90,
                dailyHour = 18,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "شكر الله على نعمه",
                dhikrText = "اللَّهُمَّ مَا أَصْبَحَ بِي مِنْ نِعْمَةٍ أَوْ بِأَحَدٍ مِنْ خَلْقِكَ فَمِنْكَ وَحْدَكَ لَا شَرِيكَ لَكَ، فَلَكَ الْحَمْدُ وَلَكَ الشُّكْرُ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_DAILY_TIME,
                intervalMinutes = 120,
                dailyHour = 7,
                dailyMinute = 45,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء شرح الصدر وتيسير الأمر",
                dhikrText = "رَبِّ اشْرَحْ لِي صَدْرِي، وَيَسِّرْ لِي أَمْرِي، وَاحْلُلْ عُقْدَةً مِنْ لِسَانِي",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 60,
                dailyHour = 9,
                dailyMinute = 15,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء الذرية الصالحة",
                dhikrText = "رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ وَاجْعَلْنَا لِلْمُتَّقِينَ إِمَاماً",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 120,
                dailyHour = 20,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء حفظ النعم ورفع البلاء",
                dhikrText = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ زَوَالِ نِعْمَتِكَ، وَتَحَوُّلِ عَافِيَتِكَ، وَفُجَاءَةِ نِقْمَتِكَ، وَجَمِيعِ سَخَطِكَ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 120,
                dailyHour = 17,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "التسبيح عند الكرب والشدة",
                dhikrText = "لَا إِلَهَ إِلَّا اللَّهُ الْعَظِيمُ الْحَلِيمُ، لَا إِلَهَ إِلَّا اللَّهُ رَبُّ الْعَرْشِ الْعَظِيمِ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 90,
                dailyHour = 16,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "الحمد على الطعام والشراب",
                dhikrText = "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنِي هَذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 120,
                dailyHour = 15,
                dailyMinute = 0,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء الثبات والاستقامة",
                dhikrText = "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِنْ لَدُنْكَ رَحْمَةً إِنَّكَ أَنْتَ الْوَهَّابُ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 90,
                dailyHour = 19,
                dailyMinute = 30,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "التهليل الخالص بالمحيا والممات",
                dhikrText = "لَا إِلَهَ إِلَّا اللَّهُ وَاللَّهُ أَكْبَرُ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 30,
                dailyHour = 11,
                dailyMinute = 45,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء سعة الصدر والبركة",
                dhikrText = "اللَّهُمَّ بَارِكْ لَنَا فِي أَعْمَارِنَا وَأَرْزَاقِنَا وَأَعْمَالِنَا وَقُلُوبِنَا",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 60,
                dailyHour = 10,
                dailyMinute = 45,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "كفارة المجلس",
                dhikrText = "سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا أَنْتَ، أَسْتَغْفِرُكَ وَأَتُوبُ إِلَيْكَ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 60,
                dailyHour = 21,
                dailyMinute = 45,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "دعاء الرحمة والمغفرة",
                dhikrText = "رَبِّ اغْفِرْ وَارْحَمْ وَأَنْتَ خَيْرُ الرَّاحِمِينَ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 20,
                dailyHour = 13,
                dailyMinute = 15,
                isCustom = false,
                voiceEnabled = true
            ),
            DhikrReminderEntity(
                title = "الحمد والشكر الدائم",
                dhikrText = "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ حَمْداً يُوَافِي نِعَمَهُ وَيُكَافِئُ مَزِيدَهُ",
                isEnabled = false,
                scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
                intervalMinutes = 45,
                dailyHour = 18,
                dailyMinute = 15,
                isCustom = false,
                voiceEnabled = true
            )
        )
    }
}
