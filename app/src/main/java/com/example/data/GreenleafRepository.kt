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
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import com.example.util.ImageStorageHelper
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

data class ProductPageFilter(
    val categoryId: String? = null,
    val brand: String? = null,
    val sortOption: SortOption = SortOption.POPULAR
)

data class ProductsPage(
    val items: List<ProductItem>,
    val lastDocument: DocumentSnapshot?,
    val hasMore: Boolean
)

class GreenleafRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirestoreProvider.getInstance(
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

    fun observeCategories(
        includeInactiveForBootstrapAdmin: Boolean,
        limitCount: Long = CATEGORIES_LIMIT
    ): Flow<List<CategoryItem>> {
        val base = if (includeInactiveForBootstrapAdmin) {
            db.collection("categories")
        } else {
            db.collection("categories").whereEqualTo("active", true)
        }
        return base
            .orderBy("sortOrder", Query.Direction.ASCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CategoryItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
    }

    fun observeBrands(
        includeInactiveForBootstrapAdmin: Boolean,
        limitCount: Long = BRANDS_LIMIT
    ): Flow<List<BrandItem>> {
        val base = if (includeInactiveForBootstrapAdmin) {
            db.collection("brands")
        } else {
            db.collection("brands").whereEqualTo("active", true)
        }
        return base
            .orderBy("sortOrder", Query.Direction.ASCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    BrandItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
    }

    fun observeProducts(
        includeInactiveForBootstrapAdmin: Boolean,
        limitCount: Long = PRODUCTS_PAGE_SIZE
    ): Flow<List<ProductItem>> =
        observeProductsFirstPage(includeInactiveForBootstrapAdmin, limitCount)
            .map { it.items }

    fun observeProductsFirstPage(
        includeInactiveForBootstrapAdmin: Boolean,
        pageSize: Long = PRODUCTS_PAGE_SIZE
    ): Flow<ProductsPage> {
        val base = if (includeInactiveForBootstrapAdmin) {
            db.collection("products")
        } else {
            db.collection("products").whereEqualTo("active", true)
        }
        return base
            .orderBy("popularity", Query.Direction.DESCENDING)
            .limit(pageSize)
            .snapshots()
            .map { snapshot ->
                val docs = snapshot.documents
                ProductsPage(
                    items = snapshot.toObjects(
                        ProductItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ),
                    lastDocument = docs.lastOrNull(),
                    hasMore = docs.size.toLong() >= pageSize
                )
            }
    }

    suspend fun fetchProductsPage(
        includeInactiveForBootstrapAdmin: Boolean,
        filter: ProductPageFilter = ProductPageFilter(),
        lastDocument: DocumentSnapshot? = null,
        pageSize: Long = PRODUCTS_PAGE_SIZE
    ): Result<ProductsPage> {
        return try {
            var query: Query = if (includeInactiveForBootstrapAdmin) {
                db.collection("products")
            } else {
                db.collection("products").whereEqualTo("active", true)
            }
            if (!filter.categoryId.isNullOrBlank()) {
                query = query.whereEqualTo("categoryId", filter.categoryId)
            }
            if (!filter.brand.isNullOrBlank()) {
                query = query.whereEqualTo("brand", filter.brand)
            }
            query = when (filter.sortOption) {
                SortOption.POPULAR -> query.orderBy("popularity", Query.Direction.DESCENDING)
                SortOption.NEWEST -> query.orderBy("createdAt", Query.Direction.DESCENDING)
                SortOption.PRICE_ASC -> query.orderBy("priceUzs", Query.Direction.ASCENDING)
                SortOption.PRICE_DESC -> query.orderBy("priceUzs", Query.Direction.DESCENDING)
            }
            if (lastDocument != null) {
                query = query.startAfter(lastDocument)
            }
            val snapshot = query.limit(pageSize).get(Source.SERVER).await()
            val docs = snapshot.documents
            Result.success(
                ProductsPage(
                    items = snapshot.toObjects(
                        ProductItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ),
                    lastDocument = docs.lastOrNull(),
                    hasMore = docs.size.toLong() >= pageSize
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "products")
            Result.failure(e)
        }
    }

    fun observeHomeBanners(
        includeInactiveForBootstrapAdmin: Boolean,
        limitCount: Long = HOME_BANNERS_LIMIT
    ): Flow<List<HomeBannerItem>> {
        val base = if (includeInactiveForBootstrapAdmin) {
            db.collection("home_banners")
        } else {
            db.collection("home_banners").whereEqualTo("active", true)
        }
        return base
            .orderBy("sortOrder", Query.Direction.ASCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    HomeBannerItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
    }

    suspend fun fetchCategoriesFromServer(
        includeInactiveForBootstrapAdmin: Boolean,
        limitCount: Long = CATEGORIES_LIMIT
    ): Result<List<CategoryItem>> = try {
        val base = if (includeInactiveForBootstrapAdmin) {
            db.collection("categories")
        } else {
            db.collection("categories").whereEqualTo("active", true)
        }
        val snap = base.orderBy("sortOrder", Query.Direction.ASCENDING).limit(limitCount).get(Source.SERVER).await()
        Result.success(snap.toObjects(CategoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun fetchBrandsFromServer(
        includeInactiveForBootstrapAdmin: Boolean,
        limitCount: Long = BRANDS_LIMIT
    ): Result<List<BrandItem>> = try {
        val base = if (includeInactiveForBootstrapAdmin) {
            db.collection("brands")
        } else {
            db.collection("brands").whereEqualTo("active", true)
        }
        val snap = base.orderBy("sortOrder", Query.Direction.ASCENDING).limit(limitCount).get(Source.SERVER).await()
        Result.success(snap.toObjects(BrandItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun fetchHomeBannersFromServer(
        includeInactiveForBootstrapAdmin: Boolean,
        limitCount: Long = HOME_BANNERS_LIMIT
    ): Result<List<HomeBannerItem>> = try {
        val base = if (includeInactiveForBootstrapAdmin) {
            db.collection("home_banners")
        } else {
            db.collection("home_banners").whereEqualTo("active", true)
        }
        val snap = base.orderBy("sortOrder", Query.Direction.ASCENDING).limit(limitCount).get(Source.SERVER).await()
        Result.success(snap.toObjects(HomeBannerItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeCart(
        userId: String,
        limitCount: Long = CART_LIMIT
    ): Flow<List<CartItem>> =
        db.collection("users").document(userId).collection("cart")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CartItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    fun observeFavorites(
        userId: String,
        limitCount: Long = FAVORITES_LIMIT
    ): Flow<List<FavoriteItem>> =
        db.collection("users").document(userId).collection("favorites")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FavoriteItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    fun observeNotifications(
        userId: String,
        limitCount: Long = NOTIFICATIONS_LIMIT
    ): Flow<List<NotificationItem>> =
        db.collection("users").document(userId).collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    NotificationItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    fun observeMyOrders(
        userId: String,
        limitCount: Long = MY_ORDERS_LIMIT
    ): Flow<List<OrderRecord>> =
        db.collection("orders")
            .whereEqualTo("userId", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    OrderRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    fun observeAllOrders(
        limitCount: Long = ADMIN_ORDERS_LIMIT
    ): Flow<List<OrderRecord>> =
        db.collection("orders")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    OrderRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    fun observeAllCustomers(
        limitCount: Long = ADMIN_CUSTOMERS_LIMIT
    ): Flow<List<UserProfile>> =
        db.collection("users")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    fun observeReviews(
        limitCount: Long = REVIEWS_LIMIT
    ): Flow<List<ProductReview>> =
        db.collection("reviews")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ProductReview::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    suspend fun submitReview(
        product: ProductItem,
        authorName: String,
        rating: Int,
        comment: String
    ): Result<Unit> {
        var path = "reviews/unauthenticated"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("User must be signed in before submitting a review.")
            val uid = user.uid
            val safeProductId = sanitizeFirestoreId(product.id)
            val reviewId = sanitizeFirestoreId("rev_${uid.take(24)}_${safeProductId}")
            path = "reviews/$reviewId"
            val docRef = db.collection("reviews").document(reviewId)
            val existing = docRef.get().await()
            val safeAuthor = authorName.trim().ifBlank { user.displayName?.trim().orEmpty() }
                .ifBlank { "TAVEN" }.take(100)
            val safeRating = rating.coerceIn(1, 5)
            val safeComment = comment.trim().take(1000)

            val payload = mutableMapOf<String, Any>(
                "productId" to safeProductId,
                "productNameRu" to product.nameRu.trim().take(160),
                "productNameUz" to product.nameUz.trim().take(160),
                "userId" to uid,
                "authorName" to safeAuthor,
                "rating" to safeRating,
                "comment" to safeComment,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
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

    suspend fun deleteReview(reviewId: String): Result<Unit> {
        val safeId = sanitizeFirestoreId(reviewId)
        val path = "reviews/$safeId"
        return try {
            requireUserId()
            db.collection("reviews").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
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
                    "fullName" to (user.displayName?.take(100) ?: "TAVEN Guest"),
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
                    "avatarUrl" to (ImageStorageHelper.sanitizeCloudImageUrl(user.photoUrl?.toString())),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>()
                val existingFullName = existing.getString("fullName").orEmpty().trim()
                val authDisplayName = user.displayName?.trim()?.take(100).orEmpty()
                if ((existingFullName.isBlank() || existingFullName.equals("TAVEN Guest", ignoreCase = true)) &&
                    authDisplayName.isNotBlank() &&
                    !authDisplayName.equals("TAVEN Guest", ignoreCase = true)
                ) {
                    updates["fullName"] = authDisplayName
                }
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
                val existingAvatar = existing.getString("avatarUrl").orEmpty().trim()
                val authPhotoUrl = ImageStorageHelper.sanitizeCloudImageUrl(user.photoUrl?.toString())
                if (existingAvatar.isBlank() && !authPhotoUrl.isNullOrBlank()) {
                    updates["avatarUrl"] = authPhotoUrl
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
        GreenleafSeedData.homeBanners.forEach { banner ->
            val ref = db.collection("home_banners").document(banner.id)
            batch.set(
                ref,
                mapOf(
                    "kind" to banner.kind,
                    "titleRu" to banner.titleRu,
                    "titleUz" to banner.titleUz,
                    "subtitleRu" to banner.subtitleRu,
                    "subtitleUz" to banner.subtitleUz,
                    "ctaLabelRu" to banner.ctaLabelRu,
                    "ctaLabelUz" to banner.ctaLabelUz,
                    "imageKey" to banner.imageKey,
                    "targetType" to banner.targetType,
                    "targetValue" to banner.targetValue,
                    "sortOrder" to banner.sortOrder,
                    "active" to banner.active,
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

    suspend fun updateFullName(fullName: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val cleaned = fullName.trim().take(100)
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "fullName" to cleaned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val profileUpdate = com.google.firebase.auth.UserProfileChangeRequest.Builder()
                .setDisplayName(cleaned)
                .build()
            runCatching { auth.currentUser?.updateProfile(profileUpdate)?.await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserAvatarUrl(avatarUrl: String?): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val safeUrl = ImageStorageHelper.sanitizeCloudImageUrl(avatarUrl)
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "avatarUrl" to safeUrl,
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
                    "fullName" to (user.displayName?.take(100) ?: "TAVEN Guest"),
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

            val paymentStatus = "pending"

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

            // Update customer aggregate stats atomically so rules >= check never races with cached profile
            val userRef = db.collection("users").document(uid)
            batch.update(
                userRef,
                mapOf(
                    "ordersCount" to FieldValue.increment(1L),
                    "totalSpentUzs" to FieldValue.increment(total),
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
            val cleanImageUrl = ImageStorageHelper.sanitizeCloudImageUrl(product.imageUrl)
            val shouldCreate = isNew || product.createdAt == null
            if (shouldCreate) {
                if (cleanImageUrl != null) {
                    baseMap["imageUrl"] = cleanImageUrl
                }
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseMap).await()
            } else {
                baseMap["imageUrl"] = cleanImageUrl ?: FieldValue.delete()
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

    suspend fun adminUpsertHomeBanner(banner: HomeBannerItem, isNew: Boolean): Result<String> {
        val safeId = if (isNew || banner.id.isBlank()) {
            "banner_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        } else {
            sanitizeFirestoreId(banner.id)
        }
        val path = "home_banners/$safeId"
        return try {
            requireUserId()
            val resolvedKind = HomeBannerKind.fromCode(banner.kind)
            val resolvedTarget = HomeBannerTargetType.fromCode(banner.targetType)
            val cleanTargetValue = when (resolvedTarget) {
                HomeBannerTargetType.CATALOG, HomeBannerTargetType.NONE -> ""
                HomeBannerTargetType.URL -> banner.targetValue.trim().take(300).let {
                    if (it.startsWith("https://", ignoreCase = true)) it else ""
                }
                else -> banner.targetValue.trim().take(300)
            }
            val hexRegex = Regex("^#[0-9A-Fa-f]{6}$")
            val cleanHex: (String) -> String = { raw ->
                raw.trim().uppercase().takeIf { hexRegex.matches(it) }.orEmpty()
            }
            val payload = mutableMapOf<String, Any>(
                "kind" to resolvedKind.code,
                "titleRu" to banner.titleRu.trim().take(120).ifBlank { "Баннер" },
                "titleUz" to banner.titleUz.trim().take(120).ifBlank { banner.titleRu.trim().take(120).ifBlank { "Banner" } },
                "subtitleRu" to banner.subtitleRu.trim().take(300),
                "subtitleUz" to banner.subtitleUz.trim().take(300),
                "ctaLabelRu" to banner.ctaLabelRu.trim().take(60),
                "ctaLabelUz" to banner.ctaLabelUz.trim().take(60),
                "imageKey" to banner.imageKey.ifBlank { "img_hero_botanical" }.take(120),
                "targetType" to resolvedTarget.code,
                "targetValue" to cleanTargetValue,
                "sortOrder" to banner.sortOrder.coerceIn(0L, 1000L),
                "active" to banner.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (resolvedKind.isStartupPromo) {
                payload["bgColorHex"] = cleanHex(banner.bgColorHex)
                payload["textColorHex"] = cleanHex(banner.textColorHex)
                payload["buttonColorHex"] = cleanHex(banner.buttonColorHex)
                payload["buttonTextColorHex"] = cleanHex(banner.buttonTextColorHex)
                payload["badgeText"] = banner.badgeText.trim().take(60)
                payload["priceLabel"] = banner.priceLabel.trim().take(40)
                payload["oldPriceLabel"] = banner.oldPriceLabel.trim().take(40)
                payload["durationSec"] = banner.durationSec.coerceIn(2L, 30L)
                payload["showDecorations"] = banner.showDecorations
                payload["displayFrequency"] = PromoDisplayFrequency.fromCode(banner.displayFrequency).code
            }
            val cleanUrl = ImageStorageHelper.sanitizeCloudImageUrl(banner.imageUrl)
            val docRef = db.collection("home_banners").document(safeId)
            if (isNew) {
                if (cleanUrl != null) {
                    payload["imageUrl"] = cleanUrl
                }
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                payload["imageUrl"] = cleanUrl ?: FieldValue.delete()
                docRef.update(payload).await()
            }
            Result.success(safeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteHomeBanner(bannerId: String): Result<Unit> {
        val safeId = sanitizeFirestoreId(bannerId)
        val path = "home_banners/$safeId"
        return try {
            requireUserId()
            db.collection("home_banners").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetProductFeaturedTag(productId: String, tag: FeaturedTag): Result<Unit> {
        val safeId = sanitizeFirestoreId(productId)
        val path = "products/$safeId"
        return try {
            requireUserId()
            db.collection("products").document(safeId).update(
                mapOf(
                    "featuredTag" to tag.code,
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
                "Отлично! Заказ $orderNumber подтверждён менеджером TAVEN.",
                "Ajoyib! $orderNumber buyurtmangiz TAVEN menejeri tomonidan tasdiqlandi."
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
                "Спасибо за покупку в TAVEN! Ждём вас снова.",
                "TAVEN xaridiga rahmat! Sizni yana kutib qolamiz."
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

    companion object {
        const val PRODUCTS_PAGE_SIZE = 20L
        const val CATEGORIES_LIMIT = 30L
        const val BRANDS_LIMIT = 30L
        const val HOME_BANNERS_LIMIT = 20L
        const val CART_LIMIT = 50L
        const val FAVORITES_LIMIT = 50L
        const val NOTIFICATIONS_LIMIT = 30L
        const val MY_ORDERS_LIMIT = 20L
        const val ADMIN_ORDERS_LIMIT = 30L
        const val ADMIN_CUSTOMERS_LIMIT = 30L
        const val REVIEWS_LIMIT = 20L
    }
}
