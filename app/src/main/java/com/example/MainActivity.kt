package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.AppLanguage
import com.example.data.GreenleafRepository
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.UserPreferencesStore
import com.example.ui.components.GreenleafBrandLogo
import com.example.ui.components.GreenleafLogoVariant
import com.example.ui.components.LiquidBackdropState
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ProvideLiquidBackdrop
import com.example.ui.components.rememberLiquidBackdropState
import com.example.ui.i18n.AppStrings
import com.example.location.InteractiveMapPickerScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.DeliveryAddressSetupScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LegalDocumentScreen
import com.example.ui.screens.LegalDocumentType
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OrdersHistoryScreen
import com.example.ui.screens.PhoneVerificationScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SavedAddressesScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.screens.TermsAcceptanceOnboardingScreen
import com.example.ui.theme.GreenleafTheme
import com.example.util.NotificationHelper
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
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
        setContent {
            AppContent()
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
                            scope.launch {
                                prefsStore.clearSensitiveUserSession()
                            }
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
    val activeTheme = ThemeMode.fromCode(prefsSnapshot?.themeModeCode)
    var acceptedTermsDuringAuth by rememberSaveable(user?.uid) { mutableStateOf(false) }

    if (user == null) {
        GreenleafTheme(themeMode = activeTheme) {
            AuthScreen(
                language = activeLanguage,
                onLanguageChange = { newLang ->
                    preAuthLanguageCode = newLang.code
                    scope.launch { prefsStore.saveLanguage(newLang) }
                },
                onTermsAcceptedOnSignIn = {
                    acceptedTermsDuringAuth = true
                },
                onAuthSuccess = {
                    val authed = Firebase.auth.currentUser
                    if (currentUser?.uid != authed?.uid) {
                        currentUser = authed
                    }
                }
            )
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
                            GreenleafRepository(FirebaseFirestore.getInstance(dbId))
                                .saveVerifiedPhone(verifiedE164)
                        }
                    },
                    onSignOut = {
                        sessionVerifiedPhone = null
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
                            val db = FirebaseFirestore.getInstance(dbId)
                            StoreViewModel(
                                repository = GreenleafRepository(db),
                                currentUserId = uid,
                                prefsStore = UserPreferencesStore(app)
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
                    onTermsSynced = { acceptedTermsDuringAuth = false }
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
    onTermsSynced: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val localPrefsStore = remember(context) { UserPreferencesStore(context.applicationContext) }

    val lang by viewModel.language.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val strings = remember(lang) { AppStrings(lang) }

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
    val checkoutPickedAddress by viewModel.checkoutPickedAddress.collectAsStateWithLifecycle()

    LaunchedEffect(acceptedTermsDuringAuth) {
        if (acceptedTermsDuringAuth) {
            viewModel.acceptCurrentTerms()
            onTermsSynced()
        }
    }

    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val brands by viewModel.brands.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val filteredProducts by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val isUsingDemoCatalog by viewModel.isUsingDemoCatalog.collectAsStateWithLifecycle()

    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartQuantities by viewModel.cartQuantities.collectAsStateWithLifecycle()
    val cartSummary by viewModel.cartSummary.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val myOrders by viewModel.myOrders.collectAsStateWithLifecycle()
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
        if (activeSubScreen != null) {
            viewModel.popDestination()
        } else if (selectedTab != 0) {
            viewModel.selectTab(0)
        }
    }

    // Hoist per-tab scroll & pager states so switching tabs never resets scroll or carousel position
    val saveableStateHolder = rememberSaveableStateHolder()
    val homeListState = rememberLazyListState()
    val homePagerState = rememberPagerState(pageCount = { 2 })
    val catalogListState = rememberLazyListState()
    val favoritesListState = rememberLazyListState()
    val cartListState = rememberLazyListState()
    val profileListState = rememberLazyListState()

    val cartCount = cartSummary.totalItems
    val unreadNotifCount = remember(notifications) { notifications.count { !it.read } }
    val favoriteProducts = remember(products, favoriteIds) {
        products.filter { favoriteIds.contains(it.id) }
    }

    GreenleafTheme(themeMode = themeMode) {
        if (!addressOnboardingResolved) {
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
            return@GreenleafTheme
        }

        if (needsTermsReacceptance && !acceptedTermsDuringAuth) {
            TermsAcceptanceOnboardingScreen(
                lang = lang,
                onLanguageChange = { viewModel.setLanguage(it) },
                onAcceptTerms = { viewModel.acceptCurrentTerms() },
                onSignOut = {
                    scope.launch { localPrefsStore.clearSensitiveUserSession() }
                    signOut(credentialManager = credentialManager, scope = scope)
                }
            )
            return@GreenleafTheme
        }

        if (needsAddressOnboarding) {
            DeliveryAddressSetupScreen(
                lang = lang,
                initialCity = selectedCity,
                onLanguageChange = { viewModel.setLanguage(it) },
                onSaveFirstAddress = { addr, onDone ->
                    viewModel.saveOrUpdateSavedAddress(
                        address = addr,
                        makeDefault = true,
                        applyToCheckout = false,
                        onComplete = onDone
                    )
                },
                onSignOut = {
                    scope.launch { localPrefsStore.clearSensitiveUserSession() }
                    signOut(credentialManager = credentialManager, scope = scope)
                }
            )
            return@GreenleafTheme
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 600.dp
            val columns = when {
                maxWidth >= 900.dp -> 4
                maxWidth >= 600.dp -> 3
                else -> 2
            }

            if (activeSubScreen != null) {
                when (activeSubScreen) {
                    is StoreDestination.ProductDetail -> {
                        val prod = remember(products, activeSubScreen.product) {
                            products.firstOrNull { it.id == activeSubScreen.product.id } ?: activeSubScreen.product
                        }
                        val cat = remember(categories, prod.categoryId) {
                            categories.firstOrNull { it.id == prod.categoryId }
                        }
                        val related = remember(products, prod.id, prod.categoryId, prod.brand) {
                            products.filter {
                                it.id != prod.id && (it.categoryId == prod.categoryId || it.brand == prod.brand)
                            }.take(6)
                        }

                        ProductDetailScreen(
                            product = prod,
                            category = cat,
                            relatedProducts = related,
                            lang = lang,
                            strings = strings,
                            isFavorite = favoriteIds.contains(prod.id),
                            favoriteIds = favoriteIds,
                            cartQuantity = cartQuantities[prod.id] ?: 0L,
                            cartQuantities = cartQuantities,
                            onBack = { viewModel.popDestination() },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onAddToCart = { p, qty ->
                                viewModel.addToCart(p, qty, strings.addedToCart)
                            },
                            onIncrementCart = { p ->
                                viewModel.incrementProductCart(
                                    p,
                                    strings.stockLimitReached(p.stock.coerceIn(0L, 99L))
                                )
                            },
                            onDecrementCart = { p ->
                                viewModel.decrementProductCart(p)
                            },
                            onOpenCart = {
                                while (viewModel.subScreenStack.value.isNotEmpty()) {
                                    viewModel.popDestination()
                                }
                                viewModel.selectTab(3)
                            },
                            onProductClick = { viewModel.openDestination(StoreDestination.ProductDetail(it)) }
                        )
                    }

                    StoreDestination.Checkout -> {
                        CheckoutScreen(
                            lang = lang,
                            strings = strings,
                            userProfile = effectiveProfile,
                            selectedCity = defaultAddress?.city?.ifBlank { selectedCity } ?: selectedCity,
                            cartItems = cartItems,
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
                    }

                    StoreDestination.OrdersHistory -> {
                        OrdersHistoryScreen(
                            lang = lang,
                            strings = strings,
                            orders = myOrders,
                            onBack = { viewModel.popDestination() },
                            onCancelOrder = { viewModel.cancelOrder(it) }
                        )
                    }

                    StoreDestination.Notifications -> {
                        NotificationsScreen(
                            lang = lang,
                            strings = strings,
                            notifications = notifications,
                            onBack = { viewModel.popDestination() },
                            onMarkRead = { viewModel.markNotificationRead(it) }
                        )
                    }

                    StoreDestination.Support -> {
                        SupportScreen(
                            strings = strings,
                            onBack = { viewModel.popDestination() },
                            onDialError = { viewModel.postMessage(it) }
                        )
                    }

                    StoreDestination.TermsOfService -> {
                        LegalDocumentScreen(
                            type = LegalDocumentType.TERMS,
                            lang = lang,
                            onBack = { viewModel.popDestination() }
                        )
                    }

                    StoreDestination.PrivacyPolicy -> {
                        LegalDocumentScreen(
                            type = LegalDocumentType.PRIVACY,
                            lang = lang,
                            onBack = { viewModel.popDestination() }
                        )
                    }

                    StoreDestination.SavedAddresses -> {
                        SavedAddressesScreen(
                            lang = lang,
                            strings = strings,
                            addresses = savedAddresses,
                            onBack = { viewModel.popDestination() },
                            onAddAddressOnMap = {
                                viewModel.openDestination(
                                    StoreDestination.MapAddressPicker(
                                        editingAddress = null,
                                        applyToCheckout = false
                                    )
                                )
                            },
                            onEditAddressOnMap = { addr ->
                                viewModel.openDestination(
                                    StoreDestination.MapAddressPicker(
                                        editingAddress = addr,
                                        applyToCheckout = false
                                    )
                                )
                            },
                            onSetDefaultAddress = { id ->
                                viewModel.setDefaultSavedAddress(id)
                            },
                            onDeleteAddress = { id ->
                                viewModel.deleteSavedAddress(id)
                            }
                        )
                    }

                    is StoreDestination.MapAddressPicker -> {
                        InteractiveMapPickerScreen(
                            lang = lang,
                            strings = strings,
                            initialAddress = activeSubScreen.editingAddress,
                            initialCity = selectedCity,
                            onBack = { viewModel.popDestination() },
                            onConfirmAddress = { confirmed ->
                                viewModel.saveOrUpdateSavedAddress(
                                    address = confirmed,
                                    makeDefault = confirmed.defaultAddress || savedAddresses.isEmpty(),
                                    applyToCheckout = activeSubScreen.applyToCheckout
                                ) {
                                    viewModel.popDestination()
                                }
                            }
                        )
                    }

                    StoreDestination.AdminDashboard -> {
                        if (!isAdmin) {
                            LaunchedEffect(Unit) {
                                viewModel.popDestination()
                            }
                        } else {
                            AdminDashboardScreen(
                                lang = lang,
                                strings = strings,
                                products = products,
                                categories = categories,
                                brands = brands,
                                orders = adminOrders,
                                customers = adminCustomers,
                                isSuperAdmin = isSuperAdmin,
                                onBack = { viewModel.popDestination() },
                                onSeedCatalog = { viewModel.adminSeedCatalog() },
                                onSaveProduct = { prod, isNew, done -> viewModel.adminSaveProduct(prod, isNew, done) },
                                onDeleteProduct = { viewModel.adminDeleteProduct(it) },
                                onSaveCategory = { cat, isNew, done -> viewModel.adminSaveCategory(cat, isNew, done) },
                                onSaveBrand = { br, isNew, done -> viewModel.adminSaveBrand(br, isNew, done) },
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
                                onToggleCustomerAdmin = { cust, makeAdmin ->
                                    viewModel.adminToggleCustomerRole(cust, makeAdmin)
                                },
                                onMessage = { viewModel.postMessage(it) }
                            )
                        }
                    }
                }
            } else {
                val navItems = remember(strings) {
                    listOf(
                        Triple(strings.navHome, Icons.Rounded.Home, Icons.Rounded.Home),
                        Triple(strings.navCatalog, Icons.Rounded.GridView, Icons.Rounded.GridView),
                        Triple(strings.navFavorites, Icons.Rounded.Favorite, Icons.Rounded.FavoriteBorder),
                        Triple(strings.navCart, Icons.Rounded.ShoppingBag, Icons.Rounded.ShoppingBag),
                        Triple(strings.navProfile, Icons.Rounded.Person, Icons.Rounded.PersonOutline)
                    )
                }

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
                        // Single non-nested LiquidBackdropState shared cleanly across active tab & bottom nav
                        val sharedBackdrop = rememberLiquidBackdropState()
                        LaunchedEffect(selectedTab, products.size, favoriteIds.size, cartItems.size, cartCount) {
                            sharedBackdrop.notifyContentChanged()
                        }

                        Row(modifier = Modifier.fillMaxSize()) {
                            if (isWideScreen) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                ) {
                                    navItems.forEachIndexed { index, (label, filledIcon, outlinedIcon) ->
                                        val selected = selectedTab == index
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(index) },
                                            icon = {
                                                if (index == 3 && cartCount > 0) {
                                                    BadgedBox(
                                                        badge = {
                                                            Badge(
                                                                containerColor = MaterialTheme.colorScheme.primary,
                                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                                            ) { Text(cartCount.toString()) }
                                                        }
                                                    ) {
                                                        Icon(if (selected) filledIcon else outlinedIcon, contentDescription = label)
                                                    }
                                                } else {
                                                    Icon(if (selected) filledIcon else outlinedIcon, contentDescription = label)
                                                }
                                            },
                                            label = { Text(label, maxLines = 1) },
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

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                            ) {
                                ProvideLiquidBackdrop(sharedBackdrop) {
                                    saveableStateHolder.SaveableStateProvider("tab_$selectedTab") {
                                        when (selectedTab) {
                                            0 -> HomeScreen(
                                                lang = lang,
                                                strings = strings,
                                                selectedCity = defaultAddress?.city?.ifBlank { selectedCity } ?: selectedCity,
                                                categories = categories,
                                                brands = brands,
                                                products = products,
                                                favoriteIds = favoriteIds,
                                                cartQuantities = cartQuantities,
                                                cartCount = cartCount,
                                                unreadNotificationsCount = unreadNotifCount,
                                                isAdmin = isAdmin,
                                                isUsingDemoCatalog = isUsingDemoCatalog,
                                                columns = columns,
                                                listState = homeListState,
                                                pagerState = homePagerState,
                                                backdropState = sharedBackdrop,
                                                onSelectCity = { viewModel.selectCity(it) },
                                                onOpenSavedAddresses = { viewModel.openDestination(StoreDestination.SavedAddresses) },
                                                onOpenSearch = { viewModel.selectTab(1) },
                                                onOpenFavorites = { viewModel.selectTab(2) },
                                                onOpenCart = { viewModel.selectTab(3) },
                                                onOpenNotifications = { viewModel.openDestination(StoreDestination.Notifications) },
                                                onOpenAdmin = {
                                                    if (isAdmin) {
                                                        viewModel.openDestination(StoreDestination.AdminDashboard)
                                                    }
                                                },
                                                onOpenCatalogWithCategory = { catId ->
                                                    viewModel.selectCategoryFilter(catId)
                                                    viewModel.selectTab(1)
                                                },
                                                onOpenCatalogWithBrand = { brandName ->
                                                    viewModel.selectBrandFilter(brandName)
                                                    viewModel.selectTab(1)
                                                },
                                                onProductClick = { viewModel.openDestination(StoreDestination.ProductDetail(it)) },
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onAddToCart = { viewModel.addToCart(it, 1L, strings.addedToCart) },
                                                onIncrementCart = { p ->
                                                    viewModel.incrementProductCart(
                                                        p,
                                                        strings.stockLimitReached(p.stock.coerceIn(0L, 99L))
                                                    )
                                                },
                                                onDecrementCart = { p -> viewModel.decrementProductCart(p) }
                                            )

                                            1 -> CatalogScreen(
                                                lang = lang,
                                                strings = strings,
                                                categories = categories,
                                                brands = brands,
                                                allProducts = products,
                                                filteredProducts = filteredProducts,
                                                filterState = filterState,
                                                recentSearches = recentSearches,
                                                favoriteIds = favoriteIds,
                                                cartQuantities = cartQuantities,
                                                columns = columns,
                                                listState = catalogListState,
                                                backdropState = sharedBackdrop,
                                                onQueryChange = { viewModel.updateSearchQuery(it) },
                                                onCommitQuery = { viewModel.commitSearchQuery(it) },
                                                onSelectCategory = { viewModel.selectCategoryFilter(it) },
                                                onSelectBrand = { viewModel.selectBrandFilter(it) },
                                                onApplyFilters = { brand, minP, maxP, disc, sort ->
                                                    viewModel.applyFilters(brand, minP, maxP, disc, sort)
                                                },
                                                onClearFilters = { viewModel.clearAllFilters() },
                                                onProductClick = { viewModel.openDestination(StoreDestination.ProductDetail(it)) },
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onAddToCart = { viewModel.addToCart(it, 1L, strings.addedToCart) },
                                                onIncrementCart = { p ->
                                                    viewModel.incrementProductCart(
                                                        p,
                                                        strings.stockLimitReached(p.stock.coerceIn(0L, 99L))
                                                    )
                                                },
                                                onDecrementCart = { p -> viewModel.decrementProductCart(p) }
                                            )

                                            2 -> FavoritesScreen(
                                                lang = lang,
                                                strings = strings,
                                                favoriteProducts = favoriteProducts,
                                                favoriteIds = favoriteIds,
                                                cartQuantities = cartQuantities,
                                                columns = columns,
                                                listState = favoritesListState,
                                                backdropState = sharedBackdrop,
                                                onBrowseCatalog = { viewModel.selectTab(1) },
                                                onProductClick = { viewModel.openDestination(StoreDestination.ProductDetail(it)) },
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onAddToCart = { viewModel.addToCart(it, 1L, strings.addedToCart) },
                                                onIncrementCart = { p ->
                                                    viewModel.incrementProductCart(
                                                        p,
                                                        strings.stockLimitReached(p.stock.coerceIn(0L, 99L))
                                                    )
                                                },
                                                onDecrementCart = { p -> viewModel.decrementProductCart(p) }
                                            )

                                            3 -> CartScreen(
                                                lang = lang,
                                                strings = strings,
                                                cartItems = cartItems,
                                                cartSummary = cartSummary,
                                                listState = cartListState,
                                                backdropState = sharedBackdrop,
                                                onUpdateQuantity = { item, qty ->
                                                    viewModel.updateCartQuantity(item, qty)
                                                },
                                                onRemoveItem = { viewModel.removeFromCart(it) },
                                                onBrowseCatalog = { viewModel.selectTab(1) },
                                                onProceedToCheckout = { viewModel.openDestination(StoreDestination.Checkout) }
                                            )

                                            4 -> ProfileScreen(
                                                lang = lang,
                                                themeMode = themeMode,
                                                strings = strings,
                                                userProfile = effectiveProfile,
                                                userEmail = userEmail,
                                                userName = userName,
                                                ordersCount = myOrders.size,
                                                favoritesCount = favoriteIds.size,
                                                unreadNotifications = unreadNotifCount,
                                                savedAddressesCount = savedAddresses.size,
                                                isAdmin = isAdmin,
                                                isSuperAdmin = isSuperAdmin,
                                                listState = profileListState,
                                                backdropState = sharedBackdrop,
                                                onLanguageChange = { viewModel.setLanguage(it) },
                                                onThemeChange = { viewModel.setThemeMode(it) },
                                                onSaveProfile = { name, phone, city, addr, addrs, cb ->
                                                    viewModel.updateProfile(name, phone, city, addr, addrs, cb)
                                                },
                                                onOpenOrders = { viewModel.openDestination(StoreDestination.OrdersHistory) },
                                                onOpenSavedAddresses = { viewModel.openDestination(StoreDestination.SavedAddresses) },
                                                onOpenFavorites = { viewModel.selectTab(2) },
                                                onOpenNotifications = { viewModel.openDestination(StoreDestination.Notifications) },
                                                onOpenSupport = { viewModel.openDestination(StoreDestination.Support) },
                                                onOpenTerms = { viewModel.openDestination(StoreDestination.TermsOfService) },
                                                onOpenPrivacy = { viewModel.openDestination(StoreDestination.PrivacyPolicy) },
                                                onOpenAdminPanel = {
                                                    if (isAdmin) {
                                                        viewModel.openDestination(StoreDestination.AdminDashboard)
                                                    }
                                                },
                                                onDeleteAccount = { onResult ->
                                                    viewModel.deleteOwnAccount { res ->
                                                        if (res.isSuccess) {
                                                            scope.launch { localPrefsStore.clearSensitiveUserSession() }
                                                            signOut(credentialManager = credentialManager, scope = scope)
                                                            viewModel.postMessage(strings.deleteAccountSuccess)
                                                        }
                                                        onResult(res)
                                                    }
                                                },
                                                onSignOut = {
                                                    scope.launch { localPrefsStore.clearSensitiveUserSession() }
                                                    signOut(credentialManager = credentialManager, scope = scope)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!isWideScreen) {
                            FloatingLiquidBottomNav(
                                items = navItems,
                                selectedIndex = selectedTab,
                                cartCount = cartCount,
                                backdropState = sharedBackdrop,
                                onSelect = { viewModel.selectTab(it) },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingLiquidBottomNav(
    items: List<Triple<String, ImageVector, ImageVector>>,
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
            shape = RoundedCornerShape(28.dp),
            elevation = 10.dp,
            alpha = 0.78f,
            blurRadius = 24.dp,
            backdropState = backdropState
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, (label, filledIcon, outlinedIcon) ->
                    val selected = selectedIndex == index
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                        } else {
                            Color.Transparent
                        },
                        label = "nav_pill_bg"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        label = "nav_item_fg"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(pillColor)
                            .clickable { onSelect(index) }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                            .testTag("bottom_nav_$index"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (index == 3 && cartCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) {
                                        Text(cartCount.toString())
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (selected) filledIcon else outlinedIcon,
                                    contentDescription = label,
                                    tint = contentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = if (selected) filledIcon else outlinedIcon,
                                contentDescription = label,
                                tint = contentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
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
    }
}
