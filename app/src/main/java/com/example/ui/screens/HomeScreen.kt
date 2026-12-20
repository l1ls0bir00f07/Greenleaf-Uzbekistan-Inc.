package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.BrandItem
import com.example.data.CategoryItem
import com.example.data.FeaturedTag
import com.example.data.GreenleafSeedData
import com.example.data.ProductItem
import com.example.ui.components.GreenleafBrandLogo
import com.example.ui.components.GreenleafLogoVariant
import com.example.ui.components.LiquidBackdropState
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.components.ObservePagerForBackdrop
import com.example.ui.components.ObserveScrollForBackdrop
import com.example.ui.components.ProductCard
import com.example.ui.components.drawableForImageKey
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
    favoriteIds: Set<String>,
    cartQuantities: Map<String, Long> = emptyMap(),
    cartCount: Int,
    unreadNotificationsCount: Int,
    isAdmin: Boolean,
    isUsingDemoCatalog: Boolean,
    columns: Int,
    listState: LazyListState = rememberLazyListState(),
    pagerState: PagerState = rememberPagerState(pageCount = { 2 }),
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
    onProductClick: (ProductItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToCart: (ProductItem) -> Unit,
    onIncrementCart: (ProductItem) -> Unit = onAddToCart,
    onDecrementCart: (ProductItem) -> Unit = {}
) {
    var showCityPicker by remember { mutableStateOf(false) }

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

    val activeBackdrop = backdropState ?: rememberLiquidBackdropState()
    ObserveScrollForBackdrop(listState, activeBackdrop)
    ObservePagerForBackdrop(pagerState, activeBackdrop)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Scrolling Content Layer (captured once by activeBackdrop — zero nested GraphicsLayers)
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
            // Hero Promotional Carousel
            item(key = "home_hero", contentType = "hero_pager") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        pageSpacing = 12.dp,
                        modifier = Modifier.testTag("home_hero_pager")
                    ) { page ->
                        val title = if (page == 0) strings.heroTitle else strings.heroBanner2Title
                        val subtitle = if (page == 0) strings.heroSubtitle else strings.heroBanner2Sub
                        val drawableRes = if (page == 0) R.drawable.img_hero_botanical else R.drawable.img_cat_home_wellness

                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(248.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Image(
                                    painter = painterResource(id = drawableRes),
                                    contentDescription = title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                LiquidGlassSurface(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(14.dp)
                                        .fillMaxWidth(0.88f),
                                    shape = RoundedCornerShape(20.dp),
                                    alpha = 0.84f,
                                    blurRadius = 0.dp,
                                    backdropState = null,
                                    elevation = 0.dp
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Button(
                                            onClick = { onOpenCatalogWithCategory(null) },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("hero_shop_now_$page")
                                        ) {
                                            Text(
                                                text = strings.heroCta,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(2) { idx ->
                            val active = pagerState.currentPage == idx
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(width = if (active) 20.dp else 7.dp, height = 7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline
                                    )
                            )
                        }
                    }
                }
            }

            if (isUsingDemoCatalog) {
                item(key = "home_demo_banner", contentType = "demo_banner") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = strings.demoBannerNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // 3. Categories Horizontal Cards
            item(key = "home_categories", contentType = "categories_strip") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = strings.categoriesTitle,
                        actionText = strings.seeAll,
                        onAction = { onOpenCatalogWithCategory(null) }
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = categories,
                            key = { it.id },
                            contentType = { "category_card" }
                        ) { cat ->
                            Surface(
                                modifier = Modifier
                                    .width(138.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onOpenCatalogWithCategory(cat.id) }
                                    .testTag("home_category_${cat.id}"),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column {
                                    Image(
                                        painter = painterResource(id = drawableForImageKey(cat.imageKey)),
                                        contentDescription = cat.localizedName(lang),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(92.dp)
                                    )
                                    Text(
                                        text = cat.localizedName(lang),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        minLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Popular Brands
            item(key = "home_brands", contentType = "brands_strip") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = strings.popularBrands,
                        actionText = strings.seeAll,
                        onAction = { onOpenCatalogWithCategory(null) }
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            items = brands,
                            key = { it.id },
                            contentType = { "brand_chip" }
                        ) { brand ->
                            Surface(
                                onClick = { onOpenCatalogWithBrand(brand.name) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = brand.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = brand.localizedTagline(lang),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(140.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Best Sellers Grid
            item(key = "best_header", contentType = "section_header") {
                SectionHeader(
                    title = strings.bestSellers,
                    actionText = strings.seeAll,
                    onAction = { onOpenCatalogWithCategory(null) }
                )
            }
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
                    onProductClick = onProductClick,
                    onToggleFavorite = onToggleFavorite,
                    onAddToCart = onAddToCart,
                    onIncrementCart = onIncrementCart,
                    onDecrementCart = onDecrementCart
                )
            }

            // 6. Special Offers Grid
            if (specialOffers.isNotEmpty()) {
                item(key = "offers_header", contentType = "section_header") {
                    SectionHeader(
                        title = strings.specialOffers,
                        actionText = strings.seeAll,
                        onAction = { onOpenCatalogWithCategory(null) }
                    )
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
                        onProductClick = onProductClick,
                        onToggleFavorite = onToggleFavorite,
                        onAddToCart = onAddToCart,
                        onIncrementCart = onIncrementCart,
                        onDecrementCart = onDecrementCart
                    )
                }
            }

            // 7. New Arrivals Horizontal Strip
            item(key = "home_new_arrivals", contentType = "new_arrivals_strip") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = strings.newArrivals,
                        actionText = strings.seeAll,
                        onAction = { onOpenCatalogWithCategory(null) }
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.testTag("home_new_arrivals_row")
                    ) {
                        items(
                            items = newArrivals,
                            key = { "new_${it.id}" },
                            contentType = { "horizontal_product_card" }
                        ) { prod ->
                            val onClickItem = remember(prod.id, onProductClick) { { onProductClick(prod) } }
                            val onFavItem = remember(prod.id, onToggleFavorite) { { onToggleFavorite(prod.id) } }
                            val onAddItem = remember(prod.id, onAddToCart) { { onAddToCart(prod) } }
                            val onIncItem = remember(prod.id, onIncrementCart) { { onIncrementCart(prod) } }
                            val onDecItem = remember(prod.id, onDecrementCart) { { onDecrementCart(prod) } }
                            ProductCard(
                                product = prod,
                                lang = lang,
                                strings = strings,
                                isFavorite = favoriteIds.contains(prod.id),
                                cartQuantity = cartQuantities[prod.id] ?: 0L,
                                onClick = onClickItem,
                                onToggleFavorite = onFavItem,
                                onAddToCart = onAddItem,
                                onIncrementCart = onIncItem,
                                onDecrementCart = onDecItem,
                                modifier = Modifier.width(178.dp)
                            )
                        }
                    }
                }
            }

            // 8. Recommended Products Grid
            item(key = "rec_header", contentType = "section_header") {
                SectionHeader(
                    title = strings.recommended,
                    actionText = strings.seeAll,
                    onAction = { onOpenCatalogWithCategory(null) }
                )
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
                    onProductClick = onProductClick,
                    onToggleFavorite = onToggleFavorite,
                    onAddToCart = onAddToCart,
                    onIncrementCart = onIncrementCart,
                    onDecrementCart = onDecrementCart
                )
            }
        }

        // Floating Liquid Glass Top Bar & Search over Scrolling Content
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    GreenleafBrandLogo(
                        variant = GreenleafLogoVariant.HORIZONTAL,
                        height = 24.dp,
                        contentDescription = strings.brandName
                    )
                    Surface(
                        onClick = { showCityPicker = true },
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Transparent,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = strings.deliveryTo,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${strings.deliveryTo} $selectedCity",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                LiquidGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    alpha = 0.74f,
                    blurRadius = 14.dp,
                    backdropState = activeBackdrop,
                    elevation = 4.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                    ) {
                        if (isAdmin) {
                            IconButton(
                                onClick = onOpenAdmin,
                                modifier = Modifier.testTag("home_admin_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = strings.adminTitle,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("home_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationsCount > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ) { Text(unreadNotificationsCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = strings.notificationsTitle,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenFavorites,
                            modifier = Modifier.testTag("home_favorites_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FavoriteBorder,
                                contentDescription = strings.navFavorites,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = onOpenCart,
                            modifier = Modifier.testTag("home_cart_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (cartCount > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ) {
                                            Text(cartCount.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingBag,
                                    contentDescription = strings.navCart,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Floating Liquid Glass Search Trigger
            LiquidGlassSurface(
                onClick = onOpenSearch,
                shape = RoundedCornerShape(18.dp),
                alpha = 0.76f,
                blurRadius = 14.dp,
                backdropState = activeBackdrop,
                elevation = 5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("home_search_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = strings.searchPlaceholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showCityPicker) {
        ModalBottomSheet(
            onDismissRequest = { showCityPicker = false },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = strings.selectCity,
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(12.dp))
                GreenleafSeedData.uzbekistanCities.forEach { city ->
                    Surface(
                        onClick = {
                            onSelectCity(city)
                            showCityPicker = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (city == selectedCity) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = city,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (city == selectedCity) FontWeight.SemiBold else FontWeight.Normal
                            )
                            if (city == selectedCity) {
                                Text(
                                    text = "✓",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                if (onOpenSavedAddresses != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            showCityPicker = false
                            onOpenSavedAddresses()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(strings.savedAddressesTitle)
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionText: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        TextButton(
            onClick = onAction,
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun ProductGridRow(
    rowItems: List<ProductItem>,
    columns: Int,
    lang: AppLanguage,
    strings: AppStrings,
    favoriteIds: Set<String>,
    cartQuantities: Map<String, Long> = emptyMap(),
    onProductClick: (ProductItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToCart: (ProductItem) -> Unit,
    onIncrementCart: (ProductItem) -> Unit = onAddToCart,
    onDecrementCart: (ProductItem) -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        rowItems.forEach { product ->
            val onClickItem = remember(product.id, onProductClick) { { onProductClick(product) } }
            val onFavItem = remember(product.id, onToggleFavorite) { { onToggleFavorite(product.id) } }
            val onAddItem = remember(product.id, onAddToCart) { { onAddToCart(product) } }
            val onIncItem = remember(product.id, onIncrementCart) { { onIncrementCart(product) } }
            val onDecItem = remember(product.id, onDecrementCart) { { onDecrementCart(product) } }
            ProductCard(
                product = product,
                lang = lang,
                strings = strings,
                isFavorite = favoriteIds.contains(product.id),
                cartQuantity = cartQuantities[product.id] ?: 0L,
                onClick = onClickItem,
                onToggleFavorite = onFavItem,
                onAddToCart = onAddItem,
                onIncrementCart = onIncItem,
                onDecrementCart = onDecItem,
                modifier = Modifier.weight(1f)
            )
        }
        repeat((columns - rowItems.size).coerceAtLeast(0)) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
