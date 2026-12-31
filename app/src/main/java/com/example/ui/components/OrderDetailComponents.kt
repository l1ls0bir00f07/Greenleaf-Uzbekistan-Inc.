package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.DeliveryMethod
import com.example.data.OrderLineItem
import com.example.data.OrderRecord
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.TavenError
import com.example.ui.theme.TavenErrorSoft
import com.example.ui.theme.TavenIndigo
import com.example.ui.theme.TavenIndigoSoft
import com.example.ui.theme.TavenMutedText
import com.example.ui.theme.TavenOutlineLight
import com.example.ui.theme.TavenSuccess
import com.example.ui.theme.TavenSuccessSoft
import com.example.ui.theme.TavenSurfaceSoft
import com.example.ui.theme.TavenWhite
import com.example.util.formatTimestamp
import com.example.util.formatUzs

@Composable
fun CustomerOrderCard(
    order: OrderRecord,
    lang: AppLanguage,
    strings: AppStrings,
    onCopyOrderNumber: (String) -> Unit = {},
    onCancelOrder: (String) -> Unit,
    onLeaveReview: ((OrderRecord, OrderLineItem) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    var showPriceBreakdown by remember(order.id) { mutableStateOf(false) }
    var showItemsExpanded by remember(order.id) { mutableStateOf(false) }

    val totalUnits = remember(order.items) {
        order.items.sumOf { it.quantity.coerceAtLeast(1L) }
    }
    val deliveryTitle = if (order.deliveryMethod.equals(DeliveryMethod.PICKUP.code, ignoreCase = true)) {
        strings.orderToPickupPoint
    } else {
        strings.orderCourierDelivery
    }
    val fullAddressLine = remember(order) {
        val raw = if (order.deliveryMethod.equals(DeliveryMethod.PICKUP.code, ignoreCase = true) && order.pickupStore.isNotBlank()) {
            order.pickupStore
        } else {
            listOf(order.city, order.address).filter { it.isNotBlank() }.joinToString(", ")
        }
        raw.ifBlank { "—" }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = TavenWhite,
        border = BorderStroke(1.dp, TavenOutlineLight),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("order_history_card_${order.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OrderStatusChip(status = order.statusEnum, strings = strings)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${strings.orderWord} ${order.orderNumber.ifBlank { order.id }}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                IconButton(
                    onClick = {
                        val number = order.orderNumber.ifBlank { order.id }
                        clipboardManager.setText(AnnotatedString(number))
                        onCopyOrderNumber(number)
                    },
                    modifier = Modifier.testTag("copy_order_number_${order.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = strings.copyOrderNumberCd,
                        tint = TavenIndigo,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = formatTimestamp(order.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = TavenMutedText
            )

            // Product thumbnails strip (marketplace style)
            if (order.items.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(order.items.take(6), key = { "${order.id}_${it.productId}_${it.quantity}" }) { line ->
                        Box(
                            modifier = Modifier
                                .size(width = 72.dp, height = 80.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(TavenSurfaceSoft)
                                .clickable { showItemsExpanded = !showItemsExpanded }
                        ) {
                            ProductVisual(
                                imageKey = line.imageKey,
                                imageUrl = line.imageUrl,
                                contentDescription = line.localizedName(lang),
                                targetSizePx = 220,
                                modifier = Modifier.matchParentSize()
                            )
                            if (order.statusEnum == OrderStatus.CANCELLED || order.statusEnum == OrderStatus.DELIVERED) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (order.statusEnum == OrderStatus.CANCELLED) TavenErrorSoft else TavenSuccessSoft,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 5.dp, start = 4.dp, end = 4.dp)
                                ) {
                                    Text(
                                        text = strings.statusLabel(order.statusEnum).uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (order.statusEnum == OrderStatus.CANCELLED) TavenError else TavenSuccess,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = "${strings.orderItemsCountLabel(totalUnits.toInt())} · ${formatUzs(order.totalUzs, lang)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TavenMutedText
                )
            }

            // Delivery & Recipient summary
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = deliveryTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = fullAddressLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TavenMutedText
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.orderRecipientTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (order.customerName.isNotBlank()) {
                    Text(
                        text = order.customerName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TavenMutedText
                    )
                }
                if (order.customerPhone.isNotBlank()) {
                    Text(
                        text = order.customerPhone,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TavenMutedText
                    )
                }
            }

            // Total & expandable price details
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.total,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatUzs(order.totalUzs, lang),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                AnimatedVisibility(visible = showPriceBreakdown) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.orderItemsCountLabel(totalUnits.toInt()),
                                style = MaterialTheme.typography.bodySmall,
                                color = TavenMutedText
                            )
                            Text(
                                text = formatUzs(order.subtotalUzs, lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.deliveryFee,
                                style = MaterialTheme.typography.bodySmall,
                                color = TavenMutedText
                            )
                            Text(
                                text = if (order.deliveryFeeUzs <= 0L) strings.freeLabel else formatUzs(order.deliveryFeeUzs, lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (order.deliveryFeeUzs <= 0L) TavenSuccess else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.paymentMethodTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TavenMutedText
                            )
                            Text(
                                text = strings.paymentLabel(PaymentMethod.fromCode(order.paymentMethod)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (order.comment.isNotBlank()) {
                            Text(
                                text = "${strings.orderCommentLabel}: ${order.comment}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TavenMutedText,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                TextButton(
                    onClick = { showPriceBreakdown = !showPriceBreakdown },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("order_details_toggle_${order.id}")
                ) {
                    Text(
                        text = if (showPriceBreakdown) strings.hideDetailsBtn else strings.moreDetailsBtn,
                        color = TavenIndigo,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = if (showPriceBreakdown) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = TavenIndigo,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Expanded items list (exact layout from reference screenshot)
            AnimatedVisibility(visible = showItemsExpanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = TavenOutlineLight)
                    order.items.forEach { line ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            ProductVisual(
                                imageKey = line.imageKey,
                                imageUrl = line.imageUrl,
                                contentDescription = line.localizedName(lang),
                                targetSizePx = 240,
                                modifier = Modifier
                                    .size(width = 74.dp, height = 86.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(TavenSurfaceSoft)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = line.localizedName(lang),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (line.brand.isNotBlank()) {
                                    Text(
                                        text = line.brand,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TavenIndigo
                                    )
                                }
                                Text(
                                    text = "${strings.quantityLabel}: ${line.quantity}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TavenMutedText
                                )
                                Text(
                                    text = "${strings.priceCostLabel}: ${formatUzs(line.priceUzs * line.quantity, lang)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (order.statusEnum == OrderStatus.DELIVERED && onLeaveReview != null) {
                                    TextButton(
                                        onClick = { onLeaveReview(order, line) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RateReview,
                                            contentDescription = null,
                                            tint = TavenIndigo,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.leaveReviewBtn, color = TavenIndigo)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = TavenOutlineLight)

            // Bottom action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (order.statusEnum == OrderStatus.PENDING) {
                    OutlinedButton(
                        onClick = { onCancelOrder(order.id) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(strings.cancelOrder, color = MaterialTheme.colorScheme.error)
                    }
                } else if (order.statusEnum == OrderStatus.DELIVERED && onLeaveReview != null && order.items.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { onLeaveReview(order, order.items.first()) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TavenIndigo.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("order_leave_review_${order.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RateReview,
                            contentDescription = null,
                            tint = TavenIndigo,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.leaveReviewBtn, color = TavenIndigo)
                    }
                } else {
                    Spacer(modifier = Modifier.width(4.dp))
                }

                if (order.items.isNotEmpty()) {
                    TextButton(
                        onClick = { showItemsExpanded = !showItemsExpanded },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("order_items_toggle_${order.id}")
                    ) {
                        Text(
                            text = if (showItemsExpanded) strings.hideDetailsBtn else strings.showItemsBtn,
                            color = TavenIndigo,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = if (showItemsExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = TavenIndigo,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminOrderDetailsSheet(
    order: OrderRecord,
    lang: AppLanguage,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onUpdateStatus: (OrderRecord, OrderStatus) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val totalUnits = remember(order.items) { order.items.sumOf { it.quantity.coerceAtLeast(1L) } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${strings.orderWord} ${order.orderNumber.ifBlank { order.id }}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = {
                                val text = order.orderNumber.ifBlank { order.id }
                                clipboardManager.setText(AnnotatedString(text))
                                onMessage(strings.copiedToast)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = strings.copyOrderNumberCd,
                                tint = TavenIndigo,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = "ID: ${order.id}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TavenMutedText
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OrderStatusChip(status = order.statusEnum, strings = strings)
                Text(
                    text = formatTimestamp(order.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = TavenMutedText
                )
            }

            // Customer block
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TavenSurfaceSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(strings.orderRecipientTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    DetailLine(strings.fullNameLabel, order.customerName.ifBlank { "—" })
                    DetailLine(strings.phoneLabel, order.customerPhone.ifBlank { "—" })
                    DetailLine("User ID", order.userId.ifBlank { "—" })
                    if (order.customerPhone.isNotBlank()) {
                        Button(
                            onClick = {
                                val cleanPhone = order.customerPhone.replace(Regex("[^+0-9]"), "")
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone")))
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TavenIndigo, contentColor = TavenWhite),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(order.customerPhone)
                        }
                    }
                }
            }

            // Delivery & Payment block
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TavenSurfaceSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(strings.deliveryMethodTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    DetailLine(
                        strings.deliveryMethodTitle,
                        if (order.deliveryMethod.equals(DeliveryMethod.PICKUP.code, ignoreCase = true)) strings.storePickup else strings.homeDelivery
                    )
                    DetailLine(strings.cityLabel, order.city.ifBlank { "—" })
                    DetailLine(strings.addressLabel, order.address.ifBlank { order.pickupStore.ifBlank { "—" } })
                    if (order.pickupStore.isNotBlank()) {
                        DetailLine(strings.selectStore, order.pickupStore)
                    }
                    DetailLine(
                        strings.paymentMethodTitle,
                        strings.paymentLabel(PaymentMethod.fromCode(order.paymentMethod))
                    )
                    DetailLine(strings.paymentStatusLabel, order.paymentStatus.ifBlank { "pending" })
                    if (order.comment.isNotBlank()) {
                        DetailLine(strings.orderCommentLabel, order.comment)
                    }
                    DetailLine(strings.updatedAtLabel, formatTimestamp(order.updatedAt))
                }
            }

            // Full items list with images
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${strings.orderSummary} (${strings.orderItemsCountLabel(totalUnits.toInt())})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                order.items.forEach { line ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TavenWhite,
                        border = BorderStroke(1.dp, TavenOutlineLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProductVisual(
                                imageKey = line.imageKey,
                                imageUrl = line.imageUrl,
                                contentDescription = line.localizedName(lang),
                                targetSizePx = 220,
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(TavenSurfaceSoft)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = line.localizedName(lang),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (line.brand.isNotBlank()) {
                                    Text(line.brand, style = MaterialTheme.typography.labelSmall, color = TavenIndigo)
                                }
                                Text(
                                    text = "${formatUzs(line.priceUzs, lang)} × ${line.quantity}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TavenMutedText
                                )
                            }
                            Text(
                                text = formatUzs(line.priceUzs * line.quantity, lang),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Financial summary
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TavenIndigoSoft.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DetailLine(strings.subtotal, formatUzs(order.subtotalUzs, lang))
                    DetailLine(
                        strings.deliveryFee,
                        if (order.deliveryFeeUzs <= 0L) strings.freeLabel else formatUzs(order.deliveryFeeUzs, lang)
                    )
                    HorizontalDivider(color = TavenOutlineLight)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.total, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = formatUzs(order.totalUzs, lang),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TavenIndigo
                        )
                    }
                }
            }

            // Status control right inside modal
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.changeOrderStatusLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OrderStatus.entries.forEach { st ->
                        FilterChip(
                            selected = order.statusEnum == st,
                            onClick = {
                                if (order.statusEnum != st) {
                                    onUpdateStatus(order, st)
                                }
                            },
                            label = { Text(strings.statusLabel(st)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TavenMutedText,
            modifier = Modifier.weight(0.45f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.55f)
        )
    }
}
