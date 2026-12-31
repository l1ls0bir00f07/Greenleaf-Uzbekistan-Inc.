package com.example.ui.screens

import android.Manifest
import android.os.Build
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.data.AppLanguage
import java.io.File
import com.example.data.NotificationItem
import com.example.data.OrderStatus
import com.example.data.ProductReview
import com.example.data.ThemeMode
import com.example.data.UserProfile
import com.example.ui.components.GreenleafBrandLogo
import com.example.ui.components.LiquidBackdropState
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.components.ObserveScrollForBackdrop
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.TavenLanguageSwitcher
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
import com.example.util.formatUzPhoneHint

@Composable
fun ProfileScreen(
    lang: AppLanguage,
    @Suppress("UNUSED_PARAMETER") themeMode: ThemeMode = ThemeMode.LIGHT,
    strings: AppStrings,
    userProfile: UserProfile?,
    userEmail: String,
    userName: String,
    ordersCount: Int,
    favoritesCount: Int,
    unreadNotifications: Int,
    myReviewsCount: Int = 0,
    savedAddressesCount: Int = userProfile?.effectiveSavedAddresses()?.size ?: 0,
    isAdmin: Boolean,
    isSuperAdmin: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    backdropState: LiquidBackdropState? = LocalLiquidBackdrop.current,
    onLanguageChange: (AppLanguage) -> Unit,
    @Suppress("UNUSED_PARAMETER") onThemeChange: (ThemeMode) -> Unit = {},
    onSaveProfile: (
        fullName: String,
        phone: String,
        city: String,
        address: String,
        savedAddresses: List<String>,
        onResult: (Boolean) -> Unit
    ) -> Unit,
    onOpenOrders: () -> Unit,
    onOpenMyReviews: () -> Unit = {},
    onOpenSavedAddresses: () -> Unit = {},
    onOpenFavorites: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSupport: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenAdminPanel: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onDeleteAccount: ((onResult: (Result<Unit>) -> Unit) -> Unit)? = null,
    onSignOut: () -> Unit,
    avatarPath: String? = null,
    onOpenProfileSettings: (() -> Unit)? = null,
    onOpenHelpCenter: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showEditDialog by remember { mutableStateOf(false) }
    var notificationsGranted by remember { mutableStateOf(isPushNotificationGranted(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsGranted = isPushNotificationGranted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted || isPushNotificationGranted(context)
    }

    val displayName = userProfile?.fullName?.ifBlank { userName } ?: userName.ifBlank { "TAVEN" }
    val displayEmail = userProfile?.email?.ifBlank { userEmail } ?: userEmail
    val initials = displayName.split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "TV" }

    val activeBackdrop = backdropState ?: rememberLiquidBackdropState()
    ObserveScrollForBackdrop(listState, activeBackdrop)

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .liquidBackdropSource(activeBackdrop)
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Clean Marketplace User Header Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = TavenSurfaceSoft
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(TavenForestGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        val existingAvatar = avatarPath?.let { File(it) }?.takeIf { it.exists() }
                        if (existingAvatar != null) {
                            AsyncImage(
                                model = existingAvatar,
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.titleLarge,
                                color = TavenWhite
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = displayEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = TavenMutedText
                        )
                        if (!userProfile?.phone.isNullOrBlank()) {
                            Text(
                                text = userProfile!!.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = TavenForestGreen
                            )
                        }
                        if (isAdmin) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = TavenMintSoft
                            ) {
                                Text(
                                    text = if (isSuperAdmin) strings.roleSuperAdminBadge else strings.roleAdminBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TavenForestGreenDeep,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                        .testTag("profile_role_badge")
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            if (onOpenProfileSettings != null) onOpenProfileSettings()
                            else showEditDialog = true
                        },
                        modifier = Modifier.testTag("edit_profile_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = strings.editProfile)
                    }
                }
            }
        }

        // Admin Panel Entry (Strict RBAC Gated)
        if (isAdmin) {
            item {
                Button(
                    onClick = onOpenAdminPanel,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TavenForestGreen,
                        contentColor = TavenWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("open_admin_panel_button")
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(strings.adminPanelEntry, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Grouped Marketplace Shopping Shortcuts (Pure White + #F4F6F8 rounded group)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = TavenSurfaceSoft
            ) {
                Column {
                    ProfileMenuRow(
                        icon = Icons.Rounded.ReceiptLong,
                        title = strings.orderHistory,
                        badgeText = ordersCount.toString(),
                        onClick = onOpenOrders,
                        testTag = "profile_orders_row"
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                    ProfileMenuRow(
                        icon = Icons.Rounded.RateReview,
                        title = strings.myReviewsTitle,
                        badgeText = if (myReviewsCount > 0) myReviewsCount.toString() else null,
                        onClick = onOpenMyReviews,
                        testTag = "profile_reviews_row"
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                    ProfileMenuRow(
                        icon = Icons.Rounded.LocationOn,
                        title = strings.savedAddressesTitle,
                        badgeText = savedAddressesCount.toString(),
                        onClick = onOpenSavedAddresses,
                        testTag = "profile_addresses_row"
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                    ProfileMenuRow(
                        icon = Icons.Rounded.FavoriteBorder,
                        title = strings.navFavorites,
                        badgeText = favoritesCount.toString(),
                        onClick = onOpenFavorites,
                        testTag = "profile_favorites_row"
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                    ProfileMenuRow(
                        icon = Icons.Rounded.Notifications,
                        title = strings.notificationsTitle,
                        badgeText = if (unreadNotifications > 0) unreadNotifications.toString() else null,
                        onClick = onOpenNotifications,
                        testTag = "profile_notifications_row"
                    )
                }
            }
        }

        // Language & Notifications Settings (Theme selector intentionally removed — Light Theme Only)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = TavenSurfaceSoft
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = TavenForestGreen)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium)
                    }
                    TavenLanguageSwitcher(
                        selected = lang,
                        onSelect = onLanguageChange,
                        compact = false
                    )

                    if (!notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                        OutlinedButton(
                            onClick = {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, TavenForestGreen.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_enable_notifications_button")
                        ) {
                            Icon(
                                Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = TavenForestGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.enableNotifications, color = TavenForestGreenDeep)
                        }
                    }
                }
            }
        }

        // Settings, Help Center, Support & Legal
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = TavenSurfaceSoft
            ) {
                Column {
                    if (onOpenProfileSettings != null) {
                        ProfileMenuRow(
                            icon = Icons.Rounded.Settings,
                            title = strings.profileSettingsTitle,
                            badgeText = null,
                            onClick = onOpenProfileSettings,
                            testTag = "profile_settings_row"
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        )
                    }
                    ProfileMenuRow(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        title = strings.helpTitle,
                        badgeText = null,
                        onClick = onOpenHelpCenter,
                        testTag = "profile_help_row"
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                    ProfileMenuRow(
                        icon = Icons.Rounded.SupportAgent,
                        title = strings.supportTitle,
                        badgeText = null,
                        onClick = onOpenSupport,
                        testTag = "profile_support_row"
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                    ProfileMenuRow(
                        icon = Icons.Rounded.Description,
                        title = strings.termsOfUse,
                        badgeText = null,
                        onClick = onOpenTerms,
                        testTag = "profile_terms_row"
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    )
                    ProfileMenuRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = strings.privacyPolicy,
                        badgeText = null,
                        onClick = onOpenPrivacy,
                        testTag = "profile_privacy_row"
                    )
                }
            }
        }

        // Soft Logout Button
        item {
            Surface(
                onClick = onSignOut,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("logout_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.logout,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GreenleafBrandLogo(
                    variant = com.example.ui.components.GreenleafLogoVariant.HORIZONTAL,
                    height = 24.dp,
                    contentDescription = strings.brandName
                )
                Text(
                    text = strings.appVersionLabel(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                    style = MaterialTheme.typography.labelSmall,
                    color = TavenMutedText,
                    modifier = Modifier.testTag("profile_app_version")
                )
            }
        }
    }

    if (showEditDialog) {
        var name by remember(userProfile) { mutableStateOf(displayName) }
        var phone by remember(userProfile) { mutableStateOf(userProfile?.phone?.ifBlank { "+998 " } ?: "+998 ") }
        var city by remember(userProfile) { mutableStateOf(userProfile?.city?.ifBlank { "Ташкент" } ?: "Ташкент") }
        var addr by remember(userProfile) { mutableStateOf(userProfile?.address ?: "") }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = TavenWhite,
            title = { Text(strings.editProfile) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.fullNameLabel) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = formatUzPhoneHint(it) },
                        label = { Text(strings.phoneLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text(strings.cityLabel) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = addr,
                        onValueChange = { addr = it },
                        label = { Text(strings.addressLabel) }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProfile(
                            name,
                            phone,
                            city,
                            addr,
                            userProfile?.savedAddresses ?: emptyList()
                        ) { showEditDialog = false }
                    }
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    badgeText: String?,
    onClick: () -> Unit,
    testTag: String,
    isDestructive: Boolean = false
) {
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else TavenForestGreen
    val iconBg = if (isDestructive) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        TavenWhite
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = iconBg,
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (!badgeText.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = TavenMintSoft
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = TavenForestGreenDeep,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = TavenMutedText
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyReviewsScreen(
    lang: AppLanguage,
    strings: AppStrings,
    reviews: List<ProductReview>,
    onBack: () -> Unit,
    onDeleteReview: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(strings.myReviewsTitle) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("my_reviews_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (reviews.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RateReview,
                        contentDescription = null,
                        tint = TavenForestGreen,
                        modifier = Modifier.size(52.dp)
                    )
                    Text(
                        text = strings.noMyReviewsYet,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TavenMutedText
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(reviews, key = { it.id.ifBlank { it.productId } }) { rev ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = TavenSurfaceSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("my_review_card_${rev.id}")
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
                                Text(
                                    text = rev.localizedProductName(lang).ifBlank { rev.productId },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (rev.id.isNotBlank()) {
                                    IconButton(
                                        onClick = { onDeleteReview(rev.id) },
                                        modifier = Modifier.testTag("my_review_delete_${rev.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = strings.deleteReviewBtn,
                                            tint = MaterialTheme.colorScheme.error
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
                                        imageVector = if (idx < rev.rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = null,
                                        tint = if (idx < rev.rating) TavenStarAmber else TavenMutedText.copy(alpha = 0.45f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = formatTimestamp(rev.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TavenMutedText
                                )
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    lang: AppLanguage,
    strings: AppStrings,
    notifications: List<NotificationItem>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(strings.notificationsTitle) },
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
        if (notifications.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.noOrdersYet,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TavenMutedText
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(notifications, key = { it.id.ifBlank { it.orderNumber } }) { notif ->
                    Surface(
                        onClick = { if (!notif.read && notif.id.isNotBlank()) onMarkRead(notif.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (notif.read) TavenSurfaceSoft else TavenMintSoft
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = notif.localizedTitle(lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (notif.read) FontWeight.Medium else FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                OrderStatusChip(
                                    status = OrderStatus.fromCode(notif.status),
                                    strings = strings
                                )
                            }
                            Text(
                                text = notif.localizedBody(lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TavenMutedText
                            )
                            Text(
                                text = formatTimestamp(notif.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = TavenMutedText
                            )
                        }
                    }
                }
            }
        }
    }
}
