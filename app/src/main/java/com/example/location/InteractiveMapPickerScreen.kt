package com.example.location

import android.Manifest
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AddressLabel
import com.example.data.AppLanguage
import com.example.data.GreenleafSeedData
import com.example.data.SavedAddress
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.GreenleafPrimaryGreen
import com.example.ui.theme.GreenleafVeryLightGreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LocationPermissionRationaleDialog(
    strings: AppStrings,
    onContinueToPermission: () -> Unit,
    onUseManualFallback: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onUseManualFallback,
        icon = {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(strings.locationPermissionTitle) },
        text = {
            Text(
                text = strings.locationPermissionRationale,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onContinueToPermission,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("location_rationale_allow")
            ) {
                Text(strings.allowLocationBtn)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onUseManualFallback,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("location_rationale_manual")
            ) {
                Text(strings.enterManuallyBtn)
            }
        }
    )
}

@Composable
fun InteractiveMapPickerScreen(
    lang: AppLanguage,
    strings: AppStrings,
    initialAddress: SavedAddress? = null,
    initialCity: String = "Ташкент",
    onBack: () -> Unit,
    onConfirmAddress: (SavedAddress) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val geoResolver = remember(context) { GreenleafGeoResolver(context) }

    val startCity = initialAddress?.city?.ifBlank { initialCity } ?: initialCity
    val startPoint = remember(initialAddress, startCity) {
        if (initialAddress?.latitude != null && initialAddress.longitude != null) {
            GeoPoint(initialAddress.latitude, initialAddress.longitude)
        } else {
            UzbekistanCitiesData.anchorForCity(startCity).center
        }
    }

    var mapCenter by remember { mutableStateOf(startPoint) }
    var zoomLevel by remember { mutableFloatStateOf(14.5f) }
    var isDraggingMap by remember { mutableStateOf(false) }
    var programmaticCameraVersion by remember { mutableIntStateOf(0) }
    var retryToken by remember { mutableIntStateOf(0) }

    var mapKitStatus by remember {
        mutableStateOf(YandexMapKitManager.ensureInitialized(context))
    }
    var useLiveGeoFallback by remember { mutableStateOf(false) }
    var osmTilesLoaded by remember { mutableStateOf(false) }
    var osmTilesFailed by remember { mutableStateOf(false) }

    var selectedCity by remember { mutableStateOf(startCity) }
    var streetAddress by remember {
        mutableStateOf(
            initialAddress?.fullAddress?.let { stripPlusCodesAndCountry(it, startCity) }.orEmpty()
        )
    }
    var userEditedStreet by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf(initialAddress?.details ?: "") }
    var labelType by remember { mutableStateOf(AddressLabel.fromCode(initialAddress?.labelType)) }
    var customLabel by remember { mutableStateOf(initialAddress?.customLabel ?: "") }
    var isResolvingAddress by remember { mutableStateOf(false) }
    var resolvedPoint by remember { mutableStateOf(startPoint) }

    var searchQuery by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf<List<GeocodeSuggestion>>(emptyList()) }
    var showSuggestions by remember { mutableStateOf(false) }

    var showLocationRationale by remember { mutableStateOf(false) }
    var isLocatingUser by remember { mutableStateOf(false) }
    var currentUserPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var locationNotice by remember { mutableStateOf<String?>(null) }

    val canUseYandexNative = !useLiveGeoFallback &&
        mapKitStatus != MapKitStatus.NO_VALID_KEY &&
        mapKitStatus != MapKitStatus.NATIVE_UNAVAILABLE &&
        mapKitStatus != MapKitStatus.TILE_LOAD_TIMEOUT

    fun moveCameraProgrammatically(target: GeoPoint, targetZoom: Float = zoomLevel) {
        mapCenter = target
        zoomLevel = targetZoom.coerceIn(10f, 18f)
        isDraggingMap = false
        programmaticCameraVersion++
    }

    fun fetchLocationNow() {
        isLocatingUser = true
        locationNotice = null
        scope.launch {
            val res = LocationFetcher.fetchCurrentLocation(context)
            isLocatingUser = false
            res.onSuccess { pt ->
                currentUserPoint = pt
                val nearest = UzbekistanCitiesData.nearestCity(pt)
                selectedCity = nearest.nameRu
                userEditedStreet = false
                moveCameraProgrammatically(pt, 16.0f)
            }.onFailure {
                locationNotice = strings.locationUnavailableFallback
            }
        }
    }

    val locationSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            fetchLocationNow()
        } else {
            locationNotice = strings.locationUnavailableFallback
        }
    }

    fun triggerLocateMe() {
        isLocatingUser = true
        locationNotice = null
        scope.launch {
            when (val check = LocationFetcher.checkLocationSettings(context)) {
                is LocationSettingsCheckResult.Enabled -> fetchLocationNow()
                is LocationSettingsCheckResult.ResolutionRequired -> {
                    isLocatingUser = false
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
            triggerLocateMe()
        } else {
            locationNotice = strings.locationUnavailableFallback
        }
    }

    // Automatically recover if MapKit reports timeout or native load failure
    LaunchedEffect(mapKitStatus) {
        if (mapKitStatus == MapKitStatus.TILE_LOAD_TIMEOUT ||
            mapKitStatus == MapKitStatus.NATIVE_UNAVAILABLE
        ) {
            useLiveGeoFallback = true
        }
    }

    // Debounced reverse geocode strictly synchronized to settled mapCenter so slow responses never overwrite newer drags
    LaunchedEffect(mapCenter, isDraggingMap) {
        if (isDraggingMap) return@LaunchedEffect
        val targetForLookup = mapCenter
        delay(500L)
        isResolvingAddress = true
        val (resolvedCity, resolvedStreet) = geoResolver.reverseGeocode(targetForLookup, lang)
        // Only apply if user hasn't started moving the pin elsewhere during async lookup
        if (mapCenter == targetForLookup && !isDraggingMap) {
            selectedCity = resolvedCity
            resolvedPoint = targetForLookup
            if (!userEditedStreet || streetAddress.isBlank()) {
                streetAddress = resolvedStreet
            }
        }
        isResolvingAddress = false
    }

    // Forward geocode suggestions while typing
    LaunchedEffect(searchQuery, selectedCity) {
        if (searchQuery.trim().length < 2) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(350L)
        suggestions = geoResolver.forwardGeocode(searchQuery, selectedCity, lang)
    }

    val pinLift by animateDpAsState(targetValue = if (isDraggingMap) 12.dp else 0.dp, label = "pin_lift")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GreenleafVeryLightGreen)
    ) {
        // 1. Full-Screen Real Map Viewport (Native Yandex MapKit primary; Live Geo Tile Map fallback)
        if (canUseYandexNative) {
            YandexNativeMapView(
                center = mapCenter,
                zoom = zoomLevel,
                programmaticCameraVersion = programmaticCameraVersion,
                retryToken = retryToken,
                onCameraMoving = { pt, z ->
                    isDraggingMap = true
                    userEditedStreet = false
                    mapCenter = pt
                    zoomLevel = z
                },
                onCameraSettled = { pt, z ->
                    isDraggingMap = false
                    mapCenter = pt
                    zoomLevel = z
                },
                onStatusChanged = { nextStatus ->
                    mapKitStatus = nextStatus
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("interactive_map_canvas")
            )
        } else {
            LiveGeoTileMapView(
                center = mapCenter,
                zoom = zoomLevel,
                retryToken = retryToken,
                onGestureTransform = { newCenter, newZoom ->
                    isDraggingMap = true
                    userEditedStreet = false
                    mapCenter = newCenter
                    zoomLevel = newZoom
                },
                onGestureEnd = {
                    isDraggingMap = false
                },
                onTilesLoadedChange = { loaded, failed ->
                    osmTilesLoaded = loaded
                    osmTilesFailed = failed
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("interactive_map_canvas")
            )
        }

        // Centered Botanical Drop Pin (non-blocking: zero touch interceptors so map receives all gestures)
        Box(
            modifier = Modifier.align(Alignment.Center),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 34.dp)
                    .size(width = 16.dp, height = 6.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = if (isDraggingMap) 0.14f else 0.28f))
            )
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = strings.mapSelectedPointTitle,
                tint = GreenleafPrimaryGreen,
                modifier = Modifier
                    .offset(y = -18.dp - pinLift)
                    .size(46.dp)
            )
        }

        // 2. Top Floating Liquid Glass Header, Search & City Quick Chips
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(22.dp),
                alpha = 0.90f,
                blurRadius = 14.dp,
                elevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("map_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                showSuggestions = it.trim().length >= 2
                            },
                            placeholder = {
                                Text(
                                    text = strings.mapSearchHint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("map_search_input")
                        )
                    }

                    if (showSuggestions && suggestions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider()
                        suggestions.take(4).forEach { suggestion ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        userEditedStreet = false
                                        selectedCity = suggestion.city
                                        streetAddress = suggestion.title
                                        searchQuery = suggestion.title
                                        showSuggestions = false
                                        moveCameraProgrammatically(suggestion.point, 16.0f)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = suggestion.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = suggestion.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(GreenleafSeedData.uzbekistanCities) { city ->
                    FilterChip(
                        selected = selectedCity.equals(city, ignoreCase = true),
                        onClick = {
                            val anchor = UzbekistanCitiesData.anchorForCity(city)
                            selectedCity = anchor.nameRu
                            userEditedStreet = false
                            moveCameraProgrammatically(anchor.center, 14.0f)
                        },
                        label = { Text(city) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("map_city_chip_$city")
                    )
                }
            }

            // Loading / Diagnostics pill (clear feedback & retry instead of empty grid)
            val showLoadingChip = (canUseYandexNative && mapKitStatus == MapKitStatus.INITIALIZING) ||
                (!canUseYandexNative && !osmTilesLoaded && !osmTilesFailed)
            val showErrorBanner = (!canUseYandexNative && osmTilesFailed) ||
                (mapKitStatus == MapKitStatus.TILE_LOAD_TIMEOUT && !canUseYandexNative)
            if (showLoadingChip || showErrorBanner) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(14.dp),
                    alpha = 0.88f,
                    elevation = 4.dp,
                    modifier = Modifier.testTag("map_status_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (showLoadingChip) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Text(
                                text = strings.mapLoadingTiles,
                                style = MaterialTheme.typography.labelSmall
                            )
                        } else {
                            Text(
                                text = strings.mapTileError,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    useLiveGeoFallback = false
                                    osmTilesFailed = false
                                    mapKitStatus = YandexMapKitManager.ensureInitialized(context)
                                    retryToken++
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.mapRetryBtn)
                            }
                        }
                    }
                }
            }
        }

        // 3. Right-side Zoom & Locate-Me Glass Controls
        LiquidGlassSurface(
            shape = RoundedCornerShape(20.dp),
            alpha = 0.88f,
            blurRadius = 14.dp,
            elevation = 6.dp,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp, bottom = 140.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        moveCameraProgrammatically(mapCenter, (zoomLevel + 1f).coerceAtMost(18f))
                    },
                    modifier = Modifier.testTag("map_zoom_in")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = strings.mapZoomInCd)
                }
                HorizontalDivider(modifier = Modifier.width(36.dp))
                IconButton(
                    onClick = {
                        moveCameraProgrammatically(mapCenter, (zoomLevel - 1f).coerceAtLeast(10f))
                    },
                    modifier = Modifier.testTag("map_zoom_out")
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = strings.mapZoomOutCd)
                }
                HorizontalDivider(modifier = Modifier.width(36.dp))
                IconButton(
                    onClick = {
                        if (LocationFetcher.hasForegroundLocationPermission(context)) {
                            triggerLocateMe()
                        } else {
                            showLocationRationale = true
                        }
                    },
                    modifier = Modifier.testTag("map_locate_me_button")
                ) {
                    if (isLocatingUser) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = strings.mapLocateMeCd,
                            tint = if (currentUserPoint != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 4. Bottom Address Confirmation Sheet
        LiquidGlassSurface(
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            alpha = 0.94f,
            blurRadius = 14.dp,
            elevation = 12.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.mapSelectedPointTitle} • $selectedCity",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isResolvingAddress) {
                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.8.dp)
                            }
                            Text(
                                text = if (isResolvingAddress) {
                                    strings.mapLoadingAddress
                                } else {
                                    "${strings.mapCoordinatesLabel}: ${mapCenter.formattedCoords()}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("map_coordinates_text")
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = if (canUseYandexNative) "Yandex MapKit" else strings.mapOsmModeChip,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (!locationNotice.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = locationNotice!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                // Label chips (Home / Work / Other)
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
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = streetAddress,
                    onValueChange = {
                        streetAddress = it
                        userEditedStreet = true
                    },
                    label = { Text(strings.streetAddressLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_street_input")
                )

                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text(strings.addressDetailsLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_details_input")
                )

                Button(
                    onClick = {
                        // Lock saved coordinates strictly to the authoritative center pin location
                        val confirmedCoords = mapCenter
                        val safeStreet = stripPlusCodesAndCountry(streetAddress, selectedCity)
                            .ifBlank { selectedCity }
                        onConfirmAddress(
                            SavedAddress(
                                id = initialAddress?.id.orEmpty(),
                                labelType = labelType.code,
                                customLabel = if (labelType == AddressLabel.OTHER) customLabel.trim() else "",
                                city = selectedCity,
                                fullAddress = safeStreet,
                                details = details.trim(),
                                latitude = confirmedCoords.latitude,
                                longitude = confirmedCoords.longitude,
                                defaultAddress = initialAddress?.defaultAddress ?: true
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("map_confirm_address_button")
                ) {
                    Text(strings.mapConfirmAddressBtn, style = MaterialTheme.typography.labelLarge)
                }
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
                locationNotice = strings.locationUnavailableFallback
            }
        )
    }
}
