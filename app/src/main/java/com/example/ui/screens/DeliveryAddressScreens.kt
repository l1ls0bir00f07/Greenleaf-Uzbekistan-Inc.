package com.example.ui.screens

import android.Manifest
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AddressLabel
import com.example.data.AppLanguage
import com.example.data.GreenleafSeedData
import com.example.data.SavedAddress
import com.example.location.GreenleafGeoResolver
import com.example.location.InteractiveMapPickerScreen
import com.example.location.LocationFetcher
import com.example.location.LocationPermissionRationaleDialog
import com.example.location.LocationSettingsCheckResult
import com.example.location.UzbekistanCitiesData
import com.example.location.formatAddressForDisplay
import com.example.ui.components.GreenleafBrandLogo
import com.example.ui.components.GreenleafLogoVariant
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.GreenleafSoftGreen
import com.example.ui.theme.GreenleafVeryLightGreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryAddressSetupScreen(
    lang: AppLanguage,
    initialCity: String = "Ташкент",
    onLanguageChange: (AppLanguage) -> Unit,
    onSaveFirstAddress: (SavedAddress, (Boolean) -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = AppStrings.forLanguage(lang)
    val geoResolver = remember(context) { GreenleafGeoResolver(context) }

    var showMapPicker by remember { mutableStateOf(false) }
    var showLocationRationale by remember { mutableStateOf(false) }

    var city by remember { mutableStateOf(initialCity.ifBlank { "Ташкент" }) }
    var cityMenuExpanded by remember { mutableStateOf(false) }
    var labelType by remember { mutableStateOf(AddressLabel.HOME) }
    var customLabel by remember { mutableStateOf("") }
    var fullAddress by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf<Double?>(null) }
    var longitude by remember { mutableStateOf<Double?>(null) }

    var isLocating by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var infoNotice by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun fetchLocationNow() {
        isLocating = true
        infoNotice = null
        errorMessage = null
        scope.launch {
            val res = LocationFetcher.fetchCurrentLocation(context)
            res.onSuccess { pt ->
                val (resolvedCity, resolvedStreet) = geoResolver.reverseGeocode(pt, lang)
                city = resolvedCity
                fullAddress = resolvedStreet
                latitude = pt.latitude
                longitude = pt.longitude
                isLocating = false
            }.onFailure {
                isLocating = false
                infoNotice = strings.locationUnavailableFallback
            }
        }
    }

    val locationSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            fetchLocationNow()
        } else {
            infoNotice = strings.locationUnavailableFallback
        }
    }

    fun fetchForegroundLocation() {
        isLocating = true
        infoNotice = null
        errorMessage = null
        scope.launch {
            when (val check = LocationFetcher.checkLocationSettings(context)) {
                is LocationSettingsCheckResult.Enabled -> fetchLocationNow()
                is LocationSettingsCheckResult.ResolutionRequired -> {
                    isLocating = false
                    locationSettingsLauncher.launch(check.intentSenderRequest)
                }
                is LocationSettingsCheckResult.Unavailable -> fetchLocationNow()
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchForegroundLocation()
        } else {
            infoNotice = strings.locationUnavailableFallback
        }
    }

    if (showMapPicker) {
        InteractiveMapPickerScreen(
            lang = lang,
            strings = strings,
            initialAddress = SavedAddress(
                labelType = labelType.code,
                customLabel = customLabel,
                city = city,
                fullAddress = fullAddress,
                details = details,
                latitude = latitude,
                longitude = longitude,
                defaultAddress = true
            ),
            initialCity = city,
            onBack = { showMapPicker = false },
            onConfirmAddress = { picked ->
                labelType = AddressLabel.fromCode(picked.labelType)
                customLabel = picked.customLabel
                city = picked.city
                fullAddress = picked.fullAddress
                details = picked.details
                latitude = picked.latitude
                longitude = picked.longitude
                showMapPicker = false
                errorMessage = null
            }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            GreenleafVeryLightGreen.copy(alpha = 0.72f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f)
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(200.dp)
                .clip(CircleShape)
                .background(GreenleafSoftGreen.copy(alpha = 0.22f))
        )

        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GreenleafBrandLogo(
                    variant = GreenleafLogoVariant.HORIZONTAL,
                    height = 28.dp,
                    contentDescription = strings.brandName
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.forEach { option ->
                        FilterChip(
                            selected = lang == option,
                            onClick = { onLanguageChange(option) },
                            label = { Text(option.code.uppercase()) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            LiquidGlassSurface(
                shape = RoundedCornerShape(26.dp),
                alpha = 0.86f,
                elevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.addressSetupTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.addressSetupSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Action buttons: Foreground Location (with rationale) & Interactive Map Picker
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (LocationFetcher.hasForegroundLocationPermission(context)) {
                                    fetchForegroundLocation()
                                } else {
                                    showLocationRationale = true
                                }
                            },
                            enabled = !isLocating && !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_locate_me_button")
                        ) {
                            if (isLocating) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.allowLocationBtn, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = { showMapPicker = true },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_open_map_button")
                        ) {
                            Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.chooseOnMapBtn, maxLines = 1)
                        }
                    }

                    if (!infoNotice.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = infoNotice!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    HorizontalDivider()

                    Text(strings.addressLabelTitle, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AddressLabel.entries.forEach { lbl ->
                            val icon = when (lbl) {
                                AddressLabel.HOME -> Icons.Rounded.Home
                                AddressLabel.WORK -> Icons.Rounded.WorkOutline
                                AddressLabel.OTHER -> Icons.Rounded.LocationOn
                            }
                            FilterChip(
                                selected = labelType == lbl,
                                onClick = { labelType = lbl },
                                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(lbl.localizedTitle(lang)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    if (labelType == AddressLabel.OTHER) {
                        OutlinedTextField(
                            value = customLabel,
                            onValueChange = { customLabel = it },
                            label = { Text(strings.customLabelHint) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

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

                    OutlinedTextField(
                        value = fullAddress,
                        onValueChange = {
                            fullAddress = it
                            errorMessage = null
                        },
                        label = { Text(strings.streetAddressLabel) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_address_input")
                    )

                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text(strings.addressDetailsLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_details_input")
                    )

                    if (latitude != null && longitude != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${strings.mapCoordinatesLabel}: %.5f, %.5f".format(latitude, longitude),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .testTag("onboarding_address_error")
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val cleanStreet = fullAddress.trim()
                            if (cleanStreet.length < 5) {
                                errorMessage = strings.addressRequiredError
                                return@Button
                            }
                            isSaving = true
                            val anchor = UzbekistanCitiesData.anchorForCity(city)
                            val newAddress = SavedAddress(
                                labelType = labelType.code,
                                customLabel = if (labelType == AddressLabel.OTHER) customLabel.trim() else "",
                                city = city,
                                fullAddress = cleanStreet,
                                details = details.trim(),
                                latitude = latitude ?: anchor.center.latitude,
                                longitude = longitude ?: anchor.center.longitude,
                                defaultAddress = true
                            )
                            onSaveFirstAddress(newAddress) { ok ->
                                isSaving = false
                                if (!ok) {
                                    errorMessage = strings.addressRequiredError
                                }
                            }
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("onboarding_save_address_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(strings.saveAndContinueBtn, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.switchAccountBtn)
            }
        }
    }

    if (showLocationRationale) {
        LocationPermissionRationaleDialog(
            strings = strings,
            onContinueToPermission = {
                showLocationRationale = false
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            },
            onUseManualFallback = {
                showLocationRationale = false
                infoNotice = strings.locationUnavailableFallback
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedAddressesScreen(
    lang: AppLanguage,
    strings: AppStrings,
    addresses: List<SavedAddress>,
    onBack: () -> Unit,
    onAddAddressOnMap: () -> Unit,
    onEditAddressOnMap: (SavedAddress) -> Unit,
    onSetDefaultAddress: (String) -> Unit,
    onDeleteAddress: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(strings.savedAddressesTitle) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("saved_addresses_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddAddressOnMap,
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("add_saved_address_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.addAddress)
            }
        }
    ) { padding ->
        if (addresses.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = strings.noSavedAddresses,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onAddAddressOnMap,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 50.dp)
                    ) {
                        Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.chooseOnMapBtn)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = addresses,
                    key = { it.id.ifBlank { it.fullAddress } },
                    contentType = { "saved_address" }
                ) { addr ->
                    val labelEnum = AddressLabel.fromCode(addr.labelType)
                    val icon = when (labelEnum) {
                        AddressLabel.HOME -> Icons.Rounded.Home
                        AddressLabel.WORK -> Icons.Rounded.WorkOutline
                        AddressLabel.OTHER -> Icons.Rounded.LocationOn
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (addr.defaultAddress) 1.5.dp else 1.dp,
                            color = if (addr.defaultAddress) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("saved_address_card_${addr.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = addr.displayLabel(lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (addr.defaultAddress) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = strings.defaultAddressBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = formatAddressForDisplay(addr.city, addr.fullAddress),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            if (addr.details.isNotBlank()) {
                                Text(
                                    text = addr.details,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (addr.latitude != null && addr.longitude != null) {
                                Text(
                                    text = "${strings.mapCoordinatesLabel}: %.5f, %.5f".format(addr.latitude, addr.longitude),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!addr.defaultAddress) {
                                    OutlinedButton(
                                        onClick = { onSetDefaultAddress(addr.id) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(strings.setDefaultBtn)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onEditAddressOnMap(addr) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.EditLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.chooseOnMap)
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                if (addresses.size > 1) {
                                    IconButton(
                                        onClick = { onDeleteAddress(addr.id) },
                                        modifier = Modifier.testTag("delete_address_${addr.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = strings.deleteAddressBtn,
                                            tint = MaterialTheme.colorScheme.error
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

@Composable
fun TermsAcceptanceOnboardingScreen(
    lang: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onAcceptTerms: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = AppStrings.forLanguage(lang)
    var checked by remember { mutableStateOf(false) }
    var readingDoc by remember { mutableStateOf<LegalDocumentType?>(null) }

    if (readingDoc != null) {
        LegalDocumentScreen(
            type = readingDoc!!,
            lang = lang,
            onLanguageChange = onLanguageChange,
            onBack = { readingDoc = null }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GreenleafBrandLogo(
                    variant = GreenleafLogoVariant.HORIZONTAL,
                    height = 28.dp,
                    contentDescription = strings.brandName
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.forEach { opt ->
                        FilterChip(
                            selected = lang == opt,
                            onClick = { onLanguageChange(opt) },
                            label = { Text(opt.code.uppercase()) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            LiquidGlassSurface(
                shape = RoundedCornerShape(26.dp),
                alpha = 0.88f,
                elevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = strings.termsUpdatedNoticeTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.termsUpdatedNoticeBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { readingDoc = LegalDocumentType.TERMS },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(strings.termsOfUse, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { readingDoc = LegalDocumentType.PRIVACY },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(strings.privacyPolicy, maxLines = 1)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { checked = !checked }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { checked = it },
                            modifier = Modifier.testTag("reaccept_terms_checkbox")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.acceptTermsCheckbox,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = onAcceptTerms,
                        enabled = checked,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("reaccept_terms_continue_button")
                    ) {
                        Text(strings.termsAcceptAndContinueBtn)
                    }
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(strings.switchAccountBtn)
            }
        }
    }
}
