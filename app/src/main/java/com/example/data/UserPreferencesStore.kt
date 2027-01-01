package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.security.SecurePiiCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.greenleafDataStore: DataStore<Preferences> by preferencesDataStore(name = "greenleaf_user_prefs")

data class UserPreferencesSnapshot(
    val languageCode: String? = null,
    val themeModeCode: String? = null,
    val selectedCity: String = "Ташкент",
    val recentSearches: List<String> = emptyList(),
    val verifiedPhoneUid: String? = null,
    val verifiedPhoneNumber: String? = null,
    val cachedCartUid: String? = null,
    val cachedCartItems: List<CartItem> = emptyList(),
    val acceptedTermsUid: String? = null,
    val acceptedTermsVersion: String? = null,
    val acceptedTermsAt: String? = null,
    val cachedAddressesUid: String? = null,
    val cachedAddresses: List<SavedAddress> = emptyList(),
    val permissionOnboardingDoneUid: String? = null,
    val localProfileMetaUid: String? = null,
    val localAvatarPath: String? = null,
    val localBirthDate: String? = null,
    val localGenderCode: String? = null,
    val deletionScheduledUid: String? = null,
    val deletionScheduledAtMs: Long? = null,
    val dismissedReviewOrdersUid: String? = null,
    val dismissedReviewOrderIds: Set<String> = emptySet(),
    val seenStartupPromoDates: Map<String, String> = emptyMap()
)

class UserPreferencesStore(context: Context) {
    private val dataStore = context.applicationContext.greenleafDataStore

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode_code")
        val SELECTED_CITY = stringPreferencesKey("selected_city")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches_joined")
        val VERIFIED_PHONE_UID = stringPreferencesKey("verified_phone_uid")
        val VERIFIED_PHONE_NUMBER = stringPreferencesKey("verified_phone_number")
        val CACHED_CART_UID = stringPreferencesKey("cached_cart_uid")
        val CACHED_CART_JSON = stringPreferencesKey("cached_cart_json")
        val ACCEPTED_TERMS_UID = stringPreferencesKey("accepted_terms_uid")
        val ACCEPTED_TERMS_VERSION = stringPreferencesKey("accepted_terms_version")
        val ACCEPTED_TERMS_AT = stringPreferencesKey("accepted_terms_at")
        val CACHED_ADDR_UID = stringPreferencesKey("cached_addresses_uid")
        val CACHED_ADDR_JSON = stringPreferencesKey("cached_addresses_json")
        val PERM_ONBOARDING_DONE_UID = stringPreferencesKey("perm_onboarding_done_uid")
        val PROFILE_META_JSON = stringPreferencesKey("profile_meta_by_uid")
        val DELETION_SCHEDULE_UID = stringPreferencesKey("deletion_schedule_uid")
        val DELETION_SCHEDULE_AT = stringPreferencesKey("deletion_schedule_at_ms")
        val DISMISSED_REVIEW_ORDERS_UID = stringPreferencesKey("dismissed_review_orders_uid")
        val DISMISSED_REVIEW_ORDERS_JSON = stringPreferencesKey("dismissed_review_orders_json")
        val SEEN_STARTUP_PROMOS_JSON = stringPreferencesKey("seen_startup_promos_json")
    }

    val preferencesFlow: Flow<UserPreferencesSnapshot> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val rawRecent = SecurePiiCipher.decrypt(prefs[Keys.RECENT_SEARCHES].orEmpty())
            val recent = if (rawRecent.isBlank()) {
                emptyList()
            } else {
                rawRecent.split(SEARCH_DELIMITER).filter { it.isNotBlank() }.take(6)
            }
            val decryptedPhone = prefs[Keys.VERIFIED_PHONE_NUMBER]
                ?.let { SecurePiiCipher.decrypt(it) }
                ?.takeIf { it.isNotBlank() }
            val decryptedTermsAt = prefs[Keys.ACCEPTED_TERMS_AT]
                ?.let { SecurePiiCipher.decrypt(it) }
                ?.takeIf { it.isNotBlank() }
            val cachedCart = decodeCartItems(SecurePiiCipher.decrypt(prefs[Keys.CACHED_CART_JSON].orEmpty()))
            val cachedAddrs = decodeAddresses(SecurePiiCipher.decrypt(prefs[Keys.CACHED_ADDR_JSON].orEmpty()))
            val metaRaw = SecurePiiCipher.decrypt(prefs[Keys.PROFILE_META_JSON].orEmpty())
            val metaObj = runCatching {
                if (metaRaw.isBlank()) null else JSONObject(metaRaw)
            }.getOrNull()
            val delAt = prefs[Keys.DELETION_SCHEDULE_AT]?.toLongOrNull()
            UserPreferencesSnapshot(
                languageCode = prefs[Keys.LANGUAGE],
                themeModeCode = prefs[Keys.THEME_MODE],
                selectedCity = prefs[Keys.SELECTED_CITY]?.takeIf { it.isNotBlank() } ?: "Ташкент",
                recentSearches = recent,
                verifiedPhoneUid = prefs[Keys.VERIFIED_PHONE_UID],
                verifiedPhoneNumber = decryptedPhone,
                cachedCartUid = prefs[Keys.CACHED_CART_UID],
                cachedCartItems = cachedCart,
                acceptedTermsUid = prefs[Keys.ACCEPTED_TERMS_UID],
                acceptedTermsVersion = prefs[Keys.ACCEPTED_TERMS_VERSION],
                acceptedTermsAt = decryptedTermsAt,
                cachedAddressesUid = prefs[Keys.CACHED_ADDR_UID],
                cachedAddresses = cachedAddrs,
                permissionOnboardingDoneUid = prefs[Keys.PERM_ONBOARDING_DONE_UID],
                localProfileMetaUid = metaObj?.optString("uid")?.takeIf { it.isNotBlank() },
                localAvatarPath = metaObj?.optString("avatarPath")?.takeIf { it.isNotBlank() },
                localBirthDate = metaObj?.optString("birthDate")?.takeIf { it.isNotBlank() },
                localGenderCode = metaObj?.optString("genderCode")?.takeIf { it.isNotBlank() },
                deletionScheduledUid = prefs[Keys.DELETION_SCHEDULE_UID],
                deletionScheduledAtMs = delAt,
                dismissedReviewOrdersUid = prefs[Keys.DISMISSED_REVIEW_ORDERS_UID],
                dismissedReviewOrderIds = decodeStringSet(prefs[Keys.DISMISSED_REVIEW_ORDERS_JSON].orEmpty()),
                seenStartupPromoDates = decodeStringMap(prefs[Keys.SEEN_STARTUP_PROMOS_JSON].orEmpty())
            )
        }

    suspend fun saveLanguage(lang: AppLanguage) {
        dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = lang.code
        }
    }

    suspend fun saveThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.code
        }
    }

    suspend fun saveCity(city: String) {
        dataStore.edit { prefs ->
            prefs[Keys.SELECTED_CITY] = city
        }
    }

    suspend fun saveRecentSearches(searches: List<String>) {
        val encoded = SecurePiiCipher.encrypt(searches.take(6).joinToString(SEARCH_DELIMITER))
        dataStore.edit { prefs ->
            prefs[Keys.RECENT_SEARCHES] = encoded
        }
    }

    suspend fun saveVerifiedPhone(uid: String, phoneE164: String) {
        val encryptedPhone = SecurePiiCipher.encrypt(phoneE164)
        dataStore.edit { prefs ->
            prefs[Keys.VERIFIED_PHONE_UID] = uid
            prefs[Keys.VERIFIED_PHONE_NUMBER] = encryptedPhone
        }
    }

    suspend fun clearVerifiedPhone() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.VERIFIED_PHONE_UID)
            prefs.remove(Keys.VERIFIED_PHONE_NUMBER)
        }
    }

    suspend fun clearSensitiveUserSession() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.VERIFIED_PHONE_UID)
            prefs.remove(Keys.VERIFIED_PHONE_NUMBER)
            prefs.remove(Keys.CACHED_CART_UID)
            prefs.remove(Keys.CACHED_CART_JSON)
            prefs.remove(Keys.CACHED_ADDR_UID)
            prefs.remove(Keys.CACHED_ADDR_JSON)
            prefs.remove(Keys.RECENT_SEARCHES)
            prefs.remove(Keys.ACCEPTED_TERMS_UID)
            prefs.remove(Keys.ACCEPTED_TERMS_VERSION)
            prefs.remove(Keys.ACCEPTED_TERMS_AT)
        }
    }

    suspend fun saveAcceptedTerms(uid: String, version: String, acceptedAtIso: String) {
        val encryptedAt = SecurePiiCipher.encrypt(acceptedAtIso)
        dataStore.edit { prefs ->
            prefs[Keys.ACCEPTED_TERMS_UID] = uid
            prefs[Keys.ACCEPTED_TERMS_VERSION] = version
            prefs[Keys.ACCEPTED_TERMS_AT] = encryptedAt
        }
    }

    suspend fun saveSavedAddresses(uid: String, addresses: List<SavedAddress>) {
        val encryptedJson = SecurePiiCipher.encrypt(encodeAddresses(addresses.take(10)))
        dataStore.edit { prefs ->
            prefs[Keys.CACHED_ADDR_UID] = uid
            prefs[Keys.CACHED_ADDR_JSON] = encryptedJson
        }
    }

    suspend fun saveCartBackup(uid: String, items: List<CartItem>) {
        val encryptedJson = SecurePiiCipher.encrypt(encodeCartItems(items))
        dataStore.edit { prefs ->
            prefs[Keys.CACHED_CART_UID] = uid
            prefs[Keys.CACHED_CART_JSON] = encryptedJson
        }
    }

    suspend fun savePermissionOnboardingDone(uid: String) {
        dataStore.edit { prefs ->
            prefs[Keys.PERM_ONBOARDING_DONE_UID] = uid
        }
    }

    suspend fun saveLocalProfileMeta(
        uid: String,
        avatarPath: String?,
        birthDate: String?,
        genderCode: String?
    ) {
        val obj = JSONObject()
            .put("uid", uid)
            .put("avatarPath", avatarPath.orEmpty())
            .put("birthDate", birthDate.orEmpty())
            .put("genderCode", genderCode.orEmpty())
        val encrypted = SecurePiiCipher.encrypt(obj.toString())
        dataStore.edit { prefs ->
            prefs[Keys.PROFILE_META_JSON] = encrypted
        }
    }

    suspend fun loadLocalProfileMetaForUid(uid: String, snap: UserPreferencesSnapshot): Triple<String?, String?, String?> {
        return Triple(snap.localAvatarPath, snap.localBirthDate, snap.localGenderCode)
    }

    suspend fun saveDeletionSchedule(uid: String, scheduledAtMs: Long) {
        dataStore.edit { prefs ->
            prefs[Keys.DELETION_SCHEDULE_UID] = uid
            prefs[Keys.DELETION_SCHEDULE_AT] = scheduledAtMs.toString()
        }
    }

    suspend fun clearDeletionSchedule() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.DELETION_SCHEDULE_UID)
            prefs.remove(Keys.DELETION_SCHEDULE_AT)
        }
    }

    suspend fun clearProfileMeta() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.PROFILE_META_JSON)
        }
    }

    suspend fun saveDismissedReviewOrderIds(uid: String, orderIds: Set<String>) {
        val arr = JSONArray()
        orderIds.take(100).forEach { arr.put(it) }
        dataStore.edit { prefs ->
            prefs[Keys.DISMISSED_REVIEW_ORDERS_UID] = uid
            prefs[Keys.DISMISSED_REVIEW_ORDERS_JSON] = arr.toString()
        }
    }

    suspend fun saveSeenStartupPromoDates(seenMap: Map<String, String>) {
        val obj = JSONObject()
        seenMap.entries.take(80).forEach { (k, v) -> obj.put(k, v) }
        dataStore.edit { prefs ->
            prefs[Keys.SEEN_STARTUP_PROMOS_JSON] = obj.toString()
        }
    }

    private fun decodeStringMap(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            buildMap {
                val iter = obj.keys()
                while (iter.hasNext()) {
                    val key = iter.next()
                    val valStr = obj.optString(key)
                    if (key.isNotBlank() && valStr.isNotBlank()) put(key, valStr)
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun decodeStringSet(raw: String): Set<String> {
        if (raw.isBlank()) return emptySet()
        return try {
            val arr = JSONArray(raw)
            buildSet(arr.length()) {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotBlank()) add(item)
                }
            }
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun encodeAddresses(addresses: List<SavedAddress>): String {
        val arr = JSONArray()
        addresses.forEach { addr ->
            val obj = JSONObject()
                .put("id", addr.id)
                .put("labelType", addr.labelType)
                .put("customLabel", addr.customLabel)
                .put("city", addr.city)
                .put("fullAddress", addr.fullAddress)
                .put("details", addr.details)
                .put("defaultAddress", addr.defaultAddress)
            if (addr.latitude != null) obj.put("latitude", addr.latitude)
            if (addr.longitude != null) obj.put("longitude", addr.longitude)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeAddresses(raw: String): List<SavedAddress> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val full = obj.optString("fullAddress")
                    if (full.isBlank()) continue
                    add(
                        SavedAddress(
                            id = obj.optString("id", "addr_$i"),
                            labelType = obj.optString("labelType", AddressLabel.HOME.code),
                            customLabel = obj.optString("customLabel"),
                            city = obj.optString("city", "Ташкент"),
                            fullAddress = full,
                            details = obj.optString("details"),
                            latitude = if (obj.has("latitude") && !obj.isNull("latitude")) obj.optDouble("latitude") else null,
                            longitude = if (obj.has("longitude") && !obj.isNull("longitude")) obj.optDouble("longitude") else null,
                            defaultAddress = obj.optBoolean("defaultAddress", i == 0)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeCartItems(items: List<CartItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
                .put("id", item.id.ifBlank { item.productId })
                .put("productId", item.productId)
                .put("nameRu", item.nameRu)
                .put("nameUz", item.nameUz)
                .put("brand", item.brand)
                .put("priceUzs", item.priceUzs)
                .put("originalPriceUzs", item.originalPriceUzs)
                .put("quantity", item.quantity)
                .put("imageKey", item.imageKey)
            if (!item.imageUrl.isNullOrBlank()) {
                obj.put("imageUrl", item.imageUrl)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeCartItems(raw: String): List<CartItem> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val productId = obj.optString("productId")
                    if (productId.isBlank()) continue
                    val qty = obj.optLong("quantity", 1L).coerceIn(1L, 99L)
                    add(
                        CartItem(
                            id = obj.optString("id", productId),
                            productId = productId,
                            nameRu = obj.optString("nameRu"),
                            nameUz = obj.optString("nameUz"),
                            brand = obj.optString("brand"),
                            priceUzs = obj.optLong("priceUzs", 0L),
                            originalPriceUzs = obj.optLong("originalPriceUzs", 0L),
                            quantity = qty,
                            imageKey = obj.optString("imageKey", "img_hero_botanical"),
                            imageUrl = obj.optString("imageUrl").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private companion object {
        const val SEARCH_DELIMITER = "\u001F"
    }
}
