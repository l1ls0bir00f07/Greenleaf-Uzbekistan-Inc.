package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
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
import com.example.data.ProductItem
import com.example.data.ProductRatingStats
import com.example.data.SortOption
import com.example.ui.components.CatalogOfflineState
import com.example.ui.components.LiquidBackdropState
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.components.ObserveScrollForBackdrop
import com.example.ui.components.ProductCardActions
import com.example.ui.components.TavenPullToRefreshIndicator
import com.example.ui.components.liquidBackdropSource
import com.example.ui.components.rememberLiquidBackdropState
import com.example.ui.i18n.AppStrings
import com.example.viewmodel.CatalogFilterState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    lang: AppLanguage,
    strings: AppStrings,
    categories: List<CategoryItem>,
    brands: List<BrandItem>,
    allProducts: List<ProductItem>,
    filteredProducts: List<ProductItem>,
    filterState: CatalogFilterState,
    recentSearches: List<String>,
    favoriteIds: Set<String>,
    cartQuantities: Map<String, Long> = emptyMap(),
    ratingStatsByProduct: Map<String, ProductRatingStats> = emptyMap(),
    columns: Int,
    listState: LazyListState = rememberLazyListState(),
    backdropState: LiquidBackdropState? = LocalLiquidBackdrop.current,
    onQueryChange: (String) -> Unit,
    onCommitQuery: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSelectBrand: (String?) -> Unit,
    onApplyFilters: (String?, Long, Long, Boolean, SortOption) -> Unit,
    onClearFilters: () -> Unit,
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
    var showFilterSheet by remember { mutableStateOf(false) }
    var searchFocused by remember { mutableStateOf(false) }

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

    val activeFilterCount = remember(filterState) {
        var count = 0
        if (filterState.selectedBrand != null) count++
        if (filterState.discountedOnly) count++
        if (filterState.minPriceUzs > 0L || filterState.maxPriceUzs < 500_000L) count++
        if (filterState.sortOption != SortOption.POPULAR) count++
        count
    }

    val instantSuggestions = remember(filterState.query, allProducts) {
        val q = filterState.query.trim()
        if (q.isEmpty()) emptyList()
        else allProducts.filter {
            it.active && (
                it.nameRu.contains(q, ignoreCase = true) ||
                    it.nameUz.contains(q, ignoreCase = true) ||
                    it.brand.contains(q, ignoreCase = true)
                )
        }.take(5)
    }

    val catalogBackdrop = backdropState ?: rememberLiquidBackdropState()
    ObserveScrollForBackdrop(listState, catalogBackdrop)

    val shouldLoadMore by remember(listState, hasMore, isLoadingMore) {
        derivedStateOf {
            if (!hasMore || isLoadingMore) return@derivedStateOf false
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 2
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) onLoadMore()
    }

    val hasActiveStrip = filterState.selectedBrand != null || activeFilterCount > 0
    val topHeaderPadding = if (hasActiveStrip) 200.dp else 142.dp

    val pullRefreshState = rememberPullToRefreshState()
    PullToRefreshBox(
        state = pullRefreshState,
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        indicator = {
            TavenPullToRefreshIndicator(
                state = pullRefreshState,
                isRefreshing = isRefreshing,
                topOffset = 92.dp,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        },
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquidBackdropSource(catalogBackdrop)
        ) {
            when {
                allProducts.isEmpty() && isCatalogOffline -> CatalogOfflineState(
                    title = strings.offlineCatalogTitle,
                    subtitle = strings.offlineCatalogSubtitle,
                    retryLabel = strings.retryBtn,
                    onRetry = onRefresh,
                    modifier = Modifier.padding(top = topHeaderPadding)
                )
                allProducts.isEmpty() && isCatalogLoading -> CatalogSkeletonGrid(columns = columns, topPadding = topHeaderPadding)
                allProducts.isEmpty() -> CatalogOfflineState(
                    title = strings.emptyCatalogTitle,
                    subtitle = strings.offlineCatalogSubtitle,
                    retryLabel = strings.retryBtn,
                    onRetry = onRefresh,
                    modifier = Modifier.padding(top = topHeaderPadding)
                )
                filteredProducts.isEmpty() -> CatalogEmptyState(
                    strings = strings,
                    topPadding = topHeaderPadding,
                    onClearFilters = onClearFilters
                )
                else -> {
                    val rows = remember(filteredProducts, columns) {
                        filteredProducts.toProductGridRows("cat_row_", columns)
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding(),
                        contentPadding = PaddingValues(top = topHeaderPadding, bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = rows,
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
                            item(key = "catalog_load_more", contentType = "load_more_footer") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp)
                                        .testTag("catalog_pagination_loader"),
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
                }
            }
        }

        CatalogFloatingHeader(
            lang = lang,
            strings = strings,
            categories = categories,
            filterState = filterState,
            recentSearches = recentSearches,
            instantSuggestions = instantSuggestions,
            searchFocused = searchFocused,
            activeFilterCount = activeFilterCount,
            hasActiveStrip = hasActiveStrip,
            backdropState = catalogBackdrop,
            onQueryChange = onQueryChange,
            onCommitQuery = onCommitQuery,
            onFocusChanged = { searchFocused = it },
            onOpenFilters = { showFilterSheet = true },
            onSelectCategory = onSelectCategory,
            onClearFilters = onClearFilters,
            onProductClick = onProductClick,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    if (showFilterSheet) {
        CatalogFilterSheet(
            lang = lang,
            strings = strings,
            brands = brands,
            filterState = filterState,
            onDismiss = { showFilterSheet = false },
            onClearFilters = onClearFilters,
            onApplyFilters = onApplyFilters
        )
    }
}
