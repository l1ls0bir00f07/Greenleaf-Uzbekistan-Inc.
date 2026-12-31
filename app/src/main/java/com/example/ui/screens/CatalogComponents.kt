package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.BrandItem
import com.example.data.CategoryItem
import com.example.data.ProductItem
import com.example.data.SortOption
import com.example.ui.components.LiquidBackdropState
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ProductVisual
import com.example.ui.components.TavenCardSkeleton
import com.example.ui.components.TavenGlowingSearchBar
import com.example.ui.components.TavenSwitch
import com.example.ui.i18n.AppStrings
import com.example.util.formatUzs
import com.example.viewmodel.CatalogFilterState
import kotlin.math.roundToLong

private val SuggestionsShape = RoundedCornerShape(20.dp)
private val SuggestionItemShape = RoundedCornerShape(12.dp)
private val SuggestionThumbShape = RoundedCornerShape(8.dp)
private val ActiveStripShape = RoundedCornerShape(14.dp)
private val FilterButtonShape = RoundedCornerShape(14.dp)

@Composable
fun CatalogSkeletonGrid(
    columns: Int,
    topPadding: Dp
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(top = topPadding, bottom = 112.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(3, key = { "skeleton_row_$it" }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                repeat(columns.coerceAtLeast(2)) {
                    TavenCardSkeleton(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun CatalogEmptyState(
    strings: AppStrings,
    topPadding: Dp,
    onClearFilters: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topPadding, start = 32.dp, end = 32.dp, bottom = 96.dp),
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
                shape = FilterButtonShape
            ) {
                Text(strings.clearFilters)
            }
        }
    }
}

@Composable
fun CatalogFloatingHeader(
    lang: AppLanguage,
    strings: AppStrings,
    categories: List<CategoryItem>,
    filterState: CatalogFilterState,
    recentSearches: List<String>,
    instantSuggestions: List<ProductItem>,
    searchFocused: Boolean,
    activeFilterCount: Int,
    hasActiveStrip: Boolean,
    backdropState: LiquidBackdropState,
    onQueryChange: (String) -> Unit,
    onCommitQuery: (String) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onOpenFilters: () -> Unit,
    onSelectCategory: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onProductClick: (ProductItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = MaterialTheme.colorScheme.background
    val headerFadeBrush = remember(bgColor) {
        Brush.verticalGradient(
            colors = listOf(
                bgColor.copy(alpha = 0.94f),
                bgColor.copy(alpha = 0.68f),
                Color.Transparent
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(headerFadeBrush)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TavenGlowingSearchBar(
            value = filterState.query,
            onValueChange = onQueryChange,
            placeholder = strings.searchPlaceholder,
            inputTestTag = "catalog_search_input",
            onSearch = {
                if (filterState.query.isNotBlank()) onCommitQuery(filterState.query)
                onFocusChanged(false)
            },
            showFilterButton = true,
            filterBadgeActive = activeFilterCount > 0,
            filterContentDescription = strings.filters,
            filterTestTag = "catalog_filter_button",
            onFilterClick = onOpenFilters,
            onFocusChanged = onFocusChanged,
            backdropState = backdropState
        )

        if (searchFocused && (instantSuggestions.isNotEmpty() || recentSearches.isNotEmpty() || filterState.query.isBlank())) {
            CatalogSearchSuggestions(
                lang = lang,
                strings = strings,
                instantSuggestions = instantSuggestions,
                recentSearches = recentSearches,
                backdropState = backdropState,
                onSelectTerm = { term ->
                    onCommitQuery(term)
                    onFocusChanged(false)
                },
                onSelectProduct = { prod ->
                    onCommitQuery(prod.localizedName(lang))
                    onFocusChanged(false)
                    onProductClick(prod)
                }
            )
        }

        CatalogCategoryStrip(
            categories = categories,
            selectedCategoryId = filterState.selectedCategoryId,
            lang = lang,
            allLabel = strings.allCategories,
            onSelectCategory = onSelectCategory
        )

        if (hasActiveStrip) {
            CatalogActiveFilterStrip(
                filterState = filterState,
                strings = strings,
                backdropState = backdropState,
                onClearFilters = onClearFilters
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatalogSearchSuggestions(
    lang: AppLanguage,
    strings: AppStrings,
    instantSuggestions: List<ProductItem>,
    recentSearches: List<String>,
    backdropState: LiquidBackdropState,
    onSelectTerm: (String) -> Unit,
    onSelectProduct: (ProductItem) -> Unit
) {
    LiquidGlassSurface(
        shape = SuggestionsShape,
        alpha = 0.94f,
        blurRadius = 0.dp,
        backdropState = backdropState,
        elevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            if (instantSuggestions.isNotEmpty()) {
                instantSuggestions.forEach { prod ->
                    val name = remember(prod.id, lang, prod.nameRu, prod.nameUz) { prod.localizedName(lang) }
                    val priceLabel = remember(prod.priceUzs, lang) { formatUzs(prod.priceUzs, lang) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SuggestionItemShape)
                            .clickable { onSelectProduct(prod) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProductVisual(
                            imageKey = prod.imageKey,
                            imageUrl = prod.imageUrl,
                            contentDescription = null,
                            targetSizePx = 120,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(SuggestionThumbShape)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${prod.brand} • $priceLabel",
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
                                onClick = { onSelectTerm(term) },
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
                            onClick = { onSelectTerm(term) },
                            label = { Text(term) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CatalogCategoryStrip(
    categories: List<CategoryItem>,
    selectedCategoryId: String?,
    lang: AppLanguage,
    allLabel: String,
    onSelectCategory: (String?) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "cat_all", contentType = "category_chip") {
            FilterChip(
                selected = selectedCategoryId == null,
                onClick = { onSelectCategory(null) },
                label = { Text(allLabel) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
        items(
            items = categories,
            key = { it.id },
            contentType = { "category_chip" }
        ) { cat ->
            val label = remember(cat.id, lang, cat.nameRu, cat.nameUz) { cat.localizedName(lang) }
            FilterChip(
                selected = selectedCategoryId == cat.id,
                onClick = {
                    onSelectCategory(if (selectedCategoryId == cat.id) null else cat.id)
                },
                label = { Text(label) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }
}

@Composable
fun CatalogActiveFilterStrip(
    filterState: CatalogFilterState,
    strings: AppStrings,
    backdropState: LiquidBackdropState,
    onClearFilters: () -> Unit
) {
    val label = remember(filterState.selectedBrand, filterState.discountedOnly, strings) {
        listOfNotNull(
            filterState.selectedBrand,
            if (filterState.discountedOnly) strings.discountedOnly else null
        ).joinToString(" • ").ifBlank { strings.filters }
    }

    LiquidGlassSurface(
        shape = ActiveStripShape,
        alpha = 0.88f,
        blurRadius = 0.dp,
        backdropState = backdropState,
        elevation = 1.dp,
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
                text = label,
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CatalogFilterSheet(
    lang: AppLanguage,
    strings: AppStrings,
    brands: List<BrandItem>,
    filterState: CatalogFilterState,
    onDismiss: () -> Unit,
    onClearFilters: () -> Unit,
    onApplyFilters: (String?, Long, Long, Boolean, SortOption) -> Unit
) {
    var tempBrand by remember(filterState) { mutableStateOf(filterState.selectedBrand) }
    var tempMinPrice by remember(filterState) { mutableStateOf(filterState.minPriceUzs.toFloat()) }
    var tempMaxPrice by remember(filterState) { mutableStateOf(filterState.maxPriceUzs.toFloat()) }
    var tempDiscount by remember(filterState) { mutableStateOf(filterState.discountedOnly) }
    var tempSort by remember(filterState) { mutableStateOf(filterState.sortOption) }

    val sortOptions = remember(strings) {
        listOf(
            SortOption.POPULAR to strings.sortPopular,
            SortOption.NEWEST to strings.sortNewest,
            SortOption.PRICE_ASC to strings.sortPriceAsc,
            SortOption.PRICE_DESC to strings.sortPriceDesc
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                        onDismiss()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.clearFilters)
                }
            }

            Text(strings.sortBy, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Column {
                sortOptions.forEach { (opt, label) ->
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
                TavenSwitch(checked = tempDiscount, onCheckedChange = { tempDiscount = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp),
                    shape = FilterButtonShape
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
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp),
                    shape = FilterButtonShape
                ) {
                    Text(strings.applyFilters)
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
