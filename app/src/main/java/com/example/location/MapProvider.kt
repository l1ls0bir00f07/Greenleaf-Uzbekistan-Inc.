package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.data.AppLanguage
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot

data class GeoPoint(
    val latitude: Double,
    val longitude: Double
) {
    fun formattedCoords(): String = String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
}

data class CityAnchor(
    val nameRu: String,
    val nameUz: String,
    val center: GeoPoint,
    val notablePlaces: List<Pair<String, GeoPoint>>
)

data class GeocodeSuggestion(
    val title: String,
    val subtitle: String,
    val city: String,
    val point: GeoPoint
)

object UzbekistanCitiesData {
    val anchors: List<CityAnchor> = listOf(
        CityAnchor(
            nameRu = "Ташкент",
            nameUz = "Toshkent",
            center = GeoPoint(41.3111, 69.2797),
            notablePlaces = listOf(
                "пр. Амира Темура / Amir Temur shoh ko'chasi" to GeoPoint(41.3123, 69.2787),
                "Чиланзарский р-н / Chilonzor tumani" to GeoPoint(41.2858, 69.2036),
                "Юнусабадский р-н / Yunusobod tumani" to GeoPoint(41.3672, 69.2869),
                "Мирзо-Улугбекский р-н / Mirzo Ulug'bek tumani" to GeoPoint(41.3385, 69.3345),
                "Яккасарайский р-н / Yakkasaroy tumani" to GeoPoint(41.2836, 69.2602),
                "Шайхантахурский р-н / Shayxontohur tumani" to GeoPoint(41.3219, 69.2421),
                "Сергелийский р-н / Sergeli tumani" to GeoPoint(41.2242, 69.2226)
            )
        ),
        CityAnchor(
            nameRu = "Самарканд",
            nameUz = "Samarqand",
            center = GeoPoint(39.6542, 66.9597),
            notablePlaces = listOf(
                "ул. Мирзо Улугбека / Mirzo Ulug'bek ko'chasi" to GeoPoint(39.6592, 66.9421),
                "площадь Регистан / Registon maydoni" to GeoPoint(39.6548, 66.9756),
                "ул. Рудаки / Rudakiy ko'chasi" to GeoPoint(39.6712, 66.9688)
            )
        ),
        CityAnchor(
            nameRu = "Бухара",
            nameUz = "Buxoro",
            center = GeoPoint(39.7747, 64.4286),
            notablePlaces = listOf(
                "ул. Бахоуддина Накшбанда / Bahouddin Naqshband ko'chasi" to GeoPoint(39.7745, 64.4234),
                "ул. Ислама Каримова / Islom Karimov ko'chasi" to GeoPoint(39.7662, 64.4321)
            )
        ),
        CityAnchor(
            nameRu = "Фергана",
            nameUz = "Farg'ona",
            center = GeoPoint(40.3864, 71.7864),
            notablePlaces = listOf(
                "ул. Аль-Фергани / Al-Farg'oniy ko'chasi" to GeoPoint(40.3879, 71.7841),
                "ул. Мустакиллик / Mustaqillik ko'chasi" to GeoPoint(40.3831, 71.7905)
            )
        ),
        CityAnchor(
            nameRu = "Наманган",
            nameUz = "Namangan",
            center = GeoPoint(41.0011, 71.6726),
            notablePlaces = listOf(
                "пр. Алишера Навои / Alisher Navoiy ko'chasi" to GeoPoint(41.0002, 71.6744),
                "ул. Бобура / Bobur shoh ko'chasi" to GeoPoint(40.9965, 71.6629)
            )
        ),
        CityAnchor(
            nameRu = "Андижан",
            nameUz = "Andijon",
            center = GeoPoint(40.7821, 72.3442),
            notablePlaces = listOf(
                "пр. Бобура / Bobur shoh ko'chasi" to GeoPoint(40.7834, 72.3471),
                "ул. Амира Темура / Amir Temur ko'chasi" to GeoPoint(40.7798, 72.3395)
            )
        ),
        CityAnchor(
            nameRu = "Нукус",
            nameUz = "Nukus",
            center = GeoPoint(42.4619, 59.6166),
            notablePlaces = listOf(
                "ул. Дустлик Гузари / Do'stlik guzari" to GeoPoint(42.4628, 59.6122),
                "пр. Бердаха / Berdaq shoh ko'chasi" to GeoPoint(42.4644, 59.6194)
            )
        ),
        CityAnchor(
            nameRu = "Карши",
            nameUz = "Qarshi",
            center = GeoPoint(38.8606, 65.7891),
            notablePlaces = listOf(
                "ул. Узбекистанская / O'zbekiston ko'chasi" to GeoPoint(38.8622, 65.7924)
            )
        ),
        CityAnchor(
            nameRu = "Навои",
            nameUz = "Navoiy",
            center = GeoPoint(40.0844, 65.3792),
            notablePlaces = listOf(
                "ул. Ислама Каримова / Islom Karimov ko'chasi" to GeoPoint(40.0875, 65.3752)
            )
        ),
        CityAnchor(
            nameRu = "Ургенч",
            nameUz = "Urganch",
            center = GeoPoint(41.5500, 60.6333),
            notablePlaces = listOf(
                "ул. Аль-Хорезми / Al-Xorazmiy ko'chasi" to GeoPoint(41.5532, 60.6311)
            )
        )
    )

    fun anchorForCity(city: String): CityAnchor =
        anchors.firstOrNull {
            it.nameRu.equals(city.trim(), ignoreCase = true) ||
                it.nameUz.equals(city.trim(), ignoreCase = true)
        } ?: anchors.first()

    fun nearestCity(point: GeoPoint): CityAnchor {
        return anchors.minByOrNull { anchor ->
            val dLat = anchor.center.latitude - point.latitude
            val dLon = (anchor.center.longitude - point.longitude) * cos(Math.toRadians(point.latitude))
            hypot(dLat, dLon)
        } ?: anchors.first()
    }
}

interface GeocodingService {
    suspend fun forwardGeocode(query: String, cityHint: String, lang: AppLanguage): List<GeocodeSuggestion>
    suspend fun reverseGeocode(point: GeoPoint, lang: AppLanguage): Pair<String, String>
}

/**
 * Security-hardened geocoding resolver.
 *
 * Notice:
 * - Private HTTP Geocoder keys are NEVER embedded or called directly from the Android APK.
 * - When [BuildConfig.GREENLEAF_BACKEND_BASE_URL] is configured (HTTPS), requests pass through
 *   the GREENLEAF backend geocoding proxy authenticated with a Firebase ID Token.
 * - Otherwise, resolves addresses locally via Android platform Geocoder (API 24..36) and the
 *   built-in Uzbekistan district/street directory without touching external secrets.
 */
class GreenleafGeoResolver(private val context: Context) : GeocodingService {
    private val backendBaseUrl: String = BuildConfig.GREENLEAF_BACKEND_BASE_URL.trim().trimEnd('/')

    val hasBackendProxy: Boolean
        get() = backendBaseUrl.startsWith("https://", ignoreCase = true) &&
            !backendBaseUrl.contains("greenleaf.invalid", ignoreCase = true)

    val hasYandexKey: Boolean
        get() = YandexMapKitManager.hasValidClientSdkKey()

    override suspend fun forwardGeocode(
        query: String,
        cityHint: String,
        lang: AppLanguage
    ): List<GeocodeSuggestion> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        val offlineMatches = searchLocalUzbekistan(cleanQuery, cityHint, lang)
        if (cleanQuery.length < 2) return@withContext offlineMatches

        if (hasBackendProxy) {
            val proxyResults = runCatching {
                queryBackendProxyForward(cleanQuery, cityHint)
            }.getOrDefault(emptyList())
            if (proxyResults.isNotEmpty()) {
                return@withContext (proxyResults + offlineMatches).distinctBy { it.title }
            }
        }

        val androidResults = runCatching {
            queryAndroidGeocoder("$cityHint, $cleanQuery, Uzbekistan", cityHint, lang)
        }.getOrDefault(emptyList())
        (androidResults + offlineMatches).distinctBy { it.title }
    }

    override suspend fun reverseGeocode(
        point: GeoPoint,
        lang: AppLanguage
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val nearestCity = UzbekistanCitiesData.nearestCity(point)
        val cityLabel = nearestCity.nameRu

        if (hasBackendProxy) {
            val proxyResolved = runCatching {
                reverseBackendProxy(point, cityLabel)
            }.getOrNull()
            if (proxyResolved != null && proxyResolved.second.isNotBlank()) {
                return@withContext proxyResolved
            }
        }

        val androidResolved = runCatching {
            reverseAndroidGeocoder(point, cityLabel, lang)
        }.getOrNull()
        if (androidResolved != null && androidResolved.second.isNotBlank()) {
            return@withContext androidResolved
        }

        // Deterministic Uzbekistan district/landmark fallback so map panning stays informative offline
        val nearestPlace = nearestCity.notablePlaces.minByOrNull { (_, p) ->
            hypot(p.latitude - point.latitude, p.longitude - point.longitude)
        }
        val distDeg = nearestPlace?.let { (_, p) ->
            hypot(p.latitude - point.latitude, p.longitude - point.longitude)
        } ?: 99.0

        val addressText = if (nearestPlace != null && distDeg < 0.045) {
            val baseLabel = if (lang == AppLanguage.UZ) {
                nearestPlace.first.substringAfter("/ ").trim()
            } else {
                nearestPlace.first.substringBefore(" /").trim()
            }
            val blockNum = ((abs(point.latitude * 10000).toInt() + abs(point.longitude * 10000).toInt()) % 88) + 1
            if (lang == AppLanguage.UZ) "$baseLabel, $blockNum-uy" else "$baseLabel, д. $blockNum"
        } else {
            val latDelta = ((point.latitude - nearestCity.center.latitude) * 111.0)
            val dir = if (latDelta >= 0) {
                if (lang == AppLanguage.UZ) "shimoliy hudud" else "северный ориентир"
            } else {
                if (lang == AppLanguage.UZ) "janubiy hudud" else "южный ориентир"
            }
            "$cityLabel, $dir (${point.formattedCoords()})"
        }
        cityLabel to addressText
    }

    private suspend fun getFirebaseIdToken(): String? {
        return runCatching {
            Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
        }.getOrNull()
    }

    private suspend fun queryBackendProxyForward(query: String, cityHint: String): List<GeocodeSuggestion> {
        val token = getFirebaseIdToken() ?: return emptyList()
        val encodedQ = URLEncoder.encode(query, "UTF-8")
        val encodedCity = URLEncoder.encode(cityHint, "UTF-8")
        val url = URL("$backendBaseUrl/api/v1/geocode/forward?q=$encodedQ&city=$encodedCity")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
            setRequestProperty("Authorization", "Bearer $token")
        }
        return try {
            if (conn.responseCode !in 200..299) return emptyList()
            val body = conn.inputStream.bufferedReader().readText()
            val arr = JSONObject(body).optJSONArray("results") ?: return emptyList()
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title")
                    val lat = obj.optDouble("latitude", Double.NaN)
                    val lon = obj.optDouble("longitude", Double.NaN)
                    if (title.isNotBlank() && !lat.isNaN() && !lon.isNaN()) {
                        add(
                            GeocodeSuggestion(
                                title = title,
                                subtitle = obj.optString("subtitle", cityHint),
                                city = obj.optString("city", cityHint),
                                point = GeoPoint(lat, lon)
                            )
                        )
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun reverseBackendProxy(point: GeoPoint, fallbackCity: String): Pair<String, String>? {
        val token = getFirebaseIdToken() ?: return null
        val url = URL("$backendBaseUrl/api/v1/geocode/reverse?lat=${point.latitude}&lon=${point.longitude}")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
            setRequestProperty("Authorization", "Bearer $token")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().readText()
            val address = JSONObject(body).optString("address")
            if (address.isBlank()) null else fallbackCity to address
        } finally {
            conn.disconnect()
        }
    }

    private fun searchLocalUzbekistan(
        query: String,
        cityHint: String,
        lang: AppLanguage
    ): List<GeocodeSuggestion> {
        val anchor = UzbekistanCitiesData.anchorForCity(cityHint)
        val candidates = mutableListOf<GeocodeSuggestion>()
        UzbekistanCitiesData.anchors.forEach { city ->
            val cityName = city.nameRu
            city.notablePlaces.forEach { (label, pt) ->
                val localized = if (lang == AppLanguage.UZ) {
                    label.substringAfter("/ ").trim()
                } else {
                    label.substringBefore(" /").trim()
                }
                if (query.isBlank() ||
                    localized.contains(query, ignoreCase = true) ||
                    cityName.contains(query, ignoreCase = true) ||
                    city.nameUz.contains(query, ignoreCase = true)
                ) {
                    candidates += GeocodeSuggestion(
                        title = localized,
                        subtitle = cityName,
                        city = cityName,
                        point = pt
                    )
                }
            }
        }
        return if (candidates.isNotEmpty()) {
            candidates.sortedByDescending { it.city.equals(anchor.nameRu, ignoreCase = true) }.take(8)
        } else {
            listOf(
                GeocodeSuggestion(
                    title = if (query.isNotBlank()) query else anchor.nameRu,
                    subtitle = anchor.nameRu,
                    city = anchor.nameRu,
                    point = anchor.center
                )
            )
        }
    }

    private suspend fun queryAndroidGeocoder(
        query: String,
        fallbackCity: String,
        lang: AppLanguage
    ): List<GeocodeSuggestion> {
        if (!Geocoder.isPresent()) return emptyList()
        val locale = if (lang == AppLanguage.UZ) Locale("uz", "UZ") else Locale("ru", "UZ")
        val geocoder = Geocoder(context, locale)
        val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            awaitFromLocationName(geocoder, query, 5)
        } else {
            @Suppress("DEPRECATION")
            geocoder.getFromLocationName(query, 5).orEmpty()
        }
        return addresses.mapNotNull { addr ->
            val street = listOfNotNull(addr.thoroughfare, addr.subThoroughfare, addr.featureName)
                .distinct()
                .joinToString(", ")
                .ifBlank { addr.getAddressLine(0).orEmpty() }
            if (street.isBlank()) null
            else GeocodeSuggestion(
                title = street,
                subtitle = addr.locality ?: fallbackCity,
                city = UzbekistanCitiesData.nearestCity(GeoPoint(addr.latitude, addr.longitude)).nameRu,
                point = GeoPoint(addr.latitude, addr.longitude)
            )
        }
    }

    private suspend fun reverseAndroidGeocoder(
        point: GeoPoint,
        fallbackCity: String,
        lang: AppLanguage
    ): Pair<String, String>? {
        if (!Geocoder.isPresent()) return null
        val locale = if (lang == AppLanguage.UZ) Locale("uz", "UZ") else Locale("ru", "UZ")
        val geocoder = Geocoder(context, locale)
        val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            awaitFromLocation(geocoder, point.latitude, point.longitude, 1)
        } else {
            @Suppress("DEPRECATION")
            geocoder.getFromLocation(point.latitude, point.longitude, 1).orEmpty()
        }
        val first = addresses.firstOrNull() ?: return null
        val city = first.locality ?: fallbackCity
        val street = listOfNotNull(first.thoroughfare, first.subThoroughfare)
            .distinct()
            .joinToString(", ")
            .ifBlank { first.getAddressLine(0).orEmpty() }
        return if (street.isBlank()) null else city to street
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private suspend fun awaitFromLocationName(
        geocoder: Geocoder,
        locationName: String,
        maxResults: Int
    ): List<Address> = suspendCancellableCoroutine { cont ->
        geocoder.getFromLocationName(locationName, maxResults, object : Geocoder.GeocodeListener {
            override fun onGeocode(addresses: MutableList<Address>) {
                if (cont.isActive) cont.resume(addresses)
            }

            override fun onError(errorMessage: String?) {
                if (cont.isActive) cont.resume(emptyList())
            }
        })
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private suspend fun awaitFromLocation(
        geocoder: Geocoder,
        lat: Double,
        lon: Double,
        maxResults: Int
    ): List<Address> = suspendCancellableCoroutine { cont ->
        geocoder.getFromLocation(lat, lon, maxResults, object : Geocoder.GeocodeListener {
            override fun onGeocode(addresses: MutableList<Address>) {
                if (cont.isActive) cont.resume(addresses)
            }

            override fun onError(errorMessage: String?) {
                if (cont.isActive) cont.resume(emptyList())
            }
        })
    }
}

object LocationFetcher {

    fun hasForegroundLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): Result<GeoPoint> {
        if (!hasForegroundLocationPermission(context)) {
            return Result.failure(SecurityException("Location permission not granted"))
        }
        val client = LocationServices.getFusedLocationProviderClient(context)
        return suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        if (cont.isActive) cont.resume(Result.success(GeoPoint(location.latitude, location.longitude)))
                    } else {
                        client.lastLocation
                            .addOnSuccessListener { last ->
                                if (!cont.isActive) return@addOnSuccessListener
                                if (last != null) {
                                    cont.resume(Result.success(GeoPoint(last.latitude, last.longitude)))
                                } else {
                                    cont.resume(Result.failure(IllegalStateException("Location unavailable")))
                                }
                            }
                            .addOnFailureListener { err ->
                                if (cont.isActive) cont.resume(Result.failure(err))
                            }
                    }
                }
                .addOnFailureListener { err ->
                    if (cont.isActive) cont.resume(Result.failure(err))
                }
        }
    }
}
