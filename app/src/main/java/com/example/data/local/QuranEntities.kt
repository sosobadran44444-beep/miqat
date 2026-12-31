package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val number: Int,
    val nameArabic: String,
    val searchName: String,
    val englishName: String,
    val revelationType: String, // "Meccan" or "Medinan"
    val ayahCount: Int,
    val isCached: Boolean = false
)

@Entity(
    tableName = "ayahs",
    primaryKeys = ["surahNumber", "numberInSurah"]
)
data class AyahEntity(
    val surahNumber: Int,
    val numberInSurah: Int,
    val numberGlobal: Int,
    val textUthmani: String,
    val tafsirMuyassar: String? = null,
    val juz: Int = 1,
    val page: Int = 1
)

@Entity(
    tableName = "bookmarks",
    primaryKeys = ["surahNumber", "ayahNumber"]
)
data class BookmarkEntity(
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameArabic: String,
    val ayahSnippet: String,
    val savedAt: Long = System.currentTimeMillis()
)
