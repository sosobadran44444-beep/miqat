package com.example

import com.example.data.local.AyahEntity
import com.example.data.local.MushafPdfCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MushafPdfCatalogTest {

    @Test
    fun surahsOnPdfPage_mapsSharedLastPageToLastSurahs() {
        val surahs = MushafPdfCatalog.surahsOnPdfPage(569)
        assertTrue(surahs.contains(112))
        assertTrue(surahs.contains(113))
        assertTrue(surahs.contains(114))
    }

    @Test
    fun filterAyahsForPdfPage_returnsAllAyahsForSinglePageSurah() {
        val ayahs = (1..7).map { i ->
            AyahEntity(
                surahNumber = 1,
                numberInSurah = i,
                numberGlobal = i,
                textUthmani = "آية $i",
                tafsirMuyassar = "تفسير $i",
                juz = 1,
                page = 1
            )
        }
        val filtered = MushafPdfCatalog.filterAyahsForPdfPage(
            surahNumber = 1,
            allSurahAyahs = ayahs,
            pdfPageNumber = 1
        )
        assertEquals(7, filtered.size)
        assertEquals(1, filtered.first().numberInSurah)
        assertEquals(7, filtered.last().numberInSurah)
    }

    @Test
    fun filterAyahsForPdfPage_partitionsMultiPageSurahCleanlyWithoutDroppingAyahs() {
        val range = MushafPdfCatalog.pageRangeForSurah(2)
        val ayahs = (1..286).map { i ->
            val stdPage = 2 + ((i - 1) * 48) / 286
            AyahEntity(
                surahNumber = 2,
                numberInSurah = i,
                numberGlobal = 7 + i,
                textUthmani = "آية البقرة $i",
                tafsirMuyassar = "",
                juz = 1,
                page = stdPage
            )
        }
        val collected = mutableListOf<AyahEntity>()
        for (p in range) {
            val pageAyahs = MushafPdfCatalog.filterAyahsForPdfPage(
                surahNumber = 2,
                allSurahAyahs = ayahs,
                pdfPageNumber = p
            )
            assertTrue("Expected ayahs on Baqarah page $p", pageAyahs.isNotEmpty())
            collected.addAll(pageAyahs)
        }
        assertEquals(ayahs.map { it.numberInSurah }.toSet(), collected.map { it.numberInSurah }.toSet())
    }
}
