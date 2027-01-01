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
import com.example.data.FeaturedTag
import com.example.data.GreenleafRepository
import com.example.data.GreenleafSeedData
import com.example.data.HomeBannerItem
import com.example.data.NotificationItem
import com.example.data.OrderRecord
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.ProductItem
import com.example.data.ProductRatingStats
import com.example.data.ProductReview
import com.example.data.PromoDisplayFrequency
import com.example.data.SavedAddress
import com.example.data.SortOption
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.UserPreferencesStore
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.ProductPageFilter
import com.example.data.ProductsPage
import com.example.data.LegalMetadata
import com.example.util.combineFirstAndLastName
import com.example.util.hasFirstAndLastName
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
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
import kotlinx.coroutines.tasks.await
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
    data object MyReviews : StoreDestination
    data object ProfileSettings : StoreDestination
    data object HelpCenter : StoreDestination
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
    private val prefsStore: UserPreferencesStore? = null,
    private val authDisplayName: String = ""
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

    private val _extraProductPages = MutableStateFlow<List<ProductItem>>(emptyList())
    private val _isLoadingMoreProducts = MutableStateFlow(false)
    val isLoadingMoreProducts: StateFlow<Boolean> = _isLoadingMoreProducts.asStateFlow()
    private val _hasMoreProducts = MutableStateFlow(false)
    val hasMoreProducts: StateFlow<Boolean> = _hasMoreProducts.asStateFlow()
    private var lastHomeProductDoc: DocumentSnapshot? = null
    private var productPaginationJob: Job? = null

    private val rawProductsPage: StateFlow<UiState<ProductsPage>> =
        repository.observeProductsFirstPage(
            includeInactiveForBootstrapAdmin = isBootstrappedSuperAdmin,
            pageSize = GreenleafRepository.PRODUCTS_PAGE_SIZE
        )
            .onEach { page ->
                if (_extraProductPages.value.isEmpty()) {
                    lastHomeProductDoc = page.lastDocument
                    _hasMoreProducts.value = page.hasMore
                }
            }
            .toUiStateFlow("Products")

    val rawProducts: StateFlow<UiState<List<ProductItem>>> = rawProductsPage
        .map { state ->
            when (state) {
                is UiState.Success -> UiState.Success(state.data.items)
                is UiState.Error -> state
                UiState.Loading -> UiState.Loading
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    private val _isRefreshingCatalog = MutableStateFlow(false)
    val isRefreshingCatalog: StateFlow<Boolean> = _isRefreshingCatalog.asStateFlow()
    private val _serverRefreshFailed = MutableStateFlow(false)

    val categories: StateFlow<List<CategoryItem>> = rawCategories
        .map { state -> (state as? UiState.Success)?.data.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val brands: StateFlow<List<BrandItem>> = rawBrands
        .map { state -> (state as? UiState.Success)?.data.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val isUsingDemoCatalog: StateFlow<Boolean> = flowOf(false)
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val isCatalogLoading: StateFlow<Boolean> = combine(
        rawProducts,
        _isRefreshingCatalog
    ) { firstPageState, refreshing ->
        firstPageState is UiState.Loading || refreshing
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), true)

    val isCatalogOffline: StateFlow<Boolean> = combine(
        rawProducts,
        _serverRefreshFailed
    ) { firstPageState, refreshFailed ->
        firstPageState is UiState.Error || (refreshFailed && (firstPageState as? UiState.Success)?.data.isNullOrEmpty())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val products: StateFlow<List<ProductItem>> = combine(
        rawProducts,
        _extraProductPages
    ) { firstPageState, extra ->
        val firstPage = (firstPageState as? UiState.Success)?.data.orEmpty()
        mergeUniqueProducts(firstPage, extra)
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val rawHomeBanners: StateFlow<UiState<List<HomeBannerItem>>> =
        repository.observeHomeBanners(isBootstrappedSuperAdmin)
            .toUiStateFlow("HomeBanners")

    val homeBanners: StateFlow<List<HomeBannerItem>> = rawHomeBanners
        .map { state -> (state as? UiState.Success)?.data.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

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
        mergeCartItems(remote, remoteLoaded, cached, overrides)
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val cartQuantities: StateFlow<Map<String, Long>> = cartItems
        .map { items ->
            items.associate { it.productId.ifBlank { it.id } to it.quantity }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    val cartSummary: StateFlow<CartSummary> = cartItems
        .map(::computeCartSummary)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), CartSummary())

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

    val allReviews: StateFlow<List<ProductReview>> =
        repository.observeReviews()
            .toListStateFlow("Reviews")

    val myReviews: StateFlow<List<ProductReview>> = allReviews
        .map { list -> list.filter { it.userId == currentUserId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private val _dismissedReviewOrderIds = MutableStateFlow<Set<String>>(emptySet())
    val dismissedReviewOrderIds: StateFlow<Set<String>> = _dismissedReviewOrderIds.asStateFlow()

    private val _seenPromosLoaded = MutableStateFlow(false)
    private val _seenStartupPromoDates = MutableStateFlow<Map<String, String>>(emptyMap())
    private val _sessionShownPromoIds = MutableStateFlow<Set<String>>(emptySet())
    private val _startupPromoResolvedForLaunch = MutableStateFlow(false)
    private val _launchStartupPromo = MutableStateFlow<HomeBannerItem?>(null)

    val pendingStartupPromo: StateFlow<HomeBannerItem?> = _launchStartupPromo.asStateFlow()

    val pendingReviewOrder: StateFlow<OrderRecord?> = combine(
        myOrders,
        myReviews,
        _dismissedReviewOrderIds
    ) { orders, reviews, dismissed ->
        val reviewedIds = reviews.map { it.productId }.toSet()
        orders.firstOrNull { order ->
            order.id.isNotBlank() &&
                order.statusEnum == OrderStatus.DELIVERED &&
                !dismissed.contains(order.id) &&
                order.items.any { it.productId.isNotBlank() && !reviewedIds.contains(it.productId) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val ratingStatsByProduct: StateFlow<Map<String, ProductRatingStats>> = allReviews
        .map { list ->
            list.groupBy { it.productId }
                .mapValues { (_, items) ->
                    val avg = items.map { it.rating.coerceIn(1, 5) }.average()
                    ProductRatingStats(average = avg, count = items.size)
                }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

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

    private val _localFullNameOverride = MutableStateFlow<String?>(null)
    val candidateFullName: StateFlow<String> = combine(userProfile, _localFullNameOverride) { profState, localName ->
        when {
            !localName.isNullOrBlank() -> localName
            profState is UiState.Success -> {
                val remoteName = profState.data?.fullName.orEmpty().trim()
                if (remoteName.isNotBlank() && !remoteName.equals("TAVEN Guest", ignoreCase = true)) {
                    remoteName
                } else {
                    authDisplayName.trim()
                }
            }
            else -> authDisplayName.trim()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), authDisplayName.trim())

    val needsNameSetup: StateFlow<Boolean> = combine(userProfile, _localFullNameOverride) { profState, localName ->
        if (localName != null && hasFirstAndLastName(localName)) {
            false
        } else if (profState is UiState.Success) {
            val remoteName = profState.data?.fullName.orEmpty().trim()
            val candidate = if (remoteName.isNotBlank() && !remoteName.equals("TAVEN Guest", ignoreCase = true)) {
                remoteName
            } else {
                authDisplayName.trim()
            }
            !hasFirstAndLastName(candidate)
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

    private val _catalogRemoteItems = MutableStateFlow<List<ProductItem>?>(null)
    private val _isLoadingMoreCatalog = MutableStateFlow(false)
    private val _hasMoreCatalog = MutableStateFlow(false)
    private var lastCatalogDoc: DocumentSnapshot? = null
    private var activeCatalogServerFilter = ProductPageFilter()
    private var catalogPaginationJob: Job? = null

    val isLoadingMoreCatalog: StateFlow<Boolean> = combine(
        _catalogRemoteItems,
        _isLoadingMoreCatalog,
        _isLoadingMoreProducts
    ) { remote, loadingCatalog, loadingHome ->
        if (remote != null) loadingCatalog else loadingHome
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val hasMoreCatalog: StateFlow<Boolean> = combine(
        _catalogRemoteItems,
        _hasMoreCatalog,
        _hasMoreProducts
    ) { remote, hasMoreCat, hasMoreHome ->
        if (remote != null) hasMoreCat else hasMoreHome
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    @OptIn(FlowPreview::class)
    val filteredProducts: StateFlow<List<ProductItem>> = combine(
        products,
        _catalogRemoteItems,
        _filterState.debounce(SEARCH_DEBOUNCE_MILLIS)
    ) { homeLoaded, catalogServerItems, filter ->
        val source = if (catalogServerItems != null && catalogServerItems.isNotEmpty()) {
            catalogServerItems
        } else {
            homeLoaded
        }
        filteredProducts(source, filter)
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _localAvatarPath = MutableStateFlow<String?>(null)
    val localAvatarPath: StateFlow<String?> = _localAvatarPath.asStateFlow()

    private val _localBirthDate = MutableStateFlow<String?>(null)
    val localBirthDate: StateFlow<String?> = _localBirthDate.asStateFlow()

    private val _localGenderCode = MutableStateFlow<String?>(null)
    val localGenderCode: StateFlow<String?> = _localGenderCode.asStateFlow()

    private val _permOnboardingResolved = MutableStateFlow(false)
    private val _permOnboardingDone = MutableStateFlow(false)
    val needsPermissionOnboarding: StateFlow<Boolean> = combine(
        _permOnboardingResolved,
        _permOnboardingDone
    ) { resolved, done -> resolved && !done }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    private var deletionRestoreHandled = false

    init {
        if (prefsStore != null) {
            observeLocalPreferences(prefsStore)
            observeCartBackup(prefsStore)
        } else {
            _cachedAddressesLoaded.value = true
        }
        bootstrapUserProfile()
        observeCatalogFilterPagination()
        evaluateStartupPromoOnce()
    }

    private fun evaluateStartupPromoOnce() {
        viewModelScope.launch {
            combine(rawHomeBanners, _seenPromosLoaded, _seenStartupPromoDates) { bannersState, loaded, seenDates ->
                Triple(bannersState, loaded, seenDates)
            }.collect { (bannersState, loaded, seenDates) ->
                if (_startupPromoResolvedForLaunch.value) return@collect
                if (!loaded) return@collect
                if (bannersState !is UiState.Success) return@collect
                _startupPromoResolvedForLaunch.value = true
                if (_subScreenStack.value.any { it is StoreDestination.AdminDashboard }) return@collect
                val todayIso = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                val candidate = bannersState.data
                    .filter { it.active && it.kindEnum.isStartupPromo }
                    .sortedBy { it.sortOrder }
                    .firstOrNull { promo ->
                        val id = promo.id.ifBlank { promo.titleRu }
                        if (_sessionShownPromoIds.value.contains(id)) return@firstOrNull false
                        when (promo.displayFrequencyEnum) {
                            PromoDisplayFrequency.ALWAYS -> true
                            PromoDisplayFrequency.ONCE_PER_SESSION -> true
                            PromoDisplayFrequency.ONCE_PER_DAY -> seenDates[id] != todayIso
                            PromoDisplayFrequency.ONCE_PER_USER -> !seenDates.containsKey(id)
                        }
                    }
                _launchStartupPromo.value = candidate
            }
        }
    }

    override fun onCleared() {
        productPaginationJob?.cancel()
        catalogPaginationJob?.cancel()
        lastHomeProductDoc = null
        lastCatalogDoc = null
        super.onCleared()
    }

    @OptIn(FlowPreview::class)
    private fun observeCatalogFilterPagination() {
        viewModelScope.launch {
            _filterState
                .map {
                    ProductPageFilter(
                        categoryId = it.selectedCategoryId,
                        brand = it.selectedBrand,
                        sortOption = it.sortOption
                    )
                }
                .distinctUntilChanged()
                .debounce(SEARCH_DEBOUNCE_MILLIS)
                .collect { pageFilter ->
                    val isDefaultFilter =
                        pageFilter.categoryId == null &&
                            pageFilter.brand == null &&
                            pageFilter.sortOption == SortOption.POPULAR
                    if (isDefaultFilter) {
                        catalogPaginationJob?.cancel()
                        activeCatalogServerFilter = pageFilter
                        lastCatalogDoc = null
                        _catalogRemoteItems.value = null
                        _hasMoreCatalog.value = false
                        _isLoadingMoreCatalog.value = false
                        return@collect
                    }
                    val isConfirmedEmptyRemote =
                        (rawProducts.value as? UiState.Success)?.data?.isEmpty() == true
                    if (isConfirmedEmptyRemote) {
                        return@collect
                    }
                    activeCatalogServerFilter = pageFilter
                    lastCatalogDoc = null
                    _hasMoreCatalog.value = false
                    loadCatalogFirstPage(pageFilter)
                }
        }
    }

    private fun loadCatalogFirstPage(pageFilter: ProductPageFilter) {
        catalogPaginationJob?.cancel()
        catalogPaginationJob = viewModelScope.launch {
            _isLoadingMoreCatalog.value = true
            try {
                val res = repository.fetchProductsPage(
                    includeInactiveForBootstrapAdmin = isBootstrappedSuperAdmin,
                    filter = pageFilter,
                    lastDocument = null,
                    pageSize = GreenleafRepository.PRODUCTS_PAGE_SIZE
                )
                res.onSuccess { page ->
                    if (activeCatalogServerFilter == pageFilter) {
                        _catalogRemoteItems.value = page.items
                        lastCatalogDoc = page.lastDocument
                        _hasMoreCatalog.value = page.hasMore
                    }
                }
            } finally {
                _isLoadingMoreCatalog.value = false
            }
        }
    }

    fun refreshCatalogFromServer() {
        if (_isRefreshingCatalog.value) return
        viewModelScope.launch {
            _isRefreshingCatalog.value = true
            try {
                val res = repository.fetchProductsPage(
                    includeInactiveForBootstrapAdmin = isBootstrappedSuperAdmin,
                    filter = activeCatalogServerFilter,
                    lastDocument = null,
                    pageSize = GreenleafRepository.PRODUCTS_PAGE_SIZE
                )
                res.onSuccess { page ->
                    _serverRefreshFailed.value = false
                    _extraProductPages.value = emptyList()
                    lastHomeProductDoc = page.lastDocument
                    _hasMoreProducts.value = page.hasMore
                    if (activeCatalogServerFilter != ProductPageFilter(sortOption = SortOption.POPULAR)) {
                        _catalogRemoteItems.value = page.items
                        lastCatalogDoc = page.lastDocument
                        _hasMoreCatalog.value = page.hasMore
                    } else {
                        _catalogRemoteItems.value = null
                    }
                }.onFailure {
                    _serverRefreshFailed.value = true
                }
            } finally {
                _isRefreshingCatalog.value = false
            }
        }
    }

    fun loadMoreProducts() {
        val cursor = lastHomeProductDoc ?: return
        if (_isLoadingMoreProducts.value || !_hasMoreProducts.value) return
        productPaginationJob?.cancel()
        productPaginationJob = viewModelScope.launch {
            _isLoadingMoreProducts.value = true
            try {
                val res = repository.fetchProductsPage(
                    includeInactiveForBootstrapAdmin = isBootstrappedSuperAdmin,
                    filter = ProductPageFilter(sortOption = SortOption.POPULAR),
                    lastDocument = cursor,
                    pageSize = GreenleafRepository.PRODUCTS_PAGE_SIZE
                )
                res.onSuccess { page ->
                    if (page.items.isNotEmpty()) {
                        _extraProductPages.update { existing -> mergeUniqueProducts(existing, page.items) }
                    }
                    lastHomeProductDoc = page.lastDocument ?: cursor
                    _hasMoreProducts.value = page.hasMore
                }
            } finally {
                _isLoadingMoreProducts.value = false
            }
        }
    }

    fun loadMoreCatalogProducts() {
        if (_catalogRemoteItems.value == null) {
            loadMoreProducts()
            return
        }
        val cursor = lastCatalogDoc ?: return
        if (_isLoadingMoreCatalog.value || !_hasMoreCatalog.value) return
        val currentFilter = activeCatalogServerFilter
        catalogPaginationJob?.cancel()
        catalogPaginationJob = viewModelScope.launch {
            _isLoadingMoreCatalog.value = true
            try {
                val res = repository.fetchProductsPage(
                    includeInactiveForBootstrapAdmin = isBootstrappedSuperAdmin,
                    filter = currentFilter,
                    lastDocument = cursor,
                    pageSize = GreenleafRepository.PRODUCTS_PAGE_SIZE
                )
                res.onSuccess { page ->
                    if (activeCatalogServerFilter == currentFilter) {
                        val existing = _catalogRemoteItems.value.orEmpty()
                        _catalogRemoteItems.value = mergeUniqueProducts(existing, page.items)
                        lastCatalogDoc = page.lastDocument ?: cursor
                        _hasMoreCatalog.value = page.hasMore
                    }
                }
            } finally {
                _isLoadingMoreCatalog.value = false
            }
        }
    }

    private fun mergeUniqueProducts(
        first: List<ProductItem>,
        second: List<ProductItem>
    ): List<ProductItem> {
        if (second.isEmpty()) return first
        val map = LinkedHashMap<String, ProductItem>(first.size + second.size)
        first.forEach { map[it.id] = it }
        second.forEach { if (!map.containsKey(it.id)) map[it.id] = it }
        return map.values.toList()
    }

    private fun observeLocalPreferences(store: UserPreferencesStore) {
        viewModelScope.launch {
            store.preferencesFlow.collect(::applyPreferencesSnapshot)
        }
    }

    private fun applyPreferencesSnapshot(snap: com.example.data.UserPreferencesSnapshot) {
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
        _permOnboardingDone.value = snap.permissionOnboardingDoneUid == currentUserId
        _permOnboardingResolved.value = true
        if (snap.localProfileMetaUid == currentUserId) {
            _localAvatarPath.value = snap.localAvatarPath
            _localBirthDate.value = snap.localBirthDate
            _localGenderCode.value = snap.localGenderCode
        }
        if (snap.dismissedReviewOrdersUid == currentUserId) {
            _dismissedReviewOrderIds.value = snap.dismissedReviewOrderIds
        }
        _seenStartupPromoDates.value = snap.seenStartupPromoDates
        _seenPromosLoaded.value = true
        if (!deletionRestoreHandled &&
            snap.deletionScheduledUid == currentUserId &&
            snap.deletionScheduledAtMs != null
        ) {
            deletionRestoreHandled = true
            val elapsedMs = System.currentTimeMillis() - snap.deletionScheduledAtMs
            val windowMs = DELETION_GRACE_DAYS * 24L * 60L * 60L * 1000L
            if (elapsedMs in 0..windowMs) {
                viewModelScope.launch { prefsStore?.clearDeletionSchedule() }
                val restoredMsg = if (language.value == AppLanguage.UZ) {
                    "Xush kelibsiz! Profilingiz muvaffaqiyatli tiklandi."
                } else {
                    "С возвращением! Ваш профиль успешно восстановлен."
                }
                _snackbarMessage.value = restoredMsg
            }
        }
    }

    private fun observeCartBackup(store: UserPreferencesStore) {
        viewModelScope.launch {
            cartItems.collect { currentCart ->
                if (_remoteCartLoaded.value || _optimisticOverrides.value.isNotEmpty()) {
                    store.saveCartBackup(currentUserId, currentCart)
                }
            }
        }
    }

    private fun bootstrapUserProfile() {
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
        if (destination is StoreDestination.AdminDashboard) {
            _startupPromoResolvedForLaunch.value = true
            _launchStartupPromo.value = null
        }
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
        val query = filter.query.trim()
        val hasQuery = query.isNotEmpty()
        val filtered = allProducts.filter { product ->
            matchesCatalogFilter(product, filter, query, hasQuery)
        }
        return sortCatalogProducts(filtered, filter.sortOption)
    }

    private fun matchesCatalogFilter(
        product: ProductItem,
        filter: CatalogFilterState,
        query: String,
        hasQuery: Boolean
    ): Boolean {
        if (!product.active) return false
        if (filter.selectedCategoryId != null && product.categoryId != filter.selectedCategoryId) return false
        if (filter.selectedBrand != null && !product.brand.equals(filter.selectedBrand, ignoreCase = true)) return false
        if (product.priceUzs !in filter.minPriceUzs..filter.maxPriceUzs) return false
        if (filter.discountedOnly && !product.hasDiscount) return false
        return !hasQuery || matchesSearchQuery(product, query)
    }

    private fun matchesSearchQuery(product: ProductItem, query: String): Boolean =
        product.nameRu.contains(query, ignoreCase = true) ||
            product.nameUz.contains(query, ignoreCase = true) ||
            product.brand.contains(query, ignoreCase = true) ||
            product.descriptionRu.contains(query, ignoreCase = true) ||
            product.descriptionUz.contains(query, ignoreCase = true)

    private fun sortCatalogProducts(
        products: List<ProductItem>,
        sortOption: SortOption
    ): List<ProductItem> = when (sortOption) {
        SortOption.POPULAR -> products.sortedByDescending { it.popularity }
        SortOption.NEWEST -> products.sortedByDescending { it.createdAt?.seconds ?: 0L }
        SortOption.PRICE_ASC -> products.sortedBy { it.priceUzs }
        SortOption.PRICE_DESC -> products.sortedByDescending { it.priceUzs }
    }

    private fun mergeCartItems(
        remote: List<CartItem>,
        remoteLoaded: Boolean,
        cached: List<CartItem>,
        overrides: Map<String, CartItem?>
    ): List<CartItem> {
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
        return byProductId.values.toList()
    }

    private fun computeCartSummary(items: List<CartItem>): CartSummary {
        val totalItems = items.sumOf { it.quantity }.toInt()
        val subtotal = items.sumOf { it.priceUzs * it.quantity }
        val deliveryFee = if (subtotal == 0L || subtotal >= GreenleafSeedData.FREE_DELIVERY_THRESHOLD_UZS) {
            0L
        } else {
            GreenleafSeedData.STANDARD_DELIVERY_FEE_UZS
        }
        return CartSummary(
            totalItems = totalItems,
            uniqueProducts = items.size,
            subtotalUzs = subtotal,
            deliveryFeeUzs = deliveryFee,
            totalUzs = subtotal + deliveryFee
        )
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

    fun saveFullName(firstName: String, lastName: String, onComplete: (Boolean) -> Unit = {}) {
        val combined = combineFirstAndLastName(firstName, lastName)
        if (!hasFirstAndLastName(combined)) {
            onComplete(false)
            return
        }
        viewModelScope.launch {
            val res = repository.updateFullName(combined)
            if (res.isSuccess) {
                _localFullNameOverride.value = combined
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Name save failed"
            }
            onComplete(res.isSuccess)
        }
    }

    fun markPermissionOnboardingDone() {
        _permOnboardingDone.value = true
        if (prefsStore != null) {
            viewModelScope.launch { prefsStore.savePermissionOnboardingDone(currentUserId) }
        }
    }

    fun saveProfileDetails(
        firstName: String,
        lastName: String,
        avatarPath: String?,
        birthDate: String?,
        genderCode: String?,
        onComplete: (Boolean) -> Unit
    ) {
        val combined = combineFirstAndLastName(firstName, lastName)
        if (!hasFirstAndLastName(combined)) {
            onComplete(false)
            return
        }
        viewModelScope.launch {
            _localAvatarPath.value = avatarPath
            _localBirthDate.value = birthDate
            _localGenderCode.value = genderCode
            prefsStore?.saveLocalProfileMeta(
                uid = currentUserId,
                avatarPath = avatarPath,
                birthDate = birthDate,
                genderCode = genderCode
            )
            val res = repository.updateFullName(combined)
            if (res.isSuccess) {
                _localFullNameOverride.value = combined
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Profile save failed"
            }
            onComplete(res.isSuccess)
        }
    }

    fun uploadAvatarToCloud(
        context: android.content.Context,
        sourceUri: android.net.Uri,
        localPreviewPath: String?,
        onComplete: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            if (!localPreviewPath.isNullOrBlank()) {
                _localAvatarPath.value = localPreviewPath
                prefsStore?.saveLocalProfileMeta(
                    uid = currentUserId,
                    avatarPath = localPreviewPath,
                    birthDate = _localBirthDate.value,
                    genderCode = _localGenderCode.value
                )
            }
            val tokenRefresher: suspend () -> String? = {
                runCatching {
                    Firebase.auth.currentUser?.getIdToken(true)?.await()?.token
                }.getOrNull()
            }
            val idToken = runCatching {
                Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
            }.getOrNull()
            val uploadRes = com.example.util.ImageStorageHelper.uploadAvatarToCloud(
                context = context,
                sourceUri = sourceUri,
                backendBaseUrl = com.example.BuildConfig.GREENLEAF_BACKEND_BASE_URL,
                idToken = idToken,
                tokenRefresher = tokenRefresher
            )
            uploadRes
                .onSuccess { cloudUrl ->
                    repository.updateUserAvatarUrl(cloudUrl)
                    onComplete(Result.success(cloudUrl))
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Avatar upload failed"
                    onComplete(Result.failure(err))
                }
        }
    }

    fun removeAvatar(onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _localAvatarPath.value = null
            prefsStore?.saveLocalProfileMeta(
                uid = currentUserId,
                avatarPath = null,
                birthDate = _localBirthDate.value,
                genderCode = _localGenderCode.value
            )
            val res = repository.updateUserAvatarUrl(null)
            onComplete(res.isSuccess)
        }
    }

    fun requestEmailUpdate(newEmail: String, onComplete: (Result<Unit>) -> Unit) {
        val user = Firebase.auth.currentUser
        if (user == null) {
            onComplete(Result.failure(IllegalStateException("Not authenticated")))
            return
        }
        user.verifyBeforeUpdateEmail(newEmail.trim())
            .addOnSuccessListener { onComplete(Result.success(Unit)) }
            .addOnFailureListener { err -> onComplete(Result.failure(err)) }
    }

    fun scheduleProfileDeletion(onDone: () -> Unit) {
        viewModelScope.launch {
            prefsStore?.saveDeletionSchedule(currentUserId, System.currentTimeMillis())
            onDone()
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

    fun submitProductReview(
        product: ProductItem,
        rating: Int,
        comment: String,
        successMsg: String? = null,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val profile = (userProfile.value as? UiState.Success)?.data
        val author = profile?.fullName?.trim().orEmpty().ifBlank { "TAVEN" }
        viewModelScope.launch {
            val res = repository.submitReview(
                product = product,
                authorName = author,
                rating = rating,
                comment = comment
            )
            if (res.isSuccess) {
                if (!successMsg.isNullOrBlank()) _snackbarMessage.value = successMsg
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Review save error"
            }
            onComplete(res.isSuccess)
        }
    }

    fun deleteProductReview(reviewId: String, successMsg: String? = null) {
        viewModelScope.launch {
            val res = repository.deleteReview(reviewId)
            if (res.isSuccess) {
                if (!successMsg.isNullOrBlank()) _snackbarMessage.value = successMsg
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Review delete error"
            }
        }
    }

    fun dismissOrderReviewPrompt(orderId: String) {
        if (orderId.isBlank()) return
        val updated = (_dismissedReviewOrderIds.value + orderId)
        _dismissedReviewOrderIds.value = updated
        if (prefsStore != null) {
            viewModelScope.launch {
                prefsStore.saveDismissedReviewOrderIds(currentUserId, updated)
            }
        }
    }

    fun markStartupPromoSeen(promo: HomeBannerItem) {
        val id = promo.id.ifBlank { promo.titleRu }
        if (id.isNotBlank()) {
            _sessionShownPromoIds.value = _sessionShownPromoIds.value + id
            if (promo.displayFrequencyEnum == PromoDisplayFrequency.ONCE_PER_DAY ||
                promo.displayFrequencyEnum == PromoDisplayFrequency.ONCE_PER_USER
            ) {
                val todayIso = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                val updated = _seenStartupPromoDates.value + (id to todayIso)
                _seenStartupPromoDates.value = updated
                if (prefsStore != null) {
                    viewModelScope.launch {
                        prefsStore.saveSeenStartupPromoDates(updated)
                    }
                }
            }
        }
        _startupPromoResolvedForLaunch.value = true
        _launchStartupPromo.value = null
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

    fun adminSaveHomeBanner(banner: HomeBannerItem, isNew: Boolean, onDone: (Boolean) -> Unit) {
        // Never pop up a newly saved/edited startup promo immediately on leaving Admin
        _startupPromoResolvedForLaunch.value = true
        _launchStartupPromo.value = null
        viewModelScope.launch {
            val res = repository.adminUpsertHomeBanner(banner, isNew)
            if (res.isFailure) {
                val err = res.exceptionOrNull()
                val raw = err?.localizedMessage.orEmpty()
                _snackbarMessage.value = if (raw.contains("PERMISSION_DENIED", ignoreCase = true) ||
                    raw.contains("Missing or insufficient permissions", ignoreCase = true)
                ) {
                    if (language.value == AppLanguage.UZ) {
                        "Ruxsat rad etildi (PERMISSION_DENIED). Firebase Console da yangilangan firestore.rules ni nashr qiling."
                    } else {
                        "Нет прав в Firestore (PERMISSION_DENIED). Опубликуйте обновлённый файл firestore.rules в Firebase Console."
                    }
                } else {
                    raw.ifBlank { "Error saving banner" }
                }
            }
            onDone(res.isSuccess)
        }
    }

    fun adminDeleteHomeBanner(bannerId: String) {
        viewModelScope.launch {
            val res = repository.adminDeleteHomeBanner(bannerId)
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Error deleting banner"
            }
        }
    }

    fun adminToggleProductNewArrival(product: ProductItem, isNewArrival: Boolean) {
        val nextTag = if (isNewArrival) {
            FeaturedTag.NEW
        } else if (product.featuredTag == FeaturedTag.NEW.code) {
            FeaturedTag.NONE
        } else {
            return
        }
        viewModelScope.launch {
            val res = repository.adminSetProductFeaturedTag(product.id, nextTag)
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Error updating product tag"
            }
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
        const val SEARCH_DEBOUNCE_MILLIS = 300L
        const val DELETION_GRACE_DAYS = 180L
    }
}
