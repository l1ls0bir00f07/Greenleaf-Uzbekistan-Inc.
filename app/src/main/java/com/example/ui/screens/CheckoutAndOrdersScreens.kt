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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.CartItem
import com.example.data.DeliveryMethod
import com.example.data.GreenleafSeedData
import com.example.data.OrderLineItem
import com.example.data.OrderRecord
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.UserProfile
import com.example.ui.components.CustomerOrderCard
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.TavenPayButton
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.TavenIndigo
import com.example.ui.theme.TavenMutedText
import com.example.ui.theme.TavenOutlineLight
import com.example.ui.theme.TavenSurfaceSoft
import com.example.ui.theme.TavenWhite
import com.example.util.formatTimestamp
import com.example.util.formatUzPhoneHint
import com.example.util.formatUzs
import com.example.util.isValidUzPhone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    lang: AppLanguage,
    strings: AppStrings,
    userProfile: UserProfile?,
    selectedCity: String,
    cartItems: List<CartItem>,
    savedAddresses: List<com.example.data.SavedAddress> = userProfile?.effectiveSavedAddresses().orEmpty(),
    pickedAddress: com.example.data.SavedAddress? = null,
    onOpenMapPicker: () -> Unit = {},
    onBack: () -> Unit,
    onSubmitOrder: (
        customerName: String,
        customerPhone: String,
        city: String,
        address: String,
        deliveryMethod: DeliveryMethod,
        pickupStore: String,
        paymentMethod: PaymentMethod,
        comment: String,
        onComplete: (Result<OrderRecord>) -> Unit
    ) -> Unit,
    onOrderConfirmedNavigation: (OrderRecord) -> Unit
) {
    BackHandler(onBack = onBack)

    val defaultSaved = remember(savedAddresses, userProfile) {
        savedAddresses.firstOrNull { it.defaultAddress } ?: savedAddresses.firstOrNull()
    }
    var fullName by remember(userProfile) { mutableStateOf(userProfile?.fullName ?: "") }
    var phone by remember(userProfile) {
        mutableStateOf(userProfile?.phone?.ifBlank { "+998 " } ?: "+998 ")
    }
    var city by remember(userProfile, selectedCity, defaultSaved) {
        mutableStateOf(pickedAddress?.city ?: defaultSaved?.city ?: userProfile?.city?.ifBlank { selectedCity } ?: selectedCity)
    }
    var address by remember(userProfile, defaultSaved) {
        mutableStateOf(
            pickedAddress?.let {
                listOf(it.fullAddress, it.details).filter { s -> s.isNotBlank() }.joinToString(", ")
            } ?: defaultSaved?.let {
                listOf(it.fullAddress, it.details).filter { s -> s.isNotBlank() }.joinToString(", ")
            } ?: userProfile?.address.orEmpty()
        )
    }
    androidx.compose.runtime.LaunchedEffect(pickedAddress) {
        if (pickedAddress != null) {
            city = pickedAddress.city.ifBlank { city }
            address = listOf(pickedAddress.fullAddress, pickedAddress.details)
                .filter { it.isNotBlank() }
                .joinToString(", ")
        }
    }
    var deliveryMethod by remember { mutableStateOf(DeliveryMethod.DELIVERY) }
    var pickupStore by remember { mutableStateOf(GreenleafSeedData.pickupStores.first()) }
    val paymentMethod = PaymentMethod.ONLINE_PLACEHOLDER
    var comment by remember { mutableStateOf("") }

    var cityMenuExpanded by remember { mutableStateOf(false) }
    var storeMenuExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var confirmedOrder by remember { mutableStateOf<OrderRecord?>(null) }

    val subtotal = remember(cartItems) { cartItems.sumOf { it.priceUzs * it.quantity } }
    val deliveryFee = if (deliveryMethod == DeliveryMethod.PICKUP || subtotal >= GreenleafSeedData.FREE_DELIVERY_THRESHOLD_UZS) {
        0L
    } else {
        GreenleafSeedData.STANDARD_DELIVERY_FEE_UZS
    }
    val total = subtotal + deliveryFee

    if (confirmedOrder != null) {
        val order = confirmedOrder!!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(26.dp),
                alpha = 0.85f,
                elevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = strings.orderSuccessTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${strings.orderNumberLabel}: ${order.orderNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                    Text(
                        text = "${strings.total}: ${formatUzs(order.totalUzs, lang)}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Button(
                        onClick = { onOrderConfirmedNavigation(order) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                    ) {
                        Text(strings.viewOrdersBtn)
                    }
                }
            }
        }
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(strings.checkoutTitle) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(strings.fullNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_name_input")
                )
            }

            item {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = formatUzPhoneHint(it) },
                    label = { Text(strings.phoneLabel) },
                    placeholder = { Text("+998 90 123 45 67") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_phone_input")
                )
            }

            item {
                ExposedDropdownMenuBox(
                    expanded = cityMenuExpanded,
                    onExpandedChange = { cityMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.cityLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cityMenuExpanded) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = cityMenuExpanded,
                        onDismissRequest = { cityMenuExpanded = false }
                    ) {
                        GreenleafSeedData.uzbekistanCities.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c) },
                                onClick = {
                                    city = c
                                    cityMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Delivery Method
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.deliveryMethodTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = deliveryMethod == DeliveryMethod.DELIVERY,
                            onClick = { deliveryMethod = DeliveryMethod.DELIVERY },
                            leadingIcon = { Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text(strings.homeDelivery) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = deliveryMethod == DeliveryMethod.PICKUP,
                            onClick = { deliveryMethod = DeliveryMethod.PICKUP },
                            leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text(strings.storePickup) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("checkout_pickup_fargo_chip")
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.deliveryPartnerNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (deliveryMethod == DeliveryMethod.DELIVERY) {
                if (savedAddresses.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.chooseSavedAddress,
                                style = MaterialTheme.typography.labelLarge
                            )
                            androidx.compose.foundation.lazy.LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(savedAddresses.size) { idx ->
                                    val saved = savedAddresses[idx]
                                    val selected = address.contains(saved.fullAddress, ignoreCase = true) &&
                                        city.equals(saved.city, ignoreCase = true)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            city = saved.city.ifBlank { city }
                                            address = listOf(saved.fullAddress, saved.details)
                                                .filter { it.isNotBlank() }
                                                .joinToString(", ")
                                            validationError = null
                                        },
                                        label = {
                                            Text("${saved.displayLabel(lang)}: ${saved.city}")
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = address,
                            onValueChange = {
                                address = it
                                validationError = null
                            },
                            label = { Text(strings.addressLabel) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_address_input")
                        )
                        OutlinedButton(
                            onClick = onOpenMapPicker,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("checkout_open_map_button")
                        ) {
                            Text(strings.chooseOnMap)
                        }
                    }
                }
            } else {
                item {
                    ExposedDropdownMenuBox(
                        expanded = storeMenuExpanded,
                        onExpandedChange = { storeMenuExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = pickupStore,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.selectStore) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = storeMenuExpanded) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = storeMenuExpanded,
                            onDismissRequest = { storeMenuExpanded = false }
                        ) {
                            GreenleafSeedData.pickupStores.forEach { store ->
                                DropdownMenuItem(
                                    text = { Text(store) },
                                    onClick = {
                                        pickupStore = store
                                        storeMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Payment Method (online card only)
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            strings.paymentMethodTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("checkout_payment_online_only"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CreditCard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.paymentLabel(PaymentMethod.ONLINE_PLACEHOLDER),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            RadioButton(
                                selected = true,
                                onClick = null
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.onlinePaymentNotice,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text(strings.orderCommentLabel) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Order Summary
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(strings.orderSummary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        cartItems.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${item.localizedName(lang)} × ${item.quantity}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = formatUzs(item.priceUzs * item.quantity, lang),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        HorizontalDivider()
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.deliveryFee, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(if (deliveryFee == 0L) strings.freeLabel else formatUzs(deliveryFee, lang))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.total, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = formatUzs(total, lang),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (validationError != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = validationError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                TavenPayButton(
                    text = strings.confirmOrderBtn,
                    enabled = cartItems.isNotEmpty(),
                    isLoading = isSubmitting,
                    onClick = {
                        validationError = when {
                            fullName.trim().length < 2 -> strings.fullNameLabel
                            !isValidUzPhone(phone) -> strings.phoneLabel
                            deliveryMethod == DeliveryMethod.DELIVERY && (city.isBlank() || address.trim().length < 5) -> strings.checkoutAddressRequired
                            else -> null
                        }
                        if (validationError != null) return@TavenPayButton

                        isSubmitting = true
                        onSubmitOrder(
                            fullName,
                            phone,
                            city,
                            if (deliveryMethod == DeliveryMethod.DELIVERY) address else pickupStore,
                            deliveryMethod,
                            if (deliveryMethod == DeliveryMethod.PICKUP) pickupStore else "",
                            paymentMethod,
                            comment
                        ) { result ->
                            isSubmitting = false
                            result.onSuccess { confirmedOrder = it }
                            result.onFailure { validationError = it.localizedMessage ?: "Order failed" }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_order_button")
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersHistoryScreen(
    lang: AppLanguage,
    strings: AppStrings,
    orders: List<OrderRecord>,
    onBack: () -> Unit,
    onCancelOrder: (String) -> Unit,
    onLeaveReview: ((OrderRecord, OrderLineItem) -> Unit)? = null,
    onMessage: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    // 0 = Активные, 1 = Все (matches reference screenshot default on Все or Active when present)
    val activeOrders = remember(orders) {
        orders.filter { it.statusEnum != OrderStatus.DELIVERED && it.statusEnum != OrderStatus.CANCELLED }
    }
    var selectedTab by remember { mutableIntStateOf(if (activeOrders.isNotEmpty()) 0 else 1) }
    val visibleOrders = if (selectedTab == 0) activeOrders else orders

    Scaffold(
        containerColor = TavenSurfaceSoft,
        topBar = {
            Column(modifier = Modifier.background(TavenWhite)) {
                TopAppBar(
                    title = {
                        Text(
                            text = strings.orderHistory,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = TavenWhite,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        0 to strings.ordersTabActive,
                        1 to strings.ordersTabAll
                    ).forEach { (idx, label) ->
                        val isSelected = selectedTab == idx
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { selectedTab = idx }
                                .testTag("orders_tab_$idx"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) TavenIndigo else TavenMutedText
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isSelected) 2.5.dp else 1.dp)
                                    .background(if (isSelected) TavenIndigo else TavenOutlineLight)
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (visibleOrders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (selectedTab == 0 && orders.isNotEmpty()) strings.noActiveOrders else strings.noOrdersYet,
                    style = MaterialTheme.typography.titleMedium,
                    color = TavenMutedText,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = visibleOrders,
                    key = { it.id.ifBlank { it.orderNumber } },
                    contentType = { "order_card" }
                ) { order ->
                    CustomerOrderCard(
                        order = order,
                        lang = lang,
                        strings = strings,
                        onCopyOrderNumber = { onMessage(strings.copiedToast) },
                        onCancelOrder = onCancelOrder,
                        onLeaveReview = onLeaveReview
                    )
                }
            }
        }
    }
}
