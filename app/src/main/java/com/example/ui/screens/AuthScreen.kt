package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.auth.registerWithEmail
import com.example.auth.sendPasswordReset
import com.example.auth.signInWithEmail
import com.example.data.AppLanguage
import com.example.ui.components.GoogleGIcon
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ObserveScrollForBackdrop
import com.example.ui.components.TavenBrandLogo
import com.example.ui.components.TavenLanguageSwitcher
import com.example.ui.components.TavenLogoVariant
import com.example.ui.components.TelegramPlaneIcon
import com.example.ui.components.liquidBackdropSource
import com.example.ui.components.rememberLiquidBackdropState
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.TavenIndigo
import com.example.ui.theme.TavenIndigoSoft
import com.example.ui.theme.TavenMutedText
import com.example.ui.theme.TavenObsidian
import com.example.ui.theme.TavenOutlineLight
import com.example.ui.theme.TavenSkyCyan
import com.example.ui.theme.TavenSurfaceMuted
import com.example.ui.theme.TavenSurfaceSoft
import com.example.ui.theme.TavenTelegramBlue
import com.example.ui.theme.TavenViolet
import com.example.ui.theme.TavenWhite
import com.example.util.combineFirstAndLastName
import com.example.util.isValidNamePart
import com.example.util.sanitizeNameInput

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onAuthSuccess: () -> Unit,
    onTermsAcceptedOnSignIn: () -> Unit = {},
    showGuestOption: Boolean = true,
    isRedirectedFromCart: Boolean = false,
    onContinueAsGuest: () -> Unit = {},
    onCancelRedirect: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = AppStrings.forLanguage(language)

    var isGoogleLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var activeLegalDoc by remember { mutableStateOf<LegalDocumentType?>(null) }
    var showEmailSheet by remember { mutableStateOf(false) }
    var showTelegramSheet by remember { mutableStateOf(false) }

    if (onCancelRedirect != null && activeLegalDoc == null) {
        BackHandler(onBack = onCancelRedirect)
    }

    LaunchedEffect(showGuestOption, isRedirectedFromCart) {
        if (showGuestOption && !isRedirectedFromCart) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    if (activeLegalDoc != null) {
        LegalDocumentScreen(
            type = activeLegalDoc!!,
            lang = language,
            onLanguageChange = onLanguageChange,
            onBack = { activeLegalDoc = null },
            onAcceptAndContinue = { activeLegalDoc = null }
        )
        return
    }

    fun launchGmailSignIn() {
        errorMessage = null
        isGoogleLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isGoogleLoading = false
                onTermsAcceptedOnSignIn()
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isGoogleLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isGoogleLoading = false
            }
        )
    }

    val scrollState = rememberScrollState()
    val authBackdrop = rememberLiquidBackdropState()
    ObserveScrollForBackdrop(scrollState, authBackdrop)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TavenWhite)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        // Subtle editorial ambient glow backdrop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquidBackdropSource(authBackdrop)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_taven_indigo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .align(Alignment.TopCenter)
            )
            // Seamless white fade from hero art into crisp login canvas
            val heroFadeBrush = remember {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to TavenWhite.copy(alpha = 0.08f),
                        0.55f to TavenWhite.copy(alpha = 0.42f),
                        0.85f to TavenWhite.copy(alpha = 0.92f),
                        1.0f to TavenWhite
                    )
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .align(Alignment.TopCenter)
                    .background(heroFadeBrush)
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Minimal Top Bar: Optional Back + Compact Emblem + Trendy Sliding Language Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onCancelRedirect != null) {
                        IconButton(
                            onClick = onCancelRedirect,
                            modifier = Modifier.testTag("auth_back_to_guest_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.cancel,
                                tint = TavenObsidian
                            )
                        }
                    }
                    TavenBrandLogo(
                        variant = TavenLogoVariant.HORIZONTAL,
                        height = 28.dp,
                        contentDescription = strings.brandName
                    )
                }
                TavenLanguageSwitcher(
                    selected = language,
                    onSelect = onLanguageChange,
                    compact = true
                )
            }

            Spacer(modifier = Modifier.height(140.dp))

            // Clean Flagship Auth Panel (zero clutter, generous whitespace)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = strings.authHeadline,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = TavenObsidian,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.authSubheadline,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TavenMutedText,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                if (isRedirectedFromCart) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = TavenIndigoSoft,
                        border = BorderStroke(1.dp, TavenIndigo.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                            .testTag("auth_cart_redirect_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBag,
                                contentDescription = null,
                                tint = TavenIndigo,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.authRequiredForCartNote,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = TavenIndigo
                            )
                        }
                    }
                }

                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    alpha = 0.88f,
                    blurRadius = 14.dp,
                    elevation = 10.dp,
                    backdropState = authBackdrop
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1. Gmail (Google Sign-In)
                        Surface(
                            onClick = { if (!isGoogleLoading) launchGmailSignIn() },
                            shape = RoundedCornerShape(16.dp),
                            color = TavenWhite,
                            border = BorderStroke(1.2.dp, TavenOutlineLight),
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isGoogleLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = TavenIndigo,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = strings.authSigningIn,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TavenObsidian
                                    )
                                } else {
                                    GoogleGIcon(size = 20.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = strings.signInGoogle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TavenObsidian
                                    )
                                }
                            }
                        }

                        // 2. Email (Firebase Email/Password)
                        Button(
                            onClick = {
                                errorMessage = null
                                showEmailSheet = true
                            },
                            enabled = !isGoogleLoading,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TavenIndigo,
                                contentColor = TavenWhite
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 2.dp,
                                pressedElevation = 0.dp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("email_sign_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AlternateEmail,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.signInEmail,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        // 3. Telegram (Mandatory verification flow)
                        Button(
                            onClick = {
                                errorMessage = null
                                showTelegramSheet = true
                            },
                            enabled = !isGoogleLoading,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TavenTelegramBlue,
                                contentColor = TavenWhite
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 2.dp,
                                pressedElevation = 0.dp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("telegram_sign_in_button")
                        ) {
                            TelegramPlaneIcon(size = 19.dp, tint = TavenWhite)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.signInTelegram,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (showGuestOption) {
                            OutlinedButton(
                                onClick = onContinueAsGuest,
                                enabled = !isGoogleLoading,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, TavenOutlineLight),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("guest_sign_in_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = TavenMutedText,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.continueAsGuest,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TavenObsidian
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Minimal discreet legal links footer (no giant paragraphs!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { activeLegalDoc = LegalDocumentType.TERMS },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("auth_open_terms_button")
                ) {
                    Text(
                        text = strings.termsOfUse,
                        style = MaterialTheme.typography.labelSmall,
                        color = TavenMutedText
                    )
                }
                Text("•", color = TavenOutlineLight, modifier = Modifier.padding(horizontal = 2.dp))
                TextButton(
                    onClick = { activeLegalDoc = LegalDocumentType.PRIVACY },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("auth_open_privacy_button")
                ) {
                    Text(
                        text = strings.privacyPolicy,
                        style = MaterialTheme.typography.labelSmall,
                        color = TavenMutedText
                    )
                }
            }
        }
    }

    // Modern Email / Password Bottom Sheet (Real Firebase Auth)
    if (showEmailSheet) {
        EmailAuthBottomSheet(
            strings = strings,
            onDismiss = { showEmailSheet = false },
            onSuccess = {
                showEmailSheet = false
                onTermsAcceptedOnSignIn()
                onAuthSuccess()
            }
        )
    }

    // Telegram First Guide Sheet (explains mandatory TG step and offers 1-tap Gmail/Email launch)
    if (showTelegramSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTelegramSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = TavenWhite,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(TavenTelegramBlue.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    TelegramPlaneIcon(size = 26.dp, tint = TavenTelegramBlue)
                }
                Text(
                    text = strings.telegramFirstTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = TavenObsidian,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.telegramFirstBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TavenMutedText,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = {
                        showTelegramSheet = false
                        launchGmailSignIn()
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, TavenOutlineLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                ) {
                    GoogleGIcon(size = 18.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(strings.signInGoogle, color = TavenObsidian)
                }
                Button(
                    onClick = {
                        showTelegramSheet = false
                        showEmailSheet = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TavenIndigo,
                        contentColor = TavenWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                ) {
                    Icon(Icons.Rounded.AlternateEmail, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(strings.signInEmail)
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmailAuthBottomSheet(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isSignUp by remember { mutableStateOf(false) }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }

    fun localizeError(code: String): String = when (code) {
        "invalid_email" -> strings.emailInvalidError
        "weak_password" -> strings.passwordShortError
        "email_in_use" -> strings.emailInUseError
        "invalid_credentials" -> strings.emailWrongCredsError
        "provider_disabled" -> strings.emailProviderDisabledError
        "rate_limited" -> strings.telegramRateLimitError
        "network" -> strings.telegramNetworkError
        else -> code
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = TavenWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.emailAuthTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TavenObsidian
                )
                IconButton(onClick = { if (!isSubmitting) onDismiss() }) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.cancel, tint = TavenMutedText)
                }
            }

            // Sleek Sign In / Sign Up segmented toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TavenSurfaceMuted)
                    .padding(4.dp)
            ) {
                listOf(false to strings.emailSignInTab, true to strings.emailSignUpTab).forEach { (signUpTab, label) ->
                    val active = isSignUp == signUpTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (active) TavenWhite else Color.Transparent)
                            .clickable {
                                isSignUp = signUpTab
                                errorMsg = null
                                infoMsg = null
                            }
                            .testTag(if (signUpTab) "email_tab_signup" else "email_tab_signin"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) TavenObsidian else TavenMutedText
                        )
                    }
                }
            }

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TavenIndigo,
                unfocusedBorderColor = TavenOutlineLight,
                focusedContainerColor = TavenSurfaceSoft,
                unfocusedContainerColor = TavenSurfaceSoft
            )

            AnimatedVisibility(visible = isSignUp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = {
                            firstName = sanitizeNameInput(it)
                            errorMsg = null
                        },
                        label = { Text(strings.firstNameLabel) },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("email_first_name_input")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = {
                            lastName = sanitizeNameInput(it)
                            errorMsg = null
                        },
                        label = { Text(strings.lastNameLabel) },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("email_last_name_input")
                    )
                }
            }

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    errorMsg = null
                },
                label = { Text(strings.emailLabel) },
                leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("email_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    errorMsg = null
                },
                label = { Text(strings.passwordLabel) },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = null
                        )
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("email_password_input")
            )

            if (!isSignUp) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = {
                            val trimmed = email.trim()
                            if (!trimmed.contains("@") || !trimmed.contains(".")) {
                                errorMsg = strings.emailInvalidError
                                return@TextButton
                            }
                            errorMsg = null
                            sendPasswordReset(
                                email = trimmed,
                                onSuccess = { infoMsg = strings.resetPasswordSent },
                                onError = { errorMsg = localizeError(it) },
                                scope = scope
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(strings.forgotPassword, style = MaterialTheme.typography.labelMedium, color = TavenIndigo)
                    }
                }
            }

            if (!errorMsg.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (!infoMsg.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TavenIndigoSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = infoMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = TavenIndigo,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val trimmed = email.trim()
                    if (!trimmed.contains("@") || !trimmed.contains(".")) {
                        errorMsg = strings.emailInvalidError
                        return@Button
                    }
                    if (password.length < 6) {
                        errorMsg = strings.passwordShortError
                        return@Button
                    }
                    if (isSignUp) {
                        val cleanFirst = firstName.trim()
                        val cleanLast = lastName.trim()
                        if (!isValidNamePart(cleanFirst) || !isValidNamePart(cleanLast)) {
                            errorMsg = strings.nameRequiredError
                            return@Button
                        }
                        errorMsg = null
                        infoMsg = null
                        isSubmitting = true
                        registerWithEmail(
                            email = trimmed,
                            password = password,
                            fullName = combineFirstAndLastName(cleanFirst, cleanLast),
                            onAuthSuccess = {
                                isSubmitting = false
                                onSuccess()
                            },
                            onAuthError = { code ->
                                isSubmitting = false
                                errorMsg = localizeError(code)
                            },
                            scope = scope
                        )
                    } else {
                        errorMsg = null
                        infoMsg = null
                        isSubmitting = true
                        signInWithEmail(
                            email = trimmed,
                            password = password,
                            onAuthSuccess = {
                                isSubmitting = false
                                onSuccess()
                            },
                            onAuthError = { code ->
                                isSubmitting = false
                                errorMsg = localizeError(code)
                            },
                            scope = scope
                        )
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
                    .heightIn(min = 54.dp)
                    .testTag("email_submit_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = TavenWhite,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (isSignUp) strings.emailSignUpSubmit else strings.emailSignInSubmit,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
