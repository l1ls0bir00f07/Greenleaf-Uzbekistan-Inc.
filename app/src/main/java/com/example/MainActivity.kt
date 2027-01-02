package com.example

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.AppLanguage
import com.example.data.FirestoreProvider
import com.example.data.GreenleafRepository
import com.example.data.HomeBannerKind
import com.example.data.ProductItem
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.UserPreferencesStore
import com.example.ui.FloatingLiquidBottomNav
import com.example.ui.MainNavigationRail
import com.example.ui.MainSubScreenHost
import com.example.ui.MainTabHost
import com.example.ui.StoreCartFavoritesState
import com.example.ui.StoreCatalogState
import com.example.ui.StoreLoadingScreen
import com.example.ui.StoreNavItem
import com.example.ui.StoreOnboardingGate
import com.example.ui.StoreTabScrollStates
import com.example.ui.components.ProductCardActions
import com.example.ui.components.ProvideLiquidBackdrop
import com.example.ui.components.rememberLiquidBackdropState
import com.example.ui.i18n.AppStrings
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GuestStoreApp
import com.example.ui.screens.PhoneVerificationScreen
import com.example.ui.screens.PostLoginPermissionOnboardingFlow
import com.example.ui.theme.GreenleafTheme
import com.example.util.NotificationHelper
import com.example.util.configureAppCheck
import com.example.util.isValidUzPhone
import com.example.viewmodel.StoreDestination
import com.example.viewmodel.StoreViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        requestHighRefreshRate()
        NotificationHelper.ensureChannel(this)
        setContent {
            AppContent()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) requestHighRefreshRate()
    }

    @Suppress("DEPRECATION")
    private fun requestHighRefreshRate() {
        runCatching {
            val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                windowManager.defaultDisplay
            } ?: return

            val currentMode = activeDisplay.mode
            val bestMode = activeDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: activeDisplay.supportedModes.maxByOrNull { it.refreshRate }
                ?: return

            val attrs: WindowManager.LayoutParams = window.attributes
            if (attrs.preferredDisplayModeId != bestMode.modeId ||
                attrs.preferredRefreshRate != bestMode.refreshRate
            ) {
                attrs.preferredDisplayModeId = bestMode.modeId
                attrs.preferredRefreshRate = bestMode.refreshRate
                window.attributes = attrs
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val prefsStore = remember(context) { UserPreferencesStore(context.applicationContext) }
    val prefsSnapshot by prefsStore.preferencesFlow.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var preAuthLanguageCode by rememberSaveable { mutableStateOf(AppLanguage.RU.code) }
    var sessionVerifiedPhone by remember(currentUser?.uid) { mutableStateOf<String?>(null) }

    LaunchedEffect(prefsSnapshot?.languageCode) {
        val savedCode = prefsSnapshot?.languageCode
        if (!savedCode.isNullOrBlank()) {
            preAuthLanguageCode = savedCode
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_START) {
                val activeUser = Firebase.auth.currentUser
                if (activeUser != null) {
                    activeUser.getIdToken(false).addOnFailureListener { err ->
                        val msg = err.message.orEmpty()
                        if (msg.contains("USER_DISABLED", ignoreCase = true) ||
                            msg.contains("TOKEN_EXPIRED", ignoreCase = true) ||
                            msg.contains("INVALID_REFRESH_TOKEN", ignoreCase = true) ||
                            msg.contains("USER_NOT_FOUND", ignoreCase = true)
                        ) {
                            scope.launch { prefsStore.clearSensitiveUserSession() }
                            signOut(credentialManager = credentialManager, scope = scope)
                        }
                    }
                }
            }
        }
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val nextUser = auth.currentUser
            if (currentUser?.uid != nextUser?.uid) {
                currentUser = nextUser
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    val activeLanguage = AppLanguage.fromCode(preAuthLanguageCode)
    val activeTheme = ThemeMode.LIGHT
    var acceptedTermsDuringAuth by rememberSaveable(user?.uid) { mutableStateOf(false) }
    var isGuestMode by rememberSaveable { mutableStateOf(false) }
    var requireAuthPrompt by rememberSaveable { mutableStateOf(false) }
    var pendingProductId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingProduct by remember { mutableStateOf<ProductItem?>(null) }

    if (user == null) {
        GreenleafTheme(themeMode = activeTheme) {
            if (isGuestMode && !requireAuthPrompt) {
                GuestStoreApp(
                    language = activeLanguage,
                    initialProductId = pendingProductId,
                    onLanguageChange = { newLang ->
                        preAuthLanguageCode = newLang.code
                        scope.launch { prefsStore.saveLanguage(newLang) }
                    },
                    onRequireAuthForProduct = { product ->
                        pendingProduct = product
                        pendingProductId = product.id
                        requireAuthPrompt = true
                    },
                    onRequireAuth = {
                        pendingProduct = null
                        pendingProductId = null
                        requireAuthPrompt = true
                    }
                )
            } else {
                AuthScreen(
                    language = activeLanguage,
                    onLanguageChange = { newLang ->
                        preAuthLanguageCode = newLang.code
                        scope.launch { prefsStore.saveLanguage(newLang) }
                    },
                    onTermsAcceptedOnSignIn = { acceptedTermsDuringAuth = true },
                    showGuestOption = !requireAuthPrompt,
                    isRedirectedFromCart = requireAuthPrompt && pendingProductId != null,
                    onContinueAsGuest = {
                        pendingProduct = null
                        pendingProductId = null
                        requireAuthPrompt = false
                        isGuestMode = true
                    },
                    onCancelRedirect = if (requireAuthPrompt) {
                        { requireAuthPrompt = false }
                    } else null,
                    onAuthSuccess = {
                        val authed = Firebase.auth.currentUser
                        isGuestMode = false
                        requireAuthPrompt = false
                        if (currentUser?.uid != authed?.uid) {
                            currentUser = authed
                        }
                    }
                )
            }
        }
    } else {
        val uid = user.uid
        val firebasePhone = user.phoneNumber?.takeIf { it.isNotBlank() }
        val cachedPhone = prefsSnapshot?.let { snap ->
            if (snap.verifiedPhoneUid == uid && isValidUzPhone(snap.verifiedPhoneNumber.orEmpty())) {
                snap.verifiedPhoneNumber
            } else {
                null
            }
        }
        val effectiveVerifiedPhone = firebasePhone ?: sessionVerifiedPhone ?: cachedPhone

        if (effectiveVerifiedPhone == null && prefsSnapshot == null) {
            GreenleafTheme(themeMode = activeTheme) {
                StoreLoadingScreen()
            }
        } else if (effectiveVerifiedPhone.isNullOrBlank()) {
            GreenleafTheme(themeMode = activeTheme) {
                PhoneVerificationScreen(
                    language = activeLanguage,
                    userEmail = user.email.orEmpty(),
                    userName = user.displayName.orEmpty(),
                    onLanguageChange = { newLang ->
                        preAuthLanguageCode = newLang.code
                        scope.launch { prefsStore.saveLanguage(newLang) }
                    },
                    onPhoneVerified = { verifiedE164 ->
                        sessionVerifiedPhone = verifiedE164
                        scope.launch {
                            prefsStore.saveVerifiedPhone(uid, verifiedE164)
                            val dbId = context.getString(R.string.firestore_database_id)
                            GreenleafRepository(FirestoreProvider.getInstance(dbId))
                                .saveVerifiedPhone(verifiedE164)
                        }
                    },
                    onSignOut = {
                        sessionVerifiedPhone = null
                        isGuestMode = false
                        requireAuthPrompt = false
                        pendingProduct = null
                        pendingProductId = null
                        scope.launch { prefsStore.clearSensitiveUserSession() }
                        signOut(credentialManager = credentialManager, scope = scope)
                    }
                )
            }
        } else {
            key(uid) {
                val viewModel: StoreViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = FirestoreProvider.getInstance(dbId)
                            StoreViewModel(
                                repository = GreenleafRepository(db),
                                currentUserId = uid,
                                prefsStore = UserPreferencesStore(app),
                                authDisplayName = user.displayName.orEmpty()
                            )
                        }
                    }
                )
                MainStoreApp(
                    viewModel = viewModel,
                    userEmail = user.email.orEmpty(),
                    userName = user.displayName.orEmpty(),
                    verifiedPhone = effectiveVerifiedPhone,
                    acceptedTermsDuringAuth = acceptedTermsDuringAuth,
                    onTermsSynced = { acceptedTermsDuringAuth = false },
                    pendingProduct = pendingProduct,
                    pendingProductId = pendingProductId,
                    onPendingProductConsumed = {
                        pendingProduct = null
                        pendingProductId = null
                    },
                    onResetGuestStateOnSignOut = {
                        isGuestMode = false
                        requireAuthPrompt = false
                        pendingProduct = null
                        pendingProductId = null
                    }
                )
            }
        }
    }
}

@Composable
private fun MainStoreApp(
    viewModel: StoreViewModel,
    userEmail: String,
    userName: String,
    verifiedPhone: String,
    acceptedTermsDuringAuth: Boolean = false,
    onTermsSynced: () -> Unit = {},
    pendingProduct: ProductItem? = null,
    pendingProductId: String? = null,
    onPendingProductConsumed: () -> Unit = {},
    onResetGuestStateOnSignOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val localPrefsStore = remember(context) { UserPreferencesStore(context.applicationContext) }

    val lang by viewModel.language.collectAsStateWithLifecycle()
    val strings = AppStrings.forLanguage(lang)

    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val userProfile = (userProfileState as? UiState.Success)?.data
    val effectiveProfile = remember(userProfile, verifiedPhone) {
        if (userProfile != null && userProfile.phone.isBlank() && verifiedPhone.isNotBlank()) {
            userProfile.copy(phone = verifiedPhone)
        } else {
            userProfile
        }
    }
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isSuperAdmin by viewModel.isSuperAdmin.collectAsStateWithLifecycle()

    val savedAddresses by viewModel.savedAddresses.collectAsStateWithLifecycle()
    val defaultAddress by viewModel.defaultAddress.collectAsStateWithLifecycle()
    val addressOnboardingResolved by viewModel.addressOnboardingResolved.collectAsStateWithLifecycle()
    val needsAddressOnboarding by viewModel.needsAddressOnboarding.collectAsStateWithLifecycle()
    val needsTermsReacceptance by viewModel.needsTermsReacceptance.collectAsStateWithLifecycle()
    val needsNameSetup by viewModel.needsNameSetup.collectAsStateWithLifecycle()
    val candidateFullName by viewModel.candidateFullName.collectAsStateWithLifecycle()
    val checkoutPickedAddress by viewModel.checkoutPickedAddress.collectAsStateWithLifecycle()
    val needsPermissionOnboarding by viewModel.needsPermissionOnboarding.collectAsStateWithLifecycle()
    val localAvatarPath by viewModel.localAvatarPath.collectAsStateWithLifecycle()
    val localBirthDate by viewModel.localBirthDate.collectAsStateWithLifecycle()
    val localGenderCode by viewModel.localGenderCode.collectAsStateWithLifecycle()

    LaunchedEffect(acceptedTermsDuringAuth) {
        if (acceptedTermsDuringAuth) {
            viewModel.acceptCurrentTerms()
            onTermsSynced()
        }
    }

    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val brands by viewModel.brands.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val homeBanners by viewModel.homeBanners.collectAsStateWithLifecycle()
    val filteredProducts by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val isUsingDemoCatalog by viewModel.isUsingDemoCatalog.collectAsStateWithLifecycle()
    val isLoadingMoreProducts by viewModel.isLoadingMoreProducts.collectAsStateWithLifecycle()
    val hasMoreProducts by viewModel.hasMoreProducts.collectAsStateWithLifecycle()

    val isCatalogLoading by viewModel.isCatalogLoading.collectAsStateWithLifecycle()
    val isCatalogOffline by viewModel.isCatalogOffline.collectAsStateWithLifecycle()
    val isRefreshingCatalog by viewModel.isRefreshingCatalog.collectAsStateWithLifecycle()

    val onboardingComplete = addressOnboardingResolved &&
        !(needsTermsReacceptance && !acceptedTermsDuringAuth) &&
        !needsNameSetup &&
        !needsAddressOnboarding

    LaunchedEffect(pendingProductId, onboardingComplete, products) {
        val targetId = pendingProductId
        if (!targetId.isNullOrBlank() && onboardingComplete) {
            val resolvedProduct = products.firstOrNull { it.id == targetId } ?: pendingProduct
            if (resolvedProduct != null) {
                viewModel.openDestination(StoreDestination.ProductDetail(resolvedProduct))
            }
            onPendingProductConsumed()
        }
    }
    val isLoadingMoreCatalog by viewModel.isLoadingMoreCatalog.collectAsStateWithLifecycle()
    val hasMoreCatalog by viewModel.hasMoreCatalog.collectAsStateWithLifecycle()

    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartQuantities by viewModel.cartQuantities.collectAsStateWithLifecycle()
    val cartSummary by viewModel.cartSummary.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val myOrders by viewModel.myOrders.collectAsStateWithLifecycle()
    val allReviews by viewModel.allReviews.collectAsStateWithLifecycle()
    val myReviews by viewModel.myReviews.collectAsStateWithLifecycle()
    val pendingReviewOrder by viewModel.pendingReviewOrder.collectAsStateWithLifecycle()
    val pendingStartupPromo by viewModel.pendingStartupPromo.collectAsStateWithLifecycle()
    val ratingStatsByProduct by viewModel.ratingStatsByProduct.collectAsStateWithLifecycle()
    val adminOrders by viewModel.adminAllOrders.collectAsStateWithLifecycle()
    val adminCustomers by viewModel.adminAllCustomers.collectAsStateWithLifecycle()

    val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val subScreenStack by viewModel.subScreenStack.collectAsStateWithLifecycle()
    val activeSubScreen = subScreenStack.lastOrNull()

    BackHandler(enabled = activeSubScreen != null || selectedTab != 0) {
        if (activeSubScreen != null) viewModel.popDestination()
        else if (selectedTab != 0) viewModel.selectTab(0)
    }

    val catalogState = remember(
        categories, brands, products, filteredProducts, homeBanners,
        ratingStatsByProduct, filterState, recentSearches, isUsingDemoCatalog,
        isLoadingMoreProducts, hasMoreProducts, isLoadingMoreCatalog, hasMoreCatalog,
        isCatalogLoading, isCatalogOffline, isRefreshingCatalog
    ) {
        StoreCatalogState(
            categories = categories,
            brands = brands,
            products = products,
            filteredProducts = filteredProducts,
            homeBanners = homeBanners,
            ratingStatsByProduct = ratingStatsByProduct,
            filterState = filterState,
            recentSearches = recentSearches,
            isUsingDemoCatalog = isUsingDemoCatalog,
            isLoadingMoreProducts = isLoadingMoreProducts,
            hasMoreProducts = hasMoreProducts,
            isLoadingMoreCatalog = isLoadingMoreCatalog,
            hasMoreCatalog = hasMoreCatalog,
            isCatalogLoading = isCatalogLoading,
            isCatalogOffline = isCatalogOffline,
            isRefreshingCatalog = isRefreshingCatalog
        )
    }

    val favoriteProducts = remember(products, favoriteIds) {
        products.filter { favoriteIds.contains(it.id) }
    }
    val cartFavState = remember(cartItems, cartQuantities, cartSummary, favoriteIds, favoriteProducts) {
        StoreCartFavoritesState(
            cartItems = cartItems,
            cartQuantities = cartQuantities,
            cartSummary = cartSummary,
            favoriteIds = favoriteIds,
            favoriteProducts = favoriteProducts
        )
    }

    val productActions = remember(viewModel, strings) {
        ProductCardActions(
            onProductClick = { viewModel.openDestination(StoreDestination.ProductDetail(it)) },
            onToggleFavorite = viewModel::toggleFavorite,
            onAddToCart = { viewModel.addToCart(it, 1L, strings.addedToCart) },
            onIncrementCart = { p ->
                viewModel.incrementProductCart(p, strings.stockLimitReached(p.stock.coerceIn(0L, 99L)))
            },
            onDecrementCart = viewModel::decrementProductCart
        )
    }

    val handleSignOut: () -> Unit = remember(scope, localPrefsStore, credentialManager, onResetGuestStateOnSignOut) {
        {
            onResetGuestStateOnSignOut()
            scope.launch { localPrefsStore.clearSensitiveUserSession() }
            signOut(credentialManager = credentialManager, scope = scope)
        }
    }

    val handleDeleteAccount: ((Result<Unit>) -> Unit) -> Unit = remember(
        viewModel, scope, localPrefsStore, credentialManager, strings
    ) {
        { onResult ->
            viewModel.deleteOwnAccount { res ->
                if (res.isSuccess) {
                    scope.launch { localPrefsStore.clearSensitiveUserSession() }
                    signOut(credentialManager = credentialManager, scope = scope)
                    viewModel.postMessage(strings.deleteAccountSuccess)
                }
                onResult(res)
            }
        }
    }

    val activeHeroCount = remember(homeBanners) {
        homeBanners.count { it.active && it.kindEnum == HomeBannerKind.HERO }.coerceAtLeast(1)
    }
    val homeListState = rememberLazyListState()
    val homePagerState = rememberPagerState(pageCount = { activeHeroCount })
    val catalogListState = rememberLazyListState()
    val favoritesListState = rememberLazyListState()
    val cartListState = rememberLazyListState()
    val profileListState = rememberLazyListState()
    val scrollStates = remember(
        homeListState, homePagerState, catalogListState,
        favoritesListState, cartListState, profileListState
    ) {
        StoreTabScrollStates(
            homeListState = homeListState,
            homePagerState = homePagerState,
            catalogListState = catalogListState,
            favoritesListState = favoritesListState,
            cartListState = cartListState,
            profileListState = profileListState
        )
    }

    val saveableStateHolder = rememberSaveableStateHolder()
    val unreadNotifCount = remember(notifications) { notifications.count { !it.read } }
    val effectiveCity = defaultAddress?.city?.ifBlank { selectedCity } ?: selectedCity

    val navItems = remember(strings) {
        listOf(
            StoreNavItem(strings.navHome, Icons.Rounded.Home, Icons.Rounded.Home),
            StoreNavItem(strings.navCatalog, Icons.Rounded.GridView, Icons.Rounded.GridView),
            StoreNavItem(strings.navFavorites, Icons.Rounded.Favorite, Icons.Rounded.FavoriteBorder),
            StoreNavItem(strings.navCart, Icons.Rounded.ShoppingBag, Icons.Rounded.ShoppingBag),
            StoreNavItem(strings.navProfile, Icons.Rounded.Person, Icons.Rounded.PersonOutline)
        )
    }

    GreenleafTheme(themeMode = ThemeMode.LIGHT) {
        StoreOnboardingGate(
            lang = lang,
            selectedCity = selectedCity,
            addressOnboardingResolved = addressOnboardingResolved,
            needsTermsReacceptance = needsTermsReacceptance,
            needsAddressOnboarding = needsAddressOnboarding,
            acceptedTermsDuringAuth = acceptedTermsDuringAuth,
            onLanguageChange = viewModel::setLanguage,
            onAcceptTerms = { viewModel.acceptCurrentTerms() },
            onSaveFirstAddress = { addr, onDone ->
                viewModel.saveOrUpdateSavedAddress(
                    address = addr,
                    makeDefault = true,
                    applyToCheckout = false,
                    onComplete = onDone
                )
            },
            onSignOut = handleSignOut,
            needsNameSetup = needsNameSetup,
            initialFullName = candidateFullName,
            onSaveFullName = viewModel::saveFullName
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 600.dp
                val columns = when {
                    maxWidth >= 900.dp -> 4
                    maxWidth >= 600.dp -> 3
                    else -> 2
                }

                if (activeSubScreen != null) {
                    MainSubScreenHost(
                        destination = activeSubScreen,
                        viewModel = viewModel,
                        context = context,
                        lang = lang,
                        strings = strings,
                        effectiveProfile = effectiveProfile,
                        selectedCity = selectedCity,
                        savedAddresses = savedAddresses,
                        defaultAddress = defaultAddress,
                        checkoutPickedAddress = checkoutPickedAddress,
                        catalogState = catalogState,
                        cartFavState = cartFavState,
                        notifications = notifications,
                        myOrders = myOrders,
                        allReviews = allReviews,
                        myReviews = myReviews,
                        adminOrders = adminOrders,
                        adminCustomers = adminCustomers,
                        isAdmin = isAdmin,
                        isSuperAdmin = isSuperAdmin,
                        localAvatarPath = localAvatarPath,
                        localBirthDate = localBirthDate,
                        localGenderCode = localGenderCode,
                        userEmail = userEmail,
                        onSignOut = handleSignOut
                    )
                } else {
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        snackbarHost = {
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .navigationBarsPadding()
                                    .padding(bottom = if (!isWideScreen) 86.dp else 12.dp)
                            )
                        },
                        contentWindowInsets = WindowInsets.statusBars
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(innerPadding)
                        ) {
                            val sharedBackdrop = rememberLiquidBackdropState()

                            Row(modifier = Modifier.fillMaxSize()) {
                                if (isWideScreen) {
                                    MainNavigationRail(
                                        items = navItems,
                                        selectedTab = selectedTab,
                                        cartCount = cartFavState.cartCount,
                                        onSelect = viewModel::selectTab
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                ) {
                                    ProvideLiquidBackdrop(sharedBackdrop) {
                                        MainTabHost(
                                            selectedTab = selectedTab,
                                            saveableStateHolder = saveableStateHolder,
                                            viewModel = viewModel,
                                            lang = lang,
                                            strings = strings,
                                            effectiveCity = effectiveCity,
                                            effectiveProfile = effectiveProfile,
                                            userEmail = userEmail,
                                            userName = userName,
                                            ordersCount = myOrders.size,
                                            unreadNotifCount = unreadNotifCount,
                                            myReviewsCount = myReviews.size,
                                            savedAddressesCount = savedAddresses.size,
                                            isAdmin = isAdmin,
                                            isSuperAdmin = isSuperAdmin,
                                            columns = columns,
                                            catalogState = catalogState,
                                            cartFavState = cartFavState,
                                            scrollStates = scrollStates,
                                            backdropState = sharedBackdrop,
                                            productActions = productActions,
                                            onDeleteAccount = handleDeleteAccount,
                                            onSignOut = handleSignOut,
                                            localAvatarPath = localAvatarPath
                                        )
                                    }
                                }
                            }

                            if (!isWideScreen) {
                                FloatingLiquidBottomNav(
                                    items = navItems,
                                    selectedIndex = selectedTab,
                                    cartCount = cartFavState.cartCount,
                                    backdropState = sharedBackdrop,
                                    onSelect = viewModel::selectTab,
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        }
                    }
                }

                if (needsPermissionOnboarding && activeSubScreen == null) {
                    PostLoginPermissionOnboardingFlow(
                        strings = strings,
                        onCompleted = viewModel::markPermissionOnboardingDone
                    )
                }

                val activeStartupPromo = pendingStartupPromo
                if (activeStartupPromo != null && !needsPermissionOnboarding && activeSubScreen == null) {
                    val onPromoAction: (com.example.data.HomeBannerItem) -> Unit = { promo ->
                        viewModel.markStartupPromoSeen(promo)
                        when (promo.targetTypeEnum) {
                            com.example.data.HomeBannerTargetType.CATEGORY -> {
                                viewModel.selectCategoryFilter(promo.targetValue.ifBlank { null })
                                viewModel.selectTab(1)
                            }
                            com.example.data.HomeBannerTargetType.BRAND -> {
                                viewModel.selectBrandFilter(promo.targetValue.ifBlank { null })
                                viewModel.selectTab(1)
                            }
                            com.example.data.HomeBannerTargetType.PRODUCT -> {
                                val target = products.firstOrNull { it.id == promo.targetValue }
                                if (target != null) {
                                    viewModel.openDestination(StoreDestination.ProductDetail(target))
                                } else {
                                    viewModel.selectTab(1)
                                }
                            }
                            com.example.data.HomeBannerTargetType.URL -> {
                                val url = promo.targetValue.trim()
                                if (url.startsWith("https://", ignoreCase = true)) {
                                    runCatching {
                                        context.startActivity(
                                            android.content.Intent(
                                                android.content.Intent.ACTION_VIEW,
                                                android.net.Uri.parse(url)
                                            )
                                        )
                                    }
                                }
                            }
                            com.example.data.HomeBannerTargetType.CATALOG -> {
                                viewModel.selectCategoryFilter(null)
                                viewModel.selectTab(1)
                            }
                            com.example.data.HomeBannerTargetType.NONE -> Unit
                        }
                    }
                    if (activeStartupPromo.kindEnum == HomeBannerKind.STARTUP_STORY) {
                        com.example.ui.components.StartupPromoStoryOverlay(
                            banner = activeStartupPromo,
                            lang = lang,
                            strings = strings,
                            onDismiss = { viewModel.markStartupPromoSeen(activeStartupPromo) },
                            onAction = onPromoAction
                        )
                    } else {
                        com.example.ui.components.StartupPromoBottomSheet(
                            banner = activeStartupPromo,
                            lang = lang,
                            strings = strings,
                            onDismiss = { viewModel.markStartupPromoSeen(activeStartupPromo) },
                            onAction = onPromoAction
                        )
                    }
                }

                // Gentle marketplace prompt to review a newly delivered order
                var reviewComposerTarget by remember {
                    mutableStateOf<Triple<String, com.example.data.ProductItem, Int>?>(null)
                }
                val activePromptOrder = pendingReviewOrder
                if (activePromptOrder != null &&
                    activeStartupPromo == null &&
                    !needsPermissionOnboarding &&
                    activeSubScreen == null &&
                    reviewComposerTarget == null
                ) {
                    val reviewedIds = remember(myReviews) { myReviews.map { it.productId }.toSet() }
                    com.example.ui.components.DeliveredOrderReviewPromptSheet(
                        order = activePromptOrder,
                        reviewedProductIds = reviewedIds,
                        lang = lang,
                        strings = strings,
                        onDismissLater = { viewModel.dismissOrderReviewPrompt(activePromptOrder.id) },
                        onPickItemToReview = { line, star ->
                            val targetProduct = products.firstOrNull { it.id == line.productId }
                                ?: com.example.data.ProductItem(
                                    id = line.productId,
                                    nameRu = line.nameRu,
                                    nameUz = line.nameUz,
                                    brand = line.brand,
                                    priceUzs = line.priceUzs,
                                    imageKey = line.imageKey,
                                    imageUrl = line.imageUrl
                                )
                            reviewComposerTarget = Triple(activePromptOrder.id, targetProduct, star)
                        }
                    )
                }

                reviewComposerTarget?.let { (orderId, targetProduct, initialStar) ->
                    com.example.ui.components.ModernReviewComposerSheet(
                        productTitle = targetProduct.localizedName(lang),
                        productBrand = targetProduct.brand,
                        productImageKey = targetProduct.imageKey,
                        productImageUrl = targetProduct.imageUrl,
                        initialRating = initialStar,
                        strings = strings,
                        onDismiss = {
                            viewModel.dismissOrderReviewPrompt(orderId)
                            reviewComposerTarget = null
                        },
                        onSubmit = { rating, comment, onDone ->
                            viewModel.submitProductReview(
                                product = targetProduct,
                                rating = rating,
                                comment = comment,
                                successMsg = strings.reviewSubmittedMsg
                            ) { ok ->
                                if (ok) {
                                    viewModel.dismissOrderReviewPrompt(orderId)
                                }
                                onDone(ok)
                            }
                        }
                    )
                }
            }
        }
    }
}
