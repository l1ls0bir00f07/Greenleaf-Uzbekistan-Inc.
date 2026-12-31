package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppLanguage
import com.example.data.BrandItem
import com.example.data.CategoryItem
import com.example.data.HomeBannerItem
import com.example.data.HomeBannerKind
import com.example.data.ProductItem
import com.example.data.PublicCatalogClient
import com.example.data.SortOption
import kotlinx.coroutines.launch
import com.example.ui.FloatingLiquidBottomNav
import com.example.ui.MainNavigationRail
import com.example.ui.StoreNavItem
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ProductCardActions
import com.example.ui.components.ProvideLiquidBackdrop
import com.example.ui.components.TavenBrandLogo
import com.example.ui.components.TavenLanguageSwitcher
import com.example.ui.components.TavenLogoVariant
import com.example.ui.components.rememberLiquidBackdropState
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.TavenIndigo
import com.example.ui.theme.TavenIndigoSoft
import com.example.ui.theme.TavenMutedText
import com.example.ui.theme.TavenObsidian
import com.example.ui.theme.TavenOutlineLight
import com.example.ui.theme.TavenSurfaceSoft
import com.example.ui.theme.TavenWhite
import com.example.util.isValidNamePart
import com.example.util.sanitizeNameInput
import com.example.util.splitFullName
import com.example.viewmodel.CatalogFilterState

private sealed interface GuestSubScreen {
    data class ProductDetail(val product: ProductItem) : GuestSubScreen
    data object Support : GuestSubScreen
    data object Terms : GuestSubScreen
    data object Privacy : GuestSubScreen
}

/**
 * Post-auth screen shown ONLY when the user's profile lacks a valid first and last name.
 */
@Composable
fun NameSetupScreen(
    lang: AppLanguage,
    initialFullName: String,
    onLanguageChange: (AppLanguage) -> Unit,
    onSaveFullName: (firstName: String, lastName: String, onComplete: (Boolean) -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = AppStrings.forLanguage(lang)
    val initialParts = remember(initialFullName) { splitFullName(initialFullName) }
    var firstName by remember(initialFullName) { mutableStateOf(initialParts.first) }
    var lastName by remember(initialFullName) { mutableStateOf(initialParts.second) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = TavenIndigo,
        unfocusedBorderColor = TavenOutlineLight,
        focusedContainerColor = TavenSurfaceSoft,
        unfocusedContainerColor = TavenSurfaceSoft
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TavenWhite)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            TavenIndigoSoft.copy(alpha = 0.65f),
                            TavenWhite,
                            TavenSurfaceSoft
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TavenBrandLogo(
                    variant = TavenLogoVariant.HORIZONTAL,
                    height = 28.dp,
                    contentDescription = strings.brandName
                )
                TavenLanguageSwitcher(
                    selected = lang,
                    onSelect = onLanguageChange,
                    compact = true
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                alpha = 0.92f,
                elevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = TavenIndigoSoft,
                        modifier = Modifier.size(62.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = TavenIndigo,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Text(
                        text = strings.nameSetupTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = TavenObsidian,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = strings.nameSetupSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TavenMutedText,
                        textAlign = TextAlign.Center
                    )

                    OutlinedTextField(
                        value = firstName,
                        onValueChange = {
                            firstName = sanitizeNameInput(it)
                            errorMessage = null
                        },
                        label = { Text(strings.firstNameLabel) },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("name_setup_first_name_input")
                    )

                    OutlinedTextField(
                        value = lastName,
                        onValueChange = {
                            lastName = sanitizeNameInput(it)
                            errorMessage = null
                        },
                        label = { Text(strings.lastNameLabel) },
                        leadingIcon = { Icon(Icons.Rounded.PersonOutline, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("name_setup_last_name_input")
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .testTag("name_setup_error")
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val cleanFirst = firstName.trim()
                            val cleanLast = lastName.trim()
                            if (!isValidNamePart(cleanFirst) || !isValidNamePart(cleanLast)) {
                                errorMessage = strings.nameRequiredError
                                return@Button
                            }
                            isSaving = true
                            errorMessage = null
                            onSaveFullName(cleanFirst, cleanLast) { ok ->
                                isSaving = false
                                if (!ok) {
                                    errorMessage = strings.nameRequiredError
                                }
                            }
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TavenIndigo,
                            contentColor = TavenWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("name_setup_save_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = TavenWhite,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(strings.nameSaveContinueBtn, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .heightIn(min = 48.dp)
                    .testTag("name_setup_signout_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.switchAccountBtn)
            }
        }
    }
}

/**
 * Local-only Guest Mode browsing shell.
 * Never attaches Firestore listeners or creates anonymous auth accounts.
 */
@Composable
fun GuestStoreApp(
    language: AppLanguage,
    initialProductId: String? = null,
    onLanguageChange: (AppLanguage) -> Unit,
    onRequireAuthForProduct: (ProductItem) -> Unit,
    onRequireAuth: () -> Unit
) {
    val strings = AppStrings.forLanguage(language)
    val scope = rememberCoroutineScope()
    var categories by remember { mutableStateOf<List<CategoryItem>>(emptyList()) }
    var brands by remember { mutableStateOf<List<BrandItem>>(emptyList()) }
    var products by remember { mutableStateOf<List<ProductItem>>(emptyList()) }
    var homeBanners by remember { mutableStateOf<List<HomeBannerItem>>(emptyList()) }
    var isCatalogLoading by remember { mutableStateOf(true) }
    var isCatalogOffline by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }

    fun reloadOnlineCatalog(asRefresh: Boolean = false) {
        scope.launch {
            if (asRefresh) isRefreshing = true else isCatalogLoading = true
            isCatalogOffline = false
            PublicCatalogClient.fetchPublicCatalog(BuildConfig.GREENLEAF_BACKEND_BASE_URL)
                .onSuccess { payload ->
                    categories = payload.categories
                    brands = payload.brands
                    products = payload.products
                    homeBanners = payload.homeBanners
                    isCatalogOffline = false
                }
                .onFailure {
                    if (products.isEmpty()) isCatalogOffline = true
                }
            isCatalogLoading = false
            isRefreshing = false
        }
    }

    LaunchedEffect(Unit) {
        reloadOnlineCatalog(asRefresh = false)
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedCity by rememberSaveable { mutableStateOf("Ташкент") }
    var filterState by remember { mutableStateOf(CatalogFilterState()) }
    var recentSearches by remember { mutableStateOf<List<String>>(emptyList()) }
    var activeSubScreen by remember(initialProductId, products) {
        val restoredProduct = initialProductId?.let { id -> products.firstOrNull { it.id == id } }
        mutableStateOf<GuestSubScreen?>(restoredProduct?.let { GuestSubScreen.ProductDetail(it) })
    }

    val filteredProducts = remember(products, filterState) {
        val q = filterState.query.trim()
        val hasQuery = q.isNotEmpty()
        val matches = products.filter { p ->
            p.active &&
                (filterState.selectedCategoryId == null || p.categoryId == filterState.selectedCategoryId) &&
                (filterState.selectedBrand == null || p.brand.equals(filterState.selectedBrand, ignoreCase = true)) &&
                (p.priceUzs in filterState.minPriceUzs..filterState.maxPriceUzs) &&
                (!filterState.discountedOnly || p.hasDiscount) &&
                (!hasQuery ||
                    p.nameRu.contains(q, ignoreCase = true) ||
                    p.nameUz.contains(q, ignoreCase = true) ||
                    p.brand.contains(q, ignoreCase = true))
        }
        when (filterState.sortOption) {
            SortOption.POPULAR -> matches.sortedByDescending { it.popularity }
            SortOption.NEWEST -> matches.sortedByDescending { it.createdAt?.seconds ?: 0L }
            SortOption.PRICE_ASC -> matches.sortedBy { it.priceUzs }
            SortOption.PRICE_DESC -> matches.sortedByDescending { it.priceUzs }
        }
    }

    BackHandler(enabled = activeSubScreen != null || selectedTab != 0) {
        if (activeSubScreen != null) activeSubScreen = null
        else if (selectedTab != 0) selectedTab = 0
    }

    val cardActions = remember(onRequireAuthForProduct, products) {
        ProductCardActions(
            onProductClick = { activeSubScreen = GuestSubScreen.ProductDetail(it) },
            onToggleFavorite = { prodId ->
                val target = products.firstOrNull { it.id == prodId }
                if (target != null) onRequireAuthForProduct(target) else onRequireAuth()
            },
            onAddToCart = onRequireAuthForProduct,
            onIncrementCart = onRequireAuthForProduct,
            onDecrementCart = {}
        )
    }

    val activeHeroCount = remember(homeBanners) {
        homeBanners.count { it.active && it.kindEnum == HomeBannerKind.HERO }.coerceAtLeast(1)
    }
    val homeListState = rememberLazyListState()
    val homePagerState = rememberPagerState(pageCount = { activeHeroCount })
    val catalogListState = rememberLazyListState()

    val navItems = remember(strings) {
        listOf(
            StoreNavItem(strings.navHome, Icons.Rounded.Home, Icons.Rounded.Home),
            StoreNavItem(strings.navCatalog, Icons.Rounded.GridView, Icons.Rounded.GridView),
            StoreNavItem(strings.navFavorites, Icons.Rounded.Favorite, Icons.Rounded.FavoriteBorder),
            StoreNavItem(strings.navCart, Icons.Rounded.ShoppingBag, Icons.Rounded.ShoppingBag),
            StoreNavItem(strings.navProfile, Icons.Rounded.Person, Icons.Rounded.PersonOutline)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp
        val columns = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

        val currentSub = activeSubScreen
        if (currentSub != null) {
            when (currentSub) {
                is GuestSubScreen.ProductDetail -> {
                    val prod = currentSub.product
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
                        lang = language,
                        strings = strings,
                        isFavorite = false,
                        favoriteIds = emptySet(),
                        cartQuantity = 0L,
                        cartQuantities = emptyMap(),
                        reviews = emptyList(),
                        currentUserId = "",
                        onBack = { activeSubScreen = null },
                        onToggleFavorite = { onRequireAuthForProduct(prod) },
                        onAddToCart = { p, _ -> onRequireAuthForProduct(p) },
                        onIncrementCart = { p -> onRequireAuthForProduct(p) },
                        onDecrementCart = {},
                        onOpenCart = { onRequireAuthForProduct(prod) },
                        onSubmitReview = { _, _, cb ->
                            cb(false)
                            onRequireAuthForProduct(prod)
                        },
                        onDeleteReview = {},
                        onProductClick = { activeSubScreen = GuestSubScreen.ProductDetail(it) }
                    )
                }
                GuestSubScreen.Support -> SupportScreen(
                    strings = strings,
                    onBack = { activeSubScreen = null },
                    onDialError = {}
                )
                GuestSubScreen.Terms -> LegalDocumentScreen(
                    type = LegalDocumentType.TERMS,
                    lang = language,
                    onLanguageChange = onLanguageChange,
                    onBack = { activeSubScreen = null }
                )
                GuestSubScreen.Privacy -> LegalDocumentScreen(
                    type = LegalDocumentType.PRIVACY,
                    lang = language,
                    onLanguageChange = onLanguageChange,
                    onBack = { activeSubScreen = null }
                )
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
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
                                cartCount = 0,
                                onSelect = { selectedTab = it }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        ) {
                            ProvideLiquidBackdrop(sharedBackdrop) {
                                when (selectedTab) {
                                    0 -> HomeScreen(
                                        lang = language,
                                        strings = strings,
                                        selectedCity = selectedCity,
                                        categories = categories,
                                        brands = brands,
                                        products = products,
                                        homeBanners = homeBanners,
                                        favoriteIds = emptySet(),
                                        cartQuantities = emptyMap(),
                                        ratingStatsByProduct = emptyMap(),
                                        cartCount = 0,
                                        unreadNotificationsCount = 0,
                                        isAdmin = false,
                                        isUsingDemoCatalog = false,
                                        columns = columns,
                                        listState = homeListState,
                                        pagerState = homePagerState,
                                        backdropState = sharedBackdrop,
                                        onSelectCity = { selectedCity = it },
                                        onOpenSavedAddresses = onRequireAuth,
                                        onOpenSearch = { selectedTab = 1 },
                                        onOpenFavorites = { selectedTab = 2 },
                                        onOpenCart = { selectedTab = 3 },
                                        onOpenNotifications = onRequireAuth,
                                        onOpenAdmin = {},
                                        onOpenCatalogWithCategory = { catId ->
                                            filterState = filterState.copy(selectedCategoryId = catId)
                                            selectedTab = 1
                                        },
                                        onOpenCatalogWithBrand = { brandName ->
                                            filterState = filterState.copy(selectedBrand = brandName)
                                            selectedTab = 1
                                        },
                                        onProductClick = cardActions.onProductClick,
                                        onToggleFavorite = cardActions.onToggleFavorite,
                                        onAddToCart = cardActions.onAddToCart,
                                        onIncrementCart = cardActions.onIncrementCart,
                                        onDecrementCart = cardActions.onDecrementCart,
                                        cardActions = cardActions,
                                        isCatalogLoading = isCatalogLoading,
                                        isCatalogOffline = isCatalogOffline,
                                        isRefreshing = isRefreshing,
                                        onRefresh = { reloadOnlineCatalog(asRefresh = true) }
                                    )

                                    1 -> CatalogScreen(
                                        lang = language,
                                        strings = strings,
                                        categories = categories,
                                        brands = brands,
                                        allProducts = products,
                                        filteredProducts = filteredProducts,
                                        filterState = filterState,
                                        recentSearches = recentSearches,
                                        favoriteIds = emptySet(),
                                        cartQuantities = emptyMap(),
                                        ratingStatsByProduct = emptyMap(),
                                        columns = columns,
                                        listState = catalogListState,
                                        backdropState = sharedBackdrop,
                                        onQueryChange = { q -> filterState = filterState.copy(query = q) },
                                        onCommitQuery = { q ->
                                            val trimmed = q.trim()
                                            if (trimmed.isNotEmpty()) {
                                                recentSearches = (listOf(trimmed) + recentSearches.filterNot {
                                                    it.equals(trimmed, ignoreCase = true)
                                                }).take(6)
                                            }
                                            filterState = filterState.copy(query = trimmed)
                                        },
                                        onSelectCategory = { catId ->
                                            filterState = filterState.copy(selectedCategoryId = catId)
                                        },
                                        onSelectBrand = { brand ->
                                            filterState = filterState.copy(selectedBrand = brand)
                                        },
                                        onApplyFilters = { brand, minP, maxP, discounted, sort ->
                                            filterState = filterState.copy(
                                                selectedBrand = brand,
                                                minPriceUzs = minP,
                                                maxPriceUzs = maxP,
                                                discountedOnly = discounted,
                                                sortOption = sort
                                            )
                                        },
                                        onClearFilters = { filterState = CatalogFilterState() },
                                        onProductClick = cardActions.onProductClick,
                                        onToggleFavorite = cardActions.onToggleFavorite,
                                        onAddToCart = cardActions.onAddToCart,
                                        onIncrementCart = cardActions.onIncrementCart,
                                        onDecrementCart = cardActions.onDecrementCart,
                                        cardActions = cardActions,
                                        isCatalogLoading = isCatalogLoading,
                                        isCatalogOffline = isCatalogOffline,
                                        isRefreshing = isRefreshing,
                                        onRefresh = { reloadOnlineCatalog(asRefresh = true) }
                                    )

                                    2 -> GuestSignInPromptTab(
                                        icon = Icons.Rounded.FavoriteBorder,
                                        title = strings.navFavorites,
                                        subtitle = strings.guestFavoritesSubtitle,
                                        ctaLabel = strings.guestSignInCta,
                                        browseLabel = strings.browseCatalog,
                                        onSignIn = onRequireAuth,
                                        onBrowse = { selectedTab = 1 }
                                    )

                                    3 -> GuestSignInPromptTab(
                                        icon = Icons.Rounded.ShoppingBag,
                                        title = strings.navCart,
                                        subtitle = strings.guestCartSubtitle,
                                        ctaLabel = strings.guestSignInCta,
                                        browseLabel = strings.browseCatalog,
                                        onSignIn = onRequireAuth,
                                        onBrowse = { selectedTab = 1 }
                                    )

                                    4 -> GuestProfileTab(
                                        language = language,
                                        strings = strings,
                                        onLanguageChange = onLanguageChange,
                                        onSignIn = onRequireAuth,
                                        onOpenSupport = { activeSubScreen = GuestSubScreen.Support },
                                        onOpenTerms = { activeSubScreen = GuestSubScreen.Terms },
                                        onOpenPrivacy = { activeSubScreen = GuestSubScreen.Privacy }
                                    )
                                }
                            }
                        }
                    }

                    if (!isWideScreen) {
                        FloatingLiquidBottomNav(
                            items = navItems,
                            selectedIndex = selectedTab,
                            cartCount = 0,
                            backdropState = sharedBackdrop,
                            onSelect = { selectedTab = it },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuestSignInPromptTab(
    icon: ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String,
    browseLabel: String,
    onSignIn: () -> Unit,
    onBrowse: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TavenWhite)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = TavenIndigoSoft,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = TavenIndigo,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TavenObsidian
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TavenMutedText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onSignIn,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TavenIndigo,
                    contentColor = TavenWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("guest_prompt_sign_in_button")
            ) {
                Text(ctaLabel, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onBrowse,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, TavenOutlineLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(browseLabel, color = TavenObsidian)
            }
        }
    }
}

@Composable
private fun GuestProfileTab(
    language: AppLanguage,
    strings: AppStrings,
    onLanguageChange: (AppLanguage) -> Unit,
    onSignIn: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TavenWhite)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = TavenSurfaceSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(TavenIndigoSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = TavenIndigo,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.guestProfileTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = TavenObsidian
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = TavenIndigoSoft
                            ) {
                                Text(
                                    text = strings.guestModeBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TavenIndigo,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = strings.guestProfileSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TavenMutedText
                    )
                    Button(
                        onClick = onSignIn,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TavenIndigo,
                            contentColor = TavenWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("guest_profile_sign_in_button")
                    ) {
                        Text(strings.guestSignInCta, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = TavenSurfaceSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.languageLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TavenObsidian
                    )
                    TavenLanguageSwitcher(
                        selected = language,
                        onSelect = onLanguageChange,
                        compact = true
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = TavenSurfaceSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    GuestProfileRow(Icons.Rounded.SupportAgent, strings.supportTitle, onOpenSupport)
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = TavenOutlineLight)
                    GuestProfileRow(Icons.Rounded.Description, strings.termsOfUse, onOpenTerms)
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = TavenOutlineLight)
                    GuestProfileRow(Icons.Rounded.PrivacyTip, strings.privacyPolicy, onOpenPrivacy)
                }
            }
        }
    }
}

@Composable
private fun GuestProfileRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TavenIndigo,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = TavenObsidian,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = TavenMutedText
        )
    }
}
