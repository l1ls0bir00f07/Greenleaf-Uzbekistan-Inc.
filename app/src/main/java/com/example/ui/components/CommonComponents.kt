package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.AppLanguage
import com.example.data.FeaturedTag
import com.example.data.OrderStatus
import com.example.data.ProductItem
import com.example.data.ProductRatingStats
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.TavenCoral
import com.example.ui.theme.TavenCoralSoft
import com.example.ui.theme.TavenIndigo
import com.example.ui.theme.TavenIndigoDeep
import com.example.ui.theme.TavenIndigoSoft
import com.example.ui.theme.TavenIndigoBorder
import com.example.ui.theme.TavenMutedText
import com.example.ui.theme.TavenStarAmber
import com.example.ui.theme.TavenSuccess
import com.example.ui.theme.TavenSuccessSoft
import com.example.ui.theme.TavenSurfaceSoft
import com.example.ui.theme.TavenWhite
import com.example.util.formatUzs

enum class GreenleafLogoVariant {
    FULL,
    HORIZONTAL,
    EMBLEM
}

fun drawableForImageKey(imageKey: String): Int = when (imageKey) {
    "img_hero_taven", "img_hero_botanical", "img_hero_taven_indigo" -> R.drawable.img_hero_taven_indigo
    "img_cat_cosmetics" -> R.drawable.img_cat_cosmetics
    "img_cat_home_wellness" -> R.drawable.img_cat_home_wellness
    "img_cat_family_kitchen" -> R.drawable.img_cat_family_kitchen
    else -> R.drawable.img_hero_taven_indigo
}

@Composable
fun GreenleafBrandLogo(
    modifier: Modifier = Modifier,
    variant: GreenleafLogoVariant = GreenleafLogoVariant.FULL,
    height: Dp = when (variant) {
        GreenleafLogoVariant.FULL -> 64.dp
        GreenleafLogoVariant.HORIZONTAL -> 30.dp
        GreenleafLogoVariant.EMBLEM -> 32.dp
    },
    lightOnDark: Boolean = false,
    showTagline: Boolean = false,
    contentDescription: String = "TAVEN"
) {
    val tavenVariant = when (variant) {
        GreenleafLogoVariant.FULL -> TavenLogoVariant.FULL
        GreenleafLogoVariant.HORIZONTAL -> TavenLogoVariant.HORIZONTAL
        GreenleafLogoVariant.EMBLEM -> TavenLogoVariant.EMBLEM
    }
    TavenBrandLogo(
        modifier = modifier,
        variant = tavenVariant,
        height = height,
        lightOnDark = lightOnDark,
        showTagline = showTagline,
        contentDescription = contentDescription
    )
}

private val ProductCardShape = RoundedCornerShape(16.dp)
private val ProductImageShape = RoundedCornerShape(16.dp)
private val ProductBadgeShape = RoundedCornerShape(8.dp)
private val ProductDiscountBadgeShape = RoundedCornerShape(6.dp)
private val ProductQtyShape = RoundedCornerShape(12.dp)
private val ProductBadgeBorder = BorderStroke(1.dp, TavenIndigoBorder)
private val ProductQtyBorder = BorderStroke(1.dp, TavenIndigoBorder)
private val FavoriteBgColor = Color.White.copy(alpha = 0.92f)
private val FavoriteBorderStroke = BorderStroke(1.dp, Color(0x18111318))
private val BadgeBgColor = TavenIndigoSoft.copy(alpha = 0.94f)
private val PendingChipBg = Color(0xFFFFF6E5)
private val PendingChipFg = Color(0xFF9C6B1F)
private val ShippedChipBg = Color(0xFFE6F6FE)
private val ShippedChipFg = Color(0xFF0A6D9B)

private val PlaceholderPainter = ColorPainter(TavenSurfaceSoft)

@Immutable
data class ProductCardActions(
    val onProductClick: (ProductItem) -> Unit,
    val onToggleFavorite: (String) -> Unit,
    val onAddToCart: (ProductItem) -> Unit,
    val onIncrementCart: (ProductItem) -> Unit = onAddToCart,
    val onDecrementCart: (ProductItem) -> Unit = {}
)

@Composable
fun ProductVisual(
    imageKey: String,
    imageUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    targetSizePx: Int = 360
) {
    val context = LocalContext.current
    val fallbackRes = remember(imageKey) { drawableForImageKey(imageKey) }
    val data: Any = if (!imageUrl.isNullOrBlank()) imageUrl else fallbackRes
    val request = remember(context, data, fallbackRes, targetSizePx) {
        ImageRequest.Builder(context)
            .data(data)
            .size(targetSizePx)
            .precision(Precision.INEXACT)
            .allowRgb565(true)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .error(fallbackRes)
            .crossfade(false)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        placeholder = PlaceholderPainter
    )
}

/**
 * Airy, eye-comfortable marketplace quantity controller.
 * Uses soft mint pill fill (#EAF5F0) with deep emerald ink (#105D40) for effortless readability
 * on crisp white backgrounds (or optional solid emerald style for hero checkout bars).
 */
@Composable
fun ProductQuantityControl(
    productId: String,
    quantity: Long,
    stock: Long,
    strings: AppStrings,
    onAddToCart: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier,
    addButtonLabel: String? = null,
    useSoftMintStyle: Boolean = true,
    addTestTag: String = "add_cart_$productId"
) {
    val inCart = quantity > 0L
    val maxAllowed = stock.coerceIn(0L, 99L)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        if (!inCart) {
            val containerColor = if (useSoftMintStyle) TavenIndigoSoft else TavenIndigo
            val contentColor = if (useSoftMintStyle) TavenIndigoDeep else TavenWhite
            Button(
                onClick = onAddToCart,
                enabled = stock > 0L,
                shape = ProductQtyShape,
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = containerColor,
                    contentColor = contentColor,
                    disabledContainerColor = TavenSurfaceSoft,
                    disabledContentColor = TavenMutedText
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag(addTestTag)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddShoppingCart,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = addButtonLabel ?: if (stock > 0L) strings.addToCart else strings.outOfStock,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            val canIncrement = quantity < maxAllowed
            Surface(
                shape = ProductQtyShape,
                color = TavenIndigoSoft,
                border = ProductQtyBorder,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("qty_control_$productId")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onDecrement,
                        modifier = Modifier
                            .widthIn(min = 48.dp)
                            .fillMaxHeight()
                            .testTag("qty_minus_$productId")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = strings.decreaseQuantity,
                            tint = TavenIndigoDeep,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = quantity.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TavenIndigoDeep,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qty_value_$productId")
                    )

                    IconButton(
                        onClick = onIncrement,
                        enabled = canIncrement,
                        modifier = Modifier
                            .widthIn(min = 48.dp)
                            .fillMaxHeight()
                            .testTag("qty_plus_$productId")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = strings.increaseQuantity,
                            tint = if (canIncrement) TavenIndigoDeep else TavenIndigoDeep.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean marketplace ProductCard on pure white canvas:
 * - Rounded 16.dp image box (#F4F6F8) with floating frosted glass favorite button
 * - Prominent price + inline discount % + strikethrough old price
 * - 2-line product title
 * - Live review star rating & count row (only shown when real reviews exist)
 * - Soft mint rounded Add-to-Cart pill (#EAF5F0 / #105D40)
 */
@Composable
fun ProductCard(
    product: ProductItem,
    lang: AppLanguage,
    strings: AppStrings,
    isFavorite: Boolean,
    cartQuantity: Long = 0L,
    ratingStats: ProductRatingStats? = null,
    actions: ProductCardActions,
    modifier: Modifier = Modifier
) {
    ProductCardContent(
        product = product,
        lang = lang,
        strings = strings,
        isFavorite = isFavorite,
        cartQuantity = cartQuantity,
        ratingStats = ratingStats,
        onClick = { actions.onProductClick(product) },
        onToggleFavorite = { actions.onToggleFavorite(product.id) },
        onAddToCart = { actions.onAddToCart(product) },
        onIncrementCart = { actions.onIncrementCart(product) },
        onDecrementCart = { actions.onDecrementCart(product) },
        modifier = modifier
    )
}

@Composable
fun ProductCard(
    product: ProductItem,
    lang: AppLanguage,
    strings: AppStrings,
    isFavorite: Boolean,
    cartQuantity: Long = 0L,
    ratingStats: ProductRatingStats? = null,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCart: () -> Unit,
    onIncrementCart: () -> Unit = onAddToCart,
    onDecrementCart: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    ProductCardContent(
        product = product,
        lang = lang,
        strings = strings,
        isFavorite = isFavorite,
        cartQuantity = cartQuantity,
        ratingStats = ratingStats,
        onClick = onClick,
        onToggleFavorite = onToggleFavorite,
        onAddToCart = onAddToCart,
        onIncrementCart = onIncrementCart,
        onDecrementCart = onDecrementCart,
        modifier = modifier
    )
}

@Composable
private fun ProductCardContent(
    product: ProductItem,
    lang: AppLanguage,
    strings: AppStrings,
    isFavorite: Boolean,
    cartQuantity: Long,
    ratingStats: ProductRatingStats?,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCart: () -> Unit,
    onIncrementCart: () -> Unit,
    onDecrementCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val name = remember(product.id, product.nameRu, product.nameUz, lang) { product.localizedName(lang) }
    val featuredTag = remember(product.featuredTag) { FeaturedTag.fromCode(product.featuredTag) }
    val formattedPrice = remember(product.priceUzs, lang) { formatUzs(product.priceUzs, lang) }
    val formattedOriginalPrice = remember(product.originalPriceUzs, lang, product.hasDiscount) {
        if (product.hasDiscount) formatUzs(product.originalPriceUzs, lang) else ""
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}"),
        shape = ProductCardShape,
        shadowElevation = 0.dp,
        color = Color.Transparent
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Rounded airy image container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.95f)
                    .clip(ProductImageShape)
                    .background(TavenSurfaceSoft)
            ) {
                ProductVisual(
                    imageKey = product.imageKey,
                    imageUrl = product.imageUrl,
                    contentDescription = name,
                    modifier = Modifier.fillMaxSize()
                )

                // Compact bottom-left status badge (only when relevant)
                if (featuredTag != FeaturedTag.NONE && !product.hasDiscount) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                        shape = ProductBadgeShape,
                        color = BadgeBgColor,
                        border = ProductBadgeBorder
                    ) {
                        Text(
                            text = strings.featuredLabel(featuredTag),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TavenIndigoDeep,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Floating frosted glass favorite heart button (48.dp touch target, zero shadow overdraw)
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("fav_button_${product.id}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = FavoriteBgColor,
                        border = FavoriteBorderStroke,
                        shadowElevation = 0.dp,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = strings.navFavorites,
                                tint = if (isFavorite) TavenCoral else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, start = 2.dp, end = 2.dp, bottom = 2.dp)
            ) {
                // Bold Price + trendy sunset coral discount % pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = formattedPrice,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (product.hasDiscount) TavenIndigo else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (product.hasDiscount) {
                        Surface(
                            shape = ProductDiscountBadgeShape,
                            color = TavenCoralSoft
                        ) {
                            Text(
                                text = "-${product.discountPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = TavenCoral,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Strikethrough old price (keeps consistent card height)
                if (product.hasDiscount) {
                    Text(
                        text = formattedOriginalPrice,
                        style = MaterialTheme.typography.bodySmall.copy(
                            textDecoration = TextDecoration.LineThrough
                        ),
                        color = TavenMutedText,
                        maxLines = 1
                    )
                } else {
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Spacer(modifier = Modifier.height(3.dp))

                // 2-line Product Title
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Live Star Rating + Review Count Row (cleanly shows brand when 0 reviews)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .testTag("product_rating_${product.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (ratingStats != null && ratingStats.count > 0) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = TavenStarAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = ratingStats.formattedAverage,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "(${ratingStats.count})",
                            style = MaterialTheme.typography.labelSmall,
                            color = TavenMutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = product.brand.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = TavenMutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Soft Mint Add-to-Cart Pill
                ProductQuantityControl(
                    productId = product.id,
                    quantity = cartQuantity,
                    stock = product.stock,
                    strings = strings,
                    useSoftMintStyle = true,
                    onAddToCart = onAddToCart,
                    onIncrement = onIncrementCart,
                    onDecrement = onDecrementCart
                )
            }
        }
    }
}

@Composable
fun OrderStatusChip(
    status: OrderStatus,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (status) {
        OrderStatus.PENDING -> PendingChipBg to PendingChipFg
        OrderStatus.CONFIRMED, OrderStatus.PROCESSING -> TavenIndigoSoft to TavenIndigoDeep
        OrderStatus.SHIPPED -> ShippedChipBg to ShippedChipFg
        OrderStatus.DELIVERED -> TavenSuccessSoft to TavenSuccess
        OrderStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = bg
    ) {
        Text(
            text = strings.statusLabel(status),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun CatalogOfflineState(
    title: String,
    subtitle: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = TavenIndigoSoft,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = TavenIndigo,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TavenIndigo,
                        contentColor = TavenWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("catalog_retry_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(retryLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
