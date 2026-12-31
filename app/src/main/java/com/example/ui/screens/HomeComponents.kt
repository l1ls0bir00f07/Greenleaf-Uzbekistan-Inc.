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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.example.data.AppLanguage
import com.example.data.BrandItem
import com.example.data.CategoryItem
import com.example.data.GreenleafSeedData
import com.example.data.HomeBannerItem
import com.example.data.ProductItem
import com.example.data.ProductRatingStats
import com.example.ui.components.LiquidBackdropState
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ProductCard
import com.example.ui.components.ProductCardActions
import com.example.ui.components.ProductVisual
import com.example.ui.components.TavenBrandLogo
import com.example.ui.components.TavenGlowingSearchBar
import com.example.ui.components.TavenLogoVariant
import com.example.ui.components.drawableForImageKey
import com.example.ui.i18n.AppStrings

private val HeroBannerShape = RoundedCornerShape(24.dp)
private val HeroOverlayShape = RoundedCornerShape(20.dp)
private val HeroButtonShape = RoundedCornerShape(14.dp)
private val AnnouncementShape = RoundedCornerShape(18.dp)
private val CategoryCardShape = RoundedCornerShape(18.dp)
private val BrandChipShape = RoundedCornerShape(16.dp)
private val TopBarActionShape = RoundedCornerShape(22.dp)
private val CityPillShape = RoundedCornerShape(10.dp)
private val CityItemShape = RoundedCornerShape(12.dp)
private val DemoBannerShape = RoundedCornerShape(14.dp)

@Composable
fun HomeHeroCarousel(
    heroBanners: List<HomeBannerItem>,
    pagerState: PagerState,
    lang: AppLanguage,
    strings: AppStrings,
    onBannerAction: (HomeBannerItem) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 0,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.testTag("home_hero_pager")
        ) { page ->
            val banner = heroBanners[page]
            HomeHeroSlide(
                banner = banner,
                pageIndex = page,
                lang = lang,
                strings = strings,
                onBannerAction = onBannerAction
            )
        }

        if (heroBanners.size > 1) {
            Spacer(modifier = Modifier.height(10.dp))
            HeroPagerIndicator(
                pagerState = pagerState,
                count = heroBanners.size
            )
        }
    }
}

@Composable
private fun HomeHeroSlide(
    banner: HomeBannerItem,
    pageIndex: Int,
    lang: AppLanguage,
    strings: AppStrings,
    onBannerAction: (HomeBannerItem) -> Unit
) {
    val title = remember(banner.id, lang, banner.titleRu, banner.titleUz) { banner.localizedTitle(lang) }
    val subtitle = remember(banner.id, lang, banner.subtitleRu, banner.subtitleUz) { banner.localizedSubtitle(lang) }
    val ctaText = remember(banner.id, lang, banner.ctaLabelRu, banner.ctaLabelUz, strings) {
        banner.localizedCta(lang).ifBlank { strings.heroCta }
    }

    Surface(
        shape = HeroBannerShape,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .height(248.dp)
            .testTag("hero_banner_card_${banner.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            ProductVisual(
                imageKey = banner.imageKey,
                imageUrl = banner.imageUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                targetSizePx = 900,
                modifier = Modifier.fillMaxSize()
            )
            LiquidGlassSurface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
                    .fillMaxWidth(0.88f),
                shape = HeroOverlayShape,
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
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { onBannerAction(banner) },
                        shape = HeroButtonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("hero_shop_now_$pageIndex")
                    ) {
                        Text(
                            text = ctaText,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroPagerIndicator(
    pagerState: PagerState,
    count: Int
) {
    val activePage by remember(pagerState) {
        derivedStateOf { pagerState.currentPage }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { idx ->
            val active = activePage == idx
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

@Composable
fun HomeAnnouncementCard(
    announcement: HomeBannerItem,
    lang: AppLanguage,
    onAction: (HomeBannerItem) -> Unit
) {
    val title = remember(announcement.id, lang, announcement.titleRu, announcement.titleUz) {
        announcement.localizedTitle(lang)
    }
    val sub = remember(announcement.id, lang, announcement.subtitleRu, announcement.subtitleUz) {
        announcement.localizedSubtitle(lang)
    }
    val cta = remember(announcement.id, lang, announcement.ctaLabelRu, announcement.ctaLabelUz) {
        announcement.localizedCta(lang)
    }

    Surface(
        onClick = { onAction(announcement) },
        shape = AnnouncementShape,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("home_announcement_${announcement.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CityItemShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (cta.isNotBlank()) {
                    Text(
                        text = cta,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun HomeDemoNoticeBanner(notice: String) {
    Surface(
        shape = DemoBannerShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = notice,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
fun HomeCategoriesStrip(
    categories: List<CategoryItem>,
    lang: AppLanguage,
    strings: AppStrings,
    onOpenCategory: (String?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = strings.categoriesTitle,
            actionText = strings.seeAll,
            onAction = { onOpenCategory(null) }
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
                val catName = remember(cat.id, lang, cat.nameRu, cat.nameUz) { cat.localizedName(lang) }
                Surface(
                    modifier = Modifier
                        .width(138.dp)
                        .clip(CategoryCardShape)
                        .clickable { onOpenCategory(cat.id) }
                        .testTag("home_category_${cat.id}"),
                    shape = CategoryCardShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = null
                ) {
                    Column {
                        Image(
                            painter = painterResource(id = drawableForImageKey(cat.imageKey)),
                            contentDescription = catName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp)
                        )
                        Text(
                            text = catName,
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

@Composable
fun HomeBrandsStrip(
    brands: List<BrandItem>,
    lang: AppLanguage,
    strings: AppStrings,
    onOpenAll: () -> Unit,
    onOpenBrand: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = strings.popularBrands,
            actionText = strings.seeAll,
            onAction = onOpenAll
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
                val tagline = remember(brand.id, lang, brand.taglineRu, brand.taglineUz) {
                    brand.localizedTagline(lang)
                }
                Surface(
                    onClick = { onOpenBrand(brand.name) },
                    shape = BrandChipShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = null,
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
                            text = tagline,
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

@Composable
fun HomeNewArrivalsStrip(
    newArrivals: List<ProductItem>,
    lang: AppLanguage,
    strings: AppStrings,
    favoriteIds: Set<String>,
    cartQuantities: Map<String, Long>,
    ratingStatsByProduct: Map<String, ProductRatingStats>,
    actions: ProductCardActions,
    onSeeAll: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = strings.newArrivals,
            actionText = strings.seeAll,
            onAction = onSeeAll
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
                ProductCard(
                    product = prod,
                    lang = lang,
                    strings = strings,
                    isFavorite = favoriteIds.contains(prod.id),
                    cartQuantity = cartQuantities[prod.id] ?: 0L,
                    ratingStats = ratingStatsByProduct[prod.id],
                    actions = actions,
                    modifier = Modifier.width(178.dp)
                )
            }
        }
    }
}

@Composable
fun HomeTopBar(
    strings: AppStrings,
    selectedCity: String,
    cartCount: Int,
    unreadNotificationsCount: Int,
    isAdmin: Boolean,
    backdropState: LiquidBackdropState,
    onCityClick: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdmin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = MaterialTheme.colorScheme.background
    val headerFadeBrush = remember(bgColor) {
        Brush.verticalGradient(
            colors = listOf(
                bgColor.copy(alpha = 0.96f),
                bgColor.copy(alpha = 0.78f),
                Color.Transparent
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(headerFadeBrush)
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
                TavenBrandLogo(
                    variant = TavenLogoVariant.HORIZONTAL,
                    height = 24.dp,
                    contentDescription = strings.brandName
                )
                Surface(
                    onClick = onCityClick,
                    shape = CityPillShape,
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
                shape = TopBarActionShape,
                alpha = 0.90f,
                blurRadius = 0.dp,
                backdropState = backdropState,
                elevation = 2.dp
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
                                    ) { Text(cartCount.toString()) }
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

        TavenGlowingSearchBar(
            value = "",
            onValueChange = {},
            placeholder = strings.searchPlaceholder,
            onClickInstead = onOpenSearch,
            backdropState = backdropState,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_search_bar")
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeCityPickerSheet(
    strings: AppStrings,
    selectedCity: String,
    onDismiss: () -> Unit,
    onSelectCity: (String) -> Unit,
    onOpenSavedAddresses: (() -> Unit)?
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                        onDismiss()
                    },
                    shape = CityItemShape,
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
                        onDismiss()
                        onOpenSavedAddresses()
                    },
                    shape = HeroButtonShape,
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
    ratingStatsByProduct: Map<String, ProductRatingStats> = emptyMap(),
    actions: ProductCardActions
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        rowItems.forEach { product ->
            ProductCard(
                product = product,
                lang = lang,
                strings = strings,
                isFavorite = favoriteIds.contains(product.id),
                cartQuantity = cartQuantities[product.id] ?: 0L,
                ratingStats = ratingStatsByProduct[product.id],
                actions = actions,
                modifier = Modifier.weight(1f)
            )
        }
        repeat((columns - rowItems.size).coerceAtLeast(0)) {
            Spacer(modifier = Modifier.weight(1f))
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
    ratingStatsByProduct: Map<String, ProductRatingStats> = emptyMap(),
    onProductClick: (ProductItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToCart: (ProductItem) -> Unit,
    onIncrementCart: (ProductItem) -> Unit = onAddToCart,
    onDecrementCart: (ProductItem) -> Unit = {}
) {
    val actions = remember(onProductClick, onToggleFavorite, onAddToCart, onIncrementCart, onDecrementCart) {
        ProductCardActions(
            onProductClick = onProductClick,
            onToggleFavorite = onToggleFavorite,
            onAddToCart = onAddToCart,
            onIncrementCart = onIncrementCart,
            onDecrementCart = onDecrementCart
        )
    }
    ProductGridRow(
        rowItems = rowItems,
        columns = columns,
        lang = lang,
        strings = strings,
        favoriteIds = favoriteIds,
        cartQuantities = cartQuantities,
        ratingStatsByProduct = ratingStatsByProduct,
        actions = actions
    )
}
