package com.example.data

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

@Immutable
data class OnlineCatalogPayload(
    val categories: List<CategoryItem>,
    val brands: List<BrandItem>,
    val products: List<ProductItem>,
    val homeBanners: List<HomeBannerItem>
)

/**
 * Network-only catalog fetcher for Guest Mode.
 * Loads strictly from the live backend API — never falls back to bundled offline seed data.
 */
object PublicCatalogClient {
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 12_000

    suspend fun fetchPublicCatalog(backendBaseUrl: String): Result<OnlineCatalogPayload> =
        withContext(Dispatchers.IO) {
            val cleanBase = backendBaseUrl.trim().trimEnd('/')
            if (!cleanBase.startsWith("https://") && !cleanBase.startsWith("http://")) {
                return@withContext Result.failure(IllegalStateException("Backend URL is not configured"))
            }
            var conn: HttpURLConnection? = null
            try {
                val url = URL("$cleanBase/api/v1/public/catalog")
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    useCaches = false
                    setRequestProperty("Cache-Control", "no-cache")
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("Catalog unavailable (HTTP $code)"))
                }
                val raw = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(raw)
                val categories = parseCategories(root.optJSONArray("categories"))
                val brands = parseBrands(root.optJSONArray("brands"))
                val products = parseProducts(root.optJSONArray("products"))
                val banners = parseBanners(root.optJSONArray("homeBanners"))
                Result.success(OnlineCatalogPayload(categories, brands, products, banners))
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                conn?.disconnect()
            }
        }

    private fun parseCategories(arr: JSONArray?): List<CategoryItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    CategoryItem(
                        id = o.optString("id"),
                        nameRu = o.optString("nameRu"),
                        nameUz = o.optString("nameUz"),
                        subtitleRu = o.optString("subtitleRu"),
                        subtitleUz = o.optString("subtitleUz"),
                        imageKey = o.optString("imageKey", "img_cat_cosmetics"),
                        sortOrder = o.optLong("sortOrder", 0L),
                        active = o.optBoolean("active", true)
                    )
                )
            }
        }
    }

    private fun parseBrands(arr: JSONArray?): List<BrandItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    BrandItem(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        taglineRu = o.optString("taglineRu"),
                        taglineUz = o.optString("taglineUz"),
                        sortOrder = o.optLong("sortOrder", 0L),
                        active = o.optBoolean("active", true)
                    )
                )
            }
        }
    }

    private fun parseProducts(arr: JSONArray?): List<ProductItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val specsArr = o.optJSONArray("specs")
                val specs = if (specsArr == null) emptyList() else buildList {
                    for (j in 0 until specsArr.length()) {
                        specsArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
                add(
                    ProductItem(
                        id = o.optString("id"),
                        nameRu = o.optString("nameRu"),
                        nameUz = o.optString("nameUz"),
                        brand = o.optString("brand"),
                        categoryId = o.optString("categoryId"),
                        descriptionRu = o.optString("descriptionRu"),
                        descriptionUz = o.optString("descriptionUz"),
                        priceUzs = o.optLong("priceUzs", 0L),
                        originalPriceUzs = o.optLong("originalPriceUzs", 0L),
                        stock = o.optLong("stock", 0L),
                        popularity = o.optLong("popularity", 0L),
                        imageKey = o.optString("imageKey", "img_hero_botanical"),
                        imageUrl = o.optString("imageUrl").takeIf { it.isNotBlank() && it != "null" },
                        specs = specs,
                        featuredTag = o.optString("featuredTag", "none"),
                        active = o.optBoolean("active", true)
                    )
                )
            }
        }
    }

    private fun parseBanners(arr: JSONArray?): List<HomeBannerItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    HomeBannerItem(
                        id = o.optString("id"),
                        kind = o.optString("kind", "hero"),
                        titleRu = o.optString("titleRu"),
                        titleUz = o.optString("titleUz"),
                        subtitleRu = o.optString("subtitleRu"),
                        subtitleUz = o.optString("subtitleUz"),
                        ctaLabelRu = o.optString("ctaLabelRu"),
                        ctaLabelUz = o.optString("ctaLabelUz"),
                        imageKey = o.optString("imageKey", "img_hero_botanical"),
                        imageUrl = o.optString("imageUrl").takeIf { it.isNotBlank() && it != "null" },
                        targetType = o.optString("targetType", "catalog"),
                        targetValue = o.optString("targetValue"),
                        sortOrder = o.optLong("sortOrder", 0L),
                        active = o.optBoolean("active", true),
                        bgColorHex = o.optString("bgColorHex"),
                        textColorHex = o.optString("textColorHex"),
                        buttonColorHex = o.optString("buttonColorHex"),
                        buttonTextColorHex = o.optString("buttonTextColorHex"),
                        badgeText = o.optString("badgeText"),
                        priceLabel = o.optString("priceLabel"),
                        oldPriceLabel = o.optString("oldPriceLabel"),
                        durationSec = o.optLong("durationSec", 5L).coerceIn(2L, 30L),
                        showDecorations = o.optBoolean("showDecorations", true),
                        displayFrequency = o.optString("displayFrequency", PromoDisplayFrequency.ONCE_PER_SESSION.code)
                    )
                )
            }
        }
    }
}
