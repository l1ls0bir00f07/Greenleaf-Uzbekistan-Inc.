package com.example.data

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Immutable
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppLanguage(val code: String, val label: String) {
    RU("ru", "Русский"),
    UZ("uz", "O'zbekcha");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: RU
    }
}

enum class ThemeMode(val code: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromCode(raw: String?): ThemeMode = when {
            raw.equals(DARK.code, ignoreCase = true) -> DARK
            else -> LIGHT
        }
    }
}

enum class UserRole(val code: String) {
    CUSTOMER("customer"),
    ADMIN("admin"),
    SUPER_ADMIN("super_admin");

    val isAdminTier: Boolean
        get() = this == ADMIN || this == SUPER_ADMIN

    companion object {
        fun fromCode(raw: String?): UserRole =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: CUSTOMER
    }
}

enum class AddressLabel(val code: String) {
    HOME("home"),
    WORK("work"),
    OTHER("other");

    fun localizedTitle(lang: AppLanguage): String = when (this) {
        HOME -> if (lang == AppLanguage.UZ) "Uy" else "Дом"
        WORK -> if (lang == AppLanguage.UZ) "Ish" else "Работа"
        OTHER -> if (lang == AppLanguage.UZ) "Boshqa" else "Другое"
    }

    companion object {
        fun fromCode(raw: String?): AddressLabel =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: HOME
    }
}

object LegalMetadata {
    const val TERMS_VERSION = "3.0"
    const val PRIVACY_VERSION = "3.0"
    const val LAST_UPDATED_ISO = "2026-12-16"
}

enum class OrderStatus(val code: String) {
    PENDING("pending"),
    CONFIRMED("confirmed"),
    PROCESSING("processing"),
    SHIPPED("shipped"),
    DELIVERED("delivered"),
    CANCELLED("cancelled");

    companion object {
        fun fromCode(raw: String?): OrderStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class FeaturedTag(val code: String) {
    BESTSELLER("bestseller"),
    NEW("new"),
    SPECIAL("special"),
    RECOMMENDED("recommended"),
    NONE("none");

    companion object {
        fun fromCode(raw: String?): FeaturedTag =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class HomeBannerKind(val code: String) {
    HERO("hero"),
    ANNOUNCEMENT("announcement"),
    STARTUP_STORY("startup_story"),
    STARTUP_SHEET("startup_sheet");

    val isStartupPromo: Boolean
        get() = this == STARTUP_STORY || this == STARTUP_SHEET

    companion object {
        fun fromCode(raw: String?): HomeBannerKind =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: HERO
    }
}

enum class HomeBannerTargetType(val code: String) {
    CATALOG("catalog"),
    CATEGORY("category"),
    BRAND("brand"),
    PRODUCT("product"),
    URL("url"),
    NONE("none");

    companion object {
        fun fromCode(raw: String?): HomeBannerTargetType =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: CATALOG
    }
}

enum class PromoDisplayFrequency(val code: String) {
    ONCE_PER_SESSION("once_per_session"),
    ONCE_PER_DAY("once_per_day"),
    ONCE_PER_USER("once_per_user"),
    ALWAYS("always");

    companion object {
        fun fromCode(raw: String?): PromoDisplayFrequency =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: ONCE_PER_SESSION
    }
}

enum class DeliveryMethod(val code: String) {
    DELIVERY("delivery"),
    PICKUP("pickup");

    companion object {
        fun fromCode(raw: String?): DeliveryMethod =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: DELIVERY
    }
}

enum class PaymentMethod(val code: String) {
    CASH("cash"),
    CARD("card"),
    ONLINE_PLACEHOLDER("online_placeholder");

    companion object {
        fun fromCode(raw: String?): PaymentMethod =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: ONLINE_PLACEHOLDER
    }
}

enum class SortOption {
    POPULAR,
    NEWEST,
    PRICE_ASC,
    PRICE_DESC
}

@Immutable
@Keep
@IgnoreExtraProperties
data class SavedAddress(
    val id: String = "",
    val labelType: String = "home",
    val customLabel: String = "",
    val city: String = "Ташкент",
    val fullAddress: String = "",
    val details: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val defaultAddress: Boolean = false
) {
    fun displayLabel(lang: AppLanguage): String =
        customLabel.trim().ifBlank { AddressLabel.fromCode(labelType).localizedTitle(lang) }

    fun formattedLine(lang: AppLanguage): String {
        val label = displayLabel(lang)
        val body = buildString {
            if (city.isNotBlank()) append(city.trim())
            if (fullAddress.isNotBlank()) {
                if (isNotEmpty()) append(", ")
                append(fullAddress.trim())
            }
            if (details.isNotBlank()) {
                append(" (")
                append(details.trim())
                append(")")
            }
        }
        return if (body.isBlank()) label else "$label: $body"
    }

    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "labelType" to labelType,
        "customLabel" to customLabel,
        "city" to city,
        "fullAddress" to fullAddress,
        "details" to details,
        "latitude" to latitude,
        "longitude" to longitude,
        "defaultAddress" to defaultAddress
    ).filterValues { it != null } as Map<String, Any>
}

@Immutable
@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val city: String = "Ташкент",
    val address: String = "",
    val savedAddresses: List<String> = emptyList(),
    val savedAddressEntries: List<SavedAddress> = emptyList(),
    val language: String = "ru",
    val darkMode: String = "light",
    val role: String = "customer",
    val ordersCount: Long = 0L,
    val totalSpentUzs: Long = 0L,
    val acceptedTerms: Boolean = true,
    val acceptedTermsVersion: String = "",
    val acceptedTermsAt: String = "",
    val avatarUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val userRole: UserRole
        get() = UserRole.fromCode(role)

    fun effectiveSavedAddresses(): List<SavedAddress> {
        if (savedAddressEntries.isNotEmpty()) return savedAddressEntries
        if (savedAddresses.isNotEmpty()) {
            return savedAddresses.mapIndexed { idx, raw ->
                SavedAddress(
                    id = "addr_legacy_$idx",
                    labelType = if (idx == 0) AddressLabel.HOME.code else AddressLabel.OTHER.code,
                    city = city.ifBlank { "Ташкент" },
                    fullAddress = raw,
                    defaultAddress = idx == 0
                )
            }
        }
        if (address.isNotBlank()) {
            return listOf(
                SavedAddress(
                    id = "addr_primary",
                    labelType = AddressLabel.HOME.code,
                    city = city.ifBlank { "Ташкент" },
                    fullAddress = address,
                    defaultAddress = true
                )
            )
        }
        return emptyList()
    }

    fun defaultSavedAddress(): SavedAddress? =
        effectiveSavedAddresses().let { list ->
            list.firstOrNull { it.defaultAddress } ?: list.firstOrNull()
        }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class CategoryItem(
    @DocumentId val id: String = "",
    val nameRu: String = "",
    val nameUz: String = "",
    val subtitleRu: String = "",
    val subtitleUz: String = "",
    val imageKey: String = "img_cat_cosmetics",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedName(lang: AppLanguage): String =
        if (lang == AppLanguage.UZ) nameUz.ifBlank { nameRu } else nameRu.ifBlank { nameUz }

    fun localizedSubtitle(lang: AppLanguage): String =
        if (lang == AppLanguage.UZ) subtitleUz.ifBlank { subtitleRu } else subtitleRu.ifBlank { subtitleUz }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class BrandItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val taglineRu: String = "",
    val taglineUz: String = "",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedTagline(lang: AppLanguage): String =
        if (lang == AppLanguage.UZ) taglineUz.ifBlank { taglineRu } else taglineRu.ifBlank { taglineUz }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class ProductItem(
    @DocumentId val id: String = "",
    val nameRu: String = "",
    val nameUz: String = "",
    val brand: String = "",
    val categoryId: String = "",
    val descriptionRu: String = "",
    val descriptionUz: String = "",
    val priceUzs: Long = 0L,
    val originalPriceUzs: Long = 0L,
    val stock: Long = 0L,
    val popularity: Long = 0L,
    val imageKey: String = "img_hero_botanical",
    val imageUrl: String? = null,
    val specs: List<String> = emptyList(),
    val featuredTag: String = "none",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val discountPercent: Int
        get() = if (originalPriceUzs > priceUzs && originalPriceUzs > 0L) {
            (((originalPriceUzs - priceUzs) * 100L) / originalPriceUzs).toInt().coerceIn(1, 95)
        } else 0

    val hasDiscount: Boolean
        get() = discountPercent > 0

    fun localizedName(lang: AppLanguage): String =
        if (lang == AppLanguage.UZ) nameUz.ifBlank { nameRu } else nameRu.ifBlank { nameUz }

    fun localizedDescription(lang: AppLanguage): String =
        if (lang == AppLanguage.UZ) descriptionUz.ifBlank { descriptionRu } else descriptionRu.ifBlank { descriptionUz }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val nameRu: String = "",
    val nameUz: String = "",
    val brand: String = "",
    val priceUzs: Long = 0L,
    val originalPriceUzs: Long = 0L,
    val quantity: Long = 1L,
    val imageKey: String = "img_hero_botanical",
    val imageUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedName(lang: AppLanguage): String =
        if (lang == AppLanguage.UZ) nameUz.ifBlank { nameRu } else nameRu.ifBlank { nameUz }
}

@Immutable
data class CartSummary(
    val totalItems: Int = 0,
    val uniqueProducts: Int = 0,
    val subtotalUzs: Long = 0L,
    val deliveryFeeUzs: Long = 0L,
    val totalUzs: Long = 0L
)

@Immutable
@Keep
@IgnoreExtraProperties
data class FavoriteItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val productId: String = "",
    val nameRu: String = "",
    val nameUz: String = "",
    val brand: String = "",
    val priceUzs: Long = 0L,
    val quantity: Long = 1L,
    val imageKey: String = "img_hero_botanical",
    val imageUrl: String? = null
) {
    fun localizedName(lang: AppLanguage): String =
        if (lang == AppLanguage.UZ) nameUz.ifBlank { nameRu } else nameRu.ifBlank { nameUz }

    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "nameRu" to nameRu,
        "nameUz" to nameUz,
        "brand" to brand,
        "priceUzs" to priceUzs,
        "quantity" to quantity,
        "imageKey" to imageKey,
        "imageUrl" to imageUrl
    ).filterValues { it != null } as Map<String, Any>
}

@Immutable
@Keep
@IgnoreExtraProperties
data class OrderRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val city: String = "",
    val address: String = "",
    val deliveryMethod: String = "delivery",
    val pickupStore: String = "",
    val paymentMethod: String = "online_placeholder",
    val paymentStatus: String = "pending",
    val comment: String = "",
    val items: List<OrderLineItem> = emptyList(),
    val subtotalUzs: Long = 0L,
    val deliveryFeeUzs: Long = 0L,
    val totalUzs: Long = 0L,
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: OrderStatus
        get() = OrderStatus.fromCode(status)
}

@Immutable
@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderId: String = "",
    val orderNumber: String = "",
    val titleRu: String = "",
    val titleUz: String = "",
    val bodyRu: String = "",
    val bodyUz: String = "",
    val status: String = "pending",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedTitle(lang: AppLanguage): String =
        if (lang == AppLanguage.UZ) titleUz.ifBlank { titleRu } else titleRu.ifBlank { titleUz }

    fun localizedBody(lang: AppLanguage): String =
        if (lang == AppLanguage.UZ) bodyUz.ifBlank { bodyRu } else bodyRu.ifBlank { bodyUz }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class HomeBannerItem(
    @DocumentId val id: String = "",
    val kind: String = HomeBannerKind.HERO.code,
    val titleRu: String = "",
    val titleUz: String = "",
    val subtitleRu: String = "",
    val subtitleUz: String = "",
    val ctaLabelRu: String = "",
    val ctaLabelUz: String = "",
    val imageKey: String = "img_hero_botanical",
    val imageUrl: String? = null,
    val targetType: String = HomeBannerTargetType.CATALOG.code,
    val targetValue: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    // Startup promo constructor fields (optional for legacy hero/announcement docs)
    val bgColorHex: String = "",
    val textColorHex: String = "",
    val buttonColorHex: String = "",
    val buttonTextColorHex: String = "",
    val badgeText: String = "",
    val priceLabel: String = "",
    val oldPriceLabel: String = "",
    val durationSec: Long = 5L,
    val showDecorations: Boolean = true,
    val displayFrequency: String = PromoDisplayFrequency.ONCE_PER_SESSION.code,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val kindEnum: HomeBannerKind
        get() = HomeBannerKind.fromCode(kind)

    val targetTypeEnum: HomeBannerTargetType
        get() = HomeBannerTargetType.fromCode(targetType)

    val displayFrequencyEnum: PromoDisplayFrequency
        get() = PromoDisplayFrequency.fromCode(displayFrequency)

    fun localizedTitle(lang: AppLanguage): String =
        if (lang == AppLanguage.UZ) titleUz.ifBlank { titleRu } else titleRu.ifBlank { titleUz }

    fun localizedSubtitle(lang: AppLanguage): String =
        if (lang == AppLanguage.UZ) subtitleUz.ifBlank { subtitleRu } else subtitleRu.ifBlank { subtitleUz }

    fun localizedCta(lang: AppLanguage): String =
        if (lang == AppLanguage.UZ) ctaLabelUz.ifBlank { ctaLabelRu } else ctaLabelRu.ifBlank { ctaLabelUz }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class ProductReview(
    @DocumentId val id: String = "",
    val productId: String = "",
    val productNameRu: String = "",
    val productNameUz: String = "",
    val userId: String = "",
    val authorName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedProductName(lang: AppLanguage): String =
        if (lang == AppLanguage.UZ) productNameUz.ifBlank { productNameRu } else productNameRu.ifBlank { productNameUz }
}

@Immutable
data class ProductRatingStats(
    val average: Double = 0.0,
    val count: Int = 0
) {
    val formattedAverage: String
        get() = if (count <= 0) "" else String.format(java.util.Locale.US, "%.1f", average)
}

