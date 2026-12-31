package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.CartItem
import com.example.data.CartSummary
import com.example.data.GreenleafSeedData
import com.example.data.ProductItem
import com.example.data.ProductRatingStats
import com.example.ui.components.LiquidBackdropState
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.components.ObserveScrollForBackdrop
import com.example.ui.components.ProductVisual
import com.example.ui.components.TavenPayButton
import com.example.ui.components.liquidBackdropSource
import com.example.ui.components.rememberLiquidBackdropState
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.GreenleafDeepMintAccent
import com.example.ui.theme.GreenleafPrimaryGreen
import com.example.util.formatUzs

@Composable
fun FavoritesScreen(
    lang: AppLanguage,
    strings: AppStrings,
    favoriteProducts: List<ProductItem>,
    favoriteIds: Set<String>,
    cartQuantities: Map<String, Long> = emptyMap(),
    ratingStatsByProduct: Map<String, ProductRatingStats> = emptyMap(),
    columns: Int,
    listState: LazyListState = rememberLazyListState(),
    backdropState: LiquidBackdropState? = LocalLiquidBackdrop.current,
    onBrowseCatalog: () -> Unit,
    onProductClick: (ProductItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToCart: (ProductItem) -> Unit,
    onIncrementCart: (ProductItem) -> Unit = onAddToCart,
    onDecrementCart: (ProductItem) -> Unit = {}
) {
    val activeBackdrop = backdropState ?: rememberLiquidBackdropState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Text(
            text = strings.navFavorites,
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
        )

        if (favoriteProducts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .liquidBackdropSource(activeBackdrop)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = strings.favoritesEmptyTitle,
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.favoritesEmptySubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onBrowseCatalog,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(strings.browseCatalog)
                    }
                }
            }
        } else {
            ObserveScrollForBackdrop(listState, activeBackdrop)
            val rows = remember(favoriteProducts, columns) {
                favoriteProducts.toProductGridRows("fav_row_", columns)
            }
            val actions = remember(
                onProductClick, onToggleFavorite, onAddToCart, onIncrementCart, onDecrementCart
            ) {
                com.example.ui.components.ProductCardActions(
                    onProductClick = onProductClick,
                    onToggleFavorite = onToggleFavorite,
                    onAddToCart = onAddToCart,
                    onIncrementCart = onIncrementCart,
                    onDecrementCart = onDecrementCart
                )
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .liquidBackdropSource(activeBackdrop)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 108.dp),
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
            }
        }
    }
}

@Composable
fun CartScreen(
    lang: AppLanguage,
    strings: AppStrings,
    cartItems: List<CartItem>,
    cartSummary: CartSummary? = null,
    listState: LazyListState = rememberLazyListState(),
    backdropState: LiquidBackdropState? = LocalLiquidBackdrop.current,
    onUpdateQuantity: (CartItem, Long) -> Unit,
    onRemoveItem: (CartItem) -> Unit,
    onBrowseCatalog: () -> Unit,
    onProceedToCheckout: () -> Unit
) {
    val computedSummary = remember(cartItems, cartSummary) {
        cartSummary ?: run {
            val sub = cartItems.sumOf { it.priceUzs * it.quantity }
            val fee = if (sub == 0L || sub >= GreenleafSeedData.FREE_DELIVERY_THRESHOLD_UZS) {
                0L
            } else {
                GreenleafSeedData.STANDARD_DELIVERY_FEE_UZS
            }
            CartSummary(
                totalItems = cartItems.sumOf { it.quantity }.toInt(),
                uniqueProducts = cartItems.size,
                subtotalUzs = sub,
                deliveryFeeUzs = fee,
                totalUzs = sub + fee
            )
        }
    }
    val activeBackdrop = backdropState ?: rememberLiquidBackdropState()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isCompact = maxWidth < 600.dp

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = strings.navCart,
                    style = MaterialTheme.typography.headlineLarge
                )
                if (computedSummary.uniqueProducts > 0) {
                    Text(
                        text = strings.cartPositionsCount(computedSummary.uniqueProducts, computedSummary.totalItems),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (cartItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .liquidBackdropSource(activeBackdrop)
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingBag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = strings.cartEmptyTitle,
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.cartEmptySubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onBrowseCatalog,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(strings.browseCatalog)
                        }
                    }
                }
            } else {
                ObserveScrollForBackdrop(listState, activeBackdrop)

                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .liquidBackdropSource(activeBackdrop)
                            .navigationBarsPadding(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = if (isCompact) 300.dp else 220.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "cart_delivery_progress", contentType = "delivery_progress") {
                            val progress = (computedSummary.subtotalUzs.toFloat() / GreenleafSeedData.FREE_DELIVERY_THRESHOLD_UZS.toFloat()).coerceIn(0f, 1f)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = strings.freeDeliveryHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Medium
                                    )
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                        }

                        items(
                            items = cartItems,
                            key = { it.id.ifBlank { it.productId } },
                            contentType = { "cart_item" }
                        ) { item ->
                            val itemPid = item.productId.ifBlank { item.id }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = null
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ProductVisual(
                                        imageKey = item.imageKey,
                                        imageUrl = item.imageUrl,
                                        contentDescription = item.localizedName(lang),
                                        targetSizePx = 240,
                                        modifier = Modifier
                                            .size(82.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.brand.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = item.localizedName(lang),
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = formatUzs(item.priceUzs * item.quantity, lang),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            if (item.quantity > 1L) {
                                                Text(
                                                    text = "${formatUzs(item.priceUzs, lang)} / ${strings.pcs}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                                border = BorderStroke(1.dp, GreenleafPrimaryGreen.copy(alpha = 0.35f)),
                                                modifier = Modifier.testTag("cart_qty_control_$itemPid")
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = { onUpdateQuantity(item, item.quantity - 1L) },
                                                        modifier = Modifier.testTag("cart_qty_minus_$itemPid")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Remove,
                                                            contentDescription = strings.decreaseQuantity,
                                                            tint = GreenleafDeepMintAccent
                                                        )
                                                    }
                                                    Text(
                                                        text = item.quantity.toString(),
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = GreenleafDeepMintAccent,
                                                        modifier = Modifier
                                                            .padding(horizontal = 6.dp)
                                                            .testTag("cart_qty_value_$itemPid")
                                                    )
                                                    IconButton(
                                                        onClick = { onUpdateQuantity(item, item.quantity + 1L) },
                                                        modifier = Modifier.testTag("cart_qty_plus_$itemPid")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Add,
                                                            contentDescription = strings.increaseQuantity,
                                                            tint = GreenleafDeepMintAccent
                                                        )
                                                    }
                                                }
                                            }

                                            IconButton(
                                                onClick = { onRemoveItem(item) },
                                                modifier = Modifier.testTag("remove_cart_$itemPid")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Remove item",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Floating Liquid Glass Summary Footer over scrolling cart items
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 6.dp,
                                bottom = if (isCompact) 92.dp else 16.dp
                            )
                    ) {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            alpha = 0.80f,
                            blurRadius = 14.dp,
                            backdropState = activeBackdrop,
                            elevation = 10.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${strings.subtotal} (${computedSummary.totalItems} ${strings.pcs})",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(formatUzs(computedSummary.subtotalUzs, lang), fontWeight = FontWeight.Medium)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(strings.deliveryFee, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = if (computedSummary.deliveryFeeUzs == 0L) strings.freeLabel else formatUzs(computedSummary.deliveryFeeUzs, lang),
                                        fontWeight = FontWeight.Medium,
                                        color = if (computedSummary.deliveryFeeUzs == 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(strings.total, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        text = formatUzs(computedSummary.totalUzs, lang),
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("cart_total_amount")
                                    )
                                }
                                TavenPayButton(
                                    text = strings.checkoutBtn,
                                    onClick = onProceedToCheckout,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("proceed_checkout_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
