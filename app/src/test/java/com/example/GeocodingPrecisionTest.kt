package com.example

import com.example.data.AppLanguage
import com.example.location.AddressComponents
import com.example.location.extractHouseFromFeatureName
import com.example.location.formatHouseLabel
import com.example.location.formatStructuredAddress
import com.example.location.isPlusCode
import com.example.location.mergeAddressComponents
import com.example.location.parseNominatimAddressJson
import com.example.location.parseOverpassNearestBuilding
import com.example.location.stripPlusCodesAndCountry
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GeocodingPrecisionTest {

    @Test
    fun `parseNominatimAddressJson resolves Tashkent to full city district street house`() {
        val json = JSONObject(
            """
            {
              "name": "107",
              "address": {
                "house_number": "107",
                "road": "проспект Амира Темура",
                "city_district": "Юнусабадский район",
                "city": "Ташкент",
                "postcode": "100084",
                "country": "Узбекистан"
              }
            }
            """.trimIndent()
        )

        val components = parseNominatimAddressJson(json, fallbackCity = "Ташкент")
        assertTrue(components.isComplete)
        assertEquals(
            "Ташкент, Юнусабадский район, проспект Амира Темура, д. 107",
            components.toFormattedAddress(AppLanguage.RU, "Ташкент")
        )
        assertEquals(
            "Ташкент, Юнусабадский район, проспект Амира Темура, 107-uy",
            components.toFormattedAddress(AppLanguage.UZ, "Ташкент")
        )
    }

    @Test
    fun `parseNominatimAddressJson resolves regional Nukus and Fergana addresses`() {
        val nukusJson = JSONObject(
            """
            {
              "address": {
                "house_number": "24А",
                "road": "улица Бердаха",
                "suburb": "23-микрорайон",
                "town": "Нукус",
                "state": "Республика Каракалпакстан",
                "country": "Узбекистан"
              }
            }
            """.trimIndent()
        )

        val nukus = parseNominatimAddressJson(nukusJson, fallbackCity = "Нукус")
        assertEquals(
            "Нукус, 23-микрорайон, улица Бердаха, д. 24А",
            nukus.toFormattedAddress(AppLanguage.RU, "Нукус")
        )

        val ferganaJson = JSONObject(
            """
            {
              "address": {
                "house_number": "15/2",
                "residential": "улица Аль-Фергани",
                "county": "Ферганский район",
                "village": "Маргилан",
                "state": "Ферганская область",
                "country": "Узбекистан"
              }
            }
            """.trimIndent()
        )

        val fergana = parseNominatimAddressJson(ferganaJson, fallbackCity = "Фергана")
        assertEquals(
            "Маргилан, Ферганский район, улица Аль-Фергани, д. 15/2",
            fergana.toFormattedAddress(AppLanguage.RU, "Фергана")
        )
    }

    @Test
    fun `parseOverpassNearestBuilding picks closest building with house number within radius`() {
        val overpass = JSONObject(
            """
            {
              "elements": [
                {
                  "type": "way",
                  "center": { "lat": 41.3127, "lon": 69.2791 },
                  "tags": {
                    "addr:city": "Ташкент",
                    "addr:street": "проспект Амира Темура",
                    "addr:housenumber": "15"
                  }
                },
                {
                  "type": "way",
                  "center": { "lat": 41.31232, "lon": 69.27872 },
                  "tags": {
                    "addr:street": "улица Сайилгох",
                    "addr:housenumber": "7Б"
                  }
                },
                {
                  "type": "node",
                  "lat": 41.3200,
                  "lon": 69.2900,
                  "tags": {
                    "addr:street": "Далёкая улица",
                    "addr:housenumber": "99"
                  }
                }
              ]
            }
            """.trimIndent()
        )

        val nearest = parseOverpassNearestBuilding(overpass, 41.3123, 69.2787, maxDistanceMeters = 65.0)
        assertNotNull(nearest)
        assertEquals("7Б", nearest!!.house)
        assertEquals("улица Сайилгох", nearest.street)
    }

    @Test
    fun `mergeAddressComponents combines Android district with Overpass street and house`() {
        val android = AddressComponents(
            city = "Ташкент",
            district = "Чиланзарский район",
            street = null,
            house = null
        )
        val osm = AddressComponents(
            city = null,
            district = null,
            street = "улица Бунёдкор",
            house = "12"
        )
        val merged = mergeAddressComponents(android, osm)
        assertEquals(
            "Ташкент, Чиланзарский район, улица Бунёдкор, д. 12",
            merged.toFormattedAddress(AppLanguage.RU, "Ташкент")
        )
    }

    @Test
    fun `extractHouseFromFeatureName validates real house numbers and rejects garbage`() {
        assertEquals("12", extractHouseFromFeatureName("12"))
        assertEquals("14А", extractHouseFromFeatureName("д. 14А"))
        assertEquals("15/2", extractHouseFromFeatureName("15/2"))
        assertEquals("7A", extractHouseFromFeatureName("7A-uy"))
        assertNull(extractHouseFromFeatureName("FJG2+WH6"))
        assertNull(extractHouseFromFeatureName("100084"))
        assertNull(extractHouseFromFeatureName("Ташкент"))
        assertNull(extractHouseFromFeatureName("улица Навои"))
        assertTrue(isPlusCode("FJG2+WH6"))
        assertFalse(isPlusCode("14А"))
    }

    @Test
    fun `formatHouseLabel avoids double prefixes in Russian and Uzbek`() {
        assertEquals("д. 15", formatHouseLabel("15", AppLanguage.RU))
        assertEquals("д. 15", formatHouseLabel("д. 15", AppLanguage.RU))
        assertEquals("д. 14А", formatHouseLabel("дом 14А", AppLanguage.RU))
        assertEquals("15-uy", formatHouseLabel("15", AppLanguage.UZ))
        assertEquals("15-uy", formatHouseLabel("15-uy", AppLanguage.UZ))
    }

    @Test
    fun `region filter preserves real Uzbekistan street names containing similar words`() {
        assertEquals(
            "Карши, ул. Узбекистанская, д. 18",
            formatStructuredAddress(
                city = "Карши",
                street = "ул. Узбекистанская",
                house = "д. 18"
            )
        )
        assertEquals(
            "Ташкент, ул. Республиканская, д. 4",
            stripPlusCodesAndCountry("Ташкент, FJG2+WH6, ул. Республиканская, д. 4, Ташкентская область, Узбекистан")
        )
    }
}
