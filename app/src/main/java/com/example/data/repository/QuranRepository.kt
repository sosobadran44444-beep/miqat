package com.example.data.repository

import android.content.Context
import android.util.JsonReader
import com.example.data.local.AyahEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.QuranDao
import com.example.data.local.QuranSeedData
import com.example.data.local.SurahEntity
import com.example.data.remote.AlQuranApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

data class AyahSearchMatch(
    val surahNumber: Int,
    val surahNameArabic: String,
    val ayahNumber: Int,
    val juz: Int,
    val page: Int,
    val textUthmani: String
)

private data class IndexedAyah(
    val ayah: AyahEntity,
    val normalizedText: String
)

class QuranRepository(
    private val appContext: Context,
    private val quranDao: QuranDao,
    private val apiService: AlQuranApiService
) {
    private val seedMutex = Mutex()
    private val preloadMutex = Mutex()
    private val searchMutex = Mutex()
    private var bundledSeedVerified = false
    private var fullOfflinePreloaded = false
    private var cachedSearchIndex: List<IndexedAyah>? = null

    fun observeAllSurahs(): Flow<List<SurahEntity>> = quranDao.observeAllSurahs()

    fun observeTotalAyahCount(): Flow<Int> = quranDao.observeTotalAyahCount()

    fun observeAyahsForSurah(surahNumber: Int): Flow<List<AyahEntity>> =
        quranDao.observeAyahsForSurah(surahNumber)

    fun observeBookmarks(): Flow<List<BookmarkEntity>> = quranDao.observeAllBookmarks()

    fun observeIsBookmarked(surahNumber: Int, ayahNumber: Int): Flow<Boolean> =
        quranDao.observeIsBookmarked(surahNumber, ayahNumber)

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (bundledSeedVerified) return@withContext
        seedMutex.withLock {
            if (bundledSeedVerified) return@withLock
            if (quranDao.getSurahTableCount() < 114) {
                quranDao.insertSurahsIgnore(QuranSeedData.allSurahs.map { it.copy(isCached = true) })
                quranDao.insertAyahs(QuranSeedData.initialAyahs)
            }
            quranDao.markAllSurahsCached()
            bundledSeedVerified = true
        }
    }

    suspend fun preloadAllSurahsOffline() = withContext(Dispatchers.IO) {
        ensureSeeded()
        if (fullOfflinePreloaded) return@withContext
        preloadMutex.withLock {
            if (fullOfflinePreloaded) return@withLock
            if (quranDao.getTotalAyahCount() >= 6236) {
                quranDao.markAllSurahsCached()
                fullOfflinePreloaded = true
                return@withLock
            }

            runCatching {
                val batch = ArrayList<AyahEntity>(600)
                appContext.assets.open("quran_offline.json.gz").use { rawStream ->
                    GZIPInputStream(rawStream).use { gzipStream ->
                        JsonReader(InputStreamReader(gzipStream, Charsets.UTF_8)).use { reader ->
                            reader.beginObject()
                            while (reader.hasNext()) {
                                val surahNum = reader.nextName().toIntOrNull()
                                if (surahNum == null) {
                                    reader.skipValue()
                                    continue
                                }
                                reader.beginArray()
                                while (reader.hasNext()) {
                                    reader.beginArray()
                                    val numInSurah = reader.nextInt()
                                    val numGlobal = reader.nextInt()
                                    val rawText = reader.nextString()
                                    val tafsir = reader.nextString().ifBlank { null }
                                    val juz = reader.nextInt()
                                    val page = reader.nextInt()
                                    reader.endArray()

                                    batch.add(
                                        AyahEntity(
                                            surahNumber = surahNum,
                                            numberInSurah = numInSurah,
                                            numberGlobal = numGlobal,
                                            textUthmani = stripLeadingBismillahIfNeeded(
                                                surahNumber = surahNum,
                                                numberInSurah = numInSurah,
                                                rawText = rawText
                                            ),
                                            tafsirMuyassar = tafsir,
                                            juz = juz,
                                            page = page
                                        )
                                    )
                                }
                                reader.endArray()
                                if (batch.size >= 500) {
                                    quranDao.insertAyahs(batch.toList())
                                    batch.clear()
                                }
                            }
                            reader.endObject()
                        }
                    }
                }
                if (batch.isNotEmpty()) {
                    quranDao.insertAyahs(batch)
                }
                quranDao.markAllSurahsCached()
                fullOfflinePreloaded = true
            }
        }
    }

    suspend fun getAyahsOfflineFirst(surahNumber: Int): List<AyahEntity> = withContext(Dispatchers.IO) {
        ensureSurahLoaded(surahNumber)
        quranDao.getAyahsForSurahOnce(surahNumber)
    }

    suspend fun getSurah(surahNumber: Int): SurahEntity? = withContext(Dispatchers.IO) {
        ensureSeeded()
        quranDao.getSurahByNumber(surahNumber)
    }

    suspend fun ensureSurahLoaded(surahNumber: Int): Result<Unit> = withContext(Dispatchers.IO) {
        ensureSeeded()
        val surah = quranDao.getSurahByNumber(surahNumber)
        val cachedCount = quranDao.getAyahCountForSurah(surahNumber)
        if (surah != null && cachedCount >= surah.ayahCount && surah.isCached) {
            return@withContext Result.success(Unit)
        }

        // First try loading directly from bundled offline full-Quran asset (zero network required)
        val offlineLoaded = runCatching {
            loadSurahFromBundledAsset(surahNumber)
        }.getOrDefault(false)

        if (offlineLoaded) {
            return@withContext Result.success(Unit)
        }

        val networkResult = runCatching {
            val editions = apiService.getSurahWithTafsir(surahNumber)
            val dataList = editions.data
            if (!dataList.isNullOrEmpty()) {
                val uthmaniAyahs = dataList[0].ayahs
                val tafsirMap = dataList.getOrNull(1)?.ayahs
                    ?.associateBy({ it.numberInSurah }, { it.text })
                    ?: emptyMap()

                val entities = uthmaniAyahs.map { dto ->
                    val cleanedText = stripLeadingBismillahIfNeeded(
                        surahNumber = surahNumber,
                        numberInSurah = dto.numberInSurah,
                        rawText = dto.text
                    )
                    AyahEntity(
                        surahNumber = surahNumber,
                        numberInSurah = dto.numberInSurah,
                        numberGlobal = dto.number,
                        textUthmani = cleanedText,
                        tafsirMuyassar = tafsirMap[dto.numberInSurah],
                        juz = dto.juz,
                        page = dto.page
                    )
                }
                quranDao.insertAyahs(entities)
                quranDao.setSurahCached(surahNumber, true)
                return@runCatching
            }

            val single = apiService.getSurahUthmani(surahNumber).data
                ?: error("لم يتم العثور على بيانات السورة")
            val entities = single.ayahs.map { dto ->
                AyahEntity(
                    surahNumber = surahNumber,
                    numberInSurah = dto.numberInSurah,
                    numberGlobal = dto.number,
                    textUthmani = stripLeadingBismillahIfNeeded(surahNumber, dto.numberInSurah, dto.text),
                    tafsirMuyassar = null,
                    juz = dto.juz,
                    page = dto.page
                )
            }
            quranDao.insertAyahs(entities)
            quranDao.setSurahCached(surahNumber, true)
        }

        if (networkResult.isFailure && cachedCount > 0) {
            return@withContext Result.success(Unit)
        }
        networkResult
    }

    private suspend fun loadSurahFromBundledAsset(surahNumber: Int): Boolean {
        val targetKey = surahNumber.toString()
        val parsedAyahs = mutableListOf<AyahEntity>()

        appContext.assets.open("quran_offline.json.gz").use { rawStream ->
            GZIPInputStream(rawStream).use { gzipStream ->
                JsonReader(InputStreamReader(gzipStream, Charsets.UTF_8)).use { reader ->
                    reader.beginObject()
                    while (reader.hasNext()) {
                        val key = reader.nextName()
                        if (key == targetKey) {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                reader.beginArray()
                                val numInSurah = reader.nextInt()
                                val numGlobal = reader.nextInt()
                                val rawText = reader.nextString()
                                val tafsir = reader.nextString().ifBlank { null }
                                val juz = reader.nextInt()
                                val page = reader.nextInt()
                                reader.endArray()

                                parsedAyahs.add(
                                    AyahEntity(
                                        surahNumber = surahNumber,
                                        numberInSurah = numInSurah,
                                        numberGlobal = numGlobal,
                                        textUthmani = stripLeadingBismillahIfNeeded(
                                            surahNumber = surahNumber,
                                            numberInSurah = numInSurah,
                                            rawText = rawText
                                        ),
                                        tafsirMuyassar = tafsir,
                                        juz = juz,
                                        page = page
                                    )
                                )
                            }
                            reader.endArray()
                            break
                        } else {
                            reader.skipValue()
                        }
                    }
                }
            }
        }

        if (parsedAyahs.isEmpty()) return false
        quranDao.insertAyahs(parsedAyahs)
        quranDao.setSurahCached(surahNumber, true)
        return true
    }

    suspend fun toggleBookmark(
        surahNumber: Int,
        ayahNumber: Int,
        surahNameArabic: String,
        ayahText: String,
        currentlyBookmarked: Boolean
    ) = withContext(Dispatchers.IO) {
        if (currentlyBookmarked) {
            quranDao.deleteBookmark(surahNumber, ayahNumber)
        } else {
            val snippet = if (ayahText.length > 90) ayahText.take(90) + "…" else ayahText
            quranDao.insertBookmark(
                BookmarkEntity(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    surahNameArabic = surahNameArabic,
                    ayahSnippet = snippet
                )
            )
        }
    }

    suspend fun removeBookmark(surahNumber: Int, ayahNumber: Int) = withContext(Dispatchers.IO) {
        quranDao.deleteBookmark(surahNumber, ayahNumber)
    }

    private fun stripLeadingBismillahIfNeeded(
        surahNumber: Int,
        numberInSurah: Int,
        rawText: String
    ): String {
        if (surahNumber == 1 || surahNumber == 9 || numberInSurah != 1) {
            return rawText.trim()
        }
        val prefixes = listOf(
            "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ ",
            "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ",
            "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ "
        )
        for (prefix in prefixes) {
            if (rawText.startsWith(prefix)) {
                return rawText.removePrefix(prefix).trim()
            }
        }
        // Fallback: strip up to first occurrence of الرَّحِيمِ if exact unicode marks differ
        val rahimIndex = rawText.indexOf("ٱلرَّحِيمِ")
        if (rahimIndex in 15..55) {
            val remainder = rawText.substring(rahimIndex + "ٱلرَّحِيمِ".length).trim()
            if (remainder.isNotEmpty()) return remainder
        }
        return rawText.trim()
    }

    suspend fun searchAyahsOffline(query: String, limit: Int = 35): List<AyahSearchMatch> =
        withContext(Dispatchers.IO) {
            val normalizedQuery = normalizeArabicForSearch(query)
            if (normalizedQuery.length < 2) return@withContext emptyList()

            preloadAllSurahsOffline()
            val index = searchMutex.withLock {
                cachedSearchIndex ?: run {
                    val all = quranDao.getAllAyahsOnce()
                    val built = all.map { entity ->
                        IndexedAyah(
                            ayah = entity,
                            normalizedText = normalizeArabicForSearch(entity.textUthmani)
                        )
                    }
                    if (built.size >= 6236) {
                        cachedSearchIndex = built
                    }
                    built
                }
            }

            val surahNamesByNumber = QuranSeedData.allSurahs.associate { it.number to it.nameArabic }
            val matches = ArrayList<AyahSearchMatch>(limit)
            for (entry in index) {
                if (entry.normalizedText.contains(normalizedQuery)) {
                    matches.add(
                        AyahSearchMatch(
                            surahNumber = entry.ayah.surahNumber,
                            surahNameArabic = surahNamesByNumber[entry.ayah.surahNumber]
                                ?: "سورة ${entry.ayah.surahNumber}",
                            ayahNumber = entry.ayah.numberInSurah,
                            juz = entry.ayah.juz,
                            page = entry.ayah.page,
                            textUthmani = entry.ayah.textUthmani
                        )
                    )
                    if (matches.size >= limit) break
                }
            }
            matches
        }

    companion object {
        private val DIACRITICS_REGEX = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640\\uFEFF]")
        private val MULTI_SPACE_REGEX = Regex("\\s+")

        fun normalizeArabicForSearch(input: String): String {
            val stripped = DIACRITICS_REGEX.replace(input.trim(), "")
            val sb = StringBuilder(stripped.length)
            for (ch in stripped) {
                when (ch) {
                    'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                    'ى' -> sb.append('ي')
                    'ة' -> sb.append('ه')
                    'ؤ' -> sb.append('و')
                    'ئ' -> sb.append('ي')
                    else -> sb.append(ch)
                }
            }
            return MULTI_SPACE_REGEX.replace(sb.toString(), " ").trim()
        }
    }
}
