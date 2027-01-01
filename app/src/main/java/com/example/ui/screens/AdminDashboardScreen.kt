package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.BrandItem
import com.example.data.CategoryItem
import com.example.data.HomeBannerItem
import com.example.data.OrderRecord
import com.example.data.OrderStatus
import com.example.data.ProductItem
import com.example.data.UserProfile
import com.example.ui.components.AdminOrderDetailsSheet
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ObserveScrollForBackdrop
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.ProductVisual
import com.example.ui.components.liquidBackdropSource
import com.example.ui.components.rememberLiquidBackdropState
import com.example.ui.components.TavenSwitch
import com.example.ui.i18n.AppStrings
import com.example.util.ReportExporter
import com.example.util.formatTimestamp
import com.example.util.formatUzs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    lang: AppLanguage,
    strings: AppStrings,
    products: List<ProductItem>,
    categories: List<CategoryItem>,
    brands: List<BrandItem>,
    orders: List<OrderRecord>,
    customers: List<UserProfile>,
    homeBanners: List<HomeBannerItem> = emptyList(),
    isSuperAdmin: Boolean = false,
    onBack: () -> Unit,
    onSeedCatalog: () -> Unit,
    onSaveProduct: (ProductItem, Boolean, (Boolean) -> Unit) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onSaveCategory: (CategoryItem, Boolean, (Boolean) -> Unit) -> Unit,
    onSaveBrand: (BrandItem, Boolean, (Boolean) -> Unit) -> Unit,
    onSaveHomeBanner: (HomeBannerItem, Boolean, (Boolean) -> Unit) -> Unit = { _, _, done -> done(false) },
    onDeleteHomeBanner: (String) -> Unit = {},
    onToggleProductNewArrival: (ProductItem, Boolean) -> Unit = { _, _ -> },
    onUpdateOrderStatus: (OrderRecord, OrderStatus) -> Unit,
    onToggleCustomerAdmin: (UserProfile, Boolean) -> Unit,
    onMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingProduct by remember { mutableStateOf<ProductItem?>(null) }
    var showCreateProduct by remember { mutableStateOf(false) }
    var showAddCategory by remember { mutableStateOf(false) }
    var showAddBrand by remember { mutableStateOf(false) }
    var selectedOrderForDetails by remember { mutableStateOf<OrderRecord?>(null) }

    val analytics = remember(orders, products, categories, customers, lang) {
        ReportExporter.computeAnalytics(orders, products, categories, customers, lang)
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    ReportExporter.writePdfReport(stream, analytics, orders, products, lang)
                }
                onMessage("PDF exported")
            } catch (e: Exception) {
                onMessage(e.localizedMessage ?: "PDF export error")
            }
        }
    }

    val excelExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    ReportExporter.writeExcelCsvReport(stream, analytics, orders, products, customers)
                }
                onMessage("Excel CSV exported")
            } catch (e: Exception) {
                onMessage(e.localizedMessage ?: "Excel export error")
            }
        }
    }

    val tabs = listOf(
        strings.adminTabAnalytics,
        strings.adminTabInventory,
        strings.adminTabOrders,
        strings.adminTabCustomers,
        strings.adminTabCatalogMeta,
        strings.adminTabHomeContent,
        strings.adminTabPromos
    )

    val adminBackdrop = rememberLiquidBackdropState()
    val inventoryListState = rememberLazyListState()
    ObserveScrollForBackdrop(inventoryListState, adminBackdrop)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(strings.adminTitle)
                        Text(
                            text = if (isSuperAdmin) strings.roleSuperAdminBadge else strings.roleAdminBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onSeedCatalog) {
                        Icon(Icons.Rounded.CloudSync, contentDescription = strings.seedCatalogBtn)
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab == 1) {
                LiquidGlassSurface(
                    onClick = { showCreateProduct = true },
                    shape = RoundedCornerShape(18.dp),
                    alpha = 0.84f,
                    blurRadius = 14.dp,
                    backdropState = adminBackdrop,
                    elevation = 8.dp,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("admin_add_product_fab")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = strings.addProduct,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .liquidBackdropSource(adminBackdrop)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tabs.indices.toList()) { idx ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(tabs[idx]) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_tab_$idx")
                    )
                }
            }

            when (selectedTab) {
                // 0: ANALYTICS & EXPORTS
                0 -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { pdfExportLauncher.launch("taven_analytics_report.pdf") },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("export_pdf_button")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.exportPdf)
                            }
                            Button(
                                onClick = { excelExportLauncher.launch("taven_report_excel.csv") },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("export_excel_button")
                            ) {
                                Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.exportExcel)
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiCard(
                                title = "Выручка / Tushum",
                                value = formatUzs(analytics.totalRevenueUzs, lang),
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                title = "Средний чек",
                                value = formatUzs(analytics.averageOrderValueUzs, lang),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiCard(
                                title = "Активные заказы",
                                value = analytics.activeOrdersCount.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                title = "Клиенты",
                                value = analytics.totalCustomersCount.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                title = "Мало (<=10)",
                                value = analytics.lowStockProductsCount.toString(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Order Status Canvas Bar Chart
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Воронка заказов / Buyurtmalar",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val maxCount = (analytics.ordersByStatus.values.maxOrNull() ?: 1).coerceAtLeast(1)
                                val primaryColor = MaterialTheme.colorScheme.primary
                                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                                val entries = OrderStatus.entries

                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(130.dp)
                                ) {
                                    val barWidth = size.width / (entries.size * 1.8f)
                                    val gap = (size.width - barWidth * entries.size) / (entries.size + 1)
                                    entries.forEachIndexed { idx, status ->
                                        val count = analytics.ordersByStatus[status] ?: 0
                                        val x = gap + idx * (barWidth + gap)
                                        drawRoundRect(
                                            color = trackColor,
                                            topLeft = Offset(x, 0f),
                                            size = Size(barWidth, size.height),
                                            cornerRadius = CornerRadius(14f, 14f)
                                        )
                                        val ratio = count.toFloat() / maxCount.toFloat()
                                        val h = (size.height * ratio).coerceAtLeast(if (count > 0) 16f else 4f)
                                        drawRoundRect(
                                            color = primaryColor,
                                            topLeft = Offset(x, size.height - h),
                                            size = Size(barWidth, h),
                                            cornerRadius = CornerRadius(14f, 14f)
                                        )
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    entries.forEach { st ->
                                        Text(
                                            text = "${strings.statusLabel(st)}: ${analytics.ordersByStatus[st] ?: 0}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Revenue by Category
                    if (analytics.revenueByCategory.isNotEmpty()) {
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
                                    Text(
                                        text = "Продажи по категориям",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    analytics.revenueByCategory.forEach { (catName, rev) ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(catName, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                text = formatUzs(rev, lang),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 1: INVENTORY MANAGEMENT
                1 -> LazyColumn(
                    state = inventoryListState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = products,
                        key = { it.id },
                        contentType = { "admin_product_row" }
                    ) { prod ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProductVisual(
                                    imageKey = prod.imageKey,
                                    imageUrl = prod.imageUrl,
                                    contentDescription = null,
                                    targetSizePx = 200,
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${prod.brand} • ${prod.localizedName(lang)}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${formatUzs(prod.priceUzs, lang)} • ${prod.stock} ${strings.pcs}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (prod.stock <= 10L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { editingProduct = prod }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.editProduct)
                                }
                                IconButton(onClick = { onDeleteProduct(prod.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                // 2: ORDERS MANAGEMENT
                2 -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = orders,
                        key = { it.id.ifBlank { it.orderNumber } },
                        contentType = { "admin_order_row" }
                    ) { order ->
                        val totalUnits = remember(order.items) {
                            order.items.sumOf { it.quantity.coerceAtLeast(1L) }.toInt()
                        }
                        Surface(
                            onClick = { selectedOrderForDetails = order },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_order_card_${order.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = order.orderNumber.ifBlank { order.id },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${order.customerName.ifBlank { "—" }} • ${order.customerPhone.ifBlank { "—" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = formatTimestamp(order.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OrderStatusChip(status = order.statusEnum, strings = strings)
                                }
                                Text(
                                    text = "${listOf(order.city, order.address.ifBlank { order.pickupStore }).filter { it.isNotBlank() }.joinToString(", ")} • ${formatUzs(order.totalUzs, lang)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.orderItemsCountLabel(totalUnits),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${strings.moreDetailsBtn} →",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OrderStatus.entries.forEach { st ->
                                        FilterChip(
                                            selected = order.statusEnum == st,
                                            onClick = {
                                                if (order.statusEnum != st) {
                                                    onUpdateOrderStatus(order, st)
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

                // 3: CUSTOMER DATABASE & RBAC (Strictly SUPER_ADMIN Only)
                3 -> if (!isSuperAdmin) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("admin_rbac_restricted_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.roleAdminBadge,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = strings.adminCannotEditRolesHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            items = customers,
                            key = { it.userId.ifBlank { it.id } },
                            contentType = { "admin_customer_row" }
                        ) { cust ->
                            val isTargetSuperAdmin = cust.userRole == com.example.data.UserRole.SUPER_ADMIN ||
                                cust.email.equals(com.example.data.GreenleafSeedData.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
                            val isCustAdmin = cust.userRole == com.example.data.UserRole.ADMIN
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    com.example.ui.components.UserAvatar(
                                        displayName = cust.fullName.ifBlank { cust.email.ifBlank { cust.userId } },
                                        avatarUrl = cust.avatarUrl,
                                        size = 46.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cust.fullName.ifBlank { cust.email }, style = MaterialTheme.typography.titleMedium)
                                        Text(cust.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = "${cust.city} • ${cust.ordersCount} зак. • ${formatUzs(cust.totalSpentUzs, lang)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (isTargetSuperAdmin) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = strings.roleSuperAdminBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier
                                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                                        .testTag("super_admin_locked_badge_${cust.userId}")
                                                )
                                            }
                                            Text(
                                                text = strings.superAdminProtectedHint,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    } else {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = if (isCustAdmin) strings.roleAdminBadge else strings.roleCustomerBadge,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                            TavenSwitch(
                                                checked = isCustAdmin,
                                                onCheckedChange = { makeAdmin ->
                                                    onToggleCustomerAdmin(cust, makeAdmin)
                                                },
                                                modifier = Modifier.testTag("role_switch_${cust.userId}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4: CATEGORIES & BRANDS MANAGEMENT
                4 -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.categoriesTitle, style = MaterialTheme.typography.titleLarge)
                            Button(
                                onClick = { showAddCategory = true },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(strings.addProduct.substringBefore(" "))
                            }
                        }
                    }
                    items(categories, key = { it.id }) { cat ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat.nameRu, style = MaterialTheme.typography.titleSmall)
                                    Text(cat.nameUz, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TavenSwitch(
                                    checked = cat.active,
                                    onCheckedChange = { active ->
                                        onSaveCategory(cat.copy(active = active), false) {}
                                    }
                                )
                            }
                        }
                    }

                    item {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.popularBrands, style = MaterialTheme.typography.titleLarge)
                            Button(
                                onClick = { showAddBrand = true },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(strings.brandFilter)
                            }
                        }
                    }
                    items(brands, key = { it.id }) { b ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(b.name, style = MaterialTheme.typography.titleSmall)
                                    Text(b.localizedTagline(lang), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TavenSwitch(
                                    checked = b.active,
                                    onCheckedChange = { active ->
                                        onSaveBrand(b.copy(active = active), false) {}
                                    }
                                )
                            }
                        }
                    }
                }

                // 5: HOME SCREEN CUSTOMIZATION (HERO BANNERS, ANNOUNCEMENTS, NEW ARRIVALS)
                5 -> AdminHomeContentTab(
                    lang = lang,
                    strings = strings,
                    homeBanners = homeBanners,
                    products = products,
                    categories = categories,
                    brands = brands,
                    onSaveBanner = onSaveHomeBanner,
                    onDeleteBanner = onDeleteHomeBanner,
                    onToggleProductNewArrival = onToggleProductNewArrival,
                    onMessage = onMessage
                )

                // 6: STARTUP PROMO BANNERS CONSTRUCTOR & EDITOR
                6 -> AdminPromoBannersTab(
                    lang = lang,
                    strings = strings,
                    homeBanners = homeBanners,
                    products = products,
                    categories = categories,
                    brands = brands,
                    onSaveBanner = onSaveHomeBanner,
                    onDeleteBanner = onDeleteHomeBanner,
                    onMessage = onMessage
                )
            }
        }
    }

    // Live Order Details bottom sheet for admins
    selectedOrderForDetails?.let { opened ->
        val liveOrder = orders.firstOrNull { it.id == opened.id && opened.id.isNotBlank() } ?: opened
        AdminOrderDetailsSheet(
            order = liveOrder,
            lang = lang,
            strings = strings,
            onDismiss = { selectedOrderForDetails = null },
            onUpdateStatus = onUpdateOrderStatus,
            onMessage = onMessage
        )
    }

    if (showCreateProduct || editingProduct != null) {
        AdminProductEditorDialog(
            existingProduct = editingProduct,
            categories = categories,
            brands = brands,
            lang = lang,
            strings = strings,
            onDismiss = {
                showCreateProduct = false
                editingProduct = null
            },
            onSave = { item, isNew ->
                onSaveProduct(item, isNew) { ok ->
                    if (ok) {
                        showCreateProduct = false
                        editingProduct = null
                    }
                }
            }
        )
    }

    if (showAddCategory) {
        var nameRu by remember { mutableStateOf("") }
        var nameUz by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCategory = false },
            title = { Text(strings.categoriesTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nameRu, onValueChange = { nameRu = it }, label = { Text("Название (RU)") })
                    OutlinedTextField(value = nameUz, onValueChange = { nameUz = it }, label = { Text("Nomi (UZ)") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameRu.isNotBlank()) {
                            onSaveCategory(
                                CategoryItem(
                                    nameRu = nameRu.trim(),
                                    nameUz = nameUz.trim().ifBlank { nameRu.trim() },
                                    sortOrder = (categories.size + 1).toLong()
                                ),
                                true
                            ) { showAddCategory = false }
                        }
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategory = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showAddBrand) {
        var brandName by remember { mutableStateOf("") }
        var taglineRu by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddBrand = false },
            title = { Text(strings.brandFilter) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = brandName, onValueChange = { brandName = it }, label = { Text("Brand Name") })
                    OutlinedTextField(value = taglineRu, onValueChange = { taglineRu = it }, label = { Text("Описание") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (brandName.isNotBlank()) {
                            onSaveBrand(
                                BrandItem(
                                    name = brandName.trim().uppercase(),
                                    taglineRu = taglineRu.trim(),
                                    taglineUz = taglineRu.trim(),
                                    sortOrder = (brands.size + 1).toLong()
                                ),
                                true
                            ) { showAddBrand = false }
                        }
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showAddBrand = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
