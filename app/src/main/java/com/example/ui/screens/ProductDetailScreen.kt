package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.CategoryItem
import com.example.data.ProductItem
import com.example.data.ProductRatingStats
import com.example.data.ProductReview
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ObserveScrollForBackdrop
import com.example.ui.components.ProductCard
import com.example.ui.components.ProductQuantityControl
import com.example.ui.components.ProductVisual
import com.example.ui.components.liquidBackdropSource
import com.example.ui.components.rememberLiquidBackdropState
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.TavenForestGreen
import com.example.ui.theme.TavenForestGreenDeep
import com.example.ui.theme.TavenMintSoft
import com.example.ui.theme.TavenMutedText
import com.example.ui.theme.TavenStarAmber
import com.example.ui.theme.TavenSurfaceSoft
import com.example.ui.theme.TavenWhite
import com.example.util.formatTimestamp
import com.example.util.formatUzs

@Composable
fun ProductDetailScreen(
    product: ProductItem,
    category: CategoryItem?,
    relatedProducts: List<ProductItem>,
    lang: AppLanguage,
    strings: AppStrings,
    isFavorite: Boolean,
    favoriteIds: Set<String>,
    cartQuantity: Long = 0L,
    cartQuantities: Map<String, Long> = emptyMap(),
    reviews: List<ProductReview> = emptyList(),
    ratingStats: ProductRatingStats? = null,
    ratingStatsByProduct: Map<String, ProductRatingStats> = emptyMap(),
    currentUserId: String = "",
    onBack: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToCart: (ProductItem, Long) -> Unit,
    onIncrementCart: (ProductItem) -> Unit = { onAddToCart(it, 1L) },
    onDecrementCart: (ProductItem) -> Unit = {},
    onOpenCart: () -> Unit = {},
    onSubmitReview: (rating: Int, comment: String, onDone: (Boolean) -> Unit) -> Unit = { _, _, cb -> cb(true) },
    onDeleteReview: (String) -> Unit = {},
    onProductClick: (ProductItem) -> Unit
) {
    BackHandler(onBack = onBack)

    val listState = rememberLazyListState()
    val detailBackdrop = rememberLiquidBackdropState()
    ObserveScrollForBackdrop(listState, detailBackdrop)

    val myExistingReview = remember(reviews, currentUserId) {
        if (currentUserId.isBlank()) null else reviews.firstOrNull { it.userId == currentUserId }
    }
    var showReviewDialog by remember { mutableStateOf(false) }

    val effectiveStats = remember(reviews, ratingStats) {
        ratingStats ?: if (reviews.isEmpty()) null else {
            ProductRatingStats(
                average = reviews.map { it.rating.coerceIn(1, 5) }.average(),
                count = reviews.size
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .liquidBackdropSource(detailBackdrop)
                .testTag("detail_lazy_column"),
            contentPadding = PaddingValues(top = 4.dp, bottom = 112.dp)
        ) {
            // Hero Product Image
            item(key = "detail_hero_${product.id}") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .height(330.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(TavenSurfaceSoft)
                ) {
                    ProductVisual(
                        imageKey = product.imageKey,
                        imageUrl = product.imageUrl,
                        contentDescription = product.localizedName(lang),
                        targetSizePx = 960,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (product.hasDiscount) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = TavenForestGreen
                        ) {
                            Text(
                                text = "-${product.discountPercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = TavenWhite,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Title, Brand, Rating, Pricing & Specs
            item(key = "detail_meta_${product.id}") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = TavenMintSoft
                        ) {
                            Text(
                                text = product.brand.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = TavenForestGreenDeep,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        if (category != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = TavenSurfaceSoft
                            ) {
                                Text(
                                    text = category.localizedName(lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TavenMutedText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        if (effectiveStats != null && effectiveStats.count > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = TavenSurfaceSoft
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = TavenStarAmber,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "${effectiveStats.formattedAverage} (${effectiveStats.count})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = product.localizedName(lang),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = formatUzs(product.priceUzs, lang),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = TavenForestGreen
                        )
                        if (product.hasDiscount) {
                            Text(
                                text = formatUzs(product.originalPriceUzs, lang),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    textDecoration = TextDecoration.LineThrough
                                ),
                                color = TavenMutedText
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (product.stock > 0L) TavenForestGreen else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (product.stock > 0L) {
                                "${strings.inStock}: ${product.stock} ${strings.pcs}"
                            } else {
                                strings.outOfStock
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (product.stock > 0L) TavenForestGreen else MaterialTheme.colorScheme.error
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 6.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Text(
                        text = strings.description,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = product.localizedDescription(lang),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TavenMutedText
                    )

                    if (product.specs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.specifications,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = TavenSurfaceSoft
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                product.specs.forEachIndexed { idx, spec ->
                                    val parts = spec.split(":", limit = 2)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        if (parts.size == 2) {
                                            Text(
                                                text = parts[0].trim(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TavenMutedText,
                                                modifier = Modifier.weight(0.48f)
                                            )
                                            Text(
                                                text = parts[1].trim(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(0.52f)
                                            )
                                        } else {
                                            Text(
                                                text = "• $spec",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    if (idx < product.specs.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Product Reviews Section (real Firestore reviews + Leave/Edit review button)
            item(key = "detail_reviews_${product.id}") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.reviewsTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (effectiveStats != null && effectiveStats.count > 0) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = TavenStarAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = effectiveStats.formattedAverage,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "• ${strings.reviewsCountLabel(effectiveStats.count)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TavenMutedText
                                    )
                                } else {
                                    Text(
                                        text = strings.ratingSummaryEmpty,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TavenMutedText
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { showReviewDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, TavenForestGreen.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("detail_leave_review_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RateReview,
                                contentDescription = null,
                                tint = TavenForestGreen,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (myExistingReview != null) strings.editReviewBtn else strings.leaveReviewBtn,
                                color = TavenForestGreen,
                                maxLines = 1
                            )
                        }
                    }

                    if (reviews.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = TavenSurfaceSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.noReviewsYet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TavenMutedText,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        reviews.forEach { rev ->
                            val isOwn = currentUserId.isNotBlank() && rev.userId == currentUserId
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = TavenSurfaceSoft,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("review_item_${rev.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = rev.authorName.ifBlank { "TAVEN" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                repeat(5) { idx ->
                                                    Icon(
                                                        imageVector = if (idx < rev.rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                        contentDescription = null,
                                                        tint = if (idx < rev.rating) TavenStarAmber else TavenMutedText.copy(alpha = 0.45f),
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = formatTimestamp(rev.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TavenMutedText
                                                )
                                            }
                                        }
                                        if (isOwn && rev.id.isNotBlank()) {
                                            IconButton(
                                                onClick = { onDeleteReview(rev.id) },
                                                modifier = Modifier.testTag("delete_review_${rev.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = strings.deleteReviewBtn,
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                    if (rev.comment.isNotBlank()) {
                                        Text(
                                            text = rev.comment,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Customers Also Viewed
            if (relatedProducts.isNotEmpty()) {
                item(key = "detail_related_${product.id}") {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = strings.alsoViewed,
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = relatedProducts,
                                key = { "rel_${it.id}" },
                                contentType = { "related_product_card" }
                            ) { rel ->
                                ProductCard(
                                    product = rel,
                                    lang = lang,
                                    strings = strings,
                                    isFavorite = favoriteIds.contains(rel.id),
                                    cartQuantity = cartQuantities[rel.id] ?: 0L,
                                    ratingStats = ratingStatsByProduct[rel.id],
                                    onClick = { onProductClick(rel) },
                                    onToggleFavorite = { onToggleFavorite(rel.id) },
                                    onAddToCart = { onAddToCart(rel, 1L) },
                                    onIncrementCart = { onIncrementCart(rel) },
                                    onDecrementCart = { onDecrementCart(rel) },
                                    modifier = Modifier.width(172.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Light Liquid Glass Back & Favorite Controls
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("detail_back_button")
            ) {
                LiquidGlassSurface(
                    modifier = Modifier.size(42.dp),
                    shape = CircleShape,
                    alpha = 0.84f,
                    blurRadius = 14.dp,
                    backdropState = detailBackdrop,
                    elevation = 6.dp
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            IconButton(
                onClick = { onToggleFavorite(product.id) },
                modifier = Modifier.testTag("detail_fav_button")
            ) {
                LiquidGlassSurface(
                    modifier = Modifier.size(42.dp),
                    shape = CircleShape,
                    alpha = 0.84f,
                    blurRadius = 14.dp,
                    backdropState = detailBackdrop,
                    elevation = 6.dp
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = strings.navFavorites,
                            tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Floating Liquid Glass Add-to-Cart / Quantity Bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                alpha = 0.86f,
                blurRadius = 14.dp,
                backdropState = detailBackdrop,
                elevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (cartQuantity <= 0L) {
                        ProductQuantityControl(
                            productId = product.id,
                            quantity = 0L,
                            stock = product.stock,
                            strings = strings,
                            useSoftMintStyle = false,
                            onAddToCart = { onAddToCart(product, 1L) },
                            onIncrement = { onIncrementCart(product) },
                            onDecrement = { onDecrementCart(product) },
                            addButtonLabel = if (product.stock > 0L) {
                                "${strings.addToCart} • ${formatUzs(product.priceUzs, lang)}"
                            } else {
                                strings.outOfStock
                            },
                            addTestTag = "detail_add_to_cart",
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        ProductQuantityControl(
                            productId = product.id,
                            quantity = cartQuantity,
                            stock = product.stock,
                            strings = strings,
                            onAddToCart = { onAddToCart(product, 1L) },
                            onIncrement = { onIncrementCart(product) },
                            onDecrement = { onDecrementCart(product) },
                            modifier = Modifier.weight(0.46f)
                        )

                        Button(
                            onClick = onOpenCart,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TavenForestGreen,
                                contentColor = TavenWhite
                            ),
                            modifier = Modifier
                                .weight(0.54f)
                                .height(48.dp)
                                .testTag("detail_go_to_cart")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBag,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = formatUzs(product.priceUzs * cartQuantity, lang),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (showReviewDialog) {
        var selectedRating by remember(myExistingReview) { mutableIntStateOf(myExistingReview?.rating ?: 5) }
        var commentText by remember(myExistingReview) { mutableStateOf(myExistingReview?.comment ?: "") }
        var isSubmitting by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isSubmitting) showReviewDialog = false },
            containerColor = TavenWhite,
            title = {
                Text(if (myExistingReview != null) strings.editReviewBtn else strings.leaveReviewBtn)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.reviewRatingLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = TavenMutedText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        for (star in 1..5) {
                            IconButton(
                                onClick = { selectedRating = star },
                                modifier = Modifier.testTag("review_star_$star")
                            ) {
                                Icon(
                                    imageVector = if (star <= selectedRating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "$star",
                                    tint = if (star <= selectedRating) TavenStarAmber else TavenMutedText.copy(alpha = 0.5f),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { if (it.length <= 1000) commentText = it },
                        placeholder = { Text(strings.reviewPlaceholder) },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("review_comment_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isSubmitting = true
                        onSubmitReview(selectedRating, commentText) { ok ->
                            isSubmitting = false
                            if (ok) showReviewDialog = false
                        }
                    },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TavenForestGreen,
                        contentColor = TavenWhite
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("submit_review_button")
                ) {
                    Text(strings.submitReviewBtn)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showReviewDialog = false },
                    enabled = !isSubmitting,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
