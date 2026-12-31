package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.data.local.MiqatDatabase
import com.example.data.location.LocationHelper
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.AlQuranApiService
import com.example.data.remote.AladhanApiService
import com.example.data.remote.WeatherApiService
import com.example.data.repository.PrayerTimesRepository
import com.example.data.repository.QuranRepository
import com.example.data.repository.WeatherRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val aladhanApiService: AladhanApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.aladhan.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AladhanApiService::class.java)
    }

    private val alQuranApiService: AlQuranApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.alquran.cloud/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AlQuranApiService::class.java)
    }

    private val weatherApiService: WeatherApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(WeatherApiService::class.java)
    }

    private val database: MiqatDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            MiqatDatabase::class.java,
            "miqat_database"
        )
            .addMigrations(MiqatDatabase.MIGRATION_1_2, MiqatDatabase.MIGRATION_2_3)
            .build()
    }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }

    val locationHelper: LocationHelper by lazy {
        LocationHelper(appContext)
    }

    val prayerTimesRepository: PrayerTimesRepository by lazy {
        PrayerTimesRepository(appContext, aladhanApiService)
    }

    val weatherRepository: WeatherRepository by lazy {
        WeatherRepository(appContext, weatherApiService, preferencesRepository)
    }

    val quranRepository: QuranRepository by lazy {
        QuranRepository(appContext, database.quranDao(), alQuranApiService)
    }

    val dhikrRepository: com.example.data.repository.DhikrRepository by lazy {
        com.example.data.repository.DhikrRepository(database.dhikrDao())
    }

    val quranAudioManager: com.example.audio.QuranAudioManager by lazy {
        com.example.audio.QuranAudioManager(appContext)
    }

    val adhanAudioManager: com.example.audio.AdhanAudioManager by lazy {
        com.example.audio.AdhanAudioManager(appContext)
    }

    val appUpdateRepository: com.example.update.AppUpdateManagerRepository by lazy {
        com.example.update.AppUpdateManagerRepository(
            context = appContext,
            okHttpClient = okHttpClient,
            preferencesRepository = preferencesRepository
        )
    }
}
