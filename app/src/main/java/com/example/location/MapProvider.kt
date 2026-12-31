package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.activity.result.IntentSenderRequest
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.data.AppLanguage
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt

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
 * Multi-provider geocoding resolver targeting exact "Город, Район, Улица, Дом" precision
 * across Tashkent and all regions of Uzbekistan.
 *
 * Security & Reliability:
 * - Private HTTP Geocoder keys are NEVER embedded or called directly from the Android APK.
 * - Combines results by completeness score (house +4, street +3, district +2, city +1):
 *   1. Authenticated backend proxy ([BuildConfig.GREENLEAF_BACKEND_BASE_URL]) when configured.
 *   2. Android platform Geocoder (`maxResults = 5`, scoring all candidates).
 *   3. OpenStreetMap Nominatim (`zoom=18&addressdetails=1`, rate-limited & cached).
 *   4. Overpass API nearest building (`around:65m`) when the house number is still missing.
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

        val collected = mutableListOf<GeocodeSuggestion>()

        if (hasBackendProxy) {
            val proxyResults = runCatching {
                queryBackendProxyForward(cleanQuery, cityHint, lang)
            }.getOrDefault(emptyList())
            collected.addAll(proxyResults)
        }

        val androidResults = runCatching {
            queryAndroidGeocoder("$cityHint, $cleanQuery, Uzbekistan", cityHint, lang)
        }.getOrDefault(emptyList())
        collected.addAll(androidResults)

        if (collected.size < 4) {
            val nominatimResults = runCatching {
                queryNominatimForward(cleanQuery, cityHint, lang)
            }.getOrDefault(emptyList())
            collected.addAll(nominatimResults)
        }

        val merged = (collected + offlineMatches)
            .distinctBy { it.title.lowercase(Locale.ROOT) }
        merged.take(8)
    }

    override suspend fun reverseGeocode(
        point: GeoPoint,
        lang: AppLanguage
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val nearestCity = UzbekistanCitiesData.nearestCity(point)
        val fallbackCity = nearestCity.nameRu
        val cacheKey = reverseCacheKey(point, lang)

        synchronized(reverseCache) {
            reverseCache[cacheKey]?.let { return@withContext it }
        }

        var resolved = AddressComponents()

        if (hasBackendProxy) {
            val proxyComponents = runCatching {
                reverseBackendProxy(point, fallbackCity, lang)
            }.getOrNull()
            if (proxyComponents != null) {
                resolved = mergeAddressComponents(resolved, proxyComponents)
            }
        }

        if (!resolved.isComplete) {
            val androidComponents = runCatching {
                reverseAndroidGeocoder(point, fallbackCity, lang)
            }.getOrNull()
            if (androidComponents != null) {
                resolved = mergeAddressComponents(resolved, androidComponents)
            }
        }

        if (!resolved.hasHouse || !resolved.hasStreet) {
            val nominatimComponents = runCatching {
                reverseNominatim(point, fallbackCity, lang)
            }.getOrNull()
            if (nominatimComponents != null) {
                resolved = mergeAddressComponents(resolved, nominatimComponents)
            }
        }

        if (!resolved.hasHouse) {
            val overpassBuilding = runCatching {
                reverseOverpassNearestBuilding(point)
            }.getOrNull()
            if (overpassBuilding != null) {
                resolved = mergeAddressComponents(resolved, overpassBuilding)
            }
        }

        if (resolved.hasHouse || resolved.hasStreet || resolved.hasDistrict) {
            val finalCity = resolved.city?.takeIf { it.isNotBlank() } ?: fallbackCity
            val formatted = resolved.toFormattedAddress(lang, fallbackCity)
            val result = finalCity to formatted
            synchronized(reverseCache) {
                reverseCache[cacheKey] = result
            }
            return@withContext result
        }

        // Offline directory fallback (never fabricates fake house numbers)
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
            formatStructuredAddress(
                city = fallbackCity,
                district = baseLabel.takeIf { it.contains("р-н", true) || it.contains("tumani", true) },
                street = baseLabel.takeUnless { it.contains("р-н", true) || it.contains("tumani", true) }
            )
        } else {
            formatStructuredAddress(city = fallbackCity)
        }
        fallbackCity to addressText
    }

    private suspend fun getFirebaseIdToken(): String? {
        return runCatching {
            Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
        }.getOrNull()
    }

    private suspend fun queryBackendProxyForward(
        query: String,
        cityHint: String,
        lang: AppLanguage
    ): List<GeocodeSuggestion> {
        val token = getFirebaseIdToken() ?: return emptyList()
        val encodedQ = URLEncoder.encode(query, "UTF-8")
        val encodedCity = URLEncoder.encode(cityHint, "UTF-8")
        val url = URL("$backendBaseUrl/api/v1/geocode/forward?q=$encodedQ&city=$encodedCity&lang=${langCode(lang)}")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = PROXY_TIMEOUT_MS
            readTimeout = PROXY_TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $token")
        }
        return try {
            if (conn.responseCode !in 200..299) return emptyList()
            val body = conn.inputStream.bufferedReader().readText()
            val arr = JSONObject(body).optJSONArray("results") ?: return emptyList()
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val lat = obj.optDouble("latitude", Double.NaN)
                    val lon = obj.optDouble("longitude", Double.NaN)
                    if (lat.isNaN() || lon.isNaN()) continue

                    val objCity = obj.optString("city").ifBlank { cityHint }
                    val components = AddressComponents(
                        city = normalizeCityToken(objCity) ?: objCity,
                        district = obj.optString("district").takeIf { it.isNotBlank() },
                        street = obj.optString("street").takeIf { it.isNotBlank() },
                        house = obj.optString("house").takeIf { it.isNotBlank() }
                    )
                    val title = if (components.hasStreet || components.hasHouse) {
                        components.toFormattedAddress(lang, objCity)
                    } else {
                        stripPlusCodesAndCountry(obj.optString("title"), objCity)
                    }
                    if (title.isNotBlank()) {
                        add(
                            GeocodeSuggestion(
                                title = title,
                                subtitle = components.city ?: objCity,
                                city = components.city ?: objCity,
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

    private suspend fun reverseBackendProxy(
        point: GeoPoint,
        fallbackCity: String,
        lang: AppLanguage
    ): AddressComponents? {
        val token = getFirebaseIdToken() ?: return null
        val url = URL(
            "$backendBaseUrl/api/v1/geocode/reverse?lat=${point.latitude}&lon=${point.longitude}&lang=${langCode(lang)}"
        )
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = PROXY_TIMEOUT_MS
            readTimeout = PROXY_TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $token")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().readText()
            val json = JSONObject(body)
            val city = normalizeCityToken(json.optString("city"))
            val district = cleanAddressToken(json.optString("district")).ifBlank { null }
            val street = cleanAddressToken(json.optString("street")).ifBlank { null }
            val house = cleanAddressToken(json.optString("house")).ifBlank { null }

            if (street != null || house != null || district != null) {
                AddressComponents(
                    city = city ?: fallbackCity,
                    district = district,
                    street = street,
                    house = house
                )
            } else {
                val rawAddr = json.optString("address")
                if (rawAddr.isBlank()) return null
                val (parsedStreet, parsedHouse) = extractStreetAndHouseFromLine(rawAddr, city ?: fallbackCity, null)
                AddressComponents(
                    city = city ?: fallbackCity,
                    district = null,
                    street = parsedStreet,
                    house = parsedHouse
                )
            }
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun reverseNominatim(
        point: GeoPoint,
        fallbackCity: String,
        lang: AppLanguage
    ): AddressComponents? {
        throttleNominatim()
        val acceptLang = langCode(lang)
        val url = URL(
            "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${point.latitude}&lon=${point.longitude}" +
                "&zoom=18&addressdetails=1&accept-language=$acceptLang"
        )
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = OSM_CONNECT_TIMEOUT_MS
            readTimeout = OSM_READ_TIMEOUT_MS
            setRequestProperty("User-Agent", NOMINATIM_USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().readText()
            parseNominatimAddressJson(JSONObject(body), fallbackCity)
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun queryNominatimForward(
        query: String,
        cityHint: String,
        lang: AppLanguage
    ): List<GeocodeSuggestion> {
        throttleNominatim()
        val acceptLang = langCode(lang)
        val fullQuery = if (cityHint.isNotBlank() && !query.contains(cityHint, ignoreCase = true)) {
            "$cityHint, $query"
        } else query
        val encodedQ = URLEncoder.encode(fullQuery, "UTF-8")
        val url = URL(
            "https://nominatim.openstreetmap.org/search?format=jsonv2&countrycodes=uz&limit=6" +
                "&addressdetails=1&accept-language=$acceptLang&q=$encodedQ"
        )
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = OSM_CONNECT_TIMEOUT_MS
            readTimeout = OSM_READ_TIMEOUT_MS
            setRequestProperty("User-Agent", NOMINATIM_USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (conn.responseCode !in 200..299) return emptyList()
            val body = conn.inputStream.bufferedReader().readText()
            val arr = JSONArray(body)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                    val lon = obj.optString("lon").toDoubleOrNull() ?: continue
                    val components = parseNominatimAddressJson(obj, cityHint)
                    val resolvedCity = components.city ?: UzbekistanCitiesData.nearestCity(GeoPoint(lat, lon)).nameRu
                    val title = components.toFormattedAddress(lang, resolvedCity)
                    if (title.isNotBlank()) {
                        add(
                            GeocodeSuggestion(
                                title = title,
                                subtitle = resolvedCity,
                                city = resolvedCity,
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

    private fun reverseOverpassNearestBuilding(point: GeoPoint): AddressComponents? {
        val query = "[out:json][timeout:4];" +
            "(way[\"addr:housenumber\"](around:65,${point.latitude},${point.longitude});" +
            "node[\"addr:housenumber\"](around:65,${point.latitude},${point.longitude}););" +
            "out center tags 8;"
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = URL("https://overpass-api.de/api/interpreter?data=$encoded")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = OSM_CONNECT_TIMEOUT_MS
            readTimeout = OSM_READ_TIMEOUT_MS
            setRequestProperty("User-Agent", NOMINATIM_USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().readText()
            parseOverpassNearestBuilding(JSONObject(body), point.latitude, point.longitude, maxDistanceMeters = 65.0)
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun throttleNominatim() {
        nominatimMutex.withLock {
            val elapsed = System.currentTimeMillis() - lastNominatimRequestMs
            val remaining = MIN_NOMINATIM_INTERVAL_MS - elapsed
            if (remaining > 0) {
                delay(remaining)
            }
            lastNominatimRequestMs = System.currentTimeMillis()
        }
    }

    private fun langCode(lang: AppLanguage): String = if (lang == AppLanguage.UZ) "uz" else "ru"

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
                        title = formatStructuredAddress(city = cityName, street = localized),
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
                    title = if (query.isNotBlank()) formatStructuredAddress(city = anchor.nameRu, street = query) else anchor.nameRu,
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
        val locale = if (lang == AppLanguage.UZ) Locale.forLanguageTag("uz-UZ") else Locale.forLanguageTag("ru-UZ")
        val geocoder = Geocoder(context, locale)
        val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            awaitFromLocationName(geocoder, query, 5)
        } else {
            @Suppress("DEPRECATION")
            geocoder.getFromLocationName(query, 5).orEmpty()
        }
        return addresses.mapNotNull { addr ->
            val components = extractComponentsFromAndroidAddress(addr, fallbackCity)
            val resolvedCity = components.city ?: UzbekistanCitiesData.nearestCity(GeoPoint(addr.latitude, addr.longitude)).nameRu
            val formatted = components.toFormattedAddress(lang, resolvedCity)
            if (formatted.isBlank()) null
            else GeocodeSuggestion(
                title = formatted,
                subtitle = resolvedCity,
                city = resolvedCity,
                point = GeoPoint(addr.latitude, addr.longitude)
            )
        }.sortedByDescending { it.title.count { ch -> ch == ',' } }
    }

    private suspend fun reverseAndroidGeocoder(
        point: GeoPoint,
        fallbackCity: String,
        lang: AppLanguage
    ): AddressComponents? {
        if (!Geocoder.isPresent()) return null
        val locale = if (lang == AppLanguage.UZ) Locale.forLanguageTag("uz-UZ") else Locale.forLanguageTag("ru-UZ")
        val geocoder = Geocoder(context, locale)
        val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            awaitFromLocation(geocoder, point.latitude, point.longitude, 5)
        } else {
            @Suppress("DEPRECATION")
            geocoder.getFromLocation(point.latitude, point.longitude, 5).orEmpty()
        }
        if (addresses.isEmpty()) return null
        val parsed = addresses.map { extractComponentsFromAndroidAddress(it, fallbackCity) }
            .sortedByDescending { it.completenessScore }
        return parsed.reduce { acc, next -> mergeAddressComponents(acc, next) }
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

    companion object {
        private const val PROXY_TIMEOUT_MS = 4_500
        private const val OSM_CONNECT_TIMEOUT_MS = 4_000
        private const val OSM_READ_TIMEOUT_MS = 4_500
        private const val MIN_NOMINATIM_INTERVAL_MS = 1_050L
        private const val MAX_CACHE_ENTRIES = 120
        private const val NOMINATIM_USER_AGENT =
            "TAVEN-Marketplace/1.0 (https://greenleaf-uzbekistan-inc.onrender.com)"

        private val nominatimMutex = Mutex()
        @Volatile
        private var lastNominatimRequestMs: Long = 0L

        private val reverseCache = object : LinkedHashMap<String, Pair<String, String>>(MAX_CACHE_ENTRIES, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<String, String>>?): Boolean =
                size > MAX_CACHE_ENTRIES
        }

        private fun reverseCacheKey(point: GeoPoint, lang: AppLanguage): String {
            // Round to ~11m grid so micro-jitters reuse cached exact house numbers
            val latBucket = (point.latitude * 10_000.0).roundToInt()
            val lonBucket = (point.longitude * 10_000.0).roundToInt()
            return "$latBucket:$lonBucket:${lang.name}"
        }
    }
}

sealed interface LocationSettingsCheckResult {
    data object Enabled : LocationSettingsCheckResult
    data class ResolutionRequired(val intentSenderRequest: IntentSenderRequest) : LocationSettingsCheckResult
    data object Unavailable : LocationSettingsCheckResult
}

object LocationFetcher {

    fun hasForegroundLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    suspend fun checkLocationSettings(context: Context): LocationSettingsCheckResult =
        suspendCancellableCoroutine { cont ->
            val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10_000L)
                .setMinUpdateIntervalMillis(5_000L)
                .build()
            val settingsRequest = LocationSettingsRequest.Builder()
                .addLocationRequest(locationRequest)
                .setAlwaysShow(true)
                .build()
            LocationServices.getSettingsClient(context)
                .checkLocationSettings(settingsRequest)
                .addOnSuccessListener {
                    if (cont.isActive) cont.resume(LocationSettingsCheckResult.Enabled)
                }
                .addOnFailureListener { exception ->
                    if (!cont.isActive) return@addOnFailureListener
                    if (exception is ResolvableApiException) {
                        val req = IntentSenderRequest.Builder(exception.resolution).build()
                        cont.resume(LocationSettingsCheckResult.ResolutionRequired(req))
                    } else {
                        cont.resume(LocationSettingsCheckResult.Unavailable)
                    }
                }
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
