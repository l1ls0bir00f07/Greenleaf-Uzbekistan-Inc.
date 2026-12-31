package com.example.location

import android.location.Address
import com.example.data.AppLanguage
import org.json.JSONObject
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot

private val PLUS_CODE_REGEX =
    Regex("\\b[23456789CFGHJMPQRVWX]{2,8}\\+[23456789CFGHJMPQRVWX]{2,5}\\b", RegexOption.IGNORE_CASE)
private val POSTAL_CODE_REGEX = Regex("^\\d{5,6}$")
private val HOUSE_NUMBER_ONLY_REGEX = Regex(
    "^\\d{1,4}([a-zA-Zа-яА-ЯёЁ]{1,2})?(\\s*[/\\-]\\s*[0-9a-zA-Zа-яА-ЯёЁ]{1,4})?$"
)
private val HOUSE_PREFIX_STRIP_REGEX = Regex(
    "^(?:дом|д\\.?|uy|уй|№|no\\.?|#)\\s*",
    RegexOption.IGNORE_CASE
)
private val HOUSE_SUFFIX_STRIP_REGEX = Regex(
    "\\s*(?:-?\\s*uy|-?\\s*уй|-?\\s*дом)$",
    RegexOption.IGNORE_CASE
)
private val STREET_KEYWORD_REGEX = Regex(
    "(?:\\bул\\.?|\\bулица|\\bпр\\.?|\\bпросп\\.?|\\bпроспект|\\bпер\\.?|\\bпереулок|\\bпроезд|\\bтупик|" +
        "\\bбульвар|\\bб-р|\\bшоссе|\\bнаб\\.?|\\bпл\\.?|\\bплощадь|\\bмассив|\\bквартал|\\bм-в|\\bмавзе|" +
        "\\bмахалля|\\bмфй|\\bmfy|\\bko['‘’`]?chasi|\\bshoh\\s+ko['‘’`]?chasi|\\btor\\s+ko['‘’`]?cha|" +
        "\\bberk\\s+ko['‘’`]?cha|\\bprospekt|\\bmavzesi|\\bkvartal|\\bкўчаси|\\bтор\\s+кўча|\\bшоҳ\\s+кўча)",
    RegexOption.IGNORE_CASE
)
private val TRAILING_HOUSE_REGEX = Regex(
    "^(.+?)\\s+(?:(?:дом|д\\.?|№)\\s*)?(\\d{1,4}[a-zA-Zа-яА-ЯёЁ]{0,2}(?:[/\\-]\\d{1,3}[a-zA-Zа-яА-ЯёЁ]{0,2})?)(?:\\s*-?\\s*uy)?$",
    RegexOption.IGNORE_CASE
)
private val DISTRICT_KEYWORD_REGEX = Regex(
    "(?:\\bр-н\\b|\\bрайон|\\btumani\\b|\\btuman\\b|\\bтумани|\\bтуман|\\bмикрорайон|\\bмкр\\.?|\\bквартал|\\bмассив|\\bmavze)",
    RegexOption.IGNORE_CASE
)

private val EXACT_REGION_OR_COUNTRY_NAMES = setOf(
    "узбекистан", "uzbekistan", "o'zbekiston", "o‘zbekiston", "o`zbekiston", "ўзбекистон",
    "республика узбекистан", "o'zbekiston respublikasi", "o‘zbekiston respublikasi",
    "республика каракалпакстан", "каракалпакстан", "qoraqalpog'iston", "qoraqalpog‘iston",
    "qoraqalpog'iston respublikasi", "qoraqalpog‘iston respublikasi", "qaraqalpaqstan",
    "karakalpakstan", "republic of karakalpakstan",
    "ташкентская область", "самаркандская область", "бухарская область", "ферганская область",
    "наманганская область", "андижанская область", "хорезмская область", "навоийская область",
    "кашкадарьинская область", "сурхандарьинская область", "джизакская область", "сырдарьинская область"
)

private val ADMIN_REGION_SUFFIX_REGEX = Regex(
    "(?:\\s+область|\\s+обл\\.?|\\s+вилояти|\\s+вилоят|\\s+viloyati|\\s+viloyat|\\s+respublikasi|\\s+республикаси|\\s+region|\\s+province)$",
    RegexOption.IGNORE_CASE
)
private val ADMIN_REGION_PREFIX_REGEX = Regex(
    "^(?:республика\\s+|respublika\\s+)",
    RegexOption.IGNORE_CASE
)

private val TASHKENT_ALIASES = setOf("ташкент", "toshkent", "tashkent", "toshkent shahri", "город ташкент")

data class AddressComponents(
    val city: String? = null,
    val district: String? = null,
    val street: String? = null,
    val house: String? = null
) {
    val hasHouse: Boolean get() = !house.isNullOrBlank()
    val hasStreet: Boolean get() = !street.isNullOrBlank()
    val hasDistrict: Boolean get() = !district.isNullOrBlank()
    val hasCity: Boolean get() = !city.isNullOrBlank()
    val isComplete: Boolean get() = hasCity && hasDistrict && hasStreet && hasHouse

    val completenessScore: Int
        get() = (if (hasHouse) 4 else 0) +
            (if (hasStreet) 3 else 0) +
            (if (hasDistrict) 2 else 0) +
            (if (hasCity) 1 else 0)

    fun toFormattedAddress(lang: AppLanguage, fallbackCity: String): String {
        val finalCity = city?.takeIf { it.isNotBlank() } ?: fallbackCity
        val formattedHouse = formatHouseLabel(house, lang)
        return formatStructuredAddress(
            city = finalCity,
            district = district,
            street = street,
            house = formattedHouse
        ).ifBlank { cleanAddressToken(finalCity) }
    }
}

fun isPlusCode(token: String): Boolean {
    val t = token.trim()
    return t.isNotEmpty() && PLUS_CODE_REGEX.containsMatchIn(t) &&
        PLUS_CODE_REGEX.replace(t, "").replace(Regex("[\\s,]+"), "").isEmpty()
}

internal fun isRegionOrCountry(token: String): Boolean {
    val lower = token.trim().lowercase(Locale.ROOT)
    if (lower.isBlank()) return true
    if (POSTAL_CODE_REGEX.matches(lower)) return true
    if (EXACT_REGION_OR_COUNTRY_NAMES.contains(lower)) return true
    // Never discard genuine street or district names such as "ул. Республиканская" or "ул. Узбекистанская"
    if (STREET_KEYWORD_REGEX.containsMatchIn(lower)) return false
    if (ADMIN_REGION_PREFIX_REGEX.containsMatchIn(lower)) return true
    if (ADMIN_REGION_SUFFIX_REGEX.containsMatchIn(lower)) return true
    return false
}

internal fun cleanAddressToken(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return PLUS_CODE_REGEX.replace(raw, "")
        .replace(Regex("\\s{2,}"), " ")
        .trim(' ', ',', ';', '-')
}

internal fun normalizeCityToken(raw: String?): String? {
    val cleaned = cleanAddressToken(raw)
        .replace(Regex("^(?:город|г\\.|шахар|shahar)\\s+", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s+(?:шаҳри|шахри|shahri|city)$", RegexOption.IGNORE_CASE), "")
        .trim()
    if (cleaned.isBlank() || isPlusCode(cleaned) || isRegionOrCountry(cleaned)) return null
    return cleaned
}

/**
 * Validates and extracts a clean house/building number (e.g. "12", "14А", "15/2", "7Б-1").
 * Rejects Plus Codes, 5–6 digit postal codes, street names, and city names.
 */
fun extractHouseFromFeatureName(raw: String?): String? {
    val cleaned = cleanAddressToken(raw)
    if (cleaned.isBlank() || isPlusCode(cleaned) || POSTAL_CODE_REGEX.matches(cleaned)) return null
    val stripped = cleaned
        .replace(HOUSE_PREFIX_STRIP_REGEX, "")
        .replace(HOUSE_SUFFIX_STRIP_REGEX, "")
        .replace(Regex("\\s+"), "")
        .trim(' ', ',', '.')
    if (stripped.isBlank() || POSTAL_CODE_REGEX.matches(stripped)) return null
    return stripped.takeIf { HOUSE_NUMBER_ONLY_REGEX.matches(it) }
}

/**
 * Formats a house number consistently according to language while avoiding double prefixes.
 */
fun formatHouseLabel(raw: String?, lang: AppLanguage): String? {
    val cleaned = cleanAddressToken(raw)
    if (cleaned.isBlank() || isPlusCode(cleaned)) return null
    val normalized = extractHouseFromFeatureName(cleaned)
    val base = normalized ?: cleaned
        .replace(HOUSE_PREFIX_STRIP_REGEX, "")
        .replace(HOUSE_SUFFIX_STRIP_REGEX, "")
        .trim(' ', ',', '.')
    if (base.isBlank() || isPlusCode(base)) return null
    return if (lang == AppLanguage.UZ) "$base-uy" else "д. $base"
}

/**
 * Formats an address strictly as: Город, Район, Улица, Дом.
 * Strips Google Plus Codes, region/republic/country suffixes, postal codes, and duplicates.
 */
fun formatStructuredAddress(
    city: String?,
    district: String? = null,
    street: String? = null,
    house: String? = null
): String {
    val ordered = listOfNotNull(city, district, street, house)
    val seen = mutableSetOf<String>()
    val parts = mutableListOf<String>()
    for (raw in ordered) {
        val cleaned = cleanAddressToken(raw)
        if (cleaned.isBlank() || isPlusCode(cleaned) || isRegionOrCountry(cleaned)) continue
        val key = cleaned.lowercase(Locale.ROOT)
        if (seen.add(key)) {
            parts.add(cleaned)
        }
    }
    return parts.joinToString(", ")
}

/**
 * Cleans an arbitrary raw address line (e.g. "Нукус, FJG2+WH6, Нукус, Республика Каракалпакстан, Узбекистан")
 * into concise deduplicated components without Plus Codes, regions, or country names.
 */
fun stripPlusCodesAndCountry(raw: String, cityFallback: String? = null): String {
    if (raw.isBlank()) return cleanAddressToken(cityFallback)
    val seen = mutableSetOf<String>()
    val parts = mutableListOf<String>()
    val rawParts = raw.split(",")
    for (token in rawParts) {
        val cleaned = cleanAddressToken(token)
        if (cleaned.isBlank() || isPlusCode(cleaned) || isRegionOrCountry(cleaned)) continue
        val key = cleaned.lowercase(Locale.ROOT)
        if (seen.add(key)) {
            parts.add(cleaned)
        }
    }
    if (parts.isEmpty() && !cityFallback.isNullOrBlank()) {
        return cleanAddressToken(cityFallback)
    }
    return parts.joinToString(", ")
}

fun formatAddressForDisplay(city: String, fullAddress: String): String {
    val cleanedFull = stripPlusCodesAndCountry(fullAddress, city)
    val cleanedCity = cleanAddressToken(city)
    if (cleanedFull.isBlank()) return cleanedCity
    if (cleanedCity.isBlank()) return cleanedFull
    return if (cleanedFull.startsWith(cleanedCity, ignoreCase = true)) {
        cleanedFull
    } else {
        "$cleanedCity, $cleanedFull"
    }
}

/**
 * Merges two [AddressComponents] candidates, keeping the richest non-blank street+house
 * pair while preserving city and district from whichever source provides them.
 */
fun mergeAddressComponents(primary: AddressComponents, secondary: AddressComponents): AddressComponents {
    val city = primary.city?.takeIf { it.isNotBlank() }
        ?: secondary.city?.takeIf { it.isNotBlank() }

    val primaryDistrict = primary.district?.takeIf {
        it.isNotBlank() && !it.equals(city, ignoreCase = true)
    }
    val secondaryDistrict = secondary.district?.takeIf {
        it.isNotBlank() && !it.equals(city, ignoreCase = true)
    }
    val district = primaryDistrict ?: secondaryDistrict

    val primaryStreet = primary.street?.takeIf {
        it.isNotBlank() && !it.equals(city, ignoreCase = true)
    }
    val secondaryStreet = secondary.street?.takeIf {
        it.isNotBlank() && !it.equals(city, ignoreCase = true)
    }

    val (street, house) = when {
        !primaryStreet.isNullOrBlank() && !primary.house.isNullOrBlank() ->
            primaryStreet to primary.house
        !secondaryStreet.isNullOrBlank() && !secondary.house.isNullOrBlank() ->
            secondaryStreet to secondary.house
        else -> (primaryStreet ?: secondaryStreet) to (primary.house?.takeIf { it.isNotBlank() }
            ?: secondary.house?.takeIf { it.isNotBlank() })
    }

    return AddressComponents(
        city = city,
        district = district,
        street = street,
        house = house
    )
}

internal fun extractStreetAndHouseFromLine(
    line: String,
    city: String?,
    district: String?
): Pair<String?, String?> {
    if (line.isBlank()) return null to null
    val tokens = line.split(",")
        .map(::cleanAddressToken)
        .filter { it.isNotBlank() && !isPlusCode(it) && !isRegionOrCountry(it) }
        .filter { t ->
            !t.equals(city, ignoreCase = true) &&
                !t.equals(district, ignoreCase = true)
        }

    var street: String? = null
    var house: String? = null

    for (token in tokens) {
        if (house == null) {
            val onlyHouse = extractHouseFromFeatureName(token)
            if (onlyHouse != null) {
                house = onlyHouse
                continue
            }
        }
        val trailingMatch = TRAILING_HOUSE_REGEX.matchEntire(token)
        if (trailingMatch != null) {
            val candidateStreet = cleanAddressToken(trailingMatch.groupValues[1])
            val candidateHouse = extractHouseFromFeatureName(trailingMatch.groupValues[2])
            if (candidateHouse != null && candidateStreet.isNotBlank() && !DISTRICT_KEYWORD_REGEX.containsMatchIn(candidateStreet)) {
                if (street == null) street = candidateStreet
                if (house == null) house = candidateHouse
                continue
            }
        }
        if (street == null && STREET_KEYWORD_REGEX.containsMatchIn(token)) {
            street = token
            continue
        }
        if (street == null && !DISTRICT_KEYWORD_REGEX.containsMatchIn(token)) {
            street = token
        }
    }
    return street to house
}

internal fun extractComponentsFromAndroidAddress(addr: Address, fallbackCity: String): AddressComponents {
    val city = normalizeCityToken(addr.locality)
        ?: normalizeCityToken(addr.subAdminArea)
        ?: normalizeCityToken(addr.adminArea)?.takeIf { TASHKENT_ALIASES.contains(it.lowercase(Locale.ROOT)) }
        ?: normalizeCityToken(fallbackCity)
        ?: cleanAddressToken(fallbackCity)

    val district = listOfNotNull(addr.subLocality, addr.subAdminArea)
        .map(::cleanAddressToken)
        .firstOrNull {
            it.isNotBlank() && !it.equals(city, ignoreCase = true) &&
                !isPlusCode(it) && !isRegionOrCountry(it)
        }

    var street = addr.thoroughfare?.let(::cleanAddressToken)
        ?.takeIf { it.isNotBlank() && !isPlusCode(it) && !isRegionOrCountry(it) && !it.equals(city, true) }

    var house = extractHouseFromFeatureName(addr.subThoroughfare)
        ?: addr.subThoroughfare?.let(::cleanAddressToken)
            ?.takeIf { it.isNotBlank() && !isPlusCode(it) && !POSTAL_CODE_REGEX.matches(it) }
        ?: extractHouseFromFeatureName(addr.featureName)

    if (street == null || house == null) {
        val (lineStreet, lineHouse) = extractStreetAndHouseFromLine(
            line = addr.getAddressLine(0).orEmpty(),
            city = city,
            district = district
        )
        if (street == null && lineStreet != null) street = lineStreet
        if (house == null && lineHouse != null) house = lineHouse
    }

    // Handle cases where Android puts "ул. Навои 15" inside thoroughfare
    if (street != null && house == null) {
        val match = TRAILING_HOUSE_REGEX.matchEntire(street)
        if (match != null) {
            val s = cleanAddressToken(match.groupValues[1])
            val h = extractHouseFromFeatureName(match.groupValues[2])
            if (s.isNotBlank() && h != null) {
                street = s
                house = h
            }
        }
    }

    return AddressComponents(
        city = city.ifBlank { null },
        district = district,
        street = street,
        house = house
    )
}

/**
 * Parses an OpenStreetMap Nominatim JSON object (either `/reverse` or `/search` item)
 * into structured [AddressComponents] covering both Tashkent and regional Uzbekistan towns/villages.
 */
fun parseNominatimAddressJson(root: JSONObject, fallbackCity: String? = null): AddressComponents {
    val addr = root.optJSONObject("address") ?: return AddressComponents(city = fallbackCity)

    fun firstValid(vararg keys: String): String? {
        for (k in keys) {
            val v = cleanAddressToken(addr.optString(k, ""))
            if (v.isNotBlank() && !isPlusCode(v) && !isRegionOrCountry(v)) {
                return v
            }
        }
        return null
    }

    val stateVal = cleanAddressToken(addr.optString("state", ""))
    val cityFromState = stateVal.takeIf { TASHKENT_ALIASES.contains(it.lowercase(Locale.ROOT)) }

    val city = normalizeCityToken(
        firstValid("city", "town", "village", "municipality", "hamlet")
            ?: cityFromState
            ?: fallbackCity
    ) ?: fallbackCity

    val districtCandidates = listOf(
        "city_district", "suburb", "borough", "district", "quarter", "neighbourhood", "county", "state_district"
    ).mapNotNull { key ->
        cleanAddressToken(addr.optString(key, ""))
            .takeIf { it.isNotBlank() && !isPlusCode(it) && !isRegionOrCountry(it) && !it.equals(city, true) }
    }
    val district = districtCandidates.firstOrNull { DISTRICT_KEYWORD_REGEX.containsMatchIn(it) }
        ?: districtCandidates.firstOrNull()

    val street = firstValid(
        "road", "pedestrian", "residential", "living_street", "street", "footway", "path", "square", "place"
    )?.takeIf { !it.equals(city, true) }
        ?: districtCandidates.firstOrNull {
            !it.equals(district, true) && !it.equals(city, true)
        }
        ?: firstValid("amenity", "shop", "building", "tourism", "office")
            ?.takeIf { !it.equals(city, true) && !it.equals(district, true) && extractHouseFromFeatureName(it) == null }

    val houseRaw = cleanAddressToken(addr.optString("house_number", ""))
        .ifBlank { extractHouseFromFeatureName(addr.optString("house_name", "")).orEmpty() }
        .ifBlank { extractHouseFromFeatureName(root.optString("name", "")).orEmpty() }
    val house = extractHouseFromFeatureName(houseRaw)
        ?: houseRaw.takeIf { it.isNotBlank() && !isPlusCode(it) && !POSTAL_CODE_REGEX.matches(it) }

    return AddressComponents(
        city = city?.takeIf { it.isNotBlank() },
        district = district,
        street = street,
        house = house
    )
}

/**
 * Parses an Overpass API response searching around `(targetLat, targetLon)` and selects the
 * closest real building/node that carries `addr:housenumber` within [maxDistanceMeters].
 */
fun parseOverpassNearestBuilding(
    root: JSONObject,
    targetLat: Double,
    targetLon: Double,
    maxDistanceMeters: Double = 65.0
): AddressComponents? {
    val elements = root.optJSONArray("elements") ?: return null
    val cosLat = cos(Math.toRadians(targetLat))

    data class Candidate(val distanceMeters: Double, val components: AddressComponents)

    val candidates = mutableListOf<Candidate>()
    for (i in 0 until elements.length()) {
        val el = elements.optJSONObject(i) ?: continue
        val tags = el.optJSONObject("tags") ?: continue
        val rawHouse = cleanAddressToken(tags.optString("addr:housenumber", ""))
        if (rawHouse.isBlank() || isPlusCode(rawHouse) || POSTAL_CODE_REGEX.matches(rawHouse)) continue

        val centerObj = el.optJSONObject("center")
        val lat = if (el.has("lat")) el.optDouble("lat", Double.NaN)
        else centerObj?.optDouble("lat", Double.NaN) ?: Double.NaN
        val lon = if (el.has("lon")) el.optDouble("lon", Double.NaN)
        else centerObj?.optDouble("lon", Double.NaN) ?: Double.NaN
        if (lat.isNaN() || lon.isNaN()) continue

        val dLatMeters = (lat - targetLat) * 111_320.0
        val dLonMeters = (lon - targetLon) * 111_320.0 * cosLat
        val distance = hypot(dLatMeters, dLonMeters)
        if (distance > maxDistanceMeters) continue

        val city = normalizeCityToken(tags.optString("addr:city", ""))
        val district = cleanAddressToken(
            tags.optString("addr:suburb", "").ifBlank { tags.optString("addr:district", "") }
        ).takeIf { it.isNotBlank() && !isPlusCode(it) && !isRegionOrCountry(it) && !it.equals(city, true) }

        val street = cleanAddressToken(
            tags.optString("addr:street", "").ifBlank { tags.optString("addr:place", "") }
        ).takeIf { it.isNotBlank() && !isPlusCode(it) && !isRegionOrCountry(it) && !it.equals(city, true) }

        val house = extractHouseFromFeatureName(rawHouse) ?: rawHouse
        candidates.add(
            Candidate(
                distanceMeters = distance,
                components = AddressComponents(
                    city = city,
                    district = district,
                    street = street,
                    house = house
                )
            )
        )
    }

    if (candidates.isEmpty()) return null
    val closest = candidates.minByOrNull { it.distanceMeters } ?: return null
    // If a building almost as close (within 10m) also carries addr:street while the nearest lacks it, prefer it
    val enriched = if (closest.components.street.isNullOrBlank()) {
        candidates
            .filter { !it.components.street.isNullOrBlank() && it.distanceMeters <= closest.distanceMeters + 10.0 }
            .minByOrNull { it.distanceMeters }
    } else null
    return enriched?.components ?: closest.components
}
