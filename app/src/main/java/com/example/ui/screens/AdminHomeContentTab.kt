package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.BrandItem
import com.example.data.CategoryItem
import com.example.data.FeaturedTag
import com.example.data.HomeBannerItem
import com.example.data.HomeBannerKind
import com.example.data.HomeBannerTargetType
import com.example.data.ProductItem
import com.example.ui.components.ProductVisual
import com.example.ui.components.TavenSwitch
import com.example.ui.i18n.AppStrings
import com.example.util.formatUzs

private val BannerImagePresets = listOf(
    "img_hero_taven" to "TAVEN",
    "img_cat_home_wellness" to "Wellness",
    "img_cat_cosmetics" to "Cosmetics",
    "img_cat_family_kitchen" to "Family"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminHomeContentTab(
    lang: AppLanguage,
    strings: AppStrings,
    homeBanners: List<HomeBannerItem>,
    products: List<ProductItem>,
    categories: List<CategoryItem>,
    brands: List<BrandItem>,
    onSaveBanner: (HomeBannerItem, Boolean, (Boolean) -> Unit) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onToggleProductNewArrival: (ProductItem, Boolean) -> Unit,
    onMessage: (String) -> Unit
) {
    val heroBanners = remember(homeBanners) {
        homeBanners.filter { it.kindEnum == HomeBannerKind.HERO }.sortedBy { it.sortOrder }
    }
    val announcements = remember(homeBanners) {
        homeBanners.filter { it.kindEnum == HomeBannerKind.ANNOUNCEMENT }.sortedBy { it.sortOrder }
    }

    var productQuery by remember { mutableStateOf("") }
    val filteredProducts = remember(products, productQuery) {
        val q = productQuery.trim()
        val sorted = products.sortedWith(
            compareByDescending<ProductItem> { it.featuredTag == FeaturedTag.NEW.code }
                .thenByDescending { it.popularity }
        )
        if (q.isEmpty()) sorted else sorted.filter {
            it.nameRu.contains(q, ignoreCase = true) ||
                it.nameUz.contains(q, ignoreCase = true) ||
                it.brand.contains(q, ignoreCase = true)
        }
    }
    val newCount = remember(products) { products.count { it.featuredTag == FeaturedTag.NEW.code } }

    var editorKind by remember { mutableStateOf<HomeBannerKind?>(null) }
    var editingBanner by remember { mutableStateOf<HomeBannerItem?>(null) }
    var pendingDelete by remember { mutableStateOf<HomeBannerItem?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("admin_home_content_list")
    ) {
        // 1. HERO BANNERS SECTION
        item(key = "header_hero") {
            HomeContentSectionHeader(
                icon = Icons.Rounded.ViewCarousel,
                title = strings.adminHomeHeroTitle,
                subtitle = strings.adminHomeHeroSubtitle,
                actionLabel = strings.adminAddBanner,
                actionTestTag = "admin_add_hero_banner_btn",
                onAction = {
                    editingBanner = null
                    editorKind = HomeBannerKind.HERO
                }
            )
        }

        if (heroBanners.isEmpty()) {
            item(key = "empty_hero") {
                EmptyHomeSectionCard(text = strings.adminNoHeroBanners)
            }
        } else {
            items(heroBanners, key = { "hero_${it.id}" }) { banner ->
                AdminBannerCard(
                    banner = banner,
                    lang = lang,
                    strings = strings,
                    categories = categories,
                    products = products,
                    onToggleActive = { active ->
                        onSaveBanner(banner.copy(active = active), false) { ok ->
                            if (ok) onMessage(strings.adminBannerSavedMsg)
                        }
                    },
                    onEdit = {
                        editingBanner = banner
                        editorKind = HomeBannerKind.HERO
                    },
                    onDelete = { pendingDelete = banner }
                )
            }
        }

        item(key = "div_announcements") {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        }

        // 2. ANNOUNCEMENTS SECTION
        item(key = "header_announcements") {
            HomeContentSectionHeader(
                icon = Icons.Rounded.Campaign,
                title = strings.adminHomeAnnouncementsTitle,
                subtitle = strings.adminHomeAnnouncementsSubtitle,
                actionLabel = strings.adminAddAnnouncement,
                actionTestTag = "admin_add_announcement_btn",
                onAction = {
                    editingBanner = null
                    editorKind = HomeBannerKind.ANNOUNCEMENT
                }
            )
        }

        if (announcements.isEmpty()) {
            item(key = "empty_announcements") {
                EmptyHomeSectionCard(text = strings.adminNoAnnouncements)
            }
        } else {
            items(announcements, key = { "ann_${it.id}" }) { ann ->
                AdminBannerCard(
                    banner = ann,
                    lang = lang,
                    strings = strings,
                    categories = categories,
                    products = products,
                    onToggleActive = { active ->
                        onSaveBanner(ann.copy(active = active), false) { ok ->
                            if (ok) onMessage(strings.adminBannerSavedMsg)
                        }
                    },
                    onEdit = {
                        editingBanner = ann
                        editorKind = HomeBannerKind.ANNOUNCEMENT
                    },
                    onDelete = { pendingDelete = ann }
                )
            }
        }

        item(key = "div_new_arrivals") {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        }

        // 3. NEW ARRIVALS CURATION SECTION
        item(key = "header_new_arrivals") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NewReleases,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.adminHomeNewArrivalsTitle} ($newCount)",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = strings.adminHomeNewArrivalsSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedTextField(
                    value = productQuery,
                    onValueChange = { productQuery = it },
                    placeholder = { Text(strings.adminSearchProductsHint) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_new_arrivals_search_input")
                )
            }
        }

        items(
            items = filteredProducts,
            key = { "new_pick_${it.id}" },
            contentType = { "admin_new_arrival_row" }
        ) { prod ->
            val isNewArrival = prod.featuredTag == FeaturedTag.NEW.code
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isNewArrival) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isNewArrival) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.outlineVariant
                )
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
                        contentDescription = prod.localizedName(lang),
                        targetSizePx = 160,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = prod.localizedName(lang),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${prod.brand} • ${formatUzs(prod.priceUzs, lang)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TavenSwitch(
                        checked = isNewArrival,
                        onCheckedChange = { checked ->
                            onToggleProductNewArrival(prod, checked)
                        },
                        modifier = Modifier.testTag("admin_new_toggle_${prod.id}")
                    )
                }
            }
        }
    }

    val activeEditorKind = editorKind
    if (activeEditorKind != null) {
        HomeBannerEditorDialog(
            kind = activeEditorKind,
            existingBanner = editingBanner,
            defaultSortOrder = if (activeEditorKind == HomeBannerKind.HERO) {
                (heroBanners.size + 1).toLong()
            } else {
                (announcements.size + 1).toLong()
            },
            lang = lang,
            strings = strings,
            categories = categories,
            brands = brands,
            products = products,
            onDismiss = {
                editorKind = null
                editingBanner = null
            },
            onSave = { item, isNew ->
                onSaveBanner(item, isNew) { ok ->
                    if (ok) {
                        onMessage(strings.adminBannerSavedMsg)
                        editorKind = null
                        editingBanner = null
                    }
                }
            }
        )
    }

    val bannerToDelete = pendingDelete
    if (bannerToDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(strings.adminBannerDeleteConfirmTitle) },
            text = { Text(strings.adminBannerDeleteConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBanner(bannerToDelete.id)
                        onMessage(strings.adminBannerDeletedMsg)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("admin_confirm_delete_banner_btn")
                ) {
                    Text(strings.adminDelete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun HomeContentSectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    actionTestTag: String,
    onAction: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        OutlinedButton(
            onClick = onAction,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag(actionTestTag)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(actionLabel)
        }
    }
}

@Composable
private fun EmptyHomeSectionCard(text: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
private fun AdminBannerCard(
    banner: HomeBannerItem,
    lang: AppLanguage,
    strings: AppStrings,
    categories: List<CategoryItem>,
    products: List<ProductItem>,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val targetLabel = remember(banner.targetType, banner.targetValue, categories, products, lang, strings) {
        when (banner.targetTypeEnum) {
            HomeBannerTargetType.CATALOG -> strings.adminBannerTargetCatalog
            HomeBannerTargetType.CATEGORY -> {
                val catName = categories.firstOrNull { it.id == banner.targetValue }?.localizedName(lang)
                "${strings.adminBannerTargetCategory}: ${catName ?: banner.targetValue}"
            }
            HomeBannerTargetType.BRAND -> "${strings.adminBannerTargetBrand}: ${banner.targetValue}"
            HomeBannerTargetType.PRODUCT -> {
                val prodName = products.firstOrNull { it.id == banner.targetValue }?.localizedName(lang)
                "${strings.adminBannerTargetProduct}: ${prodName ?: banner.targetValue}"
            }
            HomeBannerTargetType.URL -> "${strings.adminBannerTargetUrl}: ${banner.targetValue}"
            HomeBannerTargetType.NONE -> strings.adminBannerTargetNone
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.testTag("admin_banner_card_${banner.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (banner.kindEnum == HomeBannerKind.HERO) {
                    ProductVisual(
                        imageKey = banner.imageKey,
                        imageUrl = banner.imageUrl,
                        contentDescription = banner.localizedTitle(lang),
                        targetSizePx = 220,
                        modifier = Modifier
                            .size(width = 84.dp, height = 60.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = banner.localizedTitle(lang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (banner.localizedSubtitle(lang).isNotBlank()) {
                        Text(
                            text = banner.localizedSubtitle(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "#${banner.sortOrder} • $targetLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TavenSwitch(
                        checked = banner.active,
                        onCheckedChange = onToggleActive,
                        modifier = Modifier.testTag("admin_banner_active_switch_${banner.id}")
                    )
                    Text(
                        text = strings.adminBannerActiveLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("admin_edit_banner_${banner.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = if (banner.kindEnum == HomeBannerKind.HERO) {
                                strings.adminEditBanner
                            } else {
                                strings.adminEditAnnouncement
                            }
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("admin_delete_banner_${banner.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.adminDelete,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeBannerEditorDialog(
    kind: HomeBannerKind,
    existingBanner: HomeBannerItem?,
    defaultSortOrder: Long,
    lang: AppLanguage,
    strings: AppStrings,
    categories: List<CategoryItem>,
    brands: List<BrandItem>,
    products: List<ProductItem>,
    onDismiss: () -> Unit,
    onSave: (HomeBannerItem, Boolean) -> Unit
) {
    val isNew = existingBanner == null
    var titleRu by remember(existingBanner) { mutableStateOf(existingBanner?.titleRu.orEmpty()) }
    var titleUz by remember(existingBanner) { mutableStateOf(existingBanner?.titleUz.orEmpty()) }
    var subtitleRu by remember(existingBanner) { mutableStateOf(existingBanner?.subtitleRu.orEmpty()) }
    var subtitleUz by remember(existingBanner) { mutableStateOf(existingBanner?.subtitleUz.orEmpty()) }
    var ctaRu by remember(existingBanner) { mutableStateOf(existingBanner?.ctaLabelRu.orEmpty()) }
    var ctaUz by remember(existingBanner) { mutableStateOf(existingBanner?.ctaLabelUz.orEmpty()) }
    var imageKey by remember(existingBanner) { mutableStateOf(existingBanner?.imageKey ?: "img_hero_botanical") }
    var imageUrl by remember(existingBanner) { mutableStateOf(existingBanner?.imageUrl.orEmpty()) }
    var targetType by remember(existingBanner) { mutableStateOf(existingBanner?.targetTypeEnum ?: HomeBannerTargetType.CATALOG) }
    var targetValue by remember(existingBanner) { mutableStateOf(existingBanner?.targetValue.orEmpty()) }
    var sortOrderText by remember(existingBanner) {
        mutableStateOf((existingBanner?.sortOrder ?: defaultSortOrder).toString())
    }
    var active by remember(existingBanner) { mutableStateOf(existingBanner?.active ?: true) }
    var urlError by remember { mutableStateOf(false) }

    val dialogTitle = when {
        kind == HomeBannerKind.HERO && isNew -> strings.adminAddBanner
        kind == HomeBannerKind.HERO -> strings.adminEditBanner
        isNew -> strings.adminAddAnnouncement
        else -> strings.adminEditAnnouncement
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titleRu,
                    onValueChange = { titleRu = it.take(120) },
                    label = { Text(strings.adminBannerTitleRu) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_editor_title_ru")
                )
                OutlinedTextField(
                    value = titleUz,
                    onValueChange = { titleUz = it.take(120) },
                    label = { Text(strings.adminBannerTitleUz) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_editor_title_uz")
                )
                OutlinedTextField(
                    value = subtitleRu,
                    onValueChange = { subtitleRu = it.take(300) },
                    label = { Text(strings.adminBannerSubtitleRu) },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_editor_subtitle_ru")
                )
                OutlinedTextField(
                    value = subtitleUz,
                    onValueChange = { subtitleUz = it.take(300) },
                    label = { Text(strings.adminBannerSubtitleUz) },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_editor_subtitle_uz")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = ctaRu,
                        onValueChange = { ctaRu = it.take(60) },
                        label = { Text(strings.adminBannerCtaRu) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ctaUz,
                        onValueChange = { ctaUz = it.take(60) },
                        label = { Text(strings.adminBannerCtaUz) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (kind == HomeBannerKind.HERO) {
                    Text(
                        text = strings.adminBannerImagePreset,
                        style = MaterialTheme.typography.labelLarge
                    )
                    ProductVisual(
                        imageKey = imageKey,
                        imageUrl = imageUrl.trim().takeIf { it.startsWith("https://", ignoreCase = true) },
                        contentDescription = titleRu.ifBlank { dialogTitle },
                        targetSizePx = 420,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BannerImagePresets.forEach { (key, label) ->
                            FilterChip(
                                selected = imageKey == key,
                                onClick = { imageKey = key },
                                label = { Text(label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = {
                            imageUrl = it.take(600)
                            urlError = false
                        },
                        label = { Text(strings.adminBannerImageUrl) },
                        isError = urlError,
                        supportingText = if (urlError) {
                            { Text(strings.adminBannerImageUrlInvalid) }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = strings.adminBannerTargetLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val targetOptions = listOf(
                        HomeBannerTargetType.CATALOG to strings.adminBannerTargetCatalog,
                        HomeBannerTargetType.CATEGORY to strings.adminBannerTargetCategory,
                        HomeBannerTargetType.BRAND to strings.adminBannerTargetBrand,
                        HomeBannerTargetType.PRODUCT to strings.adminBannerTargetProduct
                    )
                    targetOptions.forEach { (option, label) ->
                        FilterChip(
                            selected = targetType == option,
                            onClick = {
                                targetType = option
                                if (option == HomeBannerTargetType.CATALOG) {
                                    targetValue = ""
                                }
                            },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                when (targetType) {
                    HomeBannerTargetType.CATEGORY -> FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = targetValue == cat.id,
                                onClick = { targetValue = cat.id },
                                label = { Text(cat.localizedName(lang), maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    HomeBannerTargetType.BRAND -> FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        brands.forEach { b ->
                            FilterChip(
                                selected = targetValue.equals(b.name, ignoreCase = true),
                                onClick = { targetValue = b.name },
                                label = { Text(b.name, maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    HomeBannerTargetType.PRODUCT -> FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        products.take(12).forEach { prod ->
                            FilterChip(
                                selected = targetValue == prod.id,
                                onClick = { targetValue = prod.id },
                                label = {
                                    Text(
                                        prod.localizedName(lang),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    HomeBannerTargetType.CATALOG, HomeBannerTargetType.URL, HomeBannerTargetType.NONE -> Unit
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = sortOrderText,
                        onValueChange = { sortOrderText = it.filter(Char::isDigit).take(4) },
                        label = { Text(strings.adminBannerSortOrder) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.width(120.dp)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.adminBannerActiveLabel,
                            style = MaterialTheme.typography.bodySmall
                        )
                        TavenSwitch(
                            checked = active,
                            onCheckedChange = { active = it },
                            modifier = Modifier.testTag("banner_editor_active_switch")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedUrl = imageUrl.trim()
                    if (kind == HomeBannerKind.HERO && trimmedUrl.isNotEmpty() && !trimmedUrl.startsWith("https://", ignoreCase = true)) {
                        urlError = true
                        return@Button
                    }
                    val trimmedRu = titleRu.trim()
                    if (trimmedRu.isEmpty()) return@Button
                    val sortVal = sortOrderText.toLongOrNull()?.coerceIn(0L, 1000L) ?: defaultSortOrder
                    val sanitizedTarget = when (targetType) {
                        HomeBannerTargetType.CATALOG -> ""
                        else -> targetValue.trim().take(128)
                    }
                    val item = (existingBanner ?: HomeBannerItem()).copy(
                        kind = kind.code,
                        titleRu = trimmedRu,
                        titleUz = titleUz.trim().ifBlank { trimmedRu },
                        subtitleRu = subtitleRu.trim(),
                        subtitleUz = subtitleUz.trim().ifBlank { subtitleRu.trim() },
                        ctaLabelRu = ctaRu.trim(),
                        ctaLabelUz = ctaUz.trim().ifBlank { ctaRu.trim() },
                        imageKey = imageKey,
                        imageUrl = trimmedUrl.takeIf { kind == HomeBannerKind.HERO && it.isNotEmpty() },
                        targetType = targetType.code,
                        targetValue = sanitizedTarget,
                        sortOrder = sortVal,
                        active = active
                    )
                    onSave(item, isNew)
                },
                enabled = titleRu.isNotBlank(),
                modifier = Modifier.testTag("banner_editor_save_btn")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
