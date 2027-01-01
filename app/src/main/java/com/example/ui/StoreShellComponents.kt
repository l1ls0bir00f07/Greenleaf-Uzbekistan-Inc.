package com.example.ui

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.BrandItem
import com.example.data.CartItem
import com.example.data.CartSummary
import com.example.data.CategoryItem
import com.example.data.HomeBannerItem
import com.example.data.NotificationItem
import com.example.data.OrderRecord
import com.example.data.ProductItem
import com.example.data.ProductRatingStats
import com.example.data.ProductReview
import com.example.data.SavedAddress
import com.example.data.ThemeMode
import com.example.data.UserProfile
import com.example.location.InteractiveMapPickerScreen
import com.example.ui.components.GreenleafBrandLogo
import com.example.ui.components.GreenleafLogoVariant
import com.example.ui.components.LiquidBackdropState
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ProductCardActions
import com.example.ui.i18n.AppStrings
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.DeliveryAddressSetupScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HelpCenterScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LegalDocumentScreen
import com.example.ui.screens.LegalDocumentType
import com.example.ui.screens.MyReviewsScreen
import com.example.ui.screens.NameSetupScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OrdersHistoryScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.SavedAddressesScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.screens.TermsAcceptanceOnboardingScreen
import com.example.util.NotificationHelper
import com.example.viewmodel.CatalogFilterState
import com.example.viewmodel.StoreDestination
import com.example.viewmodel.StoreViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private val FloatingNavShape = RoundedCornerShape(28.dp)
private val FloatingNavItemShape = RoundedCornerShape(22.dp)

@Immutable
data class StoreNavItem(
    val label: String,
    val filledIcon: ImageVector,
    val outlinedIcon: ImageVector
)

@Immutable
data class StoreCartFavoritesState(
    val cartItems: List<CartItem>,
    val cartQuantities: Map<String, Long>,
    val cartSummary: CartSummary,
    val favoriteIds: Set<String>,
    val favoriteProducts: List<ProductItem>
) {
    val cartCount: Int get() = cartSummary.totalItems
}

@Immutable
data class StoreCatalogState(
    val categories: List<CategoryItem>,
    val brands: List<BrandItem>,
    val products: List<ProductItem>,
    val filteredProducts: List<ProductItem>,
    val homeBanners: List<HomeBannerItem>,
    val ratingStatsByProduct: Map<String, ProductRatingStats>,
    val filterState: CatalogFilterState,
    val recentSearches: List<String>,
    val isUsingDemoCatalog: Boolean,
    val isLoadingMoreProducts: Boolean = false,
    val hasMoreProducts: Boolean = false,
    val isLoadingMoreCatalog: Boolean = false,
    val hasMoreCatalog: Boolean = false,
    val isCatalogLoading: Boolean = false,
    val isCatalogOffline: Boolean = false,
    val isRefreshingCatalog: Boolean = false
)

@Stable
data class StoreTabScrollStates(
    val homeListState: LazyListState,
    val homePagerState: PagerState,
    val catalogListState: LazyListState,
    val favoritesListState: LazyListState,
    val cartListState: LazyListState,
    val profileListState: LazyListState
)

@Composable
fun StoreLoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            GreenleafBrandLogo(variant = GreenleafLogoVariant.HORIZONTAL, height = 30.dp)
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun StoreOnboardingGate(
    lang: AppLanguage,
    selectedCity: String,
    addressOnboardingResolved: Boolean,
    needsTermsReacceptance: Boolean,
    needsAddressOnboarding: Boolean,
    acceptedTermsDuringAuth: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onAcceptTerms: () -> Unit,
    onSaveFirstAddress: (SavedAddress, (Boolean) -> Unit) -> Unit,
    onSignOut: () -> Unit,
    needsNameSetup: Boolean = false,
    initialFullName: String = "",
    onSaveFullName: (String, String, (Boolean) -> Unit) -> Unit = { _, _, cb -> cb(true) },
    content: @Composable () -> Unit
) {
    when {
        !addressOnboardingResolved -> StoreLoadingScreen()
        needsTermsReacceptance && !acceptedTermsDuringAuth -> TermsAcceptanceOnboardingScreen(
            lang = lang,
            onLanguageChange = onLanguageChange,
            onAcceptTerms = onAcceptTerms,
            onSignOut = onSignOut
        )
        needsNameSetup -> NameSetupScreen(
            lang = lang,
            initialFullName = initialFullName,
            onLanguageChange = onLanguageChange,
            onSaveFullName = onSaveFullName,
            onSignOut = onSignOut
        )
        needsAddressOnboarding -> DeliveryAddressSetupScreen(
            lang = lang,
            initialCity = selectedCity,
            onLanguageChange = onLanguageChange,
            onSaveFirstAddress = onSaveFirstAddress,
            onSignOut = onSignOut
        )
        else -> content()
    }
}

@Composable
fun MainSubScreenHost(
    destination: StoreDestination,
    viewModel: StoreViewModel,
    context: Context,
    lang: AppLanguage,
    strings: AppStrings,
    effectiveProfile: UserProfile?,
    selectedCity: String,
    savedAddresses: List<SavedAddress>,
    defaultAddress: SavedAddress?,
    checkoutPickedAddress: SavedAddress?,
    catalogState: StoreCatalogState,
    cartFavState: StoreCartFavoritesState,
    notifications: List<NotificationItem>,
    myOrders: List<OrderRecord>,
    allReviews: List<ProductReview>,
    myReviews: List<ProductReview>,
    adminOrders: List<OrderRecord>,
    adminCustomers: List<UserProfile>,
    isAdmin: Boolean,
    isSuperAdmin: Boolean,
    localAvatarPath: String? = null,
    localBirthDate: String? = null,
    localGenderCode: String? = null,
    userEmail: String = "",
    onSignOut: () -> Unit = {}
) {
    when (destination) {
        is StoreDestination.ProductDetail -> {
            val prod = remember(catalogState.products, destination.product) {
                catalogState.products.firstOrNull { it.id == destination.product.id } ?: destination.product
            }
            val cat = remember(catalogState.categories, prod.categoryId) {
                catalogState.categories.firstOrNull { it.id == prod.categoryId }
            }
            val related = remember(catalogState.products, prod.id, prod.categoryId, prod.brand) {
                catalogState.products.filter {
                    it.id != prod.id && (it.categoryId == prod.categoryId || it.brand == prod.brand)
                }.take(6)
            }
            val productReviews = remember(allReviews, prod.id) {
                allReviews.filter { it.productId == prod.id }
            }

            ProductDetailScreen(
                product = prod,
                category = cat,
                relatedProducts = related,
                lang = lang,
                strings = strings,
                isFavorite = cartFavState.favoriteIds.contains(prod.id),
                favoriteIds = cartFavState.favoriteIds,
                cartQuantity = cartFavState.cartQuantities[prod.id] ?: 0L,
                cartQuantities = cartFavState.cartQuantities,
                reviews = productReviews,
                ratingStats = catalogState.ratingStatsByProduct[prod.id],
                ratingStatsByProduct = catalogState.ratingStatsByProduct,
                currentUserId = Firebase.auth.currentUser?.uid.orEmpty(),
                onBack = viewModel::popDestination,
                onToggleFavorite = viewModel::toggleFavorite,
                onAddToCart = { p, qty -> viewModel.addToCart(p, qty, strings.addedToCart) },
                onIncrementCart = { p ->
                    viewModel.incrementProductCart(p, strings.stockLimitReached(p.stock.coerceIn(0L, 99L)))
                },
                onDecrementCart = viewModel::decrementProductCart,
                onOpenCart = {
                    while (viewModel.subScreenStack.value.isNotEmpty()) {
                        viewModel.popDestination()
                    }
                    viewModel.selectTab(3)
                },
                onSubmitReview = { rating, comment, onDone ->
                    viewModel.submitProductReview(
                        product = prod,
                        rating = rating,
                        comment = comment,
                        successMsg = strings.reviewSubmittedMsg,
                        onComplete = onDone
                    )
                },
                onDeleteReview = { reviewId ->
                    viewModel.deleteProductReview(reviewId, strings.reviewDeletedMsg)
                },
                onProductClick = { viewModel.openDestination(StoreDestination.ProductDetail(it)) }
            )
        }

        StoreDestination.Checkout -> CheckoutScreen(
            lang = lang,
            strings = strings,
            userProfile = effectiveProfile,
            selectedCity = defaultAddress?.city?.ifBlank { selectedCity } ?: selectedCity,
            cartItems = cartFavState.cartItems,
            savedAddresses = savedAddresses,
            pickedAddress = checkoutPickedAddress,
            onOpenMapPicker = {
                viewModel.openDestination(
                    StoreDestination.MapAddressPicker(
                        editingAddress = checkoutPickedAddress ?: defaultAddress,
                        applyToCheckout = true
                    )
                )
            },
            onBack = {
                viewModel.clearCheckoutPickedAddress()
                viewModel.popDestination()
            },
            onSubmitOrder = { name, phone, city, addr, delivery, store, payment, comment, cb ->
                viewModel.placeOrder(name, phone, city, addr, delivery, store, payment, comment) { res ->
                    res.onSuccess { order ->
                        viewModel.clearCheckoutPickedAddress()
                        NotificationHelper.showOrderNotification(
                            context = context,
                            title = strings.orderSuccessTitle,
                            body = "${order.orderNumber} • ${order.city}",
                            notificationId = order.orderNumber.hashCode()
                        )
                    }
                    cb(res)
                }
            },
            onOrderConfirmedNavigation = {
                viewModel.replaceTopDestination(StoreDestination.OrdersHistory)
            }
        )

        StoreDestination.OrdersHistory -> OrdersHistoryScreen(
            lang = lang,
            strings = strings,
            orders = myOrders,
            onBack = viewModel::popDestination,
            onCancelOrder = viewModel::cancelOrder,
            onLeaveReview = { _, line ->
                val prod = catalogState.products.firstOrNull { it.id == line.productId }
                    ?: com.example.data.ProductItem(
                        id = line.productId,
                        nameRu = line.nameRu,
                        nameUz = line.nameUz,
                        brand = line.brand,
                        priceUzs = line.priceUzs,
                        imageKey = line.imageKey,
                        imageUrl = line.imageUrl
                    )
                viewModel.openDestination(StoreDestination.ProductDetail(prod))
            },
            onMessage = viewModel::postMessage
        )

        StoreDestination.MyReviews -> MyReviewsScreen(
            lang = lang,
            strings = strings,
            reviews = myReviews,
            onBack = viewModel::popDestination,
            onDeleteReview = { reviewId ->
                viewModel.deleteProductReview(reviewId, strings.reviewDeletedMsg)
            }
        )

        StoreDestination.Notifications -> NotificationsScreen(
            lang = lang,
            strings = strings,
            notifications = notifications,
            onBack = viewModel::popDestination,
            onMarkRead = viewModel::markNotificationRead
        )

        StoreDestination.Support -> SupportScreen(
            strings = strings,
            onBack = viewModel::popDestination,
            onDialError = viewModel::postMessage
        )

        StoreDestination.TermsOfService -> LegalDocumentScreen(
            type = LegalDocumentType.TERMS,
            lang = lang,
            onBack = viewModel::popDestination
        )

        StoreDestination.PrivacyPolicy -> LegalDocumentScreen(
            type = LegalDocumentType.PRIVACY,
            lang = lang,
            onBack = viewModel::popDestination
        )

        StoreDestination.HelpCenter -> HelpCenterScreen(
            lang = lang,
            strings = strings,
            onBack = viewModel::popDestination,
            onOpenSupport = { viewModel.openDestination(StoreDestination.Support) }
        )

        StoreDestination.ProfileSettings -> ProfileSettingsScreen(
            uid = Firebase.auth.currentUser?.uid.orEmpty(),
            strings = strings,
            currentFullName = effectiveProfile?.fullName.orEmpty().ifBlank {
                Firebase.auth.currentUser?.displayName.orEmpty()
            },
            currentEmail = effectiveProfile?.email.orEmpty().ifBlank {
                userEmail.ifBlank { Firebase.auth.currentUser?.email.orEmpty() }
            },
            currentAvatarPath = localAvatarPath,
            currentAvatarUrl = effectiveProfile?.avatarUrl,
            currentBirthDate = localBirthDate,
            currentGenderCode = localGenderCode,
            isSuperAdmin = isSuperAdmin,
            onBack = viewModel::popDestination,
            onSaveProfileDetails = viewModel::saveProfileDetails,
            onUploadAvatar = viewModel::uploadAvatarToCloud,
            onRemoveAvatar = viewModel::removeAvatar,
            onRequestEmailUpdate = viewModel::requestEmailUpdate,
            onSignOut = onSignOut,
            onScheduleDeleteProfile = {
                viewModel.scheduleProfileDeletion(onDone = onSignOut)
            }
        )

        StoreDestination.SavedAddresses -> SavedAddressesScreen(
            lang = lang,
            strings = strings,
            addresses = savedAddresses,
            onBack = viewModel::popDestination,
            onAddAddressOnMap = {
                viewModel.openDestination(
                    StoreDestination.MapAddressPicker(editingAddress = null, applyToCheckout = false)
                )
            },
            onEditAddressOnMap = { addr ->
                viewModel.openDestination(
                    StoreDestination.MapAddressPicker(editingAddress = addr, applyToCheckout = false)
                )
            },
            onSetDefaultAddress = { id -> viewModel.setDefaultSavedAddress(id) },
            onDeleteAddress = { id -> viewModel.deleteSavedAddress(id) }
        )

        is StoreDestination.MapAddressPicker -> InteractiveMapPickerScreen(
            lang = lang,
            strings = strings,
            initialAddress = destination.editingAddress,
            initialCity = selectedCity,
            onBack = viewModel::popDestination,
            onConfirmAddress = { confirmed ->
                viewModel.saveOrUpdateSavedAddress(
                    address = confirmed,
                    makeDefault = confirmed.defaultAddress || savedAddresses.isEmpty(),
                    applyToCheckout = destination.applyToCheckout
                ) {
                    viewModel.popDestination()
                }
            }
        )

        StoreDestination.AdminDashboard -> {
            if (!isAdmin) {
                LaunchedEffect(Unit) { viewModel.popDestination() }
            } else {
                AdminDashboardScreen(
                    lang = lang,
                    strings = strings,
                    products = catalogState.products,
                    categories = catalogState.categories,
                    brands = catalogState.brands,
                    orders = adminOrders,
                    customers = adminCustomers,
                    homeBanners = catalogState.homeBanners,
                    isSuperAdmin = isSuperAdmin,
                    onBack = viewModel::popDestination,
                    onSeedCatalog = viewModel::adminSeedCatalog,
                    onSaveProduct = viewModel::adminSaveProduct,
                    onDeleteProduct = viewModel::adminDeleteProduct,
                    onSaveCategory = viewModel::adminSaveCategory,
                    onSaveBrand = viewModel::adminSaveBrand,
                    onSaveHomeBanner = viewModel::adminSaveHomeBanner,
                    onDeleteHomeBanner = viewModel::adminDeleteHomeBanner,
                    onToggleProductNewArrival = viewModel::adminToggleProductNewArrival,
                    onUpdateOrderStatus = { order, status ->
                        viewModel.adminUpdateOrderStatus(order, status) { ok ->
                            if (ok) {
                                NotificationHelper.showOrderNotification(
                                    context = context,
                                    title = "${order.orderNumber} — ${strings.statusLabel(status)}",
                                    body = "${order.customerName} (${order.city})",
                                    notificationId = (order.orderNumber + status.code).hashCode()
                                )
                            }
                        }
                    },
                    onToggleCustomerAdmin = viewModel::adminToggleCustomerRole,
                    onMessage = viewModel::postMessage
                )
            }
        }
    }
}

@Composable
fun MainTabHost(
    selectedTab: Int,
    saveableStateHolder: SaveableStateHolder,
    viewModel: StoreViewModel,
    lang: AppLanguage,
    strings: AppStrings,
    effectiveCity: String,
    effectiveProfile: UserProfile?,
    userEmail: String,
    userName: String,
    ordersCount: Int,
    unreadNotifCount: Int,
    myReviewsCount: Int,
    savedAddressesCount: Int,
    isAdmin: Boolean,
    isSuperAdmin: Boolean,
    columns: Int,
    catalogState: StoreCatalogState,
    cartFavState: StoreCartFavoritesState,
    scrollStates: StoreTabScrollStates,
    backdropState: LiquidBackdropState,
    productActions: ProductCardActions,
    onDeleteAccount: ((Result<Unit>) -> Unit) -> Unit,
    onSignOut: () -> Unit,
    localAvatarPath: String? = null
) {
    saveableStateHolder.SaveableStateProvider("tab_$selectedTab") {
        when (selectedTab) {
            0 -> HomeScreen(
                lang = lang,
                strings = strings,
                selectedCity = effectiveCity,
                categories = catalogState.categories,
                brands = catalogState.brands,
                products = catalogState.products,
                homeBanners = catalogState.homeBanners,
                favoriteIds = cartFavState.favoriteIds,
                cartQuantities = cartFavState.cartQuantities,
                ratingStatsByProduct = catalogState.ratingStatsByProduct,
                cartCount = cartFavState.cartCount,
                unreadNotificationsCount = unreadNotifCount,
                isAdmin = isAdmin,
                isUsingDemoCatalog = catalogState.isUsingDemoCatalog,
                columns = columns,
                listState = scrollStates.homeListState,
                pagerState = scrollStates.homePagerState,
                backdropState = backdropState,
                onSelectCity = viewModel::selectCity,
                onOpenSavedAddresses = { viewModel.openDestination(StoreDestination.SavedAddresses) },
                onOpenSearch = { viewModel.selectTab(1) },
                onOpenFavorites = { viewModel.selectTab(2) },
                onOpenCart = { viewModel.selectTab(3) },
                onOpenNotifications = { viewModel.openDestination(StoreDestination.Notifications) },
                onOpenAdmin = {
                    if (isAdmin) viewModel.openDestination(StoreDestination.AdminDashboard)
                },
                onOpenCatalogWithCategory = { catId ->
                    viewModel.selectCategoryFilter(catId)
                    viewModel.selectTab(1)
                },
                onOpenCatalogWithBrand = { brandName ->
                    viewModel.selectBrandFilter(brandName)
                    viewModel.selectTab(1)
                },
                onProductClick = productActions.onProductClick,
                onToggleFavorite = productActions.onToggleFavorite,
                onAddToCart = productActions.onAddToCart,
                onIncrementCart = productActions.onIncrementCart,
                onDecrementCart = productActions.onDecrementCart,
                cardActions = productActions,
                isLoadingMore = catalogState.isLoadingMoreProducts,
                hasMore = catalogState.hasMoreProducts,
                onLoadMore = viewModel::loadMoreProducts,
                isCatalogLoading = catalogState.isCatalogLoading,
                isCatalogOffline = catalogState.isCatalogOffline,
                isRefreshing = catalogState.isRefreshingCatalog,
                onRefresh = viewModel::refreshCatalogFromServer
            )

            1 -> CatalogScreen(
                lang = lang,
                strings = strings,
                categories = catalogState.categories,
                brands = catalogState.brands,
                allProducts = catalogState.products,
                filteredProducts = catalogState.filteredProducts,
                filterState = catalogState.filterState,
                recentSearches = catalogState.recentSearches,
                favoriteIds = cartFavState.favoriteIds,
                cartQuantities = cartFavState.cartQuantities,
                ratingStatsByProduct = catalogState.ratingStatsByProduct,
                columns = columns,
                listState = scrollStates.catalogListState,
                backdropState = backdropState,
                onQueryChange = viewModel::updateSearchQuery,
                onCommitQuery = viewModel::commitSearchQuery,
                onSelectCategory = viewModel::selectCategoryFilter,
                onSelectBrand = viewModel::selectBrandFilter,
                onApplyFilters = viewModel::applyFilters,
                onClearFilters = viewModel::clearAllFilters,
                onProductClick = productActions.onProductClick,
                onToggleFavorite = productActions.onToggleFavorite,
                onAddToCart = productActions.onAddToCart,
                onIncrementCart = productActions.onIncrementCart,
                onDecrementCart = productActions.onDecrementCart,
                cardActions = productActions,
                isLoadingMore = catalogState.isLoadingMoreCatalog,
                hasMore = catalogState.hasMoreCatalog,
                onLoadMore = viewModel::loadMoreCatalogProducts,
                isCatalogLoading = catalogState.isCatalogLoading,
                isCatalogOffline = catalogState.isCatalogOffline,
                isRefreshing = catalogState.isRefreshingCatalog,
                onRefresh = viewModel::refreshCatalogFromServer
            )

            2 -> FavoritesScreen(
                lang = lang,
                strings = strings,
                favoriteProducts = cartFavState.favoriteProducts,
                favoriteIds = cartFavState.favoriteIds,
                cartQuantities = cartFavState.cartQuantities,
                ratingStatsByProduct = catalogState.ratingStatsByProduct,
                columns = columns,
                listState = scrollStates.favoritesListState,
                backdropState = backdropState,
                onBrowseCatalog = { viewModel.selectTab(1) },
                onProductClick = productActions.onProductClick,
                onToggleFavorite = productActions.onToggleFavorite,
                onAddToCart = productActions.onAddToCart,
                onIncrementCart = productActions.onIncrementCart,
                onDecrementCart = productActions.onDecrementCart
            )

            3 -> CartScreen(
                lang = lang,
                strings = strings,
                cartItems = cartFavState.cartItems,
                cartSummary = cartFavState.cartSummary,
                listState = scrollStates.cartListState,
                backdropState = backdropState,
                onUpdateQuantity = { item, qty -> viewModel.updateCartQuantity(item, qty) },
                onRemoveItem = viewModel::removeFromCart,
                onBrowseCatalog = { viewModel.selectTab(1) },
                onProceedToCheckout = { viewModel.openDestination(StoreDestination.Checkout) }
            )

            4 -> ProfileScreen(
                lang = lang,
                themeMode = ThemeMode.LIGHT,
                strings = strings,
                userProfile = effectiveProfile,
                userEmail = userEmail,
                userName = userName,
                ordersCount = ordersCount,
                favoritesCount = cartFavState.favoriteIds.size,
                unreadNotifications = unreadNotifCount,
                myReviewsCount = myReviewsCount,
                savedAddressesCount = savedAddressesCount,
                isAdmin = isAdmin,
                isSuperAdmin = isSuperAdmin,
                listState = scrollStates.profileListState,
                backdropState = backdropState,
                onLanguageChange = viewModel::setLanguage,
                onThemeChange = {},
                onSaveProfile = viewModel::updateProfile,
                onOpenOrders = { viewModel.openDestination(StoreDestination.OrdersHistory) },
                onOpenMyReviews = { viewModel.openDestination(StoreDestination.MyReviews) },
                onOpenSavedAddresses = { viewModel.openDestination(StoreDestination.SavedAddresses) },
                onOpenFavorites = { viewModel.selectTab(2) },
                onOpenNotifications = { viewModel.openDestination(StoreDestination.Notifications) },
                onOpenSupport = { viewModel.openDestination(StoreDestination.Support) },
                onOpenTerms = { viewModel.openDestination(StoreDestination.TermsOfService) },
                onOpenPrivacy = { viewModel.openDestination(StoreDestination.PrivacyPolicy) },
                onOpenAdminPanel = {
                    if (isAdmin) viewModel.openDestination(StoreDestination.AdminDashboard)
                },
                onDeleteAccount = onDeleteAccount,
                onSignOut = onSignOut,
                avatarPath = localAvatarPath,
                onOpenProfileSettings = { viewModel.openDestination(StoreDestination.ProfileSettings) },
                onOpenHelpCenter = { viewModel.openDestination(StoreDestination.HelpCenter) }
            )
        }
    }
}

@Composable
fun MainNavigationRail(
    items: List<StoreNavItem>,
    selectedTab: Int,
    cartCount: Int,
    onSelect: (Int) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        items.forEachIndexed { index, item ->
            val selected = selectedTab == index
            NavigationRailItem(
                selected = selected,
                onClick = { onSelect(index) },
                icon = {
                    val iconVec = if (selected) item.filledIcon else item.outlinedIcon
                    if (index == 3 && cartCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ) { Text(cartCount.toString()) }
                            }
                        ) {
                            Icon(iconVec, contentDescription = item.label)
                        }
                    } else {
                        Icon(iconVec, contentDescription = item.label)
                    }
                },
                label = { Text(item.label, maxLines = 1) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.testTag("rail_nav_$index")
            )
        }
    }
}

@Composable
fun FloatingLiquidBottomNav(
    items: List<StoreNavItem>,
    selectedIndex: Int,
    cartCount: Int,
    backdropState: LiquidBackdropState,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            shape = FloatingNavShape,
            elevation = 2.dp,
            alpha = 0.95f,
            chromaticBorder = true,
            backdropState = backdropState
        ) {
            RowWithNavItems(
                items = items,
                selectedIndex = selectedIndex,
                cartCount = cartCount,
                onSelect = onSelect
            )
        }
    }
}

@Composable
private fun RowWithNavItems(
    items: List<StoreNavItem>,
    selectedIndex: Int,
    cartCount: Int,
    onSelect: (Int) -> Unit
) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, item ->
            val selected = selectedIndex == index
            val onTabClick = remember(index, onSelect) { { onSelect(index) } }
            val pillColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                } else {
                    Color.Transparent
                },
                animationSpec = tween(durationMillis = 110),
                label = "nav_pill_bg"
            )
            val contentColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(durationMillis = 110),
                label = "nav_item_fg"
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .clip(FloatingNavItemShape)
                    .background(pillColor)
                    .clickable(onClick = onTabClick)
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .testTag("bottom_nav_$index"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val iconVec = if (selected) item.filledIcon else item.outlinedIcon
                if (index == 3 && cartCount > 0) {
                    BadgedBox(
                        badge = {
                            Badge(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ) { Text(cartCount.toString()) }
                        }
                    ) {
                        Icon(
                            imageVector = iconVec,
                            contentDescription = item.label,
                            tint = contentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = iconVec,
                        contentDescription = item.label,
                        tint = contentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
