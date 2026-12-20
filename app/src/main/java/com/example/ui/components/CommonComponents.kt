package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.AppLanguage
import com.example.data.FeaturedTag
import com.example.data.OrderStatus
import com.example.data.ProductItem
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.GreenleafDeepMintAccent
import com.example.ui.theme.GreenleafLightSage
import com.example.ui.theme.GreenleafPrimaryGreen
import com.example.ui.theme.GreenleafVeryLightGreen
import com.example.util.formatUzs

enum class GreenleafLogoVariant {
    FULL,
    HORIZONTAL,
    EMBLEM
}

fun drawableForImageKey(imageKey: String): Int = when (imageKey) {
    "img_hero_botanical" -> R.drawable.img_hero_botanical
    "img_cat_cosmetics" -> R.drawable.img_cat_cosmetics
    "img_cat_home_wellness" -> R.drawable.img_cat_home_wellness
    "img_cat_family_kitchen" -> R.drawable.img_cat_family_kitchen
    else -> R.drawable.img_hero_botanical
}

/**
 * Official GREENLEAF brand identity logo variants sourced from official Greenleaf Family portals:
 * - FULL: Stacked emblem + "Greenleaf family / Born for Beauty" (628x547 RGBA PNG)
 * - HORIZONTAL: Compact horizontal emblem + lettering (458x94 RGBA PNG from greenleaf-family.kz/wp-content/uploads/2026/01/logo.webp)
 * - EMBLEM: Botanical wheel icon (268x269 RGBA PNG from greenleaf-family.kz/wp-content/uploads/2026/01/cropped-ico-270x270.webp)
 */
@Composable
fun GreenleafBrandLogo(
    modifier: Modifier = Modifier,
    variant: GreenleafLogoVariant = GreenleafLogoVariant.FULL,
    height: Dp = when (variant) {
        GreenleafLogoVariant.FULL -> 46.dp
        GreenleafLogoVariant.HORIZONTAL -> 34.dp
        GreenleafLogoVariant.EMBLEM -> 32.dp
    },
    contentDescription: String = "GREENLEAF"
) {
    val (resId, ratio, tag) = when (variant) {
        GreenleafLogoVariant.FULL -> Triple(R.drawable.logo_greenleaf, 628f / 547f, "greenleaf_official_logo")
        GreenleafLogoVariant.HORIZONTAL -> Triple(R.drawable.logo_greenleaf_horizontal, 458f / 94f, "greenleaf_official_logo_horizontal")
        GreenleafLogoVariant.EMBLEM -> Triple(R.drawable.logo_greenleaf_emblem, 268f / 269f, "greenleaf_official_logo_emblem")
    }
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .height(height)
            .aspectRatio(ratio, matchHeightConstraintsFirst = true)
            .testTag(tag)
    )
}

private val ProductCardShape = RoundedCornerShape(20.dp)
private val ProductBadgeShape = RoundedCornerShape(10.dp)
private val ProductQtyShape = RoundedCornerShape(14.dp)
private val ProductFavBadgeShape = RoundedCornerShape(12.dp)

@Composable
fun ProductVisual(
    imageKey: String,
    imageUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    targetSizePx: Int = 360
) {
    val fallbackPainter = painterResource(id = drawableForImageKey(imageKey))
    if (!imageUrl.isNullOrBlank()) {
        val context = LocalContext.current
        val request = remember(context, imageUrl, targetSizePx) {
            ImageRequest.Builder(context)
                .data(imageUrl)
                .size(targetSizePx)
                .allowRgb565(true)
                .crossfade(false)
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            placeholder = fallbackPainter,
            error = fallbackPainter
        )
    } else {
        Image(
            painter = fallbackPainter,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    }
}

/**
 * Universal Ozon-style synchronized quantity controller.
 * Maintains an exact 48.dp height across both states ("Add to Cart" and "[ - ] N [ + ]")
 * so product cards and bars never jump or resize when toggled, without AnimatedContent Transition
 * overhead on every recycled card during scrolling.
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
            Button(
                onClick = onAddToCart,
                enabled = stock > 0L,
                shape = ProductQtyShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag(addTestTag)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddShoppingCart,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = addButtonLabel ?: if (stock > 0L) strings.addToCart else strings.outOfStock,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            val canIncrement = quantity < maxAllowed
            Surface(
                shape = ProductQtyShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, GreenleafPrimaryGreen.copy(alpha = 0.42f)),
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
                            tint = GreenleafDeepMintAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = quantity.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = GreenleafDeepMintAccent,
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
                            tint = if (canIncrement) GreenleafDeepMintAccent else GreenleafDeepMintAccent.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProductCard(
    product: ProductItem,
    lang: AppLanguage,
    strings: AppStrings,
    isFavorite: Boolean,
    cartQuantity: Long = 0L,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCart: () -> Unit,
    onIncrementCart: () -> Unit = onAddToCart,
    onDecrementCart: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val name = remember(product.id, product.nameRu, product.nameUz, lang) { product.localizedName(lang) }
    val featuredTag = remember(product.featuredTag) { FeaturedTag.fromCode(product.featuredTag) }
    val formattedPrice = remember(product.priceUzs, lang) { formatUzs(product.priceUzs, lang) }
    val formattedOriginalPrice = remember(product.originalPriceUzs, lang, product.hasDiscount) {
        if (product.hasDiscount) formatUzs(product.originalPriceUzs, lang) else ""
    }
    val brandUpper = remember(product.brand) { product.brand.uppercase() }

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}"),
        shape = ProductCardShape,
        shadowElevation = 0.dp,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.05f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                ProductVisual(
                    imageKey = product.imageKey,
                    imageUrl = product.imageUrl,
                    contentDescription = name,
                    modifier = Modifier.fillMaxSize()
                )

                if (product.hasDiscount) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        shape = ProductBadgeShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = "-${product.discountPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                } else if (featuredTag != FeaturedTag.NONE) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        shape = ProductBadgeShape,
                        color = GreenleafVeryLightGreen.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, GreenleafLightSage)
                    ) {
                        Text(
                            text = strings.featuredLabel(featuredTag),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = GreenleafDeepMintAccent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .testTag("fav_button_${product.id}")
                ) {
                    Surface(
                        shape = ProductFavBadgeShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = strings.navFavorites,
                                tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Text(
                    text = brandUpper,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))

                Column {
                    Text(
                        text = formattedPrice,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (product.hasDiscount) {
                        Text(
                            text = formattedOriginalPrice,
                            style = MaterialTheme.typography.bodySmall.copy(
                                textDecoration = TextDecoration.LineThrough
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                ProductQuantityControl(
                    productId = product.id,
                    quantity = cartQuantity,
                    stock = product.stock,
                    strings = strings,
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
        OrderStatus.PENDING -> Color(0xFFFFF5E6) to Color(0xFF9C6B1F)
        OrderStatus.CONFIRMED, OrderStatus.PROCESSING -> MaterialTheme.colorScheme.primaryContainer to GreenleafDeepMintAccent
        OrderStatus.SHIPPED -> Color(0xFFE3F2EA) to Color(0xFF3E8255)
        OrderStatus.DELIVERED -> Color(0xFFDDF0E2) to Color(0xFF2D6F44)
        OrderStatus.CANCELLED -> MaterialTheme.colorScheme.error.copy(alpha = 0.12f) to MaterialTheme.colorScheme.error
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
