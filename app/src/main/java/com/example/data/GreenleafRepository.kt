package com.example.data

import android.content.Context
import com.example.BuildConfig
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed class AccountDeletionError(message: String) : Exception(message) {
    data object RecentLoginRequired : AccountDeletionError("Recent authentication required before deleting account")
    data object SuperAdminProtected : AccountDeletionError("Protected super admin account cannot be deleted in-app")
}

class GreenleafRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun isBootstrappedAdmin(user: FirebaseUser? = auth.currentUser): Boolean {
        return user != null &&
            user.email == GreenleafSeedData.BOOTSTRAP_ADMIN_EMAIL &&
            user.isEmailVerified
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    fun observeIsAdminRegistry(userId: String): Flow<Boolean> =
        db.collection("admins").document(userId)
            .snapshots()
            .map { it.exists() }

    fun observeCategories(includeInactiveForBootstrapAdmin: Boolean): Flow<List<CategoryItem>> {
        val query = if (includeInactiveForBootstrapAdmin) {
            db.collection("categories")
        } else {
            db.collection("categories").whereEqualTo("active", true)
        }
        return query.snapshots().map { snapshot ->
            snapshot.toObjects(
                CategoryItem::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedBy { it.sortOrder }
        }
    }

    fun observeBrands(includeInactiveForBootstrapAdmin: Boolean): Flow<List<BrandItem>> {
        val query = if (includeInactiveForBootstrapAdmin) {
            db.collection("brands")
        } else {
            db.collection("brands").whereEqualTo("active", true)
        }
        return query.snapshots().map { snapshot ->
            snapshot.toObjects(
                BrandItem::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedBy { it.sortOrder }
        }
    }

    fun observeProducts(includeInactiveForBootstrapAdmin: Boolean): Flow<List<ProductItem>> {
        val query = if (includeInactiveForBootstrapAdmin) {
            db.collection("products")
        } else {
            db.collection("products").whereEqualTo("active", true)
        }
        return query.snapshots().map { snapshot ->
            snapshot.toObjects(
                ProductItem::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedByDescending { it.popularity }
        }
    }

    fun observeCart(userId: String): Flow<List<CartItem>> =
        db.collection("users").document(userId).collection("cart")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CartItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    fun observeFavorites(userId: String): Flow<List<FavoriteItem>> =
        db.collection("users").document(userId).collection("favorites")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FavoriteItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> =
        db.collection("users").document(userId).collection("notifications")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    NotificationItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeMyOrders(userId: String): Flow<List<OrderRecord>> =
        db.collection("orders").whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    OrderRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeAllOrders(): Flow<List<OrderRecord>> =
        db.collection("orders")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    OrderRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeAllCustomers(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    suspend fun ensureUserProfileAndSeedIfAdmin(
        acceptedTermsVersion: String = LegalMetadata.TERMS_VERSION,
        acceptedTermsAt: String = LegalMetadata.LAST_UPDATED_ISO
    ): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not authenticated"))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val userDoc = db.collection("users").document(uid)
            val existing = userDoc.get().await()
            val bootstrapAdmin = isBootstrappedAdmin(user)

            if (!existing.exists()) {
                val verifiedPhone = user.phoneNumber?.take(30).orEmpty()
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to (user.displayName?.take(100) ?: "Greenleaf Guest"),
                    "email" to (user.email?.take(150) ?: ""),
                    "phone" to verifiedPhone,
                    "city" to "Ташкент",
                    "address" to "",
                    "savedAddresses" to emptyList<String>(),
                    "savedAddressEntries" to emptyList<Map<String, Any>>(),
                    "language" to "ru",
                    "darkMode" to ThemeMode.LIGHT.code,
                    "role" to if (bootstrapAdmin) UserRole.SUPER_ADMIN.code else UserRole.CUSTOMER.code,
                    "ordersCount" to 0L,
                    "totalSpentUzs" to 0L,
                    "acceptedTerms" to true,
                    "acceptedTermsVersion" to acceptedTermsVersion.take(32),
                    "acceptedTermsAt" to acceptedTermsAt.take(64),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>()
                val existingPhone = existing.getString("phone").orEmpty()
                val authPhone = user.phoneNumber?.take(30).orEmpty()
                if (existingPhone.isBlank() && authPhone.isNotBlank()) {
                    updates["phone"] = authPhone
                }
                if (bootstrapAdmin && existing.getString("role") != UserRole.SUPER_ADMIN.code) {
                    updates["role"] = UserRole.SUPER_ADMIN.code
                }
                if (existing.getString("darkMode").equals("system", ignoreCase = true)) {
                    updates["darkMode"] = ThemeMode.LIGHT.code
                }
                if (updates.isNotEmpty()) {
                    updates["updatedAt"] = FieldValue.serverTimestamp()
                    userDoc.update(updates).await()
                }
            }

            if (bootstrapAdmin) {
                val existingProducts = db.collection("products").limit(1).get().await()
                if (existingProducts.isEmpty) {
                    seedCatalogInternal()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun seedInitialCatalog(): Result<Unit> {
        return try {
            requireUserId()
            seedCatalogInternal()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "products")
            Result.failure(e)
        }
    }

    private suspend fun seedCatalogInternal() {
        val batch = db.batch()
        GreenleafSeedData.categories.forEach { cat ->
            val ref = db.collection("categories").document(cat.id)
            batch.set(
                ref,
                mapOf(
                    "nameRu" to cat.nameRu,
                    "nameUz" to cat.nameUz,
                    "subtitleRu" to cat.subtitleRu,
                    "subtitleUz" to cat.subtitleUz,
                    "imageKey" to cat.imageKey,
                    "sortOrder" to cat.sortOrder,
                    "active" to cat.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        GreenleafSeedData.brands.forEach { brand ->
            val ref = db.collection("brands").document(brand.id)
            batch.set(
                ref,
                mapOf(
                    "name" to brand.name,
                    "taglineRu" to brand.taglineRu,
                    "taglineUz" to brand.taglineUz,
                    "active" to brand.active,
                    "sortOrder" to brand.sortOrder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        GreenleafSeedData.products.forEach { prod ->
            val ref = db.collection("products").document(prod.id)
            batch.set(
                ref,
                mapOf(
                    "nameRu" to prod.nameRu,
                    "nameUz" to prod.nameUz,
                    "brand" to prod.brand,
                    "categoryId" to prod.categoryId,
                    "descriptionRu" to prod.descriptionRu,
                    "descriptionUz" to prod.descriptionUz,
                    "priceUzs" to prod.priceUzs,
                    "originalPriceUzs" to prod.originalPriceUzs,
                    "stock" to prod.stock,
                    "popularity" to prod.popularity,
                    "imageKey" to prod.imageKey,
                    "specs" to prod.specs,
                    "featuredTag" to prod.featuredTag,
                    "active" to prod.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    suspend fun updateProfile(
        fullName: String,
        phone: String,
        city: String,
        address: String,
        savedAddresses: List<String>,
        language: AppLanguage,
        darkMode: ThemeMode
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "fullName" to fullName.trim().take(100),
                    "phone" to phone.trim().take(30),
                    "city" to city.trim().take(60),
                    "address" to address.trim().take(250),
                    "savedAddresses" to savedAddresses.take(10),
                    "language" to language.code,
                    "darkMode" to darkMode.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLanguageAndTheme(language: AppLanguage, darkMode: ThemeMode): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "language" to language.code,
                    "darkMode" to darkMode.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDeliveryAddresses(
        addresses: List<SavedAddress>,
        lang: AppLanguage
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val normalized = normalizeSavedAddresses(addresses)
            val defaultAddr = normalized.firstOrNull { it.defaultAddress } ?: normalized.firstOrNull()
            val legacyStrings = normalized.map { it.formattedLine(lang).take(220) }
            val updates = mutableMapOf<String, Any>(
                "savedAddressEntries" to normalized.map { it.toMap() },
                "savedAddresses" to legacyStrings,
                "address" to (defaultAddr?.fullAddress?.take(250) ?: ""),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (defaultAddr != null && defaultAddr.city.isNotBlank()) {
                updates["city"] = defaultAddr.city.take(60)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordTermsAcceptance(version: String, acceptedAtIso: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "acceptedTerms" to true,
                    "acceptedTermsVersion" to version.take(32),
                    "acceptedTermsAt" to acceptedAtIso.take(64),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveVerifiedPhone(phoneE164: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Not authenticated")
            val uid = user.uid
            path = "users/$uid"
            val userDoc = db.collection("users").document(uid)
            val snap = userDoc.get().await()
            val cleaned = phoneE164.trim().take(30)
            if (snap.exists()) {
                userDoc.update(
                    mapOf(
                        "phone" to cleaned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to (user.displayName?.take(100) ?: "Greenleaf Guest"),
                    "email" to (user.email?.take(150) ?: ""),
                    "phone" to cleaned,
                    "city" to "Ташкент",
                    "address" to "",
                    "savedAddresses" to emptyList<String>(),
                    "savedAddressEntries" to emptyList<Map<String, Any>>(),
                    "language" to "ru",
                    "darkMode" to ThemeMode.LIGHT.code,
                    "role" to if (isBootstrappedAdmin(user)) UserRole.SUPER_ADMIN.code else UserRole.CUSTOMER.code,
                    "ordersCount" to 0L,
                    "totalSpentUzs" to 0L,
                    "acceptedTerms" to true,
                    "acceptedTermsVersion" to LegalMetadata.TERMS_VERSION,
                    "acceptedTermsAt" to LegalMetadata.LAST_UPDATED_ISO,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun normalizeSavedAddresses(input: List<SavedAddress>): List<SavedAddress> {
        val capped = input.filter { it.fullAddress.isNotBlank() }.take(10)
        if (capped.isEmpty()) return emptyList()
        val hasDefault = capped.any { it.defaultAddress }
        var seenDefault = false
        return capped.mapIndexed { idx, item ->
            val makeDefault = if (hasDefault) {
                if (item.defaultAddress && !seenDefault) {
                    seenDefault = true
                    true
                } else {
                    false
                }
            } else {
                idx == 0
            }
            item.copy(
                id = item.id.ifBlank { "addr_${idx}_${System.currentTimeMillis()}" },
                city = item.city.trim().ifBlank { "Ташкент" }.take(60),
                fullAddress = item.fullAddress.trim().take(250),
                details = item.details.trim().take(120),
                customLabel = item.customLabel.trim().take(40),
                defaultAddress = makeDefault
            )
        }
    }

    suspend fun addToCart(product: ProductItem, quantityDelta: Long = 1L): Result<Unit> {
        var path = "users/unauthenticated/cart/${product.id}"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeFirestoreId(product.id)
            path = "users/$uid/cart/$safeId"
            val docRef = db.collection("users").document(uid).collection("cart").document(safeId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val currentQty = (snap.getLong("quantity") ?: 1L).coerceAtLeast(1L)
                val newQty = (currentQty + quantityDelta).coerceIn(1L, 99L)
                val updates = mutableMapOf<String, Any>(
                    "quantity" to newQty,
                    "priceUzs" to product.priceUzs,
                    "originalPriceUzs" to product.originalPriceUzs,
                    "nameRu" to product.nameRu.take(160),
                    "nameUz" to product.nameUz.take(160),
                    "imageKey" to product.imageKey.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                product.imageUrl?.takeIf { it.isNotBlank() }?.let {
                    updates["imageUrl"] = it.take(600)
                }
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "productId" to safeId,
                    "nameRu" to product.nameRu.take(160),
                    "nameUz" to product.nameUz.take(160),
                    "brand" to product.brand.take(80),
                    "priceUzs" to product.priceUzs.coerceAtLeast(1L),
                    "originalPriceUzs" to product.originalPriceUzs.coerceAtLeast(0L),
                    "quantity" to quantityDelta.coerceIn(1L, 99L),
                    "imageKey" to product.imageKey.take(120),
                    "imageUrl" to product.imageUrl?.takeIf { it.isNotBlank() }?.take(600),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(cartItemId: String, newQuantity: Long): Result<Unit> {
        var path = "users/unauthenticated/cart/$cartItemId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeFirestoreId(cartItemId)
            path = "users/$uid/cart/$safeId"
            val docRef = db.collection("users").document(uid).collection("cart").document(safeId)
            if (newQuantity <= 0L) {
                docRef.delete().await()
            } else {
                docRef.update(
                    mapOf(
                        "quantity" to newQuantity.coerceIn(1L, 99L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setCartProductQuantity(product: ProductItem, targetQuantity: Long): Result<Unit> {
        var path = "users/unauthenticated/cart/${product.id}"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeFirestoreId(product.id)
            path = "users/$uid/cart/$safeId"
            val docRef = db.collection("users").document(uid).collection("cart").document(safeId)
            val maxAllowed = product.stock.coerceIn(0L, 99L)
            val clamped = targetQuantity.coerceAtMost(maxAllowed)
            if (clamped <= 0L) {
                docRef.delete().await()
            } else {
                val snap = docRef.get().await()
                if (snap.exists()) {
                    val updates = mutableMapOf<String, Any>(
                        "quantity" to clamped,
                        "priceUzs" to product.priceUzs.coerceAtLeast(1L),
                        "originalPriceUzs" to product.originalPriceUzs.coerceAtLeast(0L),
                        "nameRu" to product.nameRu.take(160),
                        "nameUz" to product.nameUz.take(160),
                        "imageKey" to product.imageKey.take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    product.imageUrl?.takeIf { it.isNotBlank() }?.let {
                        updates["imageUrl"] = it.take(600)
                    }
                    docRef.update(updates).await()
                } else {
                    val payload = mapOf(
                        "productId" to safeId,
                        "nameRu" to product.nameRu.take(160),
                        "nameUz" to product.nameUz.take(160),
                        "brand" to product.brand.take(80),
                        "priceUzs" to product.priceUzs.coerceAtLeast(1L),
                        "originalPriceUzs" to product.originalPriceUzs.coerceAtLeast(0L),
                        "quantity" to clamped,
                        "imageKey" to product.imageKey.take(120),
                        "imageUrl" to product.imageUrl?.takeIf { it.isNotBlank() }?.take(600),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null } as Map<String, Any>
                    docRef.set(payload).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFromCart(cartItemId: String): Result<Unit> {
        var path = "users/unauthenticated/cart/$cartItemId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeFirestoreId(cartItemId)
            path = "users/$uid/cart/$safeId"
            db.collection("users").document(uid).collection("cart").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(productId: String, currentlyFavorite: Boolean): Result<Unit> {
        var path = "users/unauthenticated/favorites/$productId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeFirestoreId(productId)
            path = "users/$uid/favorites/$safeId"
            val ref = db.collection("users").document(uid).collection("favorites").document(safeId)
            if (currentlyFavorite) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "productId" to safeId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun placeOrder(
        customerName: String,
        customerPhone: String,
        city: String,
        address: String,
        deliveryMethod: DeliveryMethod,
        pickupStore: String,
        paymentMethod: PaymentMethod,
        comment: String,
        cartItems: List<CartItem>,
        currentProfile: UserProfile?
    ): Result<OrderRecord> {
        var path = "orders"
        return try {
            val uid = requireUserId()
            require(cartItems.isNotEmpty()) { "Cart is empty" }
            val subtotal = cartItems.sumOf { it.priceUzs * it.quantity }.coerceAtLeast(1L)
            val deliveryFee = if (deliveryMethod == DeliveryMethod.PICKUP || subtotal >= GreenleafSeedData.FREE_DELIVERY_THRESHOLD_UZS) {
                0L
            } else {
                GreenleafSeedData.STANDARD_DELIVERY_FEE_UZS
            }
            val total = subtotal + deliveryFee

            val datePart = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
            val randPart = (1000..9999).random()
            val orderNumber = "GL-$datePart-$randPart"
            val orderId = "ord_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            path = "orders/$orderId"

            val lineItems = cartItems.take(50).map {
                OrderLineItem(
                    productId = it.productId,
                    nameRu = it.nameRu,
                    nameUz = it.nameUz,
                    brand = it.brand,
                    priceUzs = it.priceUzs,
                    quantity = it.quantity,
                    imageKey = it.imageKey,
                    imageUrl = it.imageUrl
                )
            }

            val paymentStatus = when (paymentMethod) {
                PaymentMethod.ONLINE_PLACEHOLDER -> "authorized_demo"
                else -> "pending"
            }

            val orderPayload = mapOf(
                "userId" to uid,
                "orderNumber" to orderNumber,
                "customerName" to customerName.trim().take(120),
                "customerPhone" to customerPhone.trim().take(30),
                "city" to city.trim().take(60),
                "address" to address.trim().take(250),
                "deliveryMethod" to deliveryMethod.code,
                "pickupStore" to pickupStore.trim().take(150),
                "paymentMethod" to paymentMethod.code,
                "paymentStatus" to paymentStatus,
                "comment" to comment.trim().take(500),
                "items" to lineItems.map { it.toMap() },
                "subtotalUzs" to subtotal,
                "deliveryFeeUzs" to deliveryFee,
                "totalUzs" to total,
                "status" to OrderStatus.PENDING.code,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            val orderRef = db.collection("orders").document(orderId)
            batch.set(orderRef, orderPayload)

            // Update customer aggregate stats
            val prevOrders = currentProfile?.ordersCount ?: 0L
            val prevSpent = currentProfile?.totalSpentUzs ?: 0L
            val userRef = db.collection("users").document(uid)
            batch.update(
                userRef,
                mapOf(
                    "ordersCount" to (prevOrders + 1L),
                    "totalSpentUzs" to (prevSpent + total),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Clear cart
            cartItems.forEach { item ->
                val cartId = sanitizeFirestoreId(item.id.ifBlank { item.productId })
                batch.delete(db.collection("users").document(uid).collection("cart").document(cartId))
            }

            // Create confirmation notification
            val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val notifRef = db.collection("users").document(uid).collection("notifications").document(notifId)
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "orderId" to orderId,
                    "orderNumber" to orderNumber,
                    "titleRu" to "Заказ $orderNumber оформлен",
                    "titleUz" to "Buyurtma $orderNumber rasmiylashtirildi",
                    "bodyRu" to "Мы приняли ваш заказ на сумму $total сум и скоро подтвердим его.",
                    "bodyUz" to "Buyurtmangiz ($total so'm) qabul qilindi va tez orada tasdiqlanadi.",
                    "status" to OrderStatus.PENDING.code,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()

            Result.success(
                OrderRecord(
                    id = orderId,
                    userId = uid,
                    orderNumber = orderNumber,
                    customerName = customerName,
                    customerPhone = customerPhone,
                    city = city,
                    address = address,
                    deliveryMethod = deliveryMethod.code,
                    pickupStore = pickupStore,
                    paymentMethod = paymentMethod.code,
                    paymentStatus = paymentStatus,
                    comment = comment,
                    items = lineItems,
                    subtotalUzs = subtotal,
                    deliveryFeeUzs = deliveryFee,
                    totalUzs = total,
                    status = OrderStatus.PENDING.code
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelPendingOrder(orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            val safeId = sanitizeFirestoreId(orderId)
            db.collection("orders").document(safeId).update(
                mapOf(
                    "status" to OrderStatus.CANCELLED.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var path = "users/unauthenticated/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeFirestoreId(notificationId)
            path = "users/$uid/notifications/$safeId"
            db.collection("users").document(uid).collection("notifications").document(safeId)
                .update(
                    mapOf(
                        "read" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN OPERATIONS ---

    suspend fun adminUpsertProduct(product: ProductItem, isNew: Boolean): Result<String> {
        val safeId = if (isNew || product.id.isBlank()) {
            "prod_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        } else {
            sanitizeFirestoreId(product.id)
        }
        val path = "products/$safeId"
        return try {
            requireUserId()
            val docRef = db.collection("products").document(safeId)
            val baseMap = mutableMapOf<String, Any>(
                "nameRu" to product.nameRu.trim().take(160).ifBlank { "Товар" },
                "nameUz" to product.nameUz.trim().take(160).ifBlank { product.nameRu.trim().take(160).ifBlank { "Mahsulot" } },
                "brand" to product.brand.trim().take(80).ifBlank { "SEALUXE" },
                "categoryId" to sanitizeFirestoreId(product.categoryId.ifBlank { "cat_skincare" }),
                "descriptionRu" to product.descriptionRu.trim().take(2000),
                "descriptionUz" to product.descriptionUz.trim().take(2000),
                "priceUzs" to product.priceUzs.coerceAtLeast(1L),
                "originalPriceUzs" to product.originalPriceUzs.coerceAtLeast(0L),
                "stock" to product.stock.coerceAtLeast(0L),
                "popularity" to product.popularity.coerceIn(0L, 100000L),
                "imageKey" to product.imageKey.ifBlank { "img_hero_botanical" }.take(120),
                "specs" to product.specs.map { it.trim() }.filter { it.isNotEmpty() }.take(20),
                "featuredTag" to FeaturedTag.fromCode(product.featuredTag).code,
                "active" to product.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            product.imageUrl?.takeIf { it.isNotBlank() }?.let {
                baseMap["imageUrl"] = it.trim().take(600)
            }
            if (isNew || product.createdAt == null) {
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseMap).await()
            } else {
                docRef.update(baseMap).await()
            }
            Result.success(safeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteProduct(productId: String): Result<Unit> {
        val safeId = sanitizeFirestoreId(productId)
        val path = "products/$safeId"
        return try {
            requireUserId()
            db.collection("products").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpsertCategory(category: CategoryItem, isNew: Boolean): Result<Unit> {
        val safeId = if (isNew || category.id.isBlank()) {
            "cat_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        } else {
            sanitizeFirestoreId(category.id)
        }
        val path = "categories/$safeId"
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any>(
                "nameRu" to category.nameRu.trim().take(100),
                "nameUz" to category.nameUz.trim().take(100).ifBlank { category.nameRu.trim().take(100) },
                "subtitleRu" to category.subtitleRu.trim().take(160),
                "subtitleUz" to category.subtitleUz.trim().take(160),
                "imageKey" to category.imageKey.ifBlank { "img_cat_cosmetics" }.take(120),
                "sortOrder" to category.sortOrder.coerceIn(0L, 1000L),
                "active" to category.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val docRef = db.collection("categories").document(safeId)
            if (isNew || category.createdAt == null) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpsertBrand(brand: BrandItem, isNew: Boolean): Result<Unit> {
        val safeId = if (isNew || brand.id.isBlank()) {
            "brand_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        } else {
            sanitizeFirestoreId(brand.id)
        }
        val path = "brands/$safeId"
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any>(
                "name" to brand.name.trim().take(80),
                "taglineRu" to brand.taglineRu.trim().take(160),
                "taglineUz" to brand.taglineUz.trim().take(160),
                "active" to brand.active,
                "sortOrder" to brand.sortOrder.coerceIn(0L, 1000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val docRef = db.collection("brands").document(safeId)
            if (isNew || brand.createdAt == null) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateOrderStatus(order: OrderRecord, newStatus: OrderStatus): Result<Unit> {
        val safeOrderId = sanitizeFirestoreId(order.id)
        val path = "orders/$safeOrderId"
        return try {
            requireUserId()
            val batch = db.batch()
            val orderRef = db.collection("orders").document(safeOrderId)
            batch.update(
                orderRef,
                mapOf(
                    "status" to newStatus.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val notifRef = db.collection("users").document(order.userId)
                .collection("notifications").document(notifId)
            val (titleRu, titleUz, bodyRu, bodyUz) = statusNotificationText(order.orderNumber, newStatus)
            batch.set(
                notifRef,
                mapOf(
                    "userId" to order.userId,
                    "orderId" to safeOrderId,
                    "orderNumber" to order.orderNumber,
                    "titleRu" to titleRu,
                    "titleUz" to titleUz,
                    "bodyRu" to bodyRu,
                    "bodyUz" to bodyUz,
                    "status" to newStatus.code,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetCustomerRole(customer: UserProfile, makeAdmin: Boolean): Result<Unit> {
        val safeUid = sanitizeFirestoreId(customer.userId.ifBlank { customer.id })
        val path = "users/$safeUid"
        return try {
            val actor = auth.currentUser ?: throw IllegalStateException("Not authenticated")
            val actorUid = actor.uid
            require(isBootstrappedAdmin(actor)) {
                "Only SUPER_ADMIN can assign or revoke administrator roles."
            }
            require(customer.userRole != UserRole.SUPER_ADMIN && safeUid != actorUid) {
                "SUPER_ADMIN role is protected and cannot be modified."
            }
            val batch = db.batch()
            batch.update(
                db.collection("users").document(safeUid),
                mapOf(
                    "role" to if (makeAdmin) UserRole.ADMIN.code else UserRole.CUSTOMER.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val adminRef = db.collection("admins").document(safeUid)
            if (makeAdmin) {
                batch.set(
                    adminRef,
                    mapOf(
                        "userId" to safeUid,
                        "email" to customer.email.ifBlank { "admin@greenleaf.uz" },
                        "grantedBy" to actorUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.delete(adminRef)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun statusNotificationText(orderNumber: String, status: OrderStatus): List<String> {
        return when (status) {
            OrderStatus.PENDING -> listOf(
                "Заказ $orderNumber в ожидании",
                "Buyurtma $orderNumber kutilmoqda",
                "Ваш заказ $orderNumber ожидает подтверждения.",
                "Sizning $orderNumber buyurtmangiz tasdiqlashni kutmoqda."
            )
            OrderStatus.CONFIRMED -> listOf(
                "Заказ $orderNumber подтверждён",
                "Buyurtma $orderNumber tasdiqlandi",
                "Отлично! Заказ $orderNumber подтверждён менеджером Greenleaf.",
                "Ajoyib! $orderNumber buyurtmangiz Greenleaf menejeri tomonidan tasdiqlandi."
            )
            OrderStatus.PROCESSING -> listOf(
                "Собираем заказ $orderNumber",
                "Buyurtma $orderNumber yig'ilmoqda",
                "Ваш заказ $orderNumber аккуратно упаковывается на складе.",
                "Sizning $orderNumber buyurtmangiz omborda ehtiyotkorlik bilan qadoqlanmoqda."
            )
            OrderStatus.SHIPPED -> listOf(
                "Заказ $orderNumber передан в доставку",
                "Buyurtma $orderNumber yetkazishga topshirildi",
                "Курьер уже в пути с вашим заказом $orderNumber.",
                "Kuryer $orderNumber buyurtmangiz bilan yo'lga chiqdi."
            )
            OrderStatus.DELIVERED -> listOf(
                "Заказ $orderNumber доставлен",
                "Buyurtma $orderNumber yetkazildi",
                "Спасибо за покупку в Greenleaf! Ждём вас снова.",
                "Greenleaf xaridiga rahmat! Sizni yana kutib qolamiz."
            )
            OrderStatus.CANCELLED -> listOf(
                "Заказ $orderNumber отменён",
                "Buyurtma $orderNumber bekor qilindi",
                "Статус заказа $orderNumber изменён на «Отменён».",
                "$orderNumber buyurtma holati «Bekor qilindi» ga o'zgartirildi."
            )
        }
    }

    suspend fun deleteCurrentAccountData(): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("User must be signed in before deleting account.")
            if (isBootstrappedAdmin(user)) {
                return Result.failure(AccountDeletionError.SuperAdminProtected)
            }
            val uid = user.uid
            path = "users/$uid"

            val tokenRes = runCatching { user.getIdToken(false).await() }.getOrNull()
            val authTimeSec = (tokenRes?.claims?.get("auth_time") as? Number)?.toLong()
            if (authTimeSec != null && (System.currentTimeMillis() - authTimeSec * 1000L) > 270_000L) {
                return Result.failure(AccountDeletionError.RecentLoginRequired)
            }

            // Notify Render backend audit endpoint if configured (before deleting Firebase Auth session)
            val idToken = tokenRes?.token
            val backendBase = BuildConfig.GREENLEAF_BACKEND_BASE_URL.trim().trimEnd('/')
            if (!idToken.isNullOrBlank() &&
                backendBase.startsWith("https://", ignoreCase = true) &&
                !backendBase.contains("greenleaf.invalid", ignoreCase = true)
            ) {
                runCatching {
                    withContext(Dispatchers.IO) {
                        val url = URL("$backendBase/api/v1/account/delete-request")
                        val conn = (url.openConnection() as HttpURLConnection).apply {
                            requestMethod = "POST"
                            connectTimeout = 4000
                            readTimeout = 4000
                            doOutput = true
                            setRequestProperty("Authorization", "Bearer $idToken")
                            setRequestProperty("Content-Type", "application/json; charset=utf-8")
                        }
                        try {
                            conn.outputStream.use { it.write("{\"source\":\"android_in_app\"}".toByteArray()) }
                            conn.responseCode
                        } finally {
                            conn.disconnect()
                        }
                    }
                }
            }

            // Verify Auth deletion capability first only if subcollections can be re-cleaned or clean owned docs safely
            val userDocRef = db.collection("users").document(uid)
            for (subcollection in listOf("cart", "favorites", "notifications")) {
                val snap = userDocRef.collection(subcollection).get().await()
                if (!snap.isEmpty) {
                    snap.documents.chunked(400).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { doc -> batch.delete(doc.reference) }
                        batch.commit().await()
                    }
                }
            }

            userDocRef.delete().await()
            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            Result.failure(AccountDeletionError.RecentLoginRequired)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeFirestoreId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        return cleaned.ifBlank { "item_${System.currentTimeMillis()}" }
    }
}
