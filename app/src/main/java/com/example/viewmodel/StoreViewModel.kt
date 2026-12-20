package com.example.viewmodel

import com.example.security.SafeLogger
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.BrandItem
import com.example.data.CartItem
import com.example.data.CartSummary
import com.example.data.CategoryItem
import com.example.data.DeliveryMethod
import com.example.data.GreenleafRepository
import com.example.data.GreenleafSeedData
import com.example.data.NotificationItem
import com.example.data.OrderRecord
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.ProductItem
import com.example.data.SavedAddress
import com.example.data.SortOption
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.UserPreferencesStore
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.LegalMetadata
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

sealed interface StoreDestination {
    data class ProductDetail(val product: ProductItem) : StoreDestination
    data object Checkout : StoreDestination
    data object OrdersHistory : StoreDestination
    data object Notifications : StoreDestination
    data object AdminDashboard : StoreDestination
    data object Support : StoreDestination
    data object TermsOfService : StoreDestination
    data object PrivacyPolicy : StoreDestination
    data object SavedAddresses : StoreDestination
    data class MapAddressPicker(
        val editingAddress: SavedAddress? = null,
        val applyToCheckout: Boolean = false
    ) : StoreDestination
}

@Immutable
data class CatalogFilterState(
    val query: String = "",
    val selectedCategoryId: String? = null,
    val selectedBrand: String? = null,
    val minPriceUzs: Long = 0L,
    val maxPriceUzs: Long = 500_000L,
    val discountedOnly: Boolean = false,
    val sortOption: SortOption = SortOption.POPULAR
)

class StoreViewModel(
    private val repository: GreenleafRepository,
    private val currentUserId: String,
    private val prefsStore: UserPreferencesStore? = null
) : ViewModel() {

    private val isBootstrappedSuperAdmin: Boolean = repository.isBootstrappedAdmin()

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiStateFlow("UserProfile")

    private val isAdminRegistry: StateFlow<Boolean> =
        repository.observeIsAdminRegistry(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(false)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val isSuperAdmin: StateFlow<Boolean> =
        flowOf(isBootstrappedSuperAdmin)
            .stateIn(viewModelScope, SharingStarted.Eagerly, isBootstrappedSuperAdmin)

    val isAdmin: StateFlow<Boolean> = isAdminRegistry
        .map { registry -> isBootstrappedSuperAdmin || registry }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), isBootstrappedSuperAdmin)

    val userRole: StateFlow<UserRole> = isAdminRegistry
        .map { registry ->
            when {
                isBootstrappedSuperAdmin -> UserRole.SUPER_ADMIN
                registry -> UserRole.ADMIN
                else -> UserRole.CUSTOMER
            }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            if (isBootstrappedSuperAdmin) UserRole.SUPER_ADMIN else UserRole.CUSTOMER
        )

    val rawCategories: StateFlow<UiState<List<CategoryItem>>> =
        repository.observeCategories(isBootstrappedSuperAdmin)
            .toUiStateFlow("Categories")

    val rawBrands: StateFlow<UiState<List<BrandItem>>> =
        repository.observeBrands(isBootstrappedSuperAdmin)
            .toUiStateFlow("Brands")

    val rawProducts: StateFlow<UiState<List<ProductItem>>> =
        repository.observeProducts(isBootstrappedSuperAdmin)
            .toUiStateFlow("Products")

    val categories: StateFlow<List<CategoryItem>> = rawCategories
        .map { state ->
            val live = (state as? UiState.Success)?.data.orEmpty()
            live.ifEmpty { GreenleafSeedData.categories }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), GreenleafSeedData.categories)

    val brands: StateFlow<List<BrandItem>> = rawBrands
        .map { state ->
            val live = (state as? UiState.Success)?.data.orEmpty()
            live.ifEmpty { GreenleafSeedData.brands }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), GreenleafSeedData.brands)

    val isUsingDemoCatalog: StateFlow<Boolean> = rawProducts
        .map { state -> (state as? UiState.Success)?.data.isNullOrEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), true)

    val products: StateFlow<List<ProductItem>> = rawProducts
        .map { state ->
            val live = (state as? UiState.Success)?.data.orEmpty()
            live.ifEmpty { GreenleafSeedData.products }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), GreenleafSeedData.products)

    // --- Centralized Optimistic Cart Engine ---

    private val _remoteCartLoaded = MutableStateFlow(false)
    private val remoteCartItems: StateFlow<List<CartItem>> =
        repository.observeCart(currentUserId)
            .onEach { _remoteCartLoaded.value = true }
            .toListStateFlow("Cart")

    private val _cachedLocalCart = MutableStateFlow<List<CartItem>>(emptyList())
    private val _optimisticOverrides = MutableStateFlow<Map<String, CartItem?>>(emptyMap())
    private val cartMutexMap = ConcurrentHashMap<String, Mutex>()
    private val desiredCartTargetMap = ConcurrentHashMap<String, Long>()

    val cartItems: StateFlow<List<CartItem>> = combine(
        remoteCartItems,
        _remoteCartLoaded,
        _cachedLocalCart,
        _optimisticOverrides
    ) { remote, remoteLoaded, cached, overrides ->
        val base = if (remoteLoaded) remote else cached
        val byProductId = LinkedHashMap<String, CartItem>(base.size + overrides.size)
        base.forEach { item ->
            val pid = item.productId.ifBlank { item.id }
            if (pid.isNotBlank() && item.quantity > 0L) {
                byProductId[pid] = item
            }
        }
        overrides.forEach { (pid, overrideItem) ->
            if (overrideItem == null || overrideItem.quantity <= 0L) {
                byProductId.remove(pid)
            } else {
                byProductId[pid] = overrideItem
            }
        }
        byProductId.values.toList()
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val cartQuantities: StateFlow<Map<String, Long>> = cartItems
        .map { items ->
            items.associate { it.productId.ifBlank { it.id } to it.quantity }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val cartSummary: StateFlow<CartSummary> = cartItems
        .map { items ->
            val totalItems = items.sumOf { it.quantity }.toInt()
            val subtotal = items.sumOf { it.priceUzs * it.quantity }
            val deliveryFee = if (subtotal == 0L || subtotal >= GreenleafSeedData.FREE_DELIVERY_THRESHOLD_UZS) {
                0L
            } else {
                GreenleafSeedData.STANDARD_DELIVERY_FEE_UZS
            }
            CartSummary(
                totalItems = totalItems,
                uniqueProducts = items.size,
                subtotalUzs = subtotal,
                deliveryFeeUzs = deliveryFee,
                totalUzs = subtotal + deliveryFee
            )
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, CartSummary())

    val favoriteIds: StateFlow<Set<String>> = run {
        var hasEmitted = false
        repository.observeFavorites(currentUserId)
            .map { list -> list.map { it.productId }.toSet() }
            .onEach { hasEmitted = true }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (!hasEmitted) emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())
    }

    val notifications: StateFlow<List<NotificationItem>> =
        repository.observeNotifications(currentUserId)
            .toListStateFlow("Notifications")

    val myOrders: StateFlow<List<OrderRecord>> =
        repository.observeMyOrders(currentUserId)
            .toListStateFlow("MyOrders")

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminAllOrders: StateFlow<List<OrderRecord>> =
        flowOf(isBootstrappedSuperAdmin).flatMapLatest { allowed ->
            if (allowed) repository.observeAllOrders() else flowOf(emptyList())
        }.toListStateFlow("AdminOrders")

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminAllCustomers: StateFlow<List<UserProfile>> =
        flowOf(isBootstrappedSuperAdmin).flatMapLatest { allowed ->
            if (allowed) repository.observeAllCustomers() else flowOf(emptyList())
        }.toListStateFlow("AdminCustomers")

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _subScreenStack = MutableStateFlow<List<StoreDestination>>(emptyList())
    val subScreenStack: StateFlow<List<StoreDestination>> = _subScreenStack.asStateFlow()

    private val _selectedCity = MutableStateFlow("Ташкент")
    val selectedCity: StateFlow<String> = _selectedCity.asStateFlow()

    private val _cachedSavedAddresses = MutableStateFlow<List<SavedAddress>>(emptyList())
    private val _cachedAddressesLoaded = MutableStateFlow(false)
    private val _checkoutPickedAddress = MutableStateFlow<SavedAddress?>(null)
    val checkoutPickedAddress: StateFlow<SavedAddress?> = _checkoutPickedAddress.asStateFlow()

    val savedAddresses: StateFlow<List<SavedAddress>> = combine(userProfile, _cachedSavedAddresses) { profState, cached ->
        val remoteList = (profState as? UiState.Success)?.data?.effectiveSavedAddresses().orEmpty()
        remoteList.ifEmpty { cached }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val defaultAddress: StateFlow<SavedAddress?> = savedAddresses
        .map { list -> list.firstOrNull { it.defaultAddress } ?: list.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val addressOnboardingResolved: StateFlow<Boolean> = combine(userProfile, _cachedAddressesLoaded) { profState, localLoaded ->
        profState !is UiState.Loading || localLoaded
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val needsAddressOnboarding: StateFlow<Boolean> = combine(userProfile, savedAddresses) { profState, addrs ->
        if (addrs.isNotEmpty()) {
            false
        } else if (profState is UiState.Success) {
            val p = profState.data
            p == null || (p.address.isBlank() && p.effectiveSavedAddresses().isEmpty())
        } else {
            false
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    private val _localAcceptedTermsVersion = MutableStateFlow<String?>(null)
    val needsTermsReacceptance: StateFlow<Boolean> = combine(userProfile, _localAcceptedTermsVersion) { profState, localVer ->
        if (localVer == LegalMetadata.TERMS_VERSION) {
            false
        } else if (profState is UiState.Success) {
            val remoteVer = profState.data?.acceptedTermsVersion.orEmpty()
            remoteVer != LegalMetadata.TERMS_VERSION
        } else {
            false
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    private val _languageOverride = MutableStateFlow<AppLanguage?>(null)
    val language: StateFlow<AppLanguage> = combine(userProfile, _languageOverride) { prof, override ->
        override ?: AppLanguage.fromCode((prof as? UiState.Success)?.data?.language)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AppLanguage.RU)

    private val _themeOverride = MutableStateFlow<ThemeMode?>(null)
    val themeMode: StateFlow<ThemeMode> = combine(userProfile, _themeOverride) { prof, override ->
        override ?: ThemeMode.fromCode((prof as? UiState.Success)?.data?.darkMode)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ThemeMode.LIGHT)

    private val _filterState = MutableStateFlow(CatalogFilterState())
    val filterState: StateFlow<CatalogFilterState> = _filterState.asStateFlow()

    @OptIn(FlowPreview::class)
    val filteredProducts: StateFlow<List<ProductItem>> = combine(
        products,
        _filterState.debounce(70L)
    ) { all, filter ->
        filteredProducts(all, filter)
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), GreenleafSeedData.products)

    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        if (prefsStore != null) {
            viewModelScope.launch {
                prefsStore.preferencesFlow.collect { snap ->
                    _selectedCity.value = snap.selectedCity
                    if (snap.recentSearches.isNotEmpty()) {
                        _recentSearches.value = snap.recentSearches
                    }
                    if (_languageOverride.value == null && !snap.languageCode.isNullOrBlank()) {
                        _languageOverride.value = AppLanguage.fromCode(snap.languageCode)
                    }
                    if (_themeOverride.value == null && !snap.themeModeCode.isNullOrBlank()) {
                        _themeOverride.value = ThemeMode.fromCode(snap.themeModeCode)
                    }
                    if (snap.cachedCartUid == currentUserId && _cachedLocalCart.value.isEmpty() && snap.cachedCartItems.isNotEmpty()) {
                        _cachedLocalCart.value = snap.cachedCartItems
                    }
                    if (snap.cachedAddressesUid == currentUserId && snap.cachedAddresses.isNotEmpty()) {
                        _cachedSavedAddresses.value = snap.cachedAddresses
                    }
                    _cachedAddressesLoaded.value = true
                    if (snap.acceptedTermsUid == currentUserId && !snap.acceptedTermsVersion.isNullOrBlank()) {
                        _localAcceptedTermsVersion.value = snap.acceptedTermsVersion
                    }
                }
            }
            viewModelScope.launch {
                cartItems.collect { currentCart ->
                    if (_remoteCartLoaded.value || _optimisticOverrides.value.isNotEmpty()) {
                        prefsStore.saveCartBackup(currentUserId, currentCart)
                    }
                }
            }
        } else {
            _cachedAddressesLoaded.value = true
        }
        viewModelScope.launch {
            repository.ensureUserProfileAndSeedIfAdmin()
        }
    }

    fun selectTab(index: Int) {
        val clamped = index.coerceIn(0, 4)
        if (_selectedTab.value != clamped) {
            _selectedTab.value = clamped
        }
    }

    fun openDestination(destination: StoreDestination) {
        _subScreenStack.update { stack ->
            if (stack.lastOrNull() == destination) stack else stack + destination
        }
    }

    fun replaceTopDestination(destination: StoreDestination) {
        _subScreenStack.update { stack ->
            if (stack.isEmpty()) listOf(destination) else stack.dropLast(1) + destination
        }
    }

    fun popDestination() {
        _subScreenStack.update { stack ->
            if (stack.isEmpty()) stack else stack.dropLast(1)
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun postMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun selectCity(city: String) {
        _selectedCity.value = city
        if (prefsStore != null) {
            viewModelScope.launch { prefsStore.saveCity(city) }
        }
    }

    fun setLanguage(lang: AppLanguage) {
        _languageOverride.value = lang
        viewModelScope.launch {
            prefsStore?.saveLanguage(lang)
            repository.updateLanguageAndTheme(lang, themeMode.value)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeOverride.value = mode
        viewModelScope.launch {
            prefsStore?.saveThemeMode(mode)
            repository.updateLanguageAndTheme(language.value, mode)
        }
    }

    fun updateSearchQuery(query: String) {
        _filterState.update { it.copy(query = query) }
    }

    fun commitSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            val updated = (listOf(trimmed) + _recentSearches.value.filterNot { it.equals(trimmed, ignoreCase = true) }).take(6)
            _recentSearches.value = updated
            if (prefsStore != null) {
                viewModelScope.launch { prefsStore.saveRecentSearches(updated) }
            }
        }
        _filterState.update { it.copy(query = trimmed) }
    }

    fun selectCategoryFilter(categoryId: String?) {
        _filterState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun selectBrandFilter(brand: String?) {
        _filterState.update { it.copy(selectedBrand = brand) }
    }

    fun applyFilters(
        brand: String?,
        minPriceUzs: Long,
        maxPriceUzs: Long,
        discountedOnly: Boolean,
        sortOption: SortOption
    ) {
        _filterState.update {
            it.copy(
                selectedBrand = brand,
                minPriceUzs = minPriceUzs,
                maxPriceUzs = maxPriceUzs,
                discountedOnly = discountedOnly,
                sortOption = sortOption
            )
        }
    }

    fun clearAllFilters() {
        _filterState.value = CatalogFilterState()
    }

    fun filteredProducts(
        allProducts: List<ProductItem>,
        filter: CatalogFilterState
    ): List<ProductItem> {
        val q = filter.query.trim()
        val hasQuery = q.isNotEmpty()
        val filtered = allProducts.filter { p ->
            if (!p.active) return@filter false
            if (filter.selectedCategoryId != null && p.categoryId != filter.selectedCategoryId) return@filter false
            if (filter.selectedBrand != null && !p.brand.equals(filter.selectedBrand, ignoreCase = true)) return@filter false
            if (p.priceUzs !in filter.minPriceUzs..filter.maxPriceUzs) return@filter false
            if (filter.discountedOnly && !p.hasDiscount) return@filter false
            if (!hasQuery) return@filter true
            p.nameRu.contains(q, ignoreCase = true) ||
                p.nameUz.contains(q, ignoreCase = true) ||
                p.brand.contains(q, ignoreCase = true) ||
                p.descriptionRu.contains(q, ignoreCase = true) ||
                p.descriptionUz.contains(q, ignoreCase = true)
        }
        return when (filter.sortOption) {
            SortOption.POPULAR -> filtered.sortedByDescending { it.popularity }
            SortOption.NEWEST -> filtered.sortedByDescending { it.createdAt?.seconds ?: 0L }
            SortOption.PRICE_ASC -> filtered.sortedBy { it.priceUzs }
            SortOption.PRICE_DESC -> filtered.sortedByDescending { it.priceUzs }
        }
    }

    // --- Centralized Optimistic Ozon-Style Cart Mutations ---

    fun incrementProductCart(product: ProductItem, stockLimitMsg: String? = null) {
        val currentQty = cartQuantities.value[product.id] ?: 0L
        val maxAllowed = product.stock.coerceIn(0L, 99L)
        if (maxAllowed <= 0L) return
        if (currentQty >= maxAllowed) {
            if (!stockLimitMsg.isNullOrBlank()) {
                _snackbarMessage.value = stockLimitMsg
            }
            return
        }
        setProductCartQuantity(product, currentQty + 1L)
    }

    fun decrementProductCart(product: ProductItem) {
        val currentQty = cartQuantities.value[product.id] ?: 0L
        if (currentQty <= 0L) return
        setProductCartQuantity(product, currentQty - 1L)
    }

    fun addToCart(product: ProductItem, quantity: Long = 1L, successMsg: String? = null) {
        val currentQty = cartQuantities.value[product.id] ?: 0L
        val maxAllowed = product.stock.coerceIn(0L, 99L)
        if (maxAllowed <= 0L) return
        val nextQty = (currentQty + quantity).coerceIn(1L, maxAllowed)
        setProductCartQuantity(product, nextQty, successMsg)
    }

    fun setProductCartQuantity(product: ProductItem, targetQuantity: Long, feedbackMsg: String? = null) {
        val productId = product.id
        if (productId.isBlank()) return
        val maxAllowed = product.stock.coerceIn(0L, 99L)
        val clamped = targetQuantity.coerceIn(0L, maxAllowed)

        desiredCartTargetMap[productId] = clamped
        _optimisticOverrides.update { current ->
            val next = current.toMutableMap()
            next[productId] = if (clamped <= 0L) {
                null
            } else {
                CartItem(
                    id = productId,
                    productId = productId,
                    nameRu = product.nameRu,
                    nameUz = product.nameUz,
                    brand = product.brand,
                    priceUzs = product.priceUzs,
                    originalPriceUzs = product.originalPriceUzs,
                    quantity = clamped,
                    imageKey = product.imageKey,
                    imageUrl = product.imageUrl
                )
            }
            next
        }
        if (!feedbackMsg.isNullOrBlank() && clamped > 0L) {
            _snackbarMessage.value = feedbackMsg
        }

        val mutex = cartMutexMap.getOrPut(productId) { Mutex() }
        viewModelScope.launch {
            mutex.withLock {
                val targetToPersist = desiredCartTargetMap[productId] ?: return@withLock
                val res = repository.setCartProductQuantity(product, targetToPersist)
                if (res.isFailure) {
                    _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Cart sync error"
                }
                if (desiredCartTargetMap[productId] == targetToPersist && _remoteCartLoaded.value) {
                    _optimisticOverrides.update { current ->
                        val next = current.toMutableMap()
                        next.remove(productId)
                        next
                    }
                }
            }
        }
    }

    fun updateCartQuantity(item: CartItem, newQty: Long, stockLimitMsg: String? = null) {
        val productId = item.productId.ifBlank { item.id }
        val liveProduct = products.value.firstOrNull { it.id == productId }
            ?: ProductItem(
                id = productId,
                nameRu = item.nameRu,
                nameUz = item.nameUz,
                brand = item.brand,
                priceUzs = item.priceUzs,
                originalPriceUzs = item.originalPriceUzs,
                stock = 99L,
                imageKey = item.imageKey,
                imageUrl = item.imageUrl
            )
        val maxAllowed = liveProduct.stock.coerceIn(0L, 99L)
        if (newQty > maxAllowed && !stockLimitMsg.isNullOrBlank()) {
            _snackbarMessage.value = stockLimitMsg
        }
        setProductCartQuantity(liveProduct, newQty)
    }

    fun removeFromCart(item: CartItem) {
        updateCartQuantity(item, 0L)
    }

    fun toggleFavorite(productId: String) {
        val currentlyFav = favoriteIds.value.contains(productId)
        viewModelScope.launch {
            repository.toggleFavorite(productId, currentlyFav)
        }
    }

    fun updateProfile(
        fullName: String,
        phone: String,
        city: String,
        address: String,
        savedAddresses: List<String>,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.updateProfile(
                fullName = fullName,
                phone = phone,
                city = city,
                address = address,
                savedAddresses = savedAddresses,
                language = language.value,
                darkMode = themeMode.value
            )
            onResult(res.isSuccess)
        }
    }

    fun clearCheckoutPickedAddress() {
        _checkoutPickedAddress.value = null
    }

    fun setCheckoutPickedAddress(address: SavedAddress) {
        _checkoutPickedAddress.value = address
    }

    fun saveOrUpdateSavedAddress(
        address: SavedAddress,
        makeDefault: Boolean = address.defaultAddress,
        applyToCheckout: Boolean = false,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val current = savedAddresses.value.toMutableList()
        val finalId = address.id.ifBlank { "addr_${UUID.randomUUID().toString().replace("-", "").take(10)}" }
        val updatedItem = address.copy(
            id = finalId,
            defaultAddress = makeDefault || current.isEmpty()
        )
        val idx = current.indexOfFirst { it.id == finalId }
        val baseList = if (idx >= 0) {
            current[idx] = updatedItem
            current
        } else {
            (listOf(updatedItem) + current).take(10).toMutableList()
        }
        val finalList = if (updatedItem.defaultAddress) {
            baseList.map { it.copy(defaultAddress = it.id == finalId) }
        } else {
            baseList
        }
        if (applyToCheckout) {
            _checkoutPickedAddress.value = updatedItem
        }
        persistAddressList(finalList, updatedItem, onComplete)
    }

    fun setDefaultSavedAddress(addressId: String, onComplete: (Boolean) -> Unit = {}) {
        val current = savedAddresses.value
        val updated = current.map { it.copy(defaultAddress = it.id == addressId) }
        val chosen = updated.firstOrNull { it.defaultAddress }
        persistAddressList(updated, chosen, onComplete)
    }

    fun deleteSavedAddress(addressId: String, onComplete: (Boolean) -> Unit = {}) {
        val remaining = savedAddresses.value.filterNot { it.id == addressId }
        val normalized = if (remaining.isNotEmpty() && remaining.none { it.defaultAddress }) {
            remaining.mapIndexed { idx, item -> item.copy(defaultAddress = idx == 0) }
        } else {
            remaining
        }
        persistAddressList(normalized, normalized.firstOrNull { it.defaultAddress }, onComplete)
    }

    private fun persistAddressList(
        list: List<SavedAddress>,
        defaultAddr: SavedAddress?,
        onComplete: (Boolean) -> Unit
    ) {
        _cachedSavedAddresses.value = list
        if (defaultAddr != null && defaultAddr.city.isNotBlank()) {
            _selectedCity.value = defaultAddr.city
        }
        viewModelScope.launch {
            prefsStore?.saveSavedAddresses(currentUserId, list)
            if (defaultAddr != null && defaultAddr.city.isNotBlank()) {
                prefsStore?.saveCity(defaultAddr.city)
            }
            val res = repository.saveDeliveryAddresses(list, language.value)
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Address save failed"
            }
            onComplete(res.isSuccess)
        }
    }

    fun acceptCurrentTerms(onComplete: (Boolean) -> Unit = {}) {
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        _localAcceptedTermsVersion.value = LegalMetadata.TERMS_VERSION
        viewModelScope.launch {
            prefsStore?.saveAcceptedTerms(currentUserId, LegalMetadata.TERMS_VERSION, iso)
            val res = repository.recordTermsAcceptance(LegalMetadata.TERMS_VERSION, iso)
            onComplete(res.isSuccess)
        }
    }

    fun placeOrder(
        customerName: String,
        customerPhone: String,
        city: String,
        address: String,
        deliveryMethod: DeliveryMethod,
        pickupStore: String,
        paymentMethod: PaymentMethod,
        comment: String,
        onComplete: (Result<OrderRecord>) -> Unit
    ) {
        val items = cartItems.value
        val profile = (userProfile.value as? UiState.Success)?.data
        viewModelScope.launch {
            val result = repository.placeOrder(
                customerName = customerName,
                customerPhone = customerPhone,
                city = city,
                address = address,
                deliveryMethod = deliveryMethod,
                pickupStore = pickupStore,
                paymentMethod = paymentMethod,
                comment = comment,
                cartItems = items,
                currentProfile = profile
            )
            if (result.isSuccess) {
                desiredCartTargetMap.clear()
                _optimisticOverrides.value = emptyMap()
                _cachedLocalCart.value = emptyList()
                prefsStore?.saveCartBackup(currentUserId, emptyList())
            }
            onComplete(result)
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            val res = repository.cancelPendingOrder(orderId)
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Cannot cancel order"
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    // --- Admin Actions ---

    fun adminSeedCatalog() {
        viewModelScope.launch {
            val res = repository.seedInitialCatalog()
            _snackbarMessage.value = if (res.isSuccess) {
                if (language.value == AppLanguage.UZ) "Katalog yuklandi" else "Каталог синхронизирован"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Seed error"
            }
        }
    }

    fun adminSaveProduct(product: ProductItem, isNew: Boolean, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val res = repository.adminUpsertProduct(product, isNew)
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Error saving product"
            }
            onDone(res.isSuccess)
        }
    }

    fun adminDeleteProduct(productId: String) {
        viewModelScope.launch {
            val res = repository.adminDeleteProduct(productId)
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Error deleting product"
            }
        }
    }

    fun adminSaveCategory(category: CategoryItem, isNew: Boolean, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val res = repository.adminUpsertCategory(category, isNew)
            onDone(res.isSuccess)
        }
    }

    fun adminSaveBrand(brand: BrandItem, isNew: Boolean, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val res = repository.adminUpsertBrand(brand, isNew)
            onDone(res.isSuccess)
        }
    }

    fun adminUpdateOrderStatus(order: OrderRecord, status: OrderStatus, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.adminUpdateOrderStatus(order, status)
            onDone(res.isSuccess)
        }
    }

    fun adminToggleCustomerRole(customer: UserProfile, makeAdmin: Boolean) {
        viewModelScope.launch {
            val res = repository.adminSetCustomerRole(customer, makeAdmin)
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Role update failed"
            }
        }
    }

    fun deleteOwnAccount(onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.deleteCurrentAccountData()
            if (res.isSuccess) {
                runCatching { prefsStore?.clearSensitiveUserSession() }
            }
            onResult(res)
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                SafeLogger.w("StoreViewModel", "Error observing $tag", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $tag"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private fun <T> Flow<List<T>>.toListStateFlow(tag: String): StateFlow<List<T>> {
        var hasEmitted = false
        return this
            .onEach { hasEmitted = true }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                SafeLogger.w("StoreViewModel", "Error observing $tag", firestoreError ?: error)
                if (!hasEmitted) emit(emptyList())
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
