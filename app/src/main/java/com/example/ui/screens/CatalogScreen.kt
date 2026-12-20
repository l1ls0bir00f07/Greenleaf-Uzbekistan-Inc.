package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.BrandItem
import com.example.data.CategoryItem
import com.example.data.ProductItem
import com.example.data.SortOption
import com.example.ui.components.LiquidBackdropState
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.components.ObserveScrollForBackdrop
import com.example.ui.components.ProductVisual
import com.example.ui.components.liquidBackdropSource
import com.example.ui.components.rememberLiquidBackdropState
import com.example.ui.i18n.AppStrings
import com.example.util.formatUzs
import com.example.viewmodel.CatalogFilterState
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    onDecrementCart: (ProductItem) -> Unit = {}
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    var searchFocused by remember { mutableStateOf(false) }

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

    val hasActiveStrip = filterState.selectedBrand != null || activeFilterCount > 0
    val topHeaderPadding = if (hasActiveStrip) 200.dp else 142.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Results Grid or Empty State (captured by catalogBackdrop for live blur behind Search & Filter)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquidBackdropSource(catalogBackdrop)
        ) {
            if (filteredProducts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topHeaderPadding, start = 32.dp, end = 32.dp, bottom = 96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = strings.noProductsTitle,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = strings.noProductsSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onClearFilters,
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(strings.clearFilters)
                        }
                    }
                }
            } else {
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
                            onProductClick = onProductClick,
                            onToggleFavorite = onToggleFavorite,
                            onAddToCart = onAddToCart,
                            onIncrementCart = onIncrementCart,
                            onDecrementCart = onDecrementCart
                        )
                    }
                }
            }
        }

        // Floating Liquid Glass Search, Filter & Category Controls
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    alpha = 0.76f,
                    blurRadius = 14.dp,
                    backdropState = catalogBackdrop,
                    elevation = 5.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    TextField(
                        value = filterState.query,
                        onValueChange = onQueryChange,
                        placeholder = { Text(strings.searchPlaceholder) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (filterState.query.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        onQueryChange("")
                                        searchFocused = false
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.clearFilters
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { searchFocused = it.isFocused }
                            .testTag("catalog_search_input")
                    )
                }

                LiquidGlassSurface(
                    onClick = { showFilterSheet = true },
                    shape = RoundedCornerShape(18.dp),
                    alpha = if (activeFilterCount > 0) 0.86f else 0.76f,
                    blurRadius = 14.dp,
                    backdropState = catalogBackdrop,
                    elevation = 5.dp,
                    modifier = Modifier
                        .heightIn(min = 56.dp)
                        .testTag("catalog_filter_button")
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                if (activeFilterCount > 0) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else Color.Transparent
                            )
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BadgedBox(
                            badge = {
                                if (activeFilterCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) { Text(activeFilterCount.toString()) }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = strings.filters,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Search Suggestions Panel when focused
            if (searchFocused && (instantSuggestions.isNotEmpty() || recentSearches.isNotEmpty() || filterState.query.isBlank())) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    alpha = 0.86f,
                    blurRadius = 14.dp,
                    backdropState = catalogBackdrop,
                    elevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        if (instantSuggestions.isNotEmpty()) {
                            instantSuggestions.forEach { prod ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onCommitQuery(prod.localizedName(lang))
                                            searchFocused = false
                                            onProductClick(prod)
                                        }
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ProductVisual(
                                        imageKey = prod.imageKey,
                                        imageUrl = prod.imageUrl,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = prod.localizedName(lang),
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${prod.brand} • ${formatUzs(prod.priceUzs, lang)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        } else {
                            if (recentSearches.isNotEmpty()) {
                                Text(
                                    text = strings.recentSearches,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    recentSearches.forEach { term ->
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                onCommitQuery(term)
                                                searchFocused = false
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.History,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text(term) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            Text(
                                text = strings.popularSearches,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                strings.popularSearchTerms.forEach { term ->
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            onCommitQuery(term)
                                            searchFocused = false
                                        },
                                        label = { Text(term) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Category Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "cat_all", contentType = "category_chip") {
                    FilterChip(
                        selected = filterState.selectedCategoryId == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text(strings.allCategories) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                items(
                    items = categories,
                    key = { it.id },
                    contentType = { "category_chip" }
                ) { cat ->
                    FilterChip(
                        selected = filterState.selectedCategoryId == cat.id,
                        onClick = {
                            onSelectCategory(
                                if (filterState.selectedCategoryId == cat.id) null else cat.id
                            )
                        },
                        label = { Text(cat.localizedName(lang)) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            // Active Brand or Filter reset strip
            if (hasActiveStrip) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(14.dp),
                    alpha = 0.76f,
                    blurRadius = 14.dp,
                    backdropState = catalogBackdrop,
                    elevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = listOfNotNull(
                                filterState.selectedBrand,
                                if (filterState.discountedOnly) strings.discountedOnly else null
                            ).joinToString(" • ").ifBlank { strings.filters },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = onClearFilters,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(strings.clearFilters)
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        var tempBrand by remember(filterState) { mutableStateOf(filterState.selectedBrand) }
        var tempMinPrice by remember(filterState) { mutableStateOf(filterState.minPriceUzs.toFloat()) }
        var tempMaxPrice by remember(filterState) { mutableStateOf(filterState.maxPriceUzs.toFloat()) }
        var tempDiscount by remember(filterState) { mutableStateOf(filterState.discountedOnly) }
        var tempSort by remember(filterState) { mutableStateOf(filterState.sortOption) }

        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.filters, style = MaterialTheme.typography.headlineMedium)
                    TextButton(
                        onClick = {
                            onClearFilters()
                            showFilterSheet = false
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(strings.clearFilters)
                    }
                }

                // Sort Options
                Text(strings.sortBy, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Column {
                    val options = listOf(
                        SortOption.POPULAR to strings.sortPopular,
                        SortOption.NEWEST to strings.sortNewest,
                        SortOption.PRICE_ASC to strings.sortPriceAsc,
                        SortOption.PRICE_DESC to strings.sortPriceDesc
                    )
                    options.forEach { (opt, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { tempSort = opt },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = tempSort == opt, onClick = { tempSort = opt })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }

                HorizontalDivider()

                // Brand Filter
                Text(strings.brandFilter, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = tempBrand == null,
                        onClick = { tempBrand = null },
                        label = { Text(strings.allCategories) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    brands.forEach { b ->
                        FilterChip(
                            selected = tempBrand == b.name,
                            onClick = { tempBrand = if (tempBrand == b.name) null else b.name },
                            label = { Text(b.name) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                HorizontalDivider()

                // Price Range
                Text(
                    text = "${strings.priceRange}: ${formatUzs(tempMinPrice.roundToLong(), lang)} – ${formatUzs(tempMaxPrice.roundToLong(), lang)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                RangeSlider(
                    value = tempMinPrice..tempMaxPrice,
                    onValueChange = { range ->
                        tempMinPrice = range.start
                        tempMaxPrice = range.endInclusive
                    },
                    valueRange = 0f..500_000f,
                    steps = 9
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { tempDiscount = !tempDiscount },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.discountedOnly, style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = tempDiscount, onCheckedChange = { tempDiscount = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { showFilterSheet = false },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(strings.cancel)
                    }
                    Button(
                        onClick = {
                            onApplyFilters(
                                tempBrand,
                                tempMinPrice.roundToLong(),
                                tempMaxPrice.roundToLong(),
                                tempDiscount,
                                tempSort
                            )
                            showFilterSheet = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(strings.applyFilters)
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
