package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.WebStories
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.AppLanguage
import com.example.data.BrandItem
import com.example.data.CategoryItem
import com.example.data.HomeBannerItem
import com.example.data.HomeBannerKind
import com.example.data.HomeBannerTargetType
import com.example.data.ProductItem
import com.example.data.PromoDisplayFrequency
import com.example.ui.components.ProductVisual
import com.example.ui.components.PromoBackgroundPresets
import com.example.ui.components.PromoButtonPresets
import com.example.ui.components.StartupPromoBottomSheet
import com.example.ui.components.StartupPromoMiniPreview
import com.example.ui.components.StartupPromoStoryOverlay
import com.example.ui.components.TavenColorPaletteField
import com.example.ui.components.TavenSwitch
import com.example.ui.components.parseHexColorOrDefault
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.TavenIndigo
import com.example.ui.theme.TavenIndigoSoft
import com.example.ui.theme.TavenMutedText
import com.example.ui.theme.TavenOutlineLight
import com.example.ui.theme.TavenSurfaceSoft
import com.example.ui.theme.TavenWhite
import com.example.util.ImageStorageHelper
import com.example.util.formatUzs
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private val PromoImagePresets = listOf(
    "img_hero_botanical" to "Botanical",
    "img_hero_taven" to "TAVEN",
    "img_cat_cosmetics" to "Cosmetics",
    "img_cat_home_wellness" to "Wellness",
    "img_cat_family_kitchen" to "Family"
)

private val DurationOptions = listOf(3L, 5L, 7L, 10L)

@Composable
fun AdminPromoBannersTab(
    lang: AppLanguage,
    strings: AppStrings,
    homeBanners: List<HomeBannerItem>,
    products: List<ProductItem>,
    categories: List<CategoryItem>,
    brands: List<BrandItem>,
    onSaveBanner: (HomeBannerItem, Boolean, (Boolean) -> Unit) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val promos = remember(homeBanners) {
        homeBanners
            .filter { it.kindEnum.isStartupPromo }
            .sortedBy { it.sortOrder }
    }

    var constructorDraft by remember { mutableStateOf<Pair<HomeBannerItem?, HomeBannerKind>?>(null) }
    var testPreviewBanner by remember { mutableStateOf<HomeBannerItem?>(null) }
    var pendingDelete by remember { mutableStateOf<HomeBannerItem?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("admin_promos_list")
    ) {
        item(key = "promo_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = TavenIndigo
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.adminPromosTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.adminPromosSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TavenMutedText
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { constructorDraft = null to HomeBannerKind.STARTUP_STORY },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TavenIndigo, contentColor = TavenWhite),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("admin_create_story_promo_btn")
                    ) {
                        Icon(Icons.Rounded.WebStories, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.adminCreateStoryPromo, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { constructorDraft = null to HomeBannerKind.STARTUP_SHEET },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, TavenIndigo.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("admin_create_sheet_promo_btn")
                    ) {
                        Icon(Icons.Rounded.ViewCarousel, contentDescription = null, tint = TavenIndigo, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.adminCreateSheetPromo, color = TavenIndigo, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (promos.isEmpty()) {
            item(key = "promo_empty") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = TavenSurfaceSoft,
                    border = BorderStroke(1.dp, TavenOutlineLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.adminNoPromosYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TavenMutedText,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(promos, key = { "promo_${it.id}" }) { banner ->
                AdminPromoCard(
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
                    onPreview = { testPreviewBanner = banner },
                    onEdit = { constructorDraft = banner to banner.kindEnum },
                    onDelete = { pendingDelete = banner }
                )
            }
        }
    }

    constructorDraft?.let { (existing, initialKind) ->
        PromoBannerConstructorSheet(
            existingBanner = existing,
            initialKind = initialKind,
            defaultSortOrder = (promos.size + 1).toLong(),
            lang = lang,
            strings = strings,
            products = products,
            categories = categories,
            brands = brands,
            onDismiss = { constructorDraft = null },
            onTestPreview = { draft -> testPreviewBanner = draft },
            onSave = { item, isNew, onResult ->
                onSaveBanner(item, isNew) { ok ->
                    if (ok) {
                        onMessage(strings.adminBannerSavedMsg)
                        constructorDraft = null
                    }
                    onResult(ok)
                }
            }
        )
    }

    testPreviewBanner?.let { preview ->
        if (preview.kindEnum == HomeBannerKind.STARTUP_STORY) {
            Dialog(
                onDismissRequest = { testPreviewBanner = null },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false
                )
            ) {
                StartupPromoStoryOverlay(
                    banner = preview,
                    lang = lang,
                    strings = strings,
                    autoCloseEnabled = false,
                    onDismiss = { testPreviewBanner = null },
                    onAction = { testPreviewBanner = null }
                )
            }
        } else {
            StartupPromoBottomSheet(
                banner = preview,
                lang = lang,
                strings = strings,
                onDismiss = { testPreviewBanner = null },
                onAction = { testPreviewBanner = null }
            )
        }
    }

    pendingDelete?.let { banner ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(strings.adminBannerDeleteConfirmTitle) },
            text = { Text(strings.adminBannerDeleteConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBanner(banner.id)
                        onMessage(strings.adminBannerDeletedMsg)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(strings.adminDelete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun AdminPromoCard(
    banner: HomeBannerItem,
    lang: AppLanguage,
    strings: AppStrings,
    categories: List<CategoryItem>,
    products: List<ProductItem>,
    onToggleActive: (Boolean) -> Unit,
    onPreview: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isStory = banner.kindEnum == HomeBannerKind.STARTUP_STORY
    val targetLabel = remember(banner.targetType, banner.targetValue, categories, products, lang, strings) {
        when (banner.targetTypeEnum) {
            HomeBannerTargetType.CATALOG -> strings.adminBannerTargetCatalog
            HomeBannerTargetType.CATEGORY -> categories.firstOrNull { it.id == banner.targetValue }?.localizedName(lang) ?: banner.targetValue
            HomeBannerTargetType.BRAND -> "${strings.adminBannerTargetBrand}: ${banner.targetValue}"
            HomeBannerTargetType.PRODUCT -> products.firstOrNull { it.id == banner.targetValue }?.localizedName(lang) ?: banner.targetValue
            HomeBannerTargetType.URL -> banner.targetValue
            HomeBannerTargetType.NONE -> strings.adminBannerTargetNone
        }
    }
    val freqLabel = when (banner.displayFrequencyEnum) {
        PromoDisplayFrequency.ONCE_PER_SESSION -> strings.promoFreqSession
        PromoDisplayFrequency.ONCE_PER_DAY -> strings.promoFreqDay
        PromoDisplayFrequency.ONCE_PER_USER -> strings.promoFreqOnce
        PromoDisplayFrequency.ALWAYS -> strings.promoFreqAlways
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = TavenWhite,
        border = BorderStroke(1.dp, TavenOutlineLight),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_promo_card_${banner.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 62.dp, height = 74.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(parseHexColorOrDefault(banner.bgColorHex, if (isStory) Color(0xFFDDE1FF) else TavenSurfaceSoft))
                ) {
                    ProductVisual(
                        imageKey = banner.imageKey,
                        imageUrl = banner.imageUrl,
                        contentDescription = banner.localizedTitle(lang),
                        targetSizePx = 200,
                        modifier = Modifier.matchParentSize()
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = TavenIndigoSoft
                        ) {
                            Text(
                                text = if (isStory) strings.adminCreateStoryPromo else strings.adminCreateSheetPromo,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = TavenIndigo,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "#${banner.sortOrder}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TavenMutedText
                        )
                    }
                    Text(
                        text = banner.localizedTitle(lang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${strings.promoFrequencyLabel}: $freqLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = TavenMutedText
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = TavenIndigo, modifier = Modifier.size(14.dp))
                        Text(
                            text = "${banner.localizedCta(lang).ifBlank { strings.promoDefaultCta }} → $targetLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = TavenIndigo,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(color = TavenOutlineLight)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TavenSwitch(checked = banner.active, onCheckedChange = onToggleActive)
                    Text(strings.adminBannerActiveLabel, style = MaterialTheme.typography.labelMedium, color = TavenMutedText)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPreview) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = strings.promoTestLaunchBtn, tint = TavenIndigo)
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = strings.promoConstructorEditTitle)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.adminDelete, tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PromoBannerConstructorSheet(
    existingBanner: HomeBannerItem?,
    initialKind: HomeBannerKind,
    defaultSortOrder: Long,
    lang: AppLanguage,
    strings: AppStrings,
    products: List<ProductItem>,
    categories: List<CategoryItem>,
    brands: List<BrandItem>,
    onDismiss: () -> Unit,
    onTestPreview: (HomeBannerItem) -> Unit,
    onSave: (HomeBannerItem, Boolean, (Boolean) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isNew = existingBanner == null

    var kind by remember(existingBanner, initialKind) { mutableStateOf(existingBanner?.kindEnum ?: initialKind) }
    var titleRu by remember(existingBanner) { mutableStateOf(existingBanner?.titleRu.orEmpty()) }
    var titleUz by remember(existingBanner) { mutableStateOf(existingBanner?.titleUz.orEmpty()) }
    var subtitleRu by remember(existingBanner) { mutableStateOf(existingBanner?.subtitleRu.orEmpty()) }
    var subtitleUz by remember(existingBanner) { mutableStateOf(existingBanner?.subtitleUz.orEmpty()) }
    var ctaRu by remember(existingBanner) { mutableStateOf(existingBanner?.ctaLabelRu.orEmpty().ifBlank { strings.promoDefaultCta }) }
    var ctaUz by remember(existingBanner) { mutableStateOf(existingBanner?.ctaLabelUz.orEmpty()) }
    var imageKey by remember(existingBanner) { mutableStateOf(existingBanner?.imageKey ?: "img_hero_botanical") }
    var imageUrl by remember(existingBanner) { mutableStateOf(existingBanner?.imageUrl.orEmpty()) }
    var badgeText by remember(existingBanner) { mutableStateOf(existingBanner?.badgeText.orEmpty()) }
    var priceLabel by remember(existingBanner) { mutableStateOf(existingBanner?.priceLabel.orEmpty()) }
    var oldPriceLabel by remember(existingBanner) { mutableStateOf(existingBanner?.oldPriceLabel.orEmpty()) }
    var bgColorHex by remember(existingBanner, initialKind) {
        mutableStateOf(
            existingBanner?.bgColorHex?.takeIf { it.isNotBlank() }
                ?: if (initialKind == HomeBannerKind.STARTUP_STORY) "#DDE1FF" else "#FFFFFF"
        )
    }
    var btnColorHex by remember(existingBanner, initialKind) {
        mutableStateOf(
            existingBanner?.buttonColorHex?.takeIf { it.isNotBlank() }
                ?: if (initialKind == HomeBannerKind.STARTUP_STORY) "#FFFFFF" else "#4244E6"
        )
    }
    var showDecorations by remember(existingBanner) { mutableStateOf(existingBanner?.showDecorations ?: true) }
    var durationSec by remember(existingBanner) { mutableStateOf((existingBanner?.durationSec ?: 5L).coerceIn(2L, 30L)) }
    var frequency by remember(existingBanner) { mutableStateOf(existingBanner?.displayFrequencyEnum ?: PromoDisplayFrequency.ONCE_PER_SESSION) }
    var targetType by remember(existingBanner) { mutableStateOf(existingBanner?.targetTypeEnum ?: HomeBannerTargetType.CATALOG) }
    var targetValue by remember(existingBanner) { mutableStateOf(existingBanner?.targetValue.orEmpty()) }
    var sortOrderText by remember(existingBanner) { mutableStateOf((existingBanner?.sortOrder ?: defaultSortOrder).toString()) }
    var active by remember(existingBanner) { mutableStateOf(existingBanner?.active ?: true) }
    var urlError by remember { mutableStateOf(false) }

    // Collapsible product picker state (collapsed by default)
    var productPickerExpanded by remember { mutableStateOf(false) }
    var productSearchQuery by remember { mutableStateOf("") }
    var productCategoryFilter by remember { mutableStateOf<String?>(null) }
    var productBrandFilter by remember { mutableStateOf<String?>(null) }
    var selectedProduct by remember(existingBanner, products) {
        mutableStateOf(
            if (existingBanner?.targetTypeEnum == HomeBannerTargetType.PRODUCT) {
                products.firstOrNull { it.id == existingBanner.targetValue }
            } else null
        )
    }

    // Image picker / upload state
    var isUploadingImage by remember { mutableStateOf(false) }
    var inlineError by remember { mutableStateOf<String?>(null) }
    var showAdvancedImageOptions by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isUploadingImage = true
            inlineError = null
            scope.launch {
                val tokenRefresher: suspend () -> String? = {
                    runCatching {
                        Firebase.auth.currentUser?.getIdToken(true)?.await()?.token
                    }.getOrNull()
                }
                val idToken = runCatching {
                    Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
                }.getOrNull()
                val uploadRes = ImageStorageHelper.uploadProductImageToCloud(
                    context = context,
                    sourceUri = uri,
                    backendBaseUrl = BuildConfig.GREENLEAF_BACKEND_BASE_URL,
                    idToken = idToken,
                    tokenRefresher = tokenRefresher
                )
                isUploadingImage = false
                uploadRes
                    .onSuccess { cloudUrl ->
                        imageUrl = cloudUrl
                        urlError = false
                    }
                    .onFailure { err ->
                        val detail = err.localizedMessage?.takeIf { it.isNotBlank() }
                        inlineError = if (detail != null) {
                            "${strings.promoImageUploadError}: $detail"
                        } else {
                            strings.promoImageUploadError
                        }
                    }
            }
        }
    }

    val filteredProducts = remember(products, productSearchQuery, productCategoryFilter, productBrandFilter) {
        val q = productSearchQuery.trim().lowercase()
        products.filter { prod ->
            val matchCat = productCategoryFilter == null || prod.categoryId == productCategoryFilter
            val matchBrand = productBrandFilter == null || prod.brand.equals(productBrandFilter, ignoreCase = true)
            val matchQuery = q.isEmpty() ||
                prod.nameRu.lowercase().contains(q) ||
                prod.nameUz.lowercase().contains(q) ||
                prod.brand.lowercase().contains(q) ||
                prod.id.lowercase().contains(q)
            matchCat && matchBrand && matchQuery
        }
    }

    val draft = (existingBanner ?: HomeBannerItem()).copy(
        kind = kind.code,
        titleRu = titleRu.trim(),
        titleUz = titleUz.trim().ifBlank { titleRu.trim() },
        subtitleRu = subtitleRu.trim(),
        subtitleUz = subtitleUz.trim().ifBlank { subtitleRu.trim() },
        ctaLabelRu = ctaRu.trim().ifBlank { strings.promoDefaultCta },
        ctaLabelUz = ctaUz.trim().ifBlank { ctaRu.trim().ifBlank { strings.promoDefaultCta } },
        imageKey = imageKey,
        imageUrl = imageUrl.trim().takeIf { it.isNotEmpty() },
        targetType = targetType.code,
        targetValue = when (targetType) {
            HomeBannerTargetType.CATALOG, HomeBannerTargetType.NONE -> ""
            else -> targetValue.trim().take(300)
        },
        sortOrder = sortOrderText.toLongOrNull()?.coerceIn(0L, 1000L) ?: defaultSortOrder,
        active = active,
        bgColorHex = bgColorHex,
        buttonColorHex = btnColorHex,
        badgeText = badgeText.trim().take(60),
        priceLabel = priceLabel.trim().take(40),
        oldPriceLabel = oldPriceLabel.trim().take(40),
        durationSec = durationSec,
        showDecorations = showDecorations,
        displayFrequency = frequency.code
    )

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isNew) strings.promoConstructorCreateTitle else strings.promoConstructorEditTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                }
            }

            // LIVE MINI PHONE PREVIEW
            Text(strings.promoPreviewLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            StartupPromoMiniPreview(draft = draft, lang = lang, strings = strings)

            OutlinedButton(
                onClick = { onTestPreview(draft) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = TavenIndigo)
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.promoTestLaunchBtn, color = TavenIndigo)
            }

            // Format switcher
            Text(strings.promoFormatLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = kind == HomeBannerKind.STARTUP_STORY,
                    onClick = {
                        kind = HomeBannerKind.STARTUP_STORY
                        if (bgColorHex.equals("#FFFFFF", ignoreCase = true)) bgColorHex = "#DDE1FF"
                    },
                    label = { Text(strings.promoFormatStory) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = kind == HomeBannerKind.STARTUP_SHEET,
                    onClick = {
                        kind = HomeBannerKind.STARTUP_SHEET
                        if (bgColorHex.equals("#DDE1FF", ignoreCase = true)) bgColorHex = "#FFFFFF"
                        if (btnColorHex.equals("#FFFFFF", ignoreCase = true)) btnColorHex = "#4244E6"
                    },
                    label = { Text(strings.promoFormatSheet) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                )
            }

            // COLLAPSIBLE PRODUCT PICKER (ALL PRODUCTS + SEARCH + CATEGORY/BRAND FILTER)
            if (products.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TavenSurfaceSoft,
                    border = BorderStroke(1.dp, if (productPickerExpanded) TavenIndigo.copy(alpha = 0.45f) else TavenOutlineLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { productPickerExpanded = !productPickerExpanded }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("promo_product_picker_header"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Inventory2,
                                contentDescription = null,
                                tint = TavenIndigo,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = strings.promoQuickFillProduct,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = TavenIndigoSoft
                                    ) {
                                        Text(
                                            text = "${products.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TavenIndigo,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = selectedProduct?.let {
                                        "${strings.promoSelectedProductPrefix} ${it.localizedName(lang)}"
                                    } ?: strings.promoTapToExpand,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selectedProduct != null) TavenIndigo else TavenMutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = if (productPickerExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = TavenMutedText
                            )
                        }

                        AnimatedVisibility(visible = productPickerExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HorizontalDivider(color = TavenOutlineLight)

                                OutlinedTextField(
                                    value = productSearchQuery,
                                    onValueChange = { productSearchQuery = it },
                                    placeholder = { Text(strings.promoSearchProductsHint) },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    trailingIcon = if (productSearchQuery.isNotEmpty()) {
                                        {
                                            IconButton(onClick = { productSearchQuery = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                                            }
                                        }
                                    } else null,
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("promo_product_search_input")
                                )

                                // Category filter row
                                if (categories.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        FilterChip(
                                            selected = productCategoryFilter == null && productBrandFilter == null,
                                            onClick = {
                                                productCategoryFilter = null
                                                productBrandFilter = null
                                            },
                                            label = { Text(strings.promoAllFilter) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                        categories.forEach { cat ->
                                            FilterChip(
                                                selected = productCategoryFilter == cat.id,
                                                onClick = {
                                                    productCategoryFilter = if (productCategoryFilter == cat.id) null else cat.id
                                                },
                                                label = { Text(cat.localizedName(lang), maxLines = 1) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                        brands.forEach { b ->
                                            FilterChip(
                                                selected = productBrandFilter.equals(b.name, ignoreCase = true),
                                                onClick = {
                                                    productBrandFilter = if (productBrandFilter.equals(b.name, ignoreCase = true)) null else b.name
                                                },
                                                label = { Text(b.name, maxLines = 1) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                }

                                // Bounded list of ALL matching products
                                if (filteredProducts.isEmpty()) {
                                    Text(
                                        text = strings.promoProductFillEmpty,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TavenMutedText,
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 280.dp)
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        filteredProducts.forEach { prod ->
                                            val isSelected = selectedProduct?.id == prod.id
                                            Surface(
                                                onClick = {
                                                    selectedProduct = prod
                                                    titleRu = prod.nameRu.take(120)
                                                    titleUz = prod.nameUz.ifBlank { prod.nameRu }.take(120)
                                                    badgeText = prod.brand.take(60)
                                                    priceLabel = formatUzs(prod.priceUzs, lang)
                                                    oldPriceLabel = if (prod.originalPriceUzs > prod.priceUzs) {
                                                        formatUzs(prod.originalPriceUzs, lang)
                                                    } else ""
                                                    imageKey = prod.imageKey
                                                    imageUrl = prod.imageUrl.orEmpty()
                                                    targetType = HomeBannerTargetType.PRODUCT
                                                    targetValue = prod.id
                                                    urlError = false
                                                    productPickerExpanded = false
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSelected) TavenIndigoSoft else TavenWhite,
                                                border = BorderStroke(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = if (isSelected) TavenIndigo else TavenOutlineLight
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    ProductVisual(
                                                        imageKey = prod.imageKey,
                                                        imageUrl = prod.imageUrl,
                                                        contentDescription = prod.localizedName(lang),
                                                        targetSizePx = 120,
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = prod.localizedName(lang),
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = prod.brand,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = TavenMutedText
                                                            )
                                                            Text(
                                                                text = formatUzs(prod.priceUzs, lang),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = TavenIndigo
                                                            )
                                                            if (prod.originalPriceUzs > prod.priceUzs) {
                                                                Text(
                                                                    text = formatUzs(prod.originalPriceUzs, lang),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = TavenMutedText,
                                                                    textDecoration = TextDecoration.LineThrough
                                                                )
                                                            }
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
                                }
                            }
                        }
                    }
                }
            }

            // IMAGE SOURCE PICKER (Device Gallery OR Product Card Photo OR optional URL/presets)
            Text(strings.promoImageSectionTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TavenSurfaceSoft,
                border = BorderStroke(1.dp, TavenOutlineLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProductVisual(
                            imageKey = imageKey,
                            imageUrl = imageUrl.ifBlank { null },
                            contentDescription = titleRu,
                            targetSizePx = 220,
                            modifier = Modifier
                                .size(74.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TavenWhite)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isUploadingImage,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TavenIndigo, contentColor = TavenWhite),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("promo_pick_gallery_btn")
                            ) {
                                if (isUploadingImage) {
                                    CircularProgressIndicator(
                                        color = TavenWhite,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (lang == AppLanguage.UZ) "Yuklanmoqda..." else "Загрузка...")
                                } else {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.promoPickFromGallery, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            val productPhotoUrl = selectedProduct?.imageUrl?.takeIf { it.isNotBlank() }
                            if (selectedProduct != null) {
                                OutlinedButton(
                                    onClick = {
                                        selectedProduct?.let { p ->
                                            imageKey = p.imageKey
                                            imageUrl = p.imageUrl.orEmpty()
                                            urlError = false
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (productPhotoUrl != null) strings.promoUseProductPhoto else selectedProduct!!.localizedName(lang),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Collapsible presets & HTTPS link
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAdvancedImageOptions = !showAdvancedImageOptions }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.promoMorePresetsLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = TavenMutedText
                        )
                        Icon(
                            imageVector = if (showAdvancedImageOptions) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = TavenMutedText
                        )
                    }
                    AnimatedVisibility(visible = showAdvancedImageOptions) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                PromoImagePresets.forEach { (key, label) ->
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
                                supportingText = if (urlError) ({ Text(strings.adminBannerImageUrlInvalid) }) else null,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Copy fields
            OutlinedTextField(
                value = titleRu,
                onValueChange = { titleRu = it.take(120) },
                label = { Text(strings.adminBannerTitleRu) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("promo_title_ru_input")
            )
            OutlinedTextField(
                value = titleUz,
                onValueChange = { titleUz = it.take(120) },
                label = { Text(strings.adminBannerTitleUz) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = subtitleRu,
                onValueChange = { subtitleRu = it.take(300) },
                label = { Text(strings.adminBannerSubtitleRu) },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = subtitleUz,
                onValueChange = { subtitleUz = it.take(300) },
                label = { Text(strings.adminBannerSubtitleUz) },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

            // Optional price tag & badge
            OutlinedTextField(
                value = badgeText,
                onValueChange = { badgeText = it.take(60) },
                label = { Text(strings.promoBadgeLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = priceLabel,
                    onValueChange = { priceLabel = it.take(40) },
                    label = { Text(strings.promoPriceLabel) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = oldPriceLabel,
                    onValueChange = { oldPriceLabel = it.take(40) },
                    label = { Text(strings.promoOldPriceLabel) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            // FULL COLOR PALETTE PICKERS FOR BOTH BACKGROUND & BUTTON
            TavenColorPaletteField(
                label = strings.promoBgColorLabel,
                selectedHex = bgColorHex,
                presets = PromoBackgroundPresets,
                openPaletteLabel = strings.promoOpenPalette,
                applyLabel = strings.promoApplyColor,
                cancelLabel = strings.cancel,
                hexLabel = strings.promoHexColorLabel,
                onSelectHex = { bgColorHex = it }
            )

            TavenColorPaletteField(
                label = strings.promoBtnColorLabel,
                selectedHex = btnColorHex,
                presets = PromoButtonPresets,
                openPaletteLabel = strings.promoOpenPalette,
                applyLabel = strings.promoApplyColor,
                cancelLabel = strings.cancel,
                hexLabel = strings.promoHexColorLabel,
                onSelectHex = { btnColorHex = it }
            )

            if (kind == HomeBannerKind.STARTUP_STORY) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.promoDecorationsLabel, style = MaterialTheme.typography.bodyMedium)
                    TavenSwitch(checked = showDecorations, onCheckedChange = { showDecorations = it })
                }
                Text(strings.promoDurationLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DurationOptions.forEach { sec ->
                        FilterChip(
                            selected = durationSec == sec,
                            onClick = { durationSec = sec },
                            label = { Text(strings.promoDurationOption(sec)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // Working button target architecture
            Text(strings.adminBannerTargetLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    HomeBannerTargetType.CATALOG to strings.adminBannerTargetCatalog,
                    HomeBannerTargetType.CATEGORY to strings.adminBannerTargetCategory,
                    HomeBannerTargetType.BRAND to strings.adminBannerTargetBrand,
                    HomeBannerTargetType.PRODUCT to strings.adminBannerTargetProduct,
                    HomeBannerTargetType.URL to strings.adminBannerTargetUrl,
                    HomeBannerTargetType.NONE to strings.adminBannerTargetNone
                ).forEach { (option, label) ->
                    FilterChip(
                        selected = targetType == option,
                        onClick = {
                            targetType = option
                            if (option == HomeBannerTargetType.CATALOG || option == HomeBannerTargetType.NONE) targetValue = ""
                        },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            when (targetType) {
                HomeBannerTargetType.CATEGORY -> FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = targetValue == cat.id,
                            onClick = { targetValue = cat.id },
                            label = { Text(cat.localizedName(lang), maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                HomeBannerTargetType.BRAND -> FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    brands.forEach { b ->
                        FilterChip(
                            selected = targetValue.equals(b.name, ignoreCase = true),
                            onClick = { targetValue = b.name },
                            label = { Text(b.name, maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                HomeBannerTargetType.PRODUCT -> FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    products.forEach { prod ->
                        FilterChip(
                            selected = targetValue == prod.id,
                            onClick = { targetValue = prod.id },
                            label = { Text(prod.localizedName(lang), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                HomeBannerTargetType.URL -> OutlinedTextField(
                    value = targetValue,
                    onValueChange = { targetValue = it.take(300) },
                    label = { Text(strings.adminBannerTargetUrlHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                HomeBannerTargetType.CATALOG, HomeBannerTargetType.NONE -> Unit
            }

            // Display frequency
            Text(strings.promoFrequencyLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    PromoDisplayFrequency.ONCE_PER_SESSION to strings.promoFreqSession,
                    PromoDisplayFrequency.ONCE_PER_DAY to strings.promoFreqDay,
                    PromoDisplayFrequency.ONCE_PER_USER to strings.promoFreqOnce,
                    PromoDisplayFrequency.ALWAYS to strings.promoFreqAlways
                ).forEach { (freq, label) ->
                    FilterChip(
                        selected = frequency == freq,
                        onClick = { frequency = freq },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.adminBannerActiveLabel, style = MaterialTheme.typography.bodySmall)
                    TavenSwitch(checked = active, onCheckedChange = { active = it })
                }
            }

            inlineError?.let { errText ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val trimmedUrl = imageUrl.trim()
                    if (trimmedUrl.isNotEmpty() && !trimmedUrl.startsWith("https://", ignoreCase = true) && !trimmedUrl.startsWith("http://", ignoreCase = true)) {
                        urlError = true
                        showAdvancedImageOptions = true
                        return@Button
                    }
                    if (titleRu.isBlank() || isSaving || isUploadingImage) return@Button
                    inlineError = null
                    isSaving = true
                    onSave(draft, isNew) { ok ->
                        isSaving = false
                        if (!ok) {
                            inlineError = if (lang == AppLanguage.UZ) {
                                "Saqlab bo'lmadi. Agar PERMISSION_DENIED chiqsa, Firebase Console da firestore.rules ni yangilang."
                            } else {
                                "Не удалось сохранить. При ошибке PERMISSION_DENIED опубликуйте обновлённый firestore.rules в Firebase Console."
                            }
                        }
                    }
                },
                enabled = titleRu.isNotBlank() && !isSaving && !isUploadingImage,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TavenIndigo, contentColor = TavenWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("promo_save_btn")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = TavenWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(strings.save, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
