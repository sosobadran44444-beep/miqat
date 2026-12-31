package com.example.data.local

/**
 * Exact 1-based page index and per-Surah page ranges for the bundled 569-page
 * Holy-Quran-Mushaf PDF, extracted directly from the PDF's outline table of contents
 * and page header boundaries.
 */
object MushafPdfCatalog {
    const val ASSET_FILE_NAME = "holy_quran_mushaf.pdf"
    const val CACHED_FILE_NAME = "holy_quran_mushaf_v1.pdf"
    const val TOTAL_PAGES = 569

    // Surahs whose header begins cleanly at the very top of their start page
    // (meaning the preceding Surah finishes at the bottom of startPage - 1).
    private val topOfPageStartSurahs: Set<Int> = setOf(
        2, 49, 65, 69, 73, 83, 90, 95
    )

    // Index 0 -> Surah 1 (Al-Fatihah), Index 113 -> Surah 114 (An-Nas)
    val surahStartPages: List<Int> = listOf(
        1, 2, 45, 69, 95, 115, 136, 160, 169, 187,
        199, 212, 225, 231, 237, 242, 255, 266, 277, 284,
        294, 302, 311, 319, 329, 335, 345, 354, 364, 371,
        377, 381, 383, 393, 399, 404, 410, 417, 422, 431,
        439, 445, 451, 457, 460, 464, 468, 472, 477, 479,
        482, 485, 487, 490, 493, 496, 499, 504, 507, 510,
        513, 515, 516, 518, 520, 522, 524, 526, 529, 531,
        533, 534, 537, 538, 540, 542, 544, 545, 547, 548,
        550, 551, 552, 553, 554, 555, 556, 556, 557, 559,
        559, 560, 561, 561, 562, 562, 563, 563, 564, 564,
        565, 565, 566, 566, 566, 567, 567, 567, 568, 568,
        568, 569, 569, 569
    )

    fun pageForSurah(surahNumber: Int): Int {
        val idx = (surahNumber - 1).coerceIn(0, surahStartPages.lastIndex)
        return surahStartPages[idx]
    }

    fun endPageForSurah(surahNumber: Int): Int {
        val num = surahNumber.coerceIn(1, 114)
        val start = pageForSurah(num)
        if (num == 114) return TOTAL_PAGES
        val nextNum = num + 1
        val nextStart = pageForSurah(nextNum)
        if (nextStart <= start) return start
        return if (nextNum in topOfPageStartSurahs) {
            (nextStart - 1).coerceAtLeast(start)
        } else {
            nextStart
        }
    }

    fun pageRangeForSurah(surahNumber: Int): IntRange {
        val start = pageForSurah(surahNumber)
        val end = endPageForSurah(surahNumber).coerceAtLeast(start)
        return start..end
    }

    fun pageCountForSurah(surahNumber: Int): Int =
        pageRangeForSurah(surahNumber).let { it.last - it.first + 1 }

    fun surahForPage(pageNumber: Int): SurahEntity {
        val clamped = pageNumber.coerceIn(1, TOTAL_PAGES)
        var matchedIndex = 0
        for (i in surahStartPages.indices) {
            if (surahStartPages[i] <= clamped) {
                matchedIndex = i
            } else {
                break
            }
        }
        return QuranSeedData.allSurahs[matchedIndex]
    }

    fun juzForPage(pageNumber: Int): Int {
        val clamped = pageNumber.coerceIn(1, TOTAL_PAGES)
        return (((clamped - 1) * 30) / TOTAL_PAGES + 1).coerceIn(1, 30)
    }

    fun startPageForJuz(juzNumber: Int): Int {
        val targetJuz = juzNumber.coerceIn(1, 30)
        return (1..TOTAL_PAGES).firstOrNull { juzForPage(it) == targetJuz } ?: 1
    }

    data class PdfCropInsets(
        val leftFraction: Float,
        val topFraction: Float,
        val rightFraction: Float,
        val bottomFraction: Float
    ) {
        val widthFraction: Float get() = (rightFraction - leftFraction).coerceIn(0.1f, 1f)
        val heightFraction: Float get() = (bottomFraction - topFraction).coerceIn(0.1f, 1f)
        val aspectRatio: Float get() = (595f * widthFraction) / (842f * heightFraction)
    }

    /**
     * Exact normalized content crop insets measured from the bundled 569-page Mushaf PDF.
     * Removes outer white margins and unused padding around the Quranic script so pages
     * render edge-to-edge with larger, clearer typography.
     */
    fun cropInsetsForPage(pageNumber: Int): PdfCropInsets {
        val p = pageNumber.coerceIn(1, TOTAL_PAGES)
        return if (p <= 2) {
            PdfCropInsets(
                leftFraction = 0.028f,
                topFraction = 0.022f,
                rightFraction = 0.964f,
                bottomFraction = 0.978f
            )
        } else {
            PdfCropInsets(
                leftFraction = 0.134f,
                topFraction = 0.112f,
                rightFraction = 0.864f,
                bottomFraction = 0.896f
            )
        }
    }

    fun surahsOnPdfPage(pdfPageNumber: Int): List<Int> {
        val p = pdfPageNumber.coerceIn(1, TOTAL_PAGES)
        val matched = (1..114).filter { sNum -> p in pageRangeForSurah(sNum) }
        return if (matched.isNotEmpty()) matched else listOf(surahForPage(p).number)
    }

    fun filterAyahsForPdfPage(
        surahNumber: Int,
        allSurahAyahs: List<AyahEntity>,
        pdfPageNumber: Int
    ): List<AyahEntity> {
        if (allSurahAyahs.isEmpty()) return emptyList()
        val range = pageRangeForSurah(surahNumber)
        val totalPdfPages = (range.last - range.first + 1).coerceAtLeast(1)
        if (totalPdfPages == 1) return allSurahAyahs

        val targetBucket = (pdfPageNumber - range.first).coerceIn(0, totalPdfPages - 1)
        val minStd = allSurahAyahs.minOf { it.page }
        val maxStd = allSurahAyahs.maxOf { it.page }
        val stdSpan = (maxStd - minStd + 1).coerceAtLeast(1)

        val bucketed = allSurahAyahs.filter { ayah ->
            val relStd = (ayah.page - minStd).coerceIn(0, stdSpan - 1)
            val bucket = ((relStd * totalPdfPages) / stdSpan).coerceIn(0, totalPdfPages - 1)
            bucket == targetBucket
        }
        if (bucketed.isNotEmpty()) return bucketed

        val n = allSurahAyahs.size
        val startIdx = ((targetBucket * n) / totalPdfPages).coerceIn(0, n - 1)
        val endIdx = (((targetBucket + 1) * n) / totalPdfPages).coerceIn(startIdx + 1, n)
        return allSurahAyahs.subList(startIdx, endIdx)
    }
}
