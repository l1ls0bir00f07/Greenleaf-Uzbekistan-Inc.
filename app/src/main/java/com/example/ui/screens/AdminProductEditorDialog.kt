package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.AppLanguage
import com.example.data.BrandItem
import com.example.data.CategoryItem
import com.example.data.FeaturedTag
import com.example.data.ProductItem
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ProductVisual
import com.example.ui.components.TavenSwitch
import com.example.ui.i18n.AppStrings
import com.example.util.ImageStorageHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminProductEditorDialog(
    existingProduct: ProductItem?,
    categories: List<CategoryItem>,
    brands: List<BrandItem>,
    lang: AppLanguage,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (ProductItem, Boolean) -> Unit
) {
    val context = LocalContext.current
    val isNew = existingProduct == null

    var nameRu by remember { mutableStateOf(existingProduct?.nameRu ?: "") }
    var nameUz by remember { mutableStateOf(existingProduct?.nameUz ?: "") }
    var selectedBrand by remember { mutableStateOf(existingProduct?.brand ?: brands.firstOrNull()?.name ?: "SEALUXE") }
    var selectedCategoryId by remember {
        mutableStateOf(existingProduct?.categoryId ?: categories.firstOrNull()?.id ?: "cat_skincare")
    }
    var priceText by remember { mutableStateOf(existingProduct?.priceUzs?.toString() ?: "") }
    var originalPriceText by remember {
        mutableStateOf(
            existingProduct?.originalPriceUzs?.takeIf { it > 0L }?.toString() ?: ""
        )
    }
    var stockText by remember { mutableStateOf(existingProduct?.stock?.toString() ?: "20") }
    var descRu by remember { mutableStateOf(existingProduct?.descriptionRu ?: "") }
    var descUz by remember { mutableStateOf(existingProduct?.descriptionUz ?: "") }
    var imageKey by remember { mutableStateOf(existingProduct?.imageKey ?: "img_hero_botanical") }
    var imageUrl by remember { mutableStateOf(existingProduct?.imageUrl ?: "") }
    var featuredTag by remember { mutableStateOf(FeaturedTag.fromCode(existingProduct?.featuredTag)) }
    var active by remember { mutableStateOf(existingProduct?.active ?: true) }

    val specsList = remember {
        mutableStateListOf<String>().apply {
            addAll(existingProduct?.specs ?: emptyList())
        }
    }
    var newSpecKey by remember { mutableStateOf("") }
    var newSpecValue by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()
    var catExpanded by remember { mutableStateOf(false) }
    var brandExpanded by remember { mutableStateOf(false) }
    var isUploadingImage by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isUploadingImage = true
            errorMsg = null
            scope.launch {
                val idToken = runCatching {
                    Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
                }.getOrNull()
                val uploadRes = ImageStorageHelper.uploadProductImageToCloud(
                    context = context,
                    sourceUri = uri,
                    backendBaseUrl = BuildConfig.GREENLEAF_BACKEND_BASE_URL,
                    idToken = idToken
                )
                isUploadingImage = false
                uploadRes
                    .onSuccess { cloudUrl -> imageUrl = cloudUrl }
                    .onFailure {
                        errorMsg = if (lang == AppLanguage.UZ) {
                            "Rasmni bulutga yuklab bo‘lmadi. Internetni tekshiring yoki HTTPS havola kiriting."
                        } else {
                            "Не удалось загрузить фото в облако. Проверьте интернет или вставьте HTTPS-ссылку."
                        }
                    }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            shape = RoundedCornerShape(26.dp),
            alpha = 0.92f,
            elevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isNew) strings.addProduct else strings.editProduct,
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                // Product Image Preview + Android Photo Picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProductVisual(
                        imageKey = imageKey,
                        imageUrl = imageUrl.ifBlank { null },
                        contentDescription = null,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isUploadingImage,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            if (isUploadingImage) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (lang == AppLanguage.UZ) "Yuklanmoqda..." else "Загрузка...")
                            } else {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.pickPhoto)
                            }
                        }
                        if (imageUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = { imageUrl = "" },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(strings.cancel)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = {
                        imageUrl = it
                        errorMsg = null
                    },
                    label = { Text(if (lang == AppLanguage.UZ) "Rasm havolasi (HTTPS)" else "Ссылка на фото (HTTPS)") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Preset Image Keys
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "img_hero_botanical" to "Serum",
                        "img_cat_cosmetics" to "Cosmetics",
                        "img_cat_home_wellness" to "Wellness",
                        "img_cat_family_kitchen" to "Home/Baby"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = imageKey == key,
                            onClick = { imageKey = key },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = nameRu,
                    onValueChange = { nameRu = it },
                    label = { Text("Название (RU)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nameUz,
                    onValueChange = { nameUz = it },
                    label = { Text("Nomi (UZ)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Category Dropdown
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = it }
                ) {
                    val catName = categories.firstOrNull { it.id == selectedCategoryId }?.localizedName(lang) ?: selectedCategoryId
                    OutlinedTextField(
                        value = catName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.categoryLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.localizedName(lang)) },
                                onClick = {
                                    selectedCategoryId = cat.id
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }

                // Brand Dropdown
                ExposedDropdownMenuBox(
                    expanded = brandExpanded,
                    onExpandedChange = { brandExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedBrand,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.brandFilter) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = brandExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = brandExpanded, onDismissRequest = { brandExpanded = false }) {
                        brands.forEach { b ->
                            DropdownMenuItem(
                                text = { Text(b.name) },
                                onClick = {
                                    selectedBrand = b.name
                                    brandExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Цена (UZS)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = originalPriceText,
                        onValueChange = { originalPriceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Старая цена") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Склад") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.75f)
                    )
                }

                OutlinedTextField(
                    value = descRu,
                    onValueChange = { descRu = it },
                    label = { Text("Описание (RU)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = descUz,
                    onValueChange = { descUz = it },
                    label = { Text("Tavsif (UZ)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                // Featured Tag
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FeaturedTag.entries.forEach { tag ->
                        FilterChip(
                            selected = featuredTag == tag,
                            onClick = { featuredTag = tag },
                            label = { Text(tag.code.uppercase()) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                HorizontalDivider()

                // Manual Specifications Editor
                Text(strings.specifications, style = MaterialTheme.typography.titleMedium)
                specsList.forEachIndexed { idx, spec ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(spec, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = { specsList.removeAt(idx) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove spec")
                            }
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newSpecKey,
                        onValueChange = { newSpecKey = it },
                        label = { Text("Параметр") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newSpecValue,
                        onValueChange = { newSpecValue = it },
                        label = { Text("Значение") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (newSpecKey.isNotBlank() && newSpecValue.isNotBlank() && specsList.size < 20) {
                                specsList.add("${newSpecKey.trim()}: ${newSpecValue.trim()}")
                                newSpecKey = ""
                                newSpecValue = ""
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = strings.addSpec)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Активен в каталоге", style = MaterialTheme.typography.bodyLarge)
                    TavenSwitch(checked = active, onCheckedChange = { active = it })
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = {
                        val price = priceText.toLongOrNull() ?: 0L
                        val orig = originalPriceText.toLongOrNull() ?: 0L
                        val stock = stockText.toLongOrNull() ?: 0L
                        if (nameRu.isBlank() || price <= 0L) {
                            errorMsg = "Введите название и цену > 0 UZS"
                            return@Button
                        }
                        val trimmedUrl = imageUrl.trim()
                        val safeCloudUrl = if (trimmedUrl.isEmpty()) {
                            null
                        } else {
                            ImageStorageHelper.sanitizeCloudImageUrl(trimmedUrl) ?: run {
                                errorMsg = if (lang == AppLanguage.UZ) {
                                    "Faqat bulutli HTTPS/HTTP rasm havolasi ruxsat etiladi."
                                } else {
                                    "Укажите облачную HTTPS/HTTP ссылку на фото (локальные пути не синхронизируются)."
                                }
                                return@Button
                            }
                        }
                        val item = ProductItem(
                            id = existingProduct?.id ?: "",
                            nameRu = nameRu.trim(),
                            nameUz = nameUz.trim().ifBlank { nameRu.trim() },
                            brand = selectedBrand,
                            categoryId = selectedCategoryId,
                            descriptionRu = descRu.trim(),
                            descriptionUz = descUz.trim().ifBlank { descRu.trim() },
                            priceUzs = price,
                            originalPriceUzs = if (orig > price) orig else 0L,
                            stock = stock,
                            popularity = existingProduct?.popularity ?: 80L,
                            imageKey = imageKey,
                            imageUrl = safeCloudUrl,
                            specs = specsList.toList(),
                            featuredTag = featuredTag.code,
                            active = active,
                            createdAt = existingProduct?.createdAt
                        )
                        onSave(item, isNew)
                    },
                    enabled = !isUploadingImage,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                ) {
                    Text(strings.save)
                }
            }
        }
    }
}
