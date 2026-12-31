package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.domain.model.CityOption
import com.example.domain.model.NearbyMosqueInfo
import com.example.util.NetworkUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class LocationHelper(private val context: Context) {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun hasCoarseLocationPermission(): Boolean = hasLocationPermission()

    @SuppressLint("MissingPermission")
    suspend fun detectCurrentCity(): CityOption? = withContext(Dispatchers.IO) {
        if (!hasLocationPermission()) return@withContext null

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@withContext null

        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }

        var lastKnown: Location? = null
        for (provider in providers) {
            runCatching {
                if (locationManager.isProviderEnabled(provider)) {
                    val loc = locationManager.getLastKnownLocation(provider)
                    val prev = lastKnown
                    if (loc != null && (prev == null || loc.time > prev.time)) {
                        lastKnown = loc
                    }
                }
            }
        }

        val twoMinutesAgo = System.currentTimeMillis() - 120_000L
        val freshLocation = if (lastKnown == null || lastKnown.time < twoMinutesAgo) {
            requestFreshFix(locationManager, providers) ?: lastKnown
        } else {
            lastKnown
        }

        val location = freshLocation ?: return@withContext null
        val lat = location.latitude
        val lng = location.longitude
        val defaultTz = TimeZone.getDefault().id

        val resolved = resolveCityAndCountry(lat, lng, defaultTz)
        CityOption(
            nameAr = resolved.nameAr,
            countryAr = resolved.countryAr,
            latitude = lat,
            longitude = lng,
            timeZoneId = resolved.timeZoneId
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFreshFix(
        locationManager: LocationManager,
        providers: List<String>
    ): Location? {
        val activeProviders = providers.filter { provider ->
            provider != LocationManager.PASSIVE_PROVIDER &&
                runCatching { locationManager.isProviderEnabled(provider) }.getOrDefault(false)
        }
        if (activeProviders.isEmpty()) return null

        for (provider in activeProviders) {
            val loc = withTimeoutOrNull(4_500L) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val executor = Executors.newSingleThreadExecutor()
                    val signal = CancellationSignal()
                    suspendCancellableCoroutine<Location?> { cont ->
                        cont.invokeOnCancellation {
                            runCatching { signal.cancel() }
                            executor.shutdownNow()
                        }
                        runCatching {
                            locationManager.getCurrentLocation(provider, signal, executor) { result ->
                                executor.shutdown()
                                if (cont.isActive) cont.resume(result)
                            }
                        }.onFailure {
                            executor.shutdown()
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                } else {
                    requestSingleLegacyUpdate(locationManager, provider)
                }
            }
            if (loc != null) return loc
        }
        return null
    }

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    private suspend fun requestSingleLegacyUpdate(
        locationManager: LocationManager,
        provider: String
    ): Location? = suspendCancellableCoroutine { cont ->
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                runCatching { locationManager.removeUpdates(this) }
                if (cont.isActive) cont.resume(location)
            }
            @Deprecated("Deprecated in API 29")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }
        cont.invokeOnCancellation {
            runCatching { locationManager.removeUpdates(listener) }
        }
        runCatching {
            locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
        }.onFailure {
            if (cont.isActive) cont.resume(null)
        }
    }

    /**
     * Global search for ANY city, governorate, district, town, or village worldwide via Open-Meteo Geocoding API.
     */
    suspend fun searchGlobalPlaces(query: String): List<CityOption> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2 || !NetworkUtils.hasInternetConnection(context)) {
            return@withContext emptyList()
        }
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=15&language=ar&format=json"
        runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "ShawamilAlAman/2.0 (Android)")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@use emptyList()
                val json = JSONObject(body)
                val results = json.optJSONArray("results") ?: return@use emptyList()
                buildList {
                    for (i in 0 until results.length()) {
                        val item = results.optJSONObject(i) ?: continue
                        val name = item.optString("name").trim()
                        if (name.isEmpty()) continue
                        val admin1 = item.optString("admin1").trim()
                        val country = item.optString("country").trim()
                        val lat = item.optDouble("latitude", Double.NaN)
                        val lng = item.optDouble("longitude", Double.NaN)
                        val tz = item.optString("timezone").trim().ifEmpty { TimeZone.getDefault().id }
                        if (lat.isNaN() || lng.isNaN()) continue
                        val displayName = if (admin1.isNotEmpty() && !admin1.equals(name, ignoreCase = true)) {
                            "$name • $admin1"
                        } else {
                            name
                        }
                        add(
                            CityOption(
                                nameAr = displayName,
                                countryAr = country.ifEmpty { "عالمي" },
                                latitude = lat,
                                longitude = lng,
                                timeZoneId = tz
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private data class ResolvedRegion(
        val nameAr: String,
        val countryAr: String,
        val timeZoneId: String
    )

    private suspend fun resolveCityAndCountry(
        lat: Double,
        lng: Double,
        defaultTz: String
    ): ResolvedRegion {
        val offlineFallback = nearestBuiltInCityLabel(lat, lng, defaultTz)

        if (NetworkUtils.hasInternetConnection(context)) {
            if (Geocoder.isPresent()) {
                val geocoded = queryAndroidGeocoder(lat, lng)
                if (geocoded != null) {
                    return ResolvedRegion(
                        nameAr = geocoded.first,
                        countryAr = geocoded.second.ifBlank { offlineFallback.countryAr },
                        timeZoneId = offlineFallback.timeZoneId
                    )
                }
            }

            val bigData = queryBigDataCloudReverseGeocode(lat, lng)
            if (bigData != null) {
                return ResolvedRegion(
                    nameAr = bigData.first,
                    countryAr = bigData.second.ifBlank { offlineFallback.countryAr },
                    timeZoneId = offlineFallback.timeZoneId
                )
            }

            val nominatim = queryNominatimReverseGeocode(lat, lng)
            if (nominatim != null) {
                return ResolvedRegion(
                    nameAr = nominatim.first,
                    countryAr = nominatim.second.ifBlank { offlineFallback.countryAr },
                    timeZoneId = offlineFallback.timeZoneId
                )
            }
        }

        return offlineFallback
    }

    @Suppress("DEPRECATION")
    private suspend fun queryAndroidGeocoder(lat: Double, lng: Double): Pair<String, String>? {
        val geocoder = Geocoder(context, Locale.forLanguageTag("ar"))
        val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(4_000L) {
                suspendCancellableCoroutine { cont ->
                    runCatching {
                        geocoder.getFromLocation(lat, lng, 1) { addresses ->
                            if (cont.isActive) cont.resume(addresses.firstOrNull())
                        }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        } else {
            runCatching { geocoder.getFromLocation(lat, lng, 1)?.firstOrNull() }.getOrNull()
        }
        return formatAddressPair(address)
    }

    private fun formatAddressPair(addr: Address?): Pair<String, String>? {
        if (addr == null) return null
        val sub = addr.subLocality?.trim().orEmpty()
        val locality = addr.locality?.trim().orEmpty()
        val subAdmin = addr.subAdminArea?.trim().orEmpty()
        val admin = addr.adminArea?.trim().orEmpty()
        val country = addr.countryName?.trim().orEmpty()

        val primary = listOf(locality, sub, subAdmin, admin).firstOrNull { it.isNotEmpty() } ?: return null
        val secondaryRegion = listOf(admin, subAdmin).firstOrNull {
            it.isNotEmpty() && !it.equals(primary, ignoreCase = true)
        }.orEmpty()

        val display = if (secondaryRegion.isNotEmpty() && !primary.contains(secondaryRegion)) {
            "$primary • $secondaryRegion"
        } else {
            primary
        }
        return display to country
    }

    private fun queryBigDataCloudReverseGeocode(lat: Double, lng: Double): Pair<String, String>? {
        val url = String.format(
            Locale.US,
            "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=%.5f&longitude=%.5f&localityLanguage=ar",
            lat,
            lng
        )
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "ShawamilAlAman/2.0 (Android)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                val json = JSONObject(body)
                val city = json.optString("city").trim()
                val locality = json.optString("locality").trim()
                val principal = json.optString("principalSubdivision").trim()
                val country = json.optString("countryName").trim()

                val primary = listOf(locality, city, principal).firstOrNull { it.isNotEmpty() } ?: return@use null
                val region = listOf(city, principal).firstOrNull {
                    it.isNotEmpty() && !it.equals(primary, ignoreCase = true)
                }.orEmpty()
                val display = if (region.isNotEmpty()) "$primary • $region" else primary
                display to country
            }
        }.getOrNull()
    }

    private fun queryNominatimReverseGeocode(lat: Double, lng: Double): Pair<String, String>? {
        val url = String.format(
            Locale.US,
            "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=%.5f&lon=%.5f&accept-language=ar",
            lat,
            lng
        )
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "ShawamilAlAman/2.0 (Android)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                val addr = JSONObject(body).optJSONObject("address") ?: return@use null
                val city = listOf("city", "town", "village", "suburb", "county", "state")
                    .firstNotNullOfOrNull { key -> addr.optString(key).trim().takeIf { it.isNotEmpty() } }
                    ?: return@use null
                val state = addr.optString("state").trim()
                val country = addr.optString("country").trim()
                val display = if (state.isNotEmpty() && !state.equals(city, ignoreCase = true)) {
                    "$city • $state"
                } else {
                    city
                }
                display to country
            }
        }.getOrNull()
    }

    private fun nearestBuiltInCityLabel(lat: Double, lng: Double, defaultTz: String): ResolvedRegion {
        val nearest = BuiltInCitiesData.allRegions.minByOrNull { c ->
            haversineKm(lat, lng, c.latitude, c.longitude)
        } ?: return ResolvedRegion("موقعي الحالي", "إحداثيات محلية", defaultTz)

        val dist = haversineKm(lat, lng, nearest.latitude, nearest.longitude)
        val tz = if (dist <= 900.0) nearest.timeZoneId else defaultTz
        return when {
            dist <= 65.0 -> ResolvedRegion(nearest.nameAr, nearest.countryAr, tz)
            dist <= 260.0 -> ResolvedRegion("منطقة ${nearest.nameAr}", nearest.countryAr, tz)
            else -> ResolvedRegion(
                String.format(Locale.US, "منطقة (%.2f°, %.2f°)", lat, lng),
                "موقع GPS",
                defaultTz
            )
        }
    }

    suspend fun findNearbyMosques(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int = 3500
    ): List<NearbyMosqueInfo> = withContext(Dispatchers.IO) {
        if (!NetworkUtils.hasInternetConnection(context)) return@withContext emptyList()
        val query = String.format(
            Locale.US,
            "[out:json][timeout:6];(node[\"amenity\"=\"place_of_worship\"][\"religion\"=\"muslim\"](around:%d,%.5f,%.5f);way[\"amenity\"=\"place_of_worship\"][\"religion\"=\"muslim\"](around:%d,%.5f,%.5f););out center 8;",
            radiusMeters, latitude, longitude,
            radiusMeters, latitude, longitude
        )
        runCatching {
            val request = Request.Builder()
                .url("https://overpass-api.de/api/interpreter")
                .post("data=${URLEncoder.encode(query, "UTF-8")}".toRequestBody("application/x-www-form-urlencoded".toMediaType()))
                .header("User-Agent", "ShawamilAlAman/2.0 (Android)")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@use emptyList()
                val elements = JSONObject(body).optJSONArray("elements") ?: return@use emptyList()
                val found = mutableListOf<NearbyMosqueInfo>()
                for (i in 0 until elements.length()) {
                    val el = elements.optJSONObject(i) ?: continue
                    val tags = el.optJSONObject("tags")
                    val nameAr = tags?.optString("name:ar")?.trim().orEmpty()
                    val nameDefault = tags?.optString("name")?.trim().orEmpty()
                    val resolvedName = nameAr.ifEmpty { nameDefault }.ifEmpty { "مسجد قريب" }
                    val centerObj = el.optJSONObject("center")
                    val lat = centerObj?.optDouble("lat", Double.NaN)
                        ?: el.optDouble("lat", Double.NaN)
                    val lon = centerObj?.optDouble("lon", Double.NaN)
                        ?: el.optDouble("lon", Double.NaN)
                    if (lat.isNaN() || lon.isNaN()) continue
                    val distMeters = (haversineKm(latitude, longitude, lat, lon) * 1000.0)
                        .toInt()
                        .coerceAtLeast(10)
                    found.add(
                        NearbyMosqueInfo(
                            name = resolvedName,
                            distanceMeters = distMeters,
                            latitude = lat,
                            longitude = lon
                        )
                    )
                }
                found
                    .distinctBy { "${it.name}_${it.distanceMeters / 50}" }
                    .sortedBy { it.distanceMeters }
            }
        }.getOrDefault(emptyList())
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }
}
