package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.OrderLineItem
import com.example.data.OrderRecord
import com.example.data.ProductRatingStats
import com.example.data.ProductReview
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.TavenIndigo
import com.example.ui.theme.TavenIndigoBorder
import com.example.ui.theme.TavenIndigoDeep
import com.example.ui.theme.TavenIndigoSoft
import com.example.ui.theme.TavenMutedText
import com.example.ui.theme.TavenOutlineLight
import com.example.ui.theme.TavenSkyCyan
import com.example.ui.theme.TavenSkySoft
import com.example.ui.theme.TavenStarAmber
import com.example.ui.theme.TavenSuccess
import com.example.ui.theme.TavenSuccessSoft
import com.example.ui.theme.TavenSurfaceSoft
import com.example.ui.theme.TavenViolet
import com.example.ui.theme.TavenWhite
import com.example.util.formatTimestamp
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TavenPullToRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    topOffset: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    val pullFraction = state.distanceFraction.coerceIn(0f, 1.35f)
    if (!isRefreshing && pullFraction <= 0.02f) return

    val infiniteTransition = rememberInfiniteTransition(label = "taven_refresh_orbit")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "taven_refresh_spin"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "taven_refresh_pulse"
    )
    val smoothScale by animateFloatAsState(
        targetValue = if (isRefreshing) pulseScale else (0.65f + 0.35f * pullFraction.coerceAtMost(1f)),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "taven_indicator_scale"
    )
    val translateY = (topOffset.value + pullFraction.coerceAtMost(1.2f) * 56f).dp
    val ringBrush = remember {
        Brush.sweepGradient(listOf(TavenIndigo, TavenViolet, TavenSkyCyan, TavenIndigo))
    }

    Box(
        modifier = modifier
            .padding(top = translateY)
            .graphicsLayer {
                scaleX = smoothScale
                scaleY = smoothScale
                alpha = if (isRefreshing) 1f else pullFraction.coerceIn(0.15f, 1f)
            }
            .shadow(
                elevation = if (isRefreshing) 10.dp else 5.dp,
                shape = CircleShape,
                ambientColor = TavenIndigo.copy(alpha = 0.25f),
                spotColor = TavenIndigo.copy(alpha = 0.30f)
            )
            .size(48.dp)
            .clip(CircleShape)
            .background(TavenWhite)
            .border(1.dp, TavenIndigoBorder, CircleShape)
            .testTag("taven_refresh_indicator"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(38.dp)
                .graphicsLayer {
                    rotationZ = if (isRefreshing) spinAngle else pullFraction * 240f
                }
        ) {
            val strokePx = 3.2.dp.toPx()
            drawCircle(
                color = TavenIndigoSoft,
                style = Stroke(width = strokePx)
            )
            val sweep = if (isRefreshing) 240f else (pullFraction.coerceIn(0f, 1f) * 300f)
            drawArc(
                brush = ringBrush,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = null,
            tint = TavenIndigo,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    rotationZ = if (isRefreshing) spinAngle else pullFraction * 180f
                }
        )
    }
}

@Composable
fun ModernRatingSummaryCard(
    stats: ProductRatingStats?,
    reviews: List<ProductReview>,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val total = stats?.count ?: reviews.size
    val avg = stats?.average ?: if (reviews.isEmpty()) 0.0 else reviews.map { it.rating.coerceIn(1, 5) }.average()
    val countsByStar = remember(reviews) {
        val map = IntArray(6)
        reviews.forEach { rev ->
            val r = rev.rating.coerceIn(1, 5)
            map[r] = map[r] + 1
        }
        map
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = TavenSurfaceSoft,
        border = BorderStroke(1.dp, TavenOutlineLight),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (total > 0) String.format(java.util.Locale.US, "%.1f", avg) else "—",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(5) { idx ->
                        val filled = idx < Math.round(avg).toInt() && total > 0
                        Icon(
                            imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            tint = if (filled) TavenStarAmber else TavenMutedText.copy(alpha = 0.4f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = if (total > 0) strings.reviewsCountLabel(total) else strings.ratingSummaryEmpty,
                    style = MaterialTheme.typography.labelSmall,
                    color = TavenMutedText
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (star in 5 downTo 1) {
                    val count = countsByStar[star]
                    val targetFraction = if (reviews.isNotEmpty()) count.toFloat() / reviews.size.toFloat() else 0f
                    val animatedFraction by animateFloatAsState(
                        targetValue = targetFraction,
                        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                        label = "rating_bar_$star"
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$star",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.width(12.dp),
                            textAlign = TextAlign.Center
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(TavenOutlineLight)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedFraction.coerceIn(0f, 1f))
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        Brush.horizontalGradient(listOf(TavenStarAmber, Color(0xFFFBBF24)))
                                    )
                            )
                        }
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.labelSmall,
                            color = TavenMutedText,
                            modifier = Modifier.width(20.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ModernReviewCard(
    review: ProductReview,
    isOwn: Boolean,
    strings: AppStrings,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val author = review.authorName.ifBlank { "TAVEN" }
    val initials = remember(author) {
        author.trim().split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "T" }
    }
    val avatarBg = remember(author) {
        val palette = listOf(TavenIndigoSoft, TavenSkySoft, TavenSuccessSoft, Color(0xFFFFF4E5))
        palette[abs(author.hashCode()) % palette.size]
    }
    val avatarInk = remember(author) {
        val palette = listOf(TavenIndigoDeep, Color(0xFF0284C7), TavenSuccess, Color(0xFFB45309))
        palette[abs(author.hashCode()) % palette.size]
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = TavenWhite,
        border = BorderStroke(1.dp, TavenOutlineLight),
        modifier = modifier
            .fillMaxWidth()
            .testTag("review_item_${review.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(avatarBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = avatarInk
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = author,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = TavenSuccessSoft
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = TavenSuccess,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = strings.verifiedBuyerLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TavenSuccess
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        repeat(5) { idx ->
                            Icon(
                                imageVector = if (idx < review.rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = null,
                                tint = if (idx < review.rating) TavenStarAmber else TavenMutedText.copy(alpha = 0.35f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = formatTimestamp(review.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = TavenMutedText
                        )
                    }
                }

                if (isOwn && onDelete != null && review.id.isNotBlank()) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_review_${review.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.deleteReviewBtn,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (review.comment.isNotBlank()) {
                Text(
                    text = review.comment,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ModernReviewComposerSheet(
    productTitle: String,
    productBrand: String,
    productImageKey: String,
    productImageUrl: String?,
    initialRating: Int = 5,
    initialComment: String = "",
    isEditing: Boolean = false,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSubmit: (rating: Int, comment: String, onDone: (Boolean) -> Unit) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current
    var selectedRating by remember(initialRating) { mutableIntStateOf(initialRating.coerceIn(1, 5)) }
    var commentText by remember(initialComment) { mutableStateOf(initialComment) }
    var isSubmitting by remember { mutableStateOf(false) }

    val quickTags = strings.reviewQuickTags
    val ratingMood = strings.reviewRatingMood(selectedRating)

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = sheetState,
        containerColor = TavenWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEditing) strings.editReviewBtn else strings.leaveReviewBtn,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = { if (!isSubmitting) onDismiss() },
                    modifier = Modifier.testTag("review_sheet_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.cancel,
                        tint = TavenMutedText
                    )
                }
            }

            // Product preview pill
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TavenSurfaceSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProductVisual(
                        imageKey = productImageKey,
                        imageUrl = productImageUrl,
                        contentDescription = productTitle,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        if (productBrand.isNotBlank()) {
                            Text(
                                text = productBrand,
                                style = MaterialTheme.typography.labelSmall,
                                color = TavenIndigo,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = productTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Animated star rating block
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = TavenIndigoSoft.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, TavenIndigoBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                            val active = star <= selectedRating
                            val starScale by animateFloatAsState(
                                targetValue = if (active) 1.15f else 0.94f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "review_star_scale_$star"
                            )
                            IconButton(
                                onClick = {
                                    selectedRating = star
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                modifier = Modifier.testTag("review_star_$star")
                            ) {
                                Icon(
                                    imageVector = if (active) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "$star",
                                    tint = if (active) TavenStarAmber else TavenMutedText.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .size(36.dp)
                                        .graphicsLayer {
                                            scaleX = starScale
                                            scaleY = starScale
                                        }
                                )
                            }
                        }
                    }
                    AnimatedVisibility(visible = ratingMood.isNotBlank(), enter = fadeIn() + scaleIn()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = TavenWhite,
                            border = BorderStroke(1.dp, TavenIndigoBorder)
                        ) {
                            Text(
                                text = ratingMood,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selectedRating >= 4) TavenIndigoDeep else TavenMutedText,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Quick impression chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.reviewQuickTagsLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickTags.forEach { tag ->
                        val isSelected = commentText.contains(tag, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                commentText = if (isSelected) {
                                    commentText
                                        .replace(tag, "")
                                        .replace(Regex(",\\s*,"), ",")
                                        .trim(' ', ',', '.')
                                } else {
                                    val base = commentText.trim()
                                    val next = if (base.isEmpty()) tag else "$base, $tag"
                                    next.take(1000)
                                }
                            },
                            label = { Text(tag, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TavenIndigoSoft,
                                selectedLabelColor = TavenIndigoDeep
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // Comment input
            OutlinedTextField(
                value = commentText,
                onValueChange = { if (it.length <= 1000) commentText = it },
                placeholder = { Text(strings.reviewPlaceholder) },
                supportingText = {
                    Text(
                        text = "${commentText.length}/1000",
                        style = MaterialTheme.typography.labelSmall,
                        color = TavenMutedText,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End
                    )
                },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TavenIndigo,
                    unfocusedBorderColor = TavenOutlineLight,
                    focusedContainerColor = TavenSurfaceSoft.copy(alpha = 0.5f),
                    unfocusedContainerColor = TavenSurfaceSoft.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("review_comment_input")
            )

            // Submit CTA
            Button(
                onClick = {
                    isSubmitting = true
                    onSubmit(selectedRating, commentText.trim()) { ok ->
                        isSubmitting = false
                        if (ok) onDismiss()
                    }
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TavenIndigo,
                    contentColor = TavenWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_review_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = TavenWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = strings.submitReviewBtn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            TextButton(
                onClick = { if (!isSubmitting) onDismiss() },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(strings.laterBtn, color = TavenMutedText)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveredOrderReviewPromptSheet(
    order: OrderRecord,
    reviewedProductIds: Set<String>,
    lang: AppLanguage,
    strings: AppStrings,
    onDismissLater: () -> Unit,
    onPickItemToReview: (OrderLineItem, Int) -> Unit
) {
    val unreviewedItems = remember(order, reviewedProductIds) {
        order.items.filter { it.productId.isNotBlank() && !reviewedProductIds.contains(it.productId) }
            .ifEmpty { order.items.take(1) }
    }
    var selectedItem by remember(order.id, unreviewedItems) {
        mutableStateOf(unreviewedItems.firstOrNull())
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissLater,
        sheetState = sheetState,
        containerColor = TavenWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(TavenSuccessSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = TavenSuccess,
                    modifier = Modifier.size(30.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = strings.deliveredPromptTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.deliveredPromptSubtitle(order.orderNumber),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TavenMutedText,
                    textAlign = TextAlign.Center
                )
            }

            // Selectable items preview
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                unreviewedItems.take(3).forEach { item ->
                    val isSelected = selectedItem?.productId == item.productId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) TavenIndigoSoft else TavenSurfaceSoft,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) TavenIndigo else TavenOutlineLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedItem = item }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProductVisual(
                                imageKey = item.imageKey,
                                imageUrl = item.imageUrl,
                                contentDescription = item.localizedName(lang),
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.localizedName(lang),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.brand.isNotBlank()) {
                                    Text(
                                        text = item.brand,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TavenMutedText
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = TavenIndigo,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Quick tap stars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                for (star in 1..5) {
                    IconButton(
                        onClick = {
                            selectedItem?.let { onPickItemToReview(it, star) }
                        },
                        modifier = Modifier.testTag("delivered_prompt_star_$star")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "$star",
                            tint = TavenStarAmber,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    selectedItem?.let { onPickItemToReview(it, 5) }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TavenIndigo,
                    contentColor = TavenWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("delivered_prompt_review_button")
            ) {
                Text(
                    text = strings.leaveReviewBtn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            TextButton(
                onClick = onDismissLater,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("delivered_prompt_later_button")
            ) {
                Text(strings.laterBtn, color = TavenMutedText)
            }
        }
    }
}
