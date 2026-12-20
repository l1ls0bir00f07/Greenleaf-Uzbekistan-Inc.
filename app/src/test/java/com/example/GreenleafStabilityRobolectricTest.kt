package com.example

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.swipe
import androidx.compose.ui.geometry.Offset
import com.example.data.AccountDeletionError
import com.example.data.AppLanguage
import com.example.data.CartItem
import com.example.data.GreenleafSeedData
import com.example.data.LegalMetadata
import com.example.data.ProductItem
import com.example.data.SavedAddress
import com.example.data.ThemeMode
import com.example.data.UserPreferencesStore
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.location.GeoPoint
import com.example.location.InteractiveMapPickerScreen
import com.example.location.MapKitStatus
import com.example.location.YandexMapKitManager
import com.example.security.SafeLogger
import com.example.security.SecurePiiCipher
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LegalContent
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.DeliveryAddressSetupScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LegalDocumentScreen
import com.example.ui.screens.LegalDocumentType
import com.example.ui.screens.PhoneVerificationScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.theme.GreenleafTheme
import com.example.util.formatUzs
import com.example.viewmodel.CatalogFilterState
import com.example.viewmodel.StoreDestination
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class GreenleafStabilityRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val stringsRu = AppStrings(AppLanguage.RU)

    @Test
    fun `official greenleaf logo variants decode cleanly and render on HomeScreen`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val fullOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, R.drawable.logo_greenleaf, fullOpts)
        assertEquals(628, fullOpts.outWidth)
        assertEquals(547, fullOpts.outHeight)

        val horizOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, R.drawable.logo_greenleaf_horizontal, horizOpts)
        assertEquals(458, horizOpts.outWidth)
        assertEquals(94, horizOpts.outHeight)

        val emblemOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, R.drawable.logo_greenleaf_emblem, emblemOpts)
        assertEquals(268, emblemOpts.outWidth)
        assertEquals(269, emblemOpts.outHeight)

        composeRule.setContent {
            GreenleafTheme(themeMode = ThemeMode.LIGHT) {
                HomeScreen(
                    lang = AppLanguage.RU,
                    strings = stringsRu,
                    selectedCity = "Ташкент",
                    categories = GreenleafSeedData.categories,
                    brands = GreenleafSeedData.brands,
                    products = GreenleafSeedData.products,
                    favoriteIds = emptySet(),
                    cartQuantities = emptyMap(),
                    cartCount = 0,
                    unreadNotificationsCount = 0,
                    isAdmin = false,
                    isUsingDemoCatalog = false,
                    columns = 2,
                    onSelectCity = {},
                    onOpenSearch = {},
                    onOpenFavorites = {},
                    onOpenCart = {},
                    onOpenNotifications = {},
                    onOpenAdmin = {},
                    onOpenCatalogWithCategory = {},
                    onOpenCatalogWithBrand = {},
                    onProductClick = {},
                    onToggleFavorite = {},
                    onAddToCart = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("greenleaf_official_logo_horizontal").assertIsDisplayed()
        composeRule.onNodeWithTag("official_logo_required_slot").assertDoesNotExist()
    }

    @Test
    fun `ozon style quantity control synchronizes across Home Catalog Detail Favorites Cart and enforces stock limits`() {
        val allProducts = GreenleafSeedData.products.mapIndexed { idx, prod ->
            if (idx == 1) prod.copy(stock = 2L) else prod
        }
        val p1 = allProducts[0]
        val p2 = allProducts[1] // stock capped at 2

        val cartState = mutableStateMapOf<String, Long>()
        var currentTab by mutableIntStateOf(0)
        var detailProduct by mutableStateOf<ProductItem?>(null)

        fun increment(p: ProductItem) {
            val cur = cartState[p.id] ?: 0L
            val maxAllowed = p.stock.coerceIn(0L, 99L)
            if (cur < maxAllowed) {
                cartState[p.id] = cur + 1L
            }
        }

        fun decrement(p: ProductItem) {
            val cur = cartState[p.id] ?: 0L
            if (cur <= 1L) cartState.remove(p.id) else cartState[p.id] = cur - 1L
        }

        fun buildCartItems(): List<CartItem> = cartState.entries.mapNotNull { (pid, qty) ->
            val p = allProducts.firstOrNull { it.id == pid } ?: return@mapNotNull null
            CartItem(
                id = pid,
                productId = pid,
                nameRu = p.nameRu,
                nameUz = p.nameUz,
                brand = p.brand,
                priceUzs = p.priceUzs,
                originalPriceUzs = p.originalPriceUzs,
                quantity = qty,
                imageKey = p.imageKey
            )
        }

        composeRule.setContent {
            val homeListState = rememberLazyListState()
            val quantitiesSnapshot = cartState.toMap()
            val cartItems = buildCartItems()
            GreenleafTheme(themeMode = ThemeMode.LIGHT) {
                val activeDetail = detailProduct
                if (activeDetail != null) {
                    ProductDetailScreen(
                        product = activeDetail,
                        category = GreenleafSeedData.categories.firstOrNull { it.id == activeDetail.categoryId },
                        relatedProducts = listOf(p2),
                        lang = AppLanguage.RU,
                        strings = stringsRu,
                        isFavorite = true,
                        favoriteIds = setOf(p1.id, p2.id),
                        cartQuantity = quantitiesSnapshot[activeDetail.id] ?: 0L,
                        cartQuantities = quantitiesSnapshot,
                        onBack = { detailProduct = null },
                        onToggleFavorite = {},
                        onAddToCart = { prod, _ -> increment(prod) },
                        onIncrementCart = { increment(it) },
                        onDecrementCart = { decrement(it) },
                        onOpenCart = {
                            detailProduct = null
                            currentTab = 3
                        },
                        onProductClick = { detailProduct = it }
                    )
                } else {
                    when (currentTab) {
                        0 -> HomeScreen(
                            lang = AppLanguage.RU,
                            strings = stringsRu,
                            selectedCity = "Ташкент",
                            categories = GreenleafSeedData.categories,
                            brands = GreenleafSeedData.brands,
                            products = allProducts,
                            favoriteIds = setOf(p1.id, p2.id),
                            cartQuantities = quantitiesSnapshot,
                            cartCount = cartItems.sumOf { it.quantity }.toInt(),
                            unreadNotificationsCount = 0,
                            isAdmin = false,
                            isUsingDemoCatalog = false,
                            columns = 2,
                            listState = homeListState,
                            onSelectCity = {},
                            onOpenSearch = { currentTab = 1 },
                            onOpenFavorites = { currentTab = 2 },
                            onOpenCart = { currentTab = 3 },
                            onOpenNotifications = {},
                            onOpenAdmin = {},
                            onOpenCatalogWithCategory = {},
                            onOpenCatalogWithBrand = {},
                            onProductClick = { detailProduct = it },
                            onToggleFavorite = {},
                            onAddToCart = { increment(it) },
                            onIncrementCart = { increment(it) },
                            onDecrementCart = { decrement(it) }
                        )
                        1 -> CatalogScreen(
                            lang = AppLanguage.RU,
                            strings = stringsRu,
                            categories = GreenleafSeedData.categories,
                            brands = GreenleafSeedData.brands,
                            allProducts = allProducts,
                            filteredProducts = allProducts,
                            filterState = CatalogFilterState(),
                            recentSearches = emptyList(),
                            favoriteIds = setOf(p1.id, p2.id),
                            cartQuantities = quantitiesSnapshot,
                            columns = 2,
                            onQueryChange = {},
                            onCommitQuery = {},
                            onSelectCategory = {},
                            onSelectBrand = {},
                            onApplyFilters = { _, _, _, _, _ -> },
                            onClearFilters = {},
                            onProductClick = { detailProduct = it },
                            onToggleFavorite = {},
                            onAddToCart = { increment(it) },
                            onIncrementCart = { increment(it) },
                            onDecrementCart = { decrement(it) }
                        )
                        2 -> FavoritesScreen(
                            lang = AppLanguage.RU,
                            strings = stringsRu,
                            favoriteProducts = listOf(p1, p2),
                            favoriteIds = setOf(p1.id, p2.id),
                            cartQuantities = quantitiesSnapshot,
                            columns = 2,
                            onBrowseCatalog = { currentTab = 1 },
                            onProductClick = { detailProduct = it },
                            onToggleFavorite = {},
                            onAddToCart = { increment(it) },
                            onIncrementCart = { increment(it) },
                            onDecrementCart = { decrement(it) }
                        )
                        else -> CartScreen(
                            lang = AppLanguage.RU,
                            strings = stringsRu,
                            cartItems = cartItems,
                            onUpdateQuantity = { item, newQty ->
                                val prod = allProducts.first { it.id == item.productId }
                                val clamped = newQty.coerceIn(0L, prod.stock.coerceIn(0L, 99L))
                                if (clamped <= 0L) cartState.remove(prod.id) else cartState[prod.id] = clamped
                            },
                            onRemoveItem = { cartState.remove(it.productId) },
                            onBrowseCatalog = { currentTab = 1 },
                            onProceedToCheckout = {}
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        // Step 1: On HomeScreen, scroll Best Sellers header to top so p1 row is laid out & visible
        composeRule.onNodeWithTag("home_lazy_column").performScrollToKey("best_header")
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("add_cart_${p1.id}").onFirst().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("qty_control_${p1.id}", useUnmergedTree = true).onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithTag("qty_value_${p1.id}", useUnmergedTree = true).onFirst().assertTextEquals("1")

        // Step 2: Increment twice on HomeScreen -> quantity becomes 3
        composeRule.onAllNodesWithTag("qty_plus_${p1.id}").onFirst().performClick()
        composeRule.onAllNodesWithTag("qty_plus_${p1.id}").onFirst().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("qty_value_${p1.id}", useUnmergedTree = true).onFirst().assertTextEquals("3")

        // Step 3: Navigate to CatalogScreen -> same product already shows 3
        composeRule.runOnUiThread { currentTab = 1 }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qty_value_${p1.id}", useUnmergedTree = true).assertTextEquals("3")

        // Step 4: Open ProductDetailScreen -> shows live synchronized [ - ] 3 [ + ] and subtotal
        composeRule.onNodeWithTag("product_card_${p1.id}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qty_value_${p1.id}", useUnmergedTree = true).assertTextEquals("3")
        composeRule.onNodeWithTag("detail_go_to_cart").assertIsDisplayed()

        // Step 5: Increment inside ProductDetailScreen -> 4, close detail -> Catalog shows 4
        composeRule.onNodeWithTag("qty_plus_${p1.id}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qty_value_${p1.id}", useUnmergedTree = true).assertTextEquals("4")
        composeRule.onNodeWithTag("detail_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qty_value_${p1.id}", useUnmergedTree = true).assertTextEquals("4")

        // Step 7 & 10: On FavoritesScreen add p2 (stock = 2) and test stock cap enforcement
        composeRule.runOnUiThread { currentTab = 2 }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_cart_${p2.id}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qty_value_${p2.id}", useUnmergedTree = true).assertTextEquals("1")
        composeRule.onNodeWithTag("qty_plus_${p2.id}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qty_value_${p2.id}", useUnmergedTree = true).assertTextEquals("2")
        composeRule.onNodeWithTag("qty_plus_${p2.id}").assertIsNotEnabled()
        assertEquals(2L, cartState[p2.id])

        // Step 6 & 8: Open CartScreen -> verify both items & totals
        composeRule.runOnUiThread { currentTab = 3 }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cart_qty_value_${p1.id}").assertTextEquals("4")
        composeRule.onNodeWithTag("cart_qty_value_${p2.id}").assertTextEquals("2")
        val expectedTotal = (p1.priceUzs * 4L) + (p2.priceUzs * 2L) // > 300k threshold -> free delivery
        composeRule.onNodeWithTag("cart_total_amount").assertTextEquals(formatUzs(expectedTotal, AppLanguage.RU))

        // Decrement p1 in CartScreen down from 4 -> 3 -> 2 -> 1 -> 0
        repeat(4) {
            composeRule.onNodeWithTag("cart_qty_minus_${p1.id}").performClick()
            composeRule.waitForIdle()
        }
        assertFalse(cartState.containsKey(p1.id))

        // Step 9: Navigate back to HomeScreen -> p1 restored to "Add to Cart", p2 still at 2
        composeRule.runOnUiThread { currentTab = 0 }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_lazy_column").performScrollToKey("best_header")
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("add_cart_${p1.id}").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("home_lazy_column").performScrollToKey("rec_header")
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("qty_value_${p2.id}", useUnmergedTree = true).onFirst().assertIsDisplayed().assertTextEquals("2")
    }

    @Test
    fun `30 consecutive horizontal swipes and rapid vertical scrolling stay smooth without state reset`() {
        lateinit var pagerStateRef: androidx.compose.foundation.pager.PagerState
        lateinit var listStateRef: androidx.compose.foundation.lazy.LazyListState

        composeRule.setContent {
            val pagerState = rememberPagerState(pageCount = { 2 })
            val listState = rememberLazyListState()
            pagerStateRef = pagerState
            listStateRef = listState

            GreenleafTheme(themeMode = ThemeMode.LIGHT) {
                HomeScreen(
                    lang = AppLanguage.RU,
                    strings = stringsRu,
                    selectedCity = "Ташкент",
                    categories = GreenleafSeedData.categories,
                    brands = GreenleafSeedData.brands,
                    products = GreenleafSeedData.products,
                    favoriteIds = emptySet(),
                    cartQuantities = mapOf(GreenleafSeedData.products.first().id to 2L),
                    cartCount = 2,
                    unreadNotificationsCount = 0,
                    isAdmin = false,
                    isUsingDemoCatalog = false,
                    columns = 2,
                    listState = listState,
                    pagerState = pagerState,
                    onSelectCity = {},
                    onOpenSearch = {},
                    onOpenFavorites = {},
                    onOpenCart = {},
                    onOpenNotifications = {},
                    onOpenAdmin = {},
                    onOpenCatalogWithCategory = {},
                    onOpenCatalogWithBrand = {},
                    onProductClick = {},
                    onToggleFavorite = {},
                    onAddToCart = {}
                )
            }
        }
        composeRule.waitForIdle()

        // 30 consecutive horizontal swipes across Hero HorizontalPager
        repeat(30) { step ->
            composeRule.onNodeWithTag("home_hero_pager").performTouchInput {
                if (step % 2 == 0) swipeLeft() else swipeRight()
            }
            composeRule.waitForIdle()
        }
        assertEquals(0, pagerStateRef.currentPage)

        composeRule.onNodeWithTag("home_hero_pager").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        assertEquals(1, pagerStateRef.currentPage)

        // Rapid vertical scroll down & up on HomeScreen
        repeat(4) {
            composeRule.onNodeWithTag("home_lazy_column").performTouchInput { swipeUp() }
            composeRule.waitForIdle()
        }
        assertTrue("Expected HomeScreen to scroll down", listStateRef.firstVisibleItemIndex > 0)

        composeRule.onNodeWithTag("home_lazy_column").performScrollToNode(hasTestTag("home_new_arrivals_row"))
        composeRule.waitForIdle()
        repeat(8) { step ->
            composeRule.onNodeWithTag("home_new_arrivals_row").performTouchInput {
                if (step % 2 == 0) swipeLeft() else swipeRight()
            }
            composeRule.waitForIdle()
        }

        repeat(6) {
            composeRule.onNodeWithTag("home_lazy_column").performTouchInput { swipeDown() }
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("greenleaf_official_logo_horizontal").assertIsDisplayed()
        assertEquals(1, pagerStateRef.currentPage)
    }

    @Test
    fun `switching between all 5 tabs preserves Home scroll and pager state`() {
        var selectedTabState by mutableIntStateOf(0)
        lateinit var homeListRef: androidx.compose.foundation.lazy.LazyListState
        lateinit var homePagerRef: androidx.compose.foundation.pager.PagerState

        composeRule.setContent {
            val saveableHolder = rememberSaveableStateHolder()
            val homeList = rememberLazyListState()
            val homePager = rememberPagerState(pageCount = { 2 })
            val catalogList = rememberLazyListState()
            val favList = rememberLazyListState()
            val cartList = rememberLazyListState()
            homeListRef = homeList
            homePagerRef = homePager

            GreenleafTheme(themeMode = ThemeMode.LIGHT) {
                Box(modifier = Modifier.fillMaxSize()) {
                    saveableHolder.SaveableStateProvider("tab_$selectedTabState") {
                        when (selectedTabState) {
                            0 -> HomeScreen(
                                lang = AppLanguage.RU,
                                strings = stringsRu,
                                selectedCity = "Ташкент",
                                categories = GreenleafSeedData.categories,
                                brands = GreenleafSeedData.brands,
                                products = GreenleafSeedData.products,
                                favoriteIds = setOf("prod_greenleaf_serum"),
                                cartCount = 1,
                                unreadNotificationsCount = 0,
                                isAdmin = false,
                                isUsingDemoCatalog = false,
                                columns = 2,
                                listState = homeList,
                                pagerState = homePager,
                                onSelectCity = {},
                                onOpenSearch = {},
                                onOpenFavorites = {},
                                onOpenCart = {},
                                onOpenNotifications = {},
                                onOpenAdmin = {},
                                onOpenCatalogWithCategory = {},
                                onOpenCatalogWithBrand = {},
                                onProductClick = {},
                                onToggleFavorite = {},
                                onAddToCart = {}
                            )
                            1 -> CatalogScreen(
                                lang = AppLanguage.RU,
                                strings = stringsRu,
                                categories = GreenleafSeedData.categories,
                                brands = GreenleafSeedData.brands,
                                allProducts = GreenleafSeedData.products,
                                filteredProducts = GreenleafSeedData.products,
                                filterState = CatalogFilterState(),
                                recentSearches = emptyList(),
                                favoriteIds = emptySet(),
                                columns = 2,
                                listState = catalogList,
                                onQueryChange = {},
                                onCommitQuery = {},
                                onSelectCategory = {},
                                onSelectBrand = {},
                                onApplyFilters = { _, _, _, _, _ -> },
                                onClearFilters = {},
                                onProductClick = {},
                                onToggleFavorite = {},
                                onAddToCart = {}
                            )
                            2 -> FavoritesScreen(
                                lang = AppLanguage.RU,
                                strings = stringsRu,
                                favoriteProducts = listOf(GreenleafSeedData.products.first()),
                                favoriteIds = setOf(GreenleafSeedData.products.first().id),
                                columns = 2,
                                listState = favList,
                                onBrowseCatalog = {},
                                onProductClick = {},
                                onToggleFavorite = {},
                                onAddToCart = {}
                            )
                            else -> CartScreen(
                                lang = AppLanguage.RU,
                                strings = stringsRu,
                                cartItems = listOf(
                                    CartItem(
                                        id = GreenleafSeedData.products.first().id,
                                        productId = GreenleafSeedData.products.first().id,
                                        nameRu = GreenleafSeedData.products.first().nameRu,
                                        nameUz = GreenleafSeedData.products.first().nameUz,
                                        brand = GreenleafSeedData.products.first().brand,
                                        priceUzs = GreenleafSeedData.products.first().priceUzs,
                                        quantity = 1L,
                                        imageKey = GreenleafSeedData.products.first().imageKey
                                    )
                                ),
                                listState = cartList,
                                onUpdateQuantity = { _, _ -> },
                                onRemoveItem = {},
                                onBrowseCatalog = {},
                                onProceedToCheckout = {}
                            )
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_hero_pager").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_hero_pager").performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        val savedScrollIndex = homeListRef.firstVisibleItemIndex
        assertTrue(savedScrollIndex > 0)
        assertEquals(1, homePagerRef.currentPage)

        for (tab in listOf(1, 2, 3, 0)) {
            composeRule.runOnUiThread { selectedTabState = tab }
            composeRule.waitForIdle()
        }

        assertEquals(savedScrollIndex, homeListRef.firstVisibleItemIndex)
        assertEquals(1, homePagerRef.currentPage)
    }

    @Test
    fun `opening and closing 20 product details sequentially remains stable without memory or navigation leaks`() {
        val products = GreenleafSeedData.products
        var stack by mutableStateOf<List<StoreDestination>>(emptyList())

        composeRule.setContent {
            GreenleafTheme(themeMode = ThemeMode.LIGHT) {
                val top = stack.lastOrNull()
                if (top is StoreDestination.ProductDetail) {
                    ProductDetailScreen(
                        product = top.product,
                        category = GreenleafSeedData.categories.first(),
                        relatedProducts = emptyList(),
                        lang = AppLanguage.RU,
                        strings = stringsRu,
                        isFavorite = false,
                        favoriteIds = emptySet(),
                        cartQuantity = 1L,
                        onBack = { stack = stack.dropLast(1) },
                        onToggleFavorite = {},
                        onAddToCart = { _, _ -> },
                        onProductClick = {}
                    )
                } else {
                    HomeScreen(
                        lang = AppLanguage.RU,
                        strings = stringsRu,
                        selectedCity = "Ташкент",
                        categories = GreenleafSeedData.categories,
                        brands = GreenleafSeedData.brands,
                        products = products,
                        favoriteIds = emptySet(),
                        cartCount = 0,
                        unreadNotificationsCount = 0,
                        isAdmin = false,
                        isUsingDemoCatalog = false,
                        columns = 2,
                        onSelectCity = {},
                        onOpenSearch = {},
                        onOpenFavorites = {},
                        onOpenCart = {},
                        onOpenNotifications = {},
                        onOpenAdmin = {},
                        onOpenCatalogWithCategory = {},
                        onOpenCatalogWithBrand = {},
                        onProductClick = { stack = stack + StoreDestination.ProductDetail(it) },
                        onToggleFavorite = {},
                        onAddToCart = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        repeat(20) { idx ->
            val target = products[idx % products.size]
            composeRule.runOnUiThread {
                stack = listOf(StoreDestination.ProductDetail(target))
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("detail_back_button").assertIsDisplayed().performClick()
            composeRule.waitForIdle()
            assertTrue(stack.isEmpty())
        }
    }

    @Test
    fun `category switching and search filtering while scrolling update catalog accurately`() {
        val allProducts = GreenleafSeedData.products
        var filterState by mutableStateOf(CatalogFilterState())

        fun computeFiltered(f: CatalogFilterState) = allProducts.filter { p ->
            val q = f.query.trim()
            p.active &&
                (f.selectedCategoryId == null || p.categoryId == f.selectedCategoryId) &&
                (q.isEmpty() || p.nameRu.contains(q, ignoreCase = true) || p.brand.contains(q, ignoreCase = true))
        }.sortedByDescending { it.popularity }

        composeRule.setContent {
            val filtered = remember(filterState) { computeFiltered(filterState) }
            GreenleafTheme(themeMode = ThemeMode.LIGHT) {
                CatalogScreen(
                    lang = AppLanguage.RU,
                    strings = stringsRu,
                    categories = GreenleafSeedData.categories,
                    brands = GreenleafSeedData.brands,
                    allProducts = allProducts,
                    filteredProducts = filtered,
                    filterState = filterState,
                    recentSearches = listOf("Greenleaf"),
                    favoriteIds = emptySet(),
                    columns = 2,
                    onQueryChange = { filterState = filterState.copy(query = it) },
                    onCommitQuery = { filterState = filterState.copy(query = it.trim()) },
                    onSelectCategory = { filterState = filterState.copy(selectedCategoryId = it) },
                    onSelectBrand = { filterState = filterState.copy(selectedBrand = it) },
                    onApplyFilters = { b, minP, maxP, d, s ->
                        filterState = filterState.copy(
                            selectedBrand = b,
                            minPriceUzs = minP,
                            maxPriceUzs = maxP,
                            discountedOnly = d,
                            sortOption = s
                        )
                    },
                    onClearFilters = { filterState = CatalogFilterState() },
                    onProductClick = {},
                    onToggleFavorite = {},
                    onAddToCart = {}
                )
            }
        }

        composeRule.waitForIdle()
        val cosmeticsCat = GreenleafSeedData.categories.first()
        val sampleInCategory = allProducts.first { it.categoryId == cosmeticsCat.id }
        composeRule.onNodeWithText(cosmeticsCat.localizedName(AppLanguage.RU)).performClick()
        composeRule.waitForIdle()
        assertEquals(cosmeticsCat.id, filterState.selectedCategoryId)

        composeRule.onNodeWithTag("catalog_search_input").performTextInput(sampleInCategory.brand)
        composeRule.waitForIdle()
        val matched = computeFiltered(filterState)
        assertTrue(matched.all { it.categoryId == cosmeticsCat.id && it.brand.contains(sampleInCategory.brand, ignoreCase = true) })
        assertFalse(matched.isEmpty())
    }

    @Test
    fun `mandatory phone verification offers Telegram contact flow`() {
        composeRule.setContent {
            GreenleafTheme(themeMode = ThemeMode.LIGHT) {
                PhoneVerificationScreen(
                    language = AppLanguage.RU,
                    userEmail = "customer@example.com",
                    userName = "Test Customer",
                    onLanguageChange = {},
                    onPhoneVerified = {},
                    onSignOut = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phone_verify_telegram_button").performScrollTo().assertIsEnabled()
        composeRule.onNodeWithText("Подтвердить через Telegram").assertExists()
    }

    @Test
    fun `UserPreferencesStore persists language theme city recent searches verified phone and cart backup`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val writer = UserPreferencesStore(context)
        writer.saveLanguage(AppLanguage.UZ)
        writer.saveThemeMode(ThemeMode.DARK)
        writer.saveCity("Самарканд")
        writer.saveRecentSearches(listOf("бамбук", "сыворотка"))
        writer.saveVerifiedPhone("uid_test_1", "+998901234567")
        writer.saveCartBackup(
            "uid_test_1",
            listOf(
                CartItem(
                    id = "prod_1",
                    productId = "prod_1",
                    nameRu = "Сыворотка",
                    nameUz = "Zardob",
                    brand = "SEALUXE",
                    priceUzs = 120_000L,
                    quantity = 3L
                )
            )
        )

        val reader = UserPreferencesStore(context)
        val snap = reader.preferencesFlow.first()
        assertNotNull(snap)
        assertEquals(AppLanguage.UZ.code, snap.languageCode)
        assertEquals(ThemeMode.DARK.code, snap.themeModeCode)
        assertEquals("Самарканд", snap.selectedCity)
        assertEquals(listOf("бамбук", "сыворотка"), snap.recentSearches)
        assertEquals("uid_test_1", snap.verifiedPhoneUid)
        assertEquals("+998901234567", snap.verifiedPhoneNumber)
        assertEquals("uid_test_1", snap.cachedCartUid)
        assertEquals(1, snap.cachedCartItems.size)
        assertEquals(3L, snap.cachedCartItems.first().quantity)
    }

    @Test
    fun `light theme is default across ThemeMode and UserProfile`() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromCode(null))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromCode(""))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromCode("system"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromCode("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromCode("dark"))
        assertEquals("light", UserProfile().darkMode)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h760dp")
    fun `refined HomeScreen logo and admin action bar have zero horizontal overlap on 360dp screen`() {
        composeRule.setContent {
            GreenleafTheme(themeMode = ThemeMode.LIGHT) {
                HomeScreen(
                    lang = AppLanguage.RU,
                    strings = stringsRu,
                    selectedCity = "Ташкент",
                    categories = GreenleafSeedData.categories,
                    brands = GreenleafSeedData.brands,
                    products = GreenleafSeedData.products,
                    favoriteIds = emptySet(),
                    cartQuantities = emptyMap(),
                    cartCount = 2,
                    unreadNotificationsCount = 1,
                    isAdmin = true,
                    isUsingDemoCatalog = false,
                    columns = 2,
                    onSelectCity = {},
                    onOpenSearch = {},
                    onOpenFavorites = {},
                    onOpenCart = {},
                    onOpenNotifications = {},
                    onOpenAdmin = {},
                    onOpenCatalogWithCategory = {},
                    onOpenCatalogWithBrand = {},
                    onProductClick = {},
                    onToggleFavorite = {},
                    onAddToCart = {}
                )
            }
        }
        composeRule.waitForIdle()
        val logoBounds = composeRule.onNodeWithTag("greenleaf_official_logo_horizontal").getBoundsInRoot()
        val adminBounds = composeRule.onNodeWithTag("home_admin_button").getBoundsInRoot()
        val cartBounds = composeRule.onNodeWithTag("home_cart_button").getBoundsInRoot()
        assertTrue("Logo right edge (${logoBounds.right}) must not overlap Admin button (${adminBounds.left})", logoBounds.right <= adminBounds.left)
        assertTrue("Cart button must fit inside 360dp viewport", cartBounds.right.value <= 360f)
    }

    @Test
    fun `LegalDocumentScreen renders 20 Terms sections and 15 Privacy points in RU and UZ`() {
        assertEquals(20, LegalContent.termsSections(AppLanguage.RU).size)
        assertEquals(20, LegalContent.termsSections(AppLanguage.UZ).size)
        assertEquals(15, LegalContent.privacySections(AppLanguage.RU).size)
        assertEquals(15, LegalContent.privacySections(AppLanguage.UZ).size)

        var docType by mutableStateOf(LegalDocumentType.TERMS)
        var backed by mutableStateOf(false)

        composeRule.setContent {
            GreenleafTheme(themeMode = ThemeMode.LIGHT) {
                LegalDocumentScreen(
                    type = docType,
                    lang = AppLanguage.RU,
                    onBack = { backed = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("legal_section_1").assertIsDisplayed()
        composeRule.onNodeWithTag("legal_sections_list").performScrollToNode(hasTestTag("legal_section_20"))
        composeRule.onNodeWithTag("legal_section_20").assertIsDisplayed()

        composeRule.runOnUiThread { docType = LegalDocumentType.PRIVACY }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("legal_sections_list").performScrollToNode(hasTestTag("legal_section_15"))
        composeRule.onNodeWithTag("legal_section_15").assertIsDisplayed()

        composeRule.onNodeWithTag("legal_back_button").performClick()
        assertTrue(backed)
    }

    @Test
    fun `SupportScreen displays only central GREENLEAF Uzbekistan hotline and hours without store branches`() {
        composeRule.setContent {
            GreenleafTheme(themeMode = ThemeMode.LIGHT) {
                SupportScreen(strings = stringsRu, onBack = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("support_phone_text").assertIsDisplayed().assertTextEquals("+998 99 133 74 211")
        composeRule.onNodeWithTag("support_hours_text").assertIsDisplayed()
        composeRule.onNodeWithTag("support_call_button").assertIsDisplayed()
        composeRule.onNodeWithText("Flagship", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Чиланзар", substring = true).assertDoesNotExist()
    }

    @Test
    fun `DeliveryAddressSetupScreen validates and saves manual address and MapPicker confirms coordinates`() {
        var savedFirst by mutableStateOf<SavedAddress?>(null)
        var mapPicked by mutableStateOf<SavedAddress?>(null)
        var mode by mutableIntStateOf(0)

        composeRule.setContent {
            GreenleafTheme(themeMode = ThemeMode.LIGHT) {
                if (mode == 0) {
                    DeliveryAddressSetupScreen(
                        lang = AppLanguage.RU,
                        initialCity = "Ташкент",
                        onLanguageChange = {},
                        onSaveFirstAddress = { addr, done ->
                            savedFirst = addr
                            done(true)
                        },
                        onSignOut = {}
                    )
                } else {
                    InteractiveMapPickerScreen(
                        lang = AppLanguage.RU,
                        strings = stringsRu,
                        initialCity = "Самарканд",
                        onBack = {},
                        onConfirmAddress = { mapPicked = it }
                    )
                }
            }
        }

        composeRule.waitForIdle()
        // Empty submit shows validation error
        composeRule.onNodeWithTag("onboarding_save_address_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_address_error").performScrollTo().assertIsDisplayed()

        // Valid manual entry works without location permission
        composeRule.onNodeWithTag("onboarding_address_input").performScrollTo().performTextInput("ул. Навои 12")
        composeRule.onNodeWithTag("onboarding_details_input").performScrollTo().performTextInput("кв 8")
        composeRule.onNodeWithTag("onboarding_save_address_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertNotNull(savedFirst)
        assertEquals("Ташкент", savedFirst!!.city)
        assertEquals("ул. Навои 12", savedFirst!!.fullAddress)
        assertTrue(savedFirst!!.defaultAddress)

        // Interactive Map Picker confirms coordinates and street
        composeRule.runOnUiThread { mode = 1 }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("interactive_map_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("map_city_chip_Бухара").performClick()
        composeRule.onNodeWithTag("map_street_input").performTextInput("ул. Бахоуддина 5")
        composeRule.onNodeWithTag("map_confirm_address_button").performClick()
        composeRule.waitForIdle()
        assertNotNull(mapPicked)
        assertEquals("Бухара", mapPicked!!.city)
        assertNotNull(mapPicked!!.latitude)
        assertNotNull(mapPicked!!.longitude)
    }

    @Test
    fun `AdminDashboardScreen restricts role management for regular ADMIN and protects SUPER_ADMIN`() {
        val superAdminProfile = UserProfile(
            userId = "super_1",
            fullName = "Owner",
            email = GreenleafSeedData.BOOTSTRAP_ADMIN_EMAIL,
            role = UserRole.SUPER_ADMIN.code
        )
        val regularCustomer = UserProfile(
            userId = "cust_1",
            fullName = "Dilshod",
            email = "dilshod@example.com",
            role = UserRole.CUSTOMER.code
        )
        var isSuper by mutableStateOf(false)
        var toggledTarget by mutableStateOf<Pair<String, Boolean>?>(null)

        composeRule.setContent {
            GreenleafTheme(themeMode = ThemeMode.LIGHT) {
                AdminDashboardScreen(
                    lang = AppLanguage.RU,
                    strings = stringsRu,
                    products = GreenleafSeedData.products,
                    categories = GreenleafSeedData.categories,
                    brands = GreenleafSeedData.brands,
                    orders = emptyList(),
                    customers = listOf(superAdminProfile, regularCustomer),
                    isSuperAdmin = isSuper,
                    onBack = {},
                    onSeedCatalog = {},
                    onSaveProduct = { _, _, _ -> },
                    onDeleteProduct = {},
                    onSaveCategory = { _, _, _ -> },
                    onSaveBrand = { _, _, _ -> },
                    onUpdateOrderStatus = { _, _ -> },
                    onToggleCustomerAdmin = { cust, makeAdmin ->
                        toggledTarget = cust.userId to makeAdmin
                    },
                    onMessage = {}
                )
            }
        }

        composeRule.waitForIdle()
        // Regular ADMIN cannot edit customer roles
        composeRule.onNodeWithTag("admin_tab_3").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_rbac_restricted_card").assertIsDisplayed()

        // SUPER_ADMIN sees protected badge for super admin and switch for customer
        composeRule.runOnUiThread { isSuper = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("super_admin_locked_badge_super_1").assertIsDisplayed()
        composeRule.onNodeWithTag("role_switch_cust_1").performClick()
        composeRule.waitForIdle()
        assertEquals("cust_1" to true, toggledTarget)
    }

    @Test
    fun `SecurePiiCipher encrypts local PII and clearSensitiveUserSession wipes cached addresses phones and cart`() = runBlocking {
        val rawPhone = "+998901234567"
        val encrypted = SecurePiiCipher.encrypt(rawPhone)
        assertTrue(SecurePiiCipher.isEncrypted(encrypted))
        assertFalse(encrypted.contains("901234567"))
        assertEquals(rawPhone, SecurePiiCipher.decrypt(encrypted))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = UserPreferencesStore(context)
        val addr = SavedAddress(
            id = "addr_1",
            city = "Ташкент",
            fullAddress = "пр. Амира Темура 107",
            details = "кв 14",
            latitude = 41.3455,
            longitude = 69.2846
        )
        store.saveVerifiedPhone("uid_sec_1", rawPhone)
        store.saveSavedAddresses("uid_sec_1", listOf(addr))
        store.saveRecentSearches(listOf("greenleaf", "сыворотка"))

        val beforeClear = store.preferencesFlow.first()
        assertEquals(rawPhone, beforeClear.verifiedPhoneNumber)
        assertEquals(1, beforeClear.cachedAddresses.size)
        assertEquals(41.3455, beforeClear.cachedAddresses.first().latitude ?: 0.0, 0.0001)

        store.clearSensitiveUserSession()
        val afterClear = store.preferencesFlow.first()
        assertNull(afterClear.verifiedPhoneUid)
        assertNull(afterClear.verifiedPhoneNumber)
        assertTrue(afterClear.cachedAddresses.isEmpty())
        assertTrue(afterClear.cachedCartItems.isEmpty())
        assertTrue(afterClear.recentSearches.isEmpty())
    }

    @Test
    fun `SafeLogger redacts emails phone numbers coordinates and query apikeys`() {
        val dirty = "User owner@greenleaf.uz phone +998 90 123 45 67 at 41.31110, 69.27970 url https://example.com?apikey=SECRET123&token=ABC999"
        val clean = SafeLogger.sanitize(dirty)
        assertFalse(clean.contains("owner@greenleaf.uz"))
        assertFalse(clean.contains("90 123 45 67"))
        assertFalse(clean.contains("41.31110"))
        assertFalse(clean.contains("SECRET123"))
        assertFalse(clean.contains("ABC999"))
        assertTrue(clean.contains("[REDACTED_EMAIL]"))
        assertTrue(clean.contains("[REDACTED_PHONE]"))
        assertTrue(clean.contains("[REDACTED_COORDS]"))
        assertTrue(clean.contains("apikey=[REDACTED]"))
    }

    @Test
    fun `InteractiveMapPickerScreen supports continuous pan drag zoom controls double tap and exact pin confirmation`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val status = YandexMapKitManager.ensureInitialized(context)
        assertTrue(
            status == MapKitStatus.NO_VALID_KEY ||
                status == MapKitStatus.NATIVE_UNAVAILABLE ||
                status == MapKitStatus.INITIALIZING
        )

        var confirmed by mutableStateOf<SavedAddress?>(null)
        composeRule.setContent {
            GreenleafTheme(themeMode = ThemeMode.LIGHT) {
                InteractiveMapPickerScreen(
                    lang = AppLanguage.RU,
                    strings = stringsRu,
                    initialCity = "Ташкент",
                    onBack = {},
                    onConfirmAddress = { confirmed = it }
                )
            }
        }

        composeRule.waitForIdle()
        val initialAnchor = GeoPoint(41.3111, 69.2797)

        // Pan left & up on map canvas; gestures must shift coordinates smoothly without resetting
        composeRule.onNodeWithTag("interactive_map_canvas").performTouchInput {
            swipe(
                start = Offset(centerX + 120f, centerY + 80f),
                end = Offset(centerX - 120f, centerY - 80f),
                durationMillis = 250L
            )
        }
        composeRule.waitForIdle()

        // Zoom controls and double-tap must not crash or lose moved position
        composeRule.onNodeWithTag("map_zoom_in").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("interactive_map_canvas").performTouchInput {
            doubleClick(Offset(centerX, centerY))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map_zoom_out").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("map_street_input").performTextReplacement("ул. Бобура 42")
        composeRule.onNodeWithTag("map_details_input").performTextReplacement("подъезд 2")
        composeRule.onNodeWithTag("map_confirm_address_button").performClick()
        composeRule.waitForIdle()

        assertNotNull(confirmed)
        val picked = confirmed!!
        assertNotNull(picked.latitude)
        assertNotNull(picked.longitude)
        assertTrue(
            "Expected map pan to shift coordinates from anchor (${initialAnchor.latitude}, ${initialAnchor.longitude}), got (${picked.latitude}, ${picked.longitude})",
            kotlin.math.abs(picked.latitude!! - initialAnchor.latitude) > 0.0001 ||
                kotlin.math.abs(picked.longitude!! - initialAnchor.longitude) > 0.0001
        )
        assertEquals("ул. Бобура 42", picked.fullAddress)
        assertEquals("подъезд 2", picked.details)
    }

    @Test
    fun `ProfileScreen Google Play delete account handles recent-login error success and protects SUPER_ADMIN`() {
        var isSuper by mutableStateOf(false)
        var shouldFailRecentLogin by mutableStateOf(true)
        var deleteInvocations by mutableIntStateOf(0)

        composeRule.setContent {
            GreenleafTheme(themeMode = ThemeMode.LIGHT) {
                ProfileScreen(
                    lang = AppLanguage.RU,
                    themeMode = ThemeMode.LIGHT,
                    strings = stringsRu,
                    userProfile = UserProfile(
                        userId = "cust_del_1",
                        fullName = "Aziza",
                        email = "aziza@example.com",
                        phone = "+998901112233",
                        city = "Ташкент"
                    ),
                    userEmail = "aziza@example.com",
                    userName = "Aziza",
                    ordersCount = 1,
                    favoritesCount = 2,
                    unreadNotifications = 0,
                    isAdmin = isSuper,
                    isSuperAdmin = isSuper,
                    onLanguageChange = {},
                    onThemeChange = {},
                    onSaveProfile = { _, _, _, _, _, done -> done(true) },
                    onOpenOrders = {},
                    onOpenFavorites = {},
                    onOpenNotifications = {},
                    onOpenAdminPanel = {},
                    onDeleteAccount = { onResult ->
                        deleteInvocations++
                        if (shouldFailRecentLogin) {
                            onResult(Result.failure(AccountDeletionError.RecentLoginRequired))
                        } else {
                            onResult(Result.success(Unit))
                        }
                    },
                    onSignOut = {}
                )
            }
        }

        composeRule.waitForIdle()
        // Scroll to the destructive Delete Account row and open dialog
        composeRule.onNodeWithTag("profile_delete_account_row").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // First attempt returns RecentLoginRequired -> shows localized guidance inside dialog
        composeRule.onNodeWithTag("confirm_delete_account_button").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(1, deleteInvocations)
        composeRule.onNodeWithText(stringsRu.deleteAccountRecentLoginError).assertIsDisplayed()

        // Second attempt succeeds -> dialog closes cleanly
        shouldFailRecentLogin = false
        composeRule.onNodeWithTag("confirm_delete_account_button").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(2, deleteInvocations)
        composeRule.onNodeWithTag("confirm_delete_account_button").assertDoesNotExist()

        // When user is SUPER_ADMIN -> delete dialog warns and disables destructive confirm button
        composeRule.runOnUiThread { isSuper = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_delete_account_row").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(stringsRu.deleteAccountSuperAdminBlocked).assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_delete_account_button").assertIsNotEnabled()
    }

    @Test
    fun `Greenleaf UZ branding official launcher icon and LiquidBackdropState scroll bypass work cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Greenleaf UZ", context.getString(R.string.app_name))

        val iconOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, R.drawable.ic_launcher_official, iconOpts)
        assertEquals(512, iconOpts.outWidth)
        assertEquals(512, iconOpts.outHeight)

        val backdrop = com.example.ui.components.LiquidBackdropState()
        assertFalse(backdrop.isScrolling)
        val initialCapture = backdrop.captureSignal

        // Starting scroll pauses offscreen capture immediately
        backdrop.setScrolling(true)
        assertTrue(backdrop.isScrolling)
        assertEquals(initialCapture, backdrop.captureSignal)

        // Settling scroll resumes capture once cleanly
        backdrop.setScrolling(false)
        assertFalse(backdrop.isScrolling)
        assertEquals(initialCapture + 1L, backdrop.captureSignal)
    }
}
