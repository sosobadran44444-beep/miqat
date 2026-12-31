package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path

@JsonClass(generateAdapter = true)
data class QuranEditionsResponse(
    @Json(name = "code") val code: Int,
    @Json(name = "data") val data: List<QuranSurahDto>?
)

@JsonClass(generateAdapter = true)
data class QuranSingleSurahResponse(
    @Json(name = "code") val code: Int,
    @Json(name = "data") val data: QuranSurahDto?
)

@JsonClass(generateAdapter = true)
data class QuranSurahDto(
    @Json(name = "number") val number: Int,
    @Json(name = "ayahs") val ayahs: List<QuranAyahDto>
)

@JsonClass(generateAdapter = true)
data class QuranAyahDto(
    @Json(name = "number") val number: Int,
    @Json(name = "text") val text: String,
    @Json(name = "numberInSurah") val numberInSurah: Int,
    @Json(name = "juz") val juz: Int = 1,
    @Json(name = "page") val page: Int = 1
)

interface AlQuranApiService {
    @GET("v1/surah/{number}/editions/quran-uthmani,ar.muyassar")
    suspend fun getSurahWithTafsir(
        @Path("number") surahNumber: Int
    ): QuranEditionsResponse

    @GET("v1/surah/{number}/quran-uthmani")
    suspend fun getSurahUthmani(
        @Path("number") surahNumber: Int
    ): QuranSingleSurahResponse
}
