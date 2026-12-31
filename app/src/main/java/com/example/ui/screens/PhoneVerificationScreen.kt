package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.auth.PhoneVerificationApi
import com.example.auth.PhoneVerificationException
import com.example.auth.TelegramVerifySession
import com.example.auth.TelegramVerifyStatus
import com.example.data.AppLanguage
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
import com.example.ui.theme.TavenSkyCyan
import com.example.ui.theme.TavenSurfaceSoft
import com.example.ui.theme.TavenTelegramBlue
import com.example.ui.theme.TavenTelegramSoft
import com.example.ui.theme.TavenWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TELEGRAM_POLL_INTERVAL_MS = 2_500L

@Composable
fun PhoneVerificationScreen(
    language: AppLanguage,
    userEmail: String,
    userName: String,
    onLanguageChange: (AppLanguage) -> Unit,
    onPhoneVerified: (String) -> Unit,
    onSignOut: () -> Unit,
    onStartTelegramVerification: (suspend (langCode: String) -> Result<TelegramVerifySession>)? = null,
    onPollTelegramStatus: (suspend (sessionId: String) -> Result<TelegramVerifyStatus>)? = null,
    onOpenTelegramUrl: ((String) -> Boolean)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val strings = AppStrings.forLanguage(language)
    val api = remember { PhoneVerificationApi() }

    val latestOnPhoneVerified by rememberUpdatedState(onPhoneVerified)
    val latestStrings by rememberUpdatedState(strings)

    var activeSession by remember { mutableStateOf<TelegramVerifySession?>(null) }
    var secondsLeft by remember { mutableIntStateOf(0) }
    var isStarting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var resumeTrigger by remember { mutableIntStateOf(0) }
    var completed by remember { mutableStateOf(false) }

    fun mapError(err: Throwable): String {
        val code = (err as? PhoneVerificationException)?.code
        return when (code) {
            "unconfigured", "unavailable" -> latestStrings.telegramUnavailableError
            "auth_required", "forbidden" -> latestStrings.telegramAuthError
            "rate_limited" -> latestStrings.telegramRateLimitError
            else -> latestStrings.telegramNetworkError
        }
    }

    fun openBotUrl(botUrl: String): Boolean {
        if (!botUrl.startsWith("https://t.me/", ignoreCase = true)) {
            errorMessage = strings.telegramOpenAppError
            return false
        }
        val opened = if (onOpenTelegramUrl != null) {
            onOpenTelegramUrl(botUrl)
        } else {
            launchTelegramIntent(context, botUrl)
        }
        if (!opened) {
            errorMessage = strings.telegramOpenAppError
        }
        return opened
    }

    fun startVerification() {
        if (isStarting || completed) return
        errorMessage = null
        isStarting = true
        scope.launch {
            val result = if (onStartTelegramVerification != null) {
                onStartTelegramVerification(language.code)
            } else {
                api.startSession(language.code)
            }
            isStarting = false
            result.onSuccess { session ->
                activeSession = session
                secondsLeft = session.expiresInSec
                openBotUrl(session.botUrl)
            }.onFailure { err ->
                errorMessage = mapError(err)
            }
        }
    }

    fun restartVerification() {
        activeSession = null
        secondsLeft = 0
        errorMessage = null
        completed = false
    }

    // Trigger an immediate status re-check when returning from Telegram
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && activeSession != null && !completed) {
                resumeTrigger++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Local 1-second session countdown timer
    LaunchedEffect(activeSession?.sessionId) {
        val session = activeSession ?: return@LaunchedEffect
        secondsLeft = session.expiresInSec
        while (secondsLeft > 0 && !completed) {
            delay(1_000L)
            secondsLeft--
        }
        if (secondsLeft <= 0 && !completed && activeSession?.sessionId == session.sessionId) {
            activeSession = null
            errorMessage = latestStrings.telegramSessionExpiredError
        }
    }

    // Backend polling every 2.5s while a Telegram session is active
    LaunchedEffect(activeSession?.sessionId, resumeTrigger) {
        val session = activeSession ?: return@LaunchedEffect
        while (activeSession?.sessionId == session.sessionId && !completed) {
            val res = if (onPollTelegramStatus != null) {
                onPollTelegramStatus(session.sessionId)
            } else {
                api.pollStatus(session.sessionId)
            }
            var shouldStop = false
            res.onSuccess { status ->
                when (status) {
                    is TelegramVerifyStatus.Verified -> {
                        completed = true
                        activeSession = null
                        shouldStop = true
                        latestOnPhoneVerified(status.phoneE164)
                    }
                    TelegramVerifyStatus.Expired -> {
                        activeSession = null
                        secondsLeft = 0
                        errorMessage = latestStrings.telegramSessionExpiredError
                        shouldStop = true
                    }
                    TelegramVerifyStatus.Pending -> Unit
                }
            }.onFailure { err ->
                val code = (err as? PhoneVerificationException)?.code
                if (code == "auth_required" || code == "forbidden" || code == "unavailable" || code == "unconfigured") {
                    activeSession = null
                    secondsLeft = 0
                    errorMessage = mapError(err)
                    shouldStop = true
                }
            }
            if (shouldStop) break
            delay(TELEGRAM_POLL_INTERVAL_MS)
        }
    }

    val scrollState = rememberScrollState()
    val backdropState = rememberLiquidBackdropState()
    ObserveScrollForBackdrop(scrollState, backdropState)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        // Editorial pure-white backdrop with subtle indigo & sky ambient refractions
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquidBackdropSource(backdropState)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                TavenIndigoSoft.copy(alpha = 0.65f),
                                TavenWhite,
                                TavenSurfaceSoft
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(220.dp)
                    .clip(CircleShape)
                    .background(TavenSkyCyan.copy(alpha = 0.14f))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(210.dp)
                    .clip(CircleShape)
                    .background(TavenIndigo.copy(alpha = 0.08f))
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TavenBrandLogo(
                    variant = TavenLogoVariant.HORIZONTAL,
                    height = 28.dp,
                    contentDescription = strings.brandName
                )
                TavenLanguageSwitcher(
                    selected = language,
                    onSelect = onLanguageChange,
                    compact = true
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                alpha = 0.82f,
                blurRadius = 14.dp,
                backdropState = backdropState,
                elevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = TavenTelegramSoft,
                        modifier = Modifier.size(68.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (activeSession == null) {
                                TelegramPlaneIcon(
                                    size = 32.dp,
                                    tint = TavenTelegramBlue
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = TavenTelegramBlue,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = if (activeSession == null) strings.phoneVerifyTitle else strings.telegramWaitingTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = if (activeSession == null) strings.phoneVerifySubtitle else strings.telegramWaitingHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    if (userEmail.isNotBlank() || userName.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = strings.phoneVerifySignedInAs,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = listOf(userName, userEmail).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    val session = activeSession
                    if (session == null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.telegramFreeNote,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }

                        Button(
                            onClick = { startVerification() },
                            enabled = !isStarting,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TavenTelegramBlue,
                                contentColor = TavenWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("telegram_verify_start_button")
                        ) {
                            if (isStarting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = TavenWhite,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(strings.startingTelegramVerify, style = MaterialTheme.typography.labelLarge)
                            } else {
                                TelegramPlaneIcon(
                                    size = 18.dp,
                                    tint = TavenWhite
                                )
                                Spacer(modifier = Modifier.width(9.dp))
                                Text(strings.verifyViaTelegramBtn, style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        AnimatedVisibility(visible = isStarting) {
                            Text(
                                text = strings.telegramColdStartHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = strings.telegramCountdownLabel(secondsLeft),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.testTag("telegram_countdown_label")
                                )
                            }
                        }

                        Button(
                            onClick = { openBotUrl(session.botUrl) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TavenTelegramBlue,
                                contentColor = TavenWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("telegram_open_again_button")
                        ) {
                            TelegramPlaneIcon(
                                size = 18.dp,
                                tint = TavenWhite
                            )
                            Spacer(modifier = Modifier.width(9.dp))
                            Text(strings.telegramOpenAgainBtn, style = MaterialTheme.typography.labelLarge)
                        }

                        TextButton(
                            onClick = { restartVerification() },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("telegram_restart_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.telegramRestartBtn)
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
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .padding(12.dp)
                                    .testTag("phone_verify_error")
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .heightIn(min = 48.dp)
                    .testTag("phone_verify_signout_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.switchAccountBtn)
            }
        }
    }
}

private fun launchTelegramIntent(context: Context, botUrl: String): Boolean {
    val parsed = botUrl.toUri()
    val botUsername = parsed.pathSegments.firstOrNull().orEmpty()
    val startParam = parsed.getQueryParameter("start").orEmpty()
    val directTgUri = if (botUsername.isNotBlank() && startParam.isNotBlank()) {
        "tg://resolve?domain=$botUsername&start=$startParam".toUri()
    } else {
        null
    }

    if (directTgUri != null) {
        try {
            val tgIntent = Intent(Intent.ACTION_VIEW, directTgUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(tgIntent)
            return true
        } catch (_: ActivityNotFoundException) {
            // Fall through to HTTPS t.me link
        } catch (_: Exception) {
            // Fall through to HTTPS t.me link
        }
    }

    return try {
        val intent = Intent(Intent.ACTION_VIEW, parsed).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }
}
