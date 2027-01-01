package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.BrandItem
import com.example.data.CategoryItem
import com.example.data.FeaturedTag
import com.example.data.HomeBannerItem
import com.example.data.HomeBannerKind
import com.example.data.HomeBannerTargetType
import com.example.data.ProductItem
import com.example.data.ProductRatingStats
import com.example.ui.components.CatalogOfflineState
import com.example.ui.components.LiquidBackdropState
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.components.ObservePagerForBackdrop
import com.example.ui.components.ObserveScrollForBackdrop
import com.example.ui.components.ProductCardActions
import com.example.ui.components.TavenCardSkeleton
import com.example.ui.components.TavenPullToRefreshIndicator
import com.example.ui.components.liquidBackdropSource
import com.example.ui.components.rememberLiquidBackdropState
import com.example.ui.i18n.AppStrings

@Immutable
data class ProductGridRowUi(
    val key: String,
    val items: List<ProductItem>
)

fun List<ProductItem>.toProductGridRows(prefix: String, columns: Int): List<ProductGridRowUi> =
    chunked(columns).map { chunk ->
        ProductGridRowUi(
            key = prefix + chunk.joinToString("_") { it.id },
            items = chunk
        )
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    lang: AppLanguage,
    strings: AppStrings,
    selectedCity: String,
    categories: List<CategoryItem>,
    brands: List<BrandItem>,
    products: List<ProductItem>,
    homeBanners: List<HomeBannerItem> = emptyList(),
    favoriteIds: Set<String>,
    cartQuantities: Map<String, Long> = emptyMap(),
    ratingStatsByProduct: Map<String, ProductRatingStats> = emptyMap(),
    cartCount: Int,
    unreadNotificationsCount: Int,
    isAdmin: Boolean,
    isUsingDemoCatalog: Boolean,
    columns: Int,
    listState: LazyListState = rememberLazyListState(),
    pagerState: PagerState = rememberPagerState(pageCount = { 1 }),
    backdropState: LiquidBackdropState? = LocalLiquidBackdrop.current,
    onSelectCity: (String) -> Unit,
    onOpenSavedAddresses: (() -> Unit)? = null,
    onOpenSearch: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenCatalogWithCategory: (String?) -> Unit,
    onOpenCatalogWithBrand: (String) -> Unit,
    onBannerAction: ((HomeBannerItem) -> Unit)? = null,
    onProductClick: (ProductItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToCart: (ProductItem) -> Unit,
    onIncrementCart: (ProductItem) -> Unit = onAddToCart,
    onDecrementCart: (ProductItem) -> Unit = {},
    cardActions: ProductCardActions? = null,
    isLoadingMore: Boolean = false,
    hasMore: Boolean = false,
    onLoadMore: () -> Unit = {},
    isCatalogLoading: Boolean = false,
    isCatalogOffline: Boolean = false,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {}
) {
    var showCityPicker by remember { mutableStateOf(false) }

    val actions = cardActions ?: remember(
        onProductClick, onToggleFavorite, onAddToCart, onIncrementCart, onDecrementCart
    ) {
        ProductCardActions(
            onProductClick = onProductClick,
            onToggleFavorite = onToggleFavorite,
            onAddToCart = onAddToCart,
            onIncrementCart = onIncrementCart,
            onDecrementCart = onDecrementCart
        )
    }

    val bestSellers = remember(products) {
        products.filter { it.featuredTag == FeaturedTag.BESTSELLER.code }.ifEmpty { products.take(4) }
    }
    val newArrivals = remember(products) {
        products.filter { it.featuredTag == FeaturedTag.NEW.code }.ifEmpty { products.drop(2).take(4) }
    }
    val specialOffers = remember(products) {
        products.filter { it.hasDiscount || it.featuredTag == FeaturedTag.SPECIAL.code }
    }
    val recommended = remember(products) {
        products.filter { it.featuredTag == FeaturedTag.RECOMMENDED.code }.ifEmpty { products.take(4) }
    }

    val bestRows = remember(bestSellers, columns) { bestSellers.toProductGridRows("best_", columns) }
    val offerRows = remember(specialOffers, columns) { specialOffers.take(4).toProductGridRows("offer_", columns) }
    val recRows = remember(recommended, columns) { recommended.take(4).toProductGridRows("rec_", columns) }

    val heroBanners = remember(homeBanners) {
        homeBanners
            .filter { it.active && it.kindEnum == HomeBannerKind.HERO }
            .sortedBy { it.sortOrder }
    }
    val activeAnnouncements = remember(homeBanners) {
        homeBanners
            .filter { it.active && it.kindEnum == HomeBannerKind.ANNOUNCEMENT }
            .sortedBy { it.sortOrder }
    }

    val safeHeroCount = heroBanners.size.coerceAtLeast(1)
    val fallbackPagerState = rememberPagerState(pageCount = { safeHeroCount })
    val effectivePagerState = if (pagerState.pageCount == safeHeroCount) pagerState else fallbackPagerState

    val handleBannerAction: (HomeBannerItem) -> Unit = remember(
        onBannerAction, onOpenCatalogWithCategory, onOpenCatalogWithBrand, onProductClick, products
    ) {
        { banner ->
            if (onBannerAction != null) {
                onBannerAction(banner)
            } else {
                when (banner.targetTypeEnum) {
                    HomeBannerTargetType.CATEGORY -> onOpenCatalogWithCategory(banner.targetValue.ifBlank { null })
                    HomeBannerTargetType.BRAND -> if (banner.targetValue.isNotBlank()) {
                        onOpenCatalogWithBrand(banner.targetValue)
                    } else {
                        onOpenCatalogWithCategory(null)
                    }
                    HomeBannerTargetType.PRODUCT -> {
                        val prod = products.firstOrNull { it.id == banner.targetValue }
                        if (prod != null) onProductClick(prod) else onOpenCatalogWithCategory(null)
                    }
                    HomeBannerTargetType.URL -> Unit
                    HomeBannerTargetType.NONE -> Unit
                    HomeBannerTargetType.CATALOG -> onOpenCatalogWithCategory(null)
                }
            }
        }
    }

    val activeBackdrop = backdropState ?: rememberLiquidBackdropState()
    ObserveScrollForBackdrop(listState, activeBackdrop)
    ObservePagerForBackdrop(effectivePagerState, activeBackdrop)

    val shouldLoadMore by remember(listState, hasMore, isLoadingMore) {
        derivedStateOf {
            if (!hasMore || isLoadingMore) return@derivedStateOf false
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 3
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) onLoadMore()
    }

    val openAllCatalog = remember(onOpenCatalogWithCategory) { { onOpenCatalogWithCategory(null) } }

    val pullRefreshState = rememberPullToRefreshState()
    PullToRefreshBox(
        state = pullRefreshState,
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        indicator = {
            TavenPullToRefreshIndicator(
                state = pullRefreshState,
                isRefreshing = isRefreshing,
                topOffset = 112.dp,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        },
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .liquidBackdropSource(activeBackdrop)
                .navigationBarsPadding()
                .testTag("home_lazy_column"),
            contentPadding = PaddingValues(top = 172.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            if (heroBanners.isNotEmpty()) {
                item(key = "home_hero", contentType = "hero_pager") {
                    HomeHeroCarousel(
                        heroBanners = heroBanners,
                        pagerState = effectivePagerState,
                        lang = lang,
                        strings = strings,
                        onBannerAction = handleBannerAction
                    )
                }
            }

            if (activeAnnouncements.isNotEmpty()) {
                items(
                    items = activeAnnouncements,
                    key = { "home_ann_${it.id}" },
                    contentType = { "home_announcement" }
                ) { ann ->
                    HomeAnnouncementCard(
                        announcement = ann,
                        lang = lang,
                        onAction = handleBannerAction
                    )
                }
            }

            if (isUsingDemoCatalog) {
                item(key = "home_demo_banner", contentType = "demo_banner") {
                    HomeDemoNoticeBanner(notice = strings.demoBannerNotice)
                }
            }

            item(key = "home_categories", contentType = "categories_strip") {
                HomeCategoriesStrip(
                    categories = categories,
                    lang = lang,
                    strings = strings,
                    onOpenCategory = onOpenCatalogWithCategory
                )
            }

            item(key = "home_brands", contentType = "brands_strip") {
                HomeBrandsStrip(
                    brands = brands,
                    lang = lang,
                    strings = strings,
                    onOpenAll = openAllCatalog,
                    onOpenBrand = onOpenCatalogWithBrand
                )
            }

            item(key = "best_header", contentType = "section_header") {
                SectionHeader(title = strings.bestSellers, actionText = strings.seeAll, onAction = openAllCatalog)
            }
            if (products.isEmpty()) {
                item(key = "home_empty_or_offline", contentType = "empty_or_offline") {
                    when {
                        isCatalogOffline -> CatalogOfflineState(
                            title = strings.offlineCatalogTitle,
                            subtitle = strings.offlineCatalogSubtitle,
                            retryLabel = strings.retryBtn,
                            onRetry = onRefresh
                        )
                        isCatalogLoading -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            repeat(columns.coerceAtLeast(2)) {
                                TavenCardSkeleton(modifier = Modifier.weight(1f))
                            }
                        }
                        else -> CatalogOfflineState(
                            title = strings.emptyCatalogTitle,
                            subtitle = strings.offlineCatalogSubtitle,
                            retryLabel = strings.retryBtn,
                            onRetry = onRefresh
                        )
                    }
                }
            } else {
                items(
                    items = bestRows,
                    key = { it.key },
                    contentType = { "product_grid_row" }
                ) { row ->
                    ProductGridRow(
                        rowItems = row.items,
                        columns = columns,
                        lang = lang,
                        strings = strings,
                        favoriteIds = favoriteIds,
                        cartQuantities = cartQuantities,
                        ratingStatsByProduct = ratingStatsByProduct,
                        actions = actions
                    )
                }
            }

            if (specialOffers.isNotEmpty()) {
                item(key = "offers_header", contentType = "section_header") {
                    SectionHeader(title = strings.specialOffers, actionText = strings.seeAll, onAction = openAllCatalog)
                }
                items(
                    items = offerRows,
                    key = { it.key },
                    contentType = { "product_grid_row" }
                ) { row ->
                    ProductGridRow(
                        rowItems = row.items,
                        columns = columns,
                        lang = lang,
                        strings = strings,
                        favoriteIds = favoriteIds,
                        cartQuantities = cartQuantities,
                        ratingStatsByProduct = ratingStatsByProduct,
                        actions = actions
                    )
                }
            }

            item(key = "home_new_arrivals", contentType = "new_arrivals_strip") {
                HomeNewArrivalsStrip(
                    newArrivals = newArrivals,
                    lang = lang,
                    strings = strings,
                    favoriteIds = favoriteIds,
                    cartQuantities = cartQuantities,
                    ratingStatsByProduct = ratingStatsByProduct,
                    actions = actions,
                    onSeeAll = openAllCatalog
                )
            }

            item(key = "rec_header", contentType = "section_header") {
                SectionHeader(title = strings.recommended, actionText = strings.seeAll, onAction = openAllCatalog)
            }
            items(
                items = recRows,
                key = { it.key },
                contentType = { "product_grid_row" }
            ) { row ->
                ProductGridRow(
                    rowItems = row.items,
                    columns = columns,
                    lang = lang,
                    strings = strings,
                    favoriteIds = favoriteIds,
                    cartQuantities = cartQuantities,
                    ratingStatsByProduct = ratingStatsByProduct,
                    actions = actions
                )
            }

            if (isLoadingMore) {
                item(key = "home_load_more", contentType = "load_more_footer") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                            .testTag("home_pagination_loader"),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }

        HomeTopBar(
            strings = strings,
            selectedCity = selectedCity,
            cartCount = cartCount,
            unreadNotificationsCount = unreadNotificationsCount,
            isAdmin = isAdmin,
            backdropState = activeBackdrop,
            onCityClick = { showCityPicker = true },
            onOpenSearch = onOpenSearch,
            onOpenFavorites = onOpenFavorites,
            onOpenCart = onOpenCart,
            onOpenNotifications = onOpenNotifications,
            onOpenAdmin = onOpenAdmin,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    if (showCityPicker) {
        HomeCityPickerSheet(
            strings = strings,
            selectedCity = selectedCity,
            onDismiss = { showCityPicker = false },
            onSelectCity = onSelectCity,
            onOpenSavedAddresses = onOpenSavedAddresses
        )
    }
}
