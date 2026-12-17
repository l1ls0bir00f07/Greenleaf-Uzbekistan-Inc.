package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.auth.PhoneCodeSession
import com.example.auth.startPhoneVerification
import com.example.auth.verifyOtpAndLinkPhone
import com.example.data.AppLanguage
import com.example.ui.components.GreenleafBrandLogo
import com.example.ui.components.GreenleafLogoVariant
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ObserveScrollForBackdrop
import com.example.ui.components.liquidBackdropSource
import com.example.ui.components.rememberLiquidBackdropState
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.GreenleafSoftGreen
import com.example.ui.theme.GreenleafVeryLightGreen
import com.example.util.formatUzPhoneHint
import com.example.util.isValidUzPhone
import com.example.util.toE164UzPhone
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PhoneVerificationScreen(
    language: AppLanguage,
    userEmail: String,
    userName: String,
    initialPhone: String = "+998 ",
    onLanguageChange: (AppLanguage) -> Unit,
    onPhoneVerified: (String) -> Unit,
    onSignOut: () -> Unit,
    onRequestSmsCode: ((
        phoneE164: String,
        onInstantVerified: (String) -> Unit,
        onCodeSent: (String) -> Unit,
        onError: (String) -> Unit
    ) -> Unit)? = null,
    onVerifySmsCode: (suspend (verificationId: String, smsCode: String, phoneE164: String) -> Result<String>)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = remember(language) { AppStrings(language) }

    var phoneInput by remember { mutableStateOf(if (initialPhone.isBlank()) "+998 " else formatUzPhoneHint(initialPhone)) }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendSession by remember { mutableStateOf<PhoneCodeSession?>(null) }
    var resendSecondsLeft by remember { mutableIntStateOf(0) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(resendSecondsLeft) {
        if (resendSecondsLeft > 0) {
            delay(1000L)
            resendSecondsLeft--
        }
    }

    val scrollState = rememberScrollState()
    val backdropState = rememberLiquidBackdropState()
    ObserveScrollForBackdrop(scrollState, backdropState)

    fun triggerSendCode(useResendToken: Boolean) {
        errorMessage = null
        if (!isValidUzPhone(phoneInput)) {
            errorMessage = strings.phoneVerifyInvalidError
            return
        }
        val e164 = toE164UzPhone(phoneInput)
        isBusy = true
        if (onRequestSmsCode != null) {
            onRequestSmsCode(
                e164,
                { verified ->
                    isBusy = false
                    onPhoneVerified(verified)
                },
                { verId ->
                    isBusy = false
                    verificationId = verId
                    resendSecondsLeft = 60
                },
                { err ->
                    isBusy = false
                    errorMessage = err
                }
            )
        } else {
            startPhoneVerification(
                context = context,
                phoneE164 = e164,
                resendToken = if (useResendToken) resendSession?.resendToken else null,
                scope = scope,
                onInstantVerified = { verified ->
                    isBusy = false
                    onPhoneVerified(verified)
                },
                onCodeSent = { session ->
                    isBusy = false
                    resendSession = session
                    verificationId = session.verificationId
                    resendSecondsLeft = 60
                },
                onError = { err ->
                    isBusy = false
                    errorMessage = err
                }
            )
        }
    }

    fun triggerVerifyOtp() {
        errorMessage = null
        val verId = verificationId
        val digits = otpCode.filter { it.isDigit() }
        if (verId.isNullOrBlank() || digits.length < 6) {
            errorMessage = strings.otpInvalidError
            return
        }
        val e164 = toE164UzPhone(phoneInput)
        isBusy = true
        scope.launch {
            val result = if (onVerifySmsCode != null) {
                onVerifySmsCode(verId, digits, e164)
            } else {
                verifyOtpAndLinkPhone(verId, digits, e164)
            }
            isBusy = false
            result.onSuccess { verified ->
                onPhoneVerified(verified)
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: strings.otpInvalidError
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        // Ambient botanical backdrop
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
                                GreenleafVeryLightGreen.copy(alpha = 0.72f),
                                MaterialTheme.colorScheme.background,
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(200.dp)
                    .clip(CircleShape)
                    .background(GreenleafSoftGreen.copy(alpha = 0.20f))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(180.dp)
                    .clip(CircleShape)
                    .background(GreenleafVeryLightGreen.copy(alpha = 0.8f))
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
                GreenleafBrandLogo(
                    variant = GreenleafLogoVariant.HORIZONTAL,
                    height = 28.dp,
                    contentDescription = strings.brandName
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.forEach { langOption ->
                        FilterChip(
                            selected = language == langOption,
                            onClick = { onLanguageChange(langOption) },
                            label = { Text(langOption.code.uppercase()) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                alpha = 0.80f,
                blurRadius = 22.dp,
                backdropState = backdropState,
                elevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(62.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (verificationId == null) Icons.Outlined.PhoneAndroid else Icons.Outlined.Sms,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Text(
                        text = strings.phoneVerifyTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = strings.phoneVerifySubtitle,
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

                    if (verificationId == null) {
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = {
                                phoneInput = formatUzPhoneHint(it)
                                errorMessage = null
                            },
                            label = { Text(strings.phoneVerifyInputLabel) },
                            placeholder = { Text("+998 90 123 45 67") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("phone_verify_input")
                        )

                        Button(
                            onClick = { triggerSendCode(useResendToken = false) },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("send_sms_code_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(strings.sendingSmsCode)
                            } else {
                                Text(strings.sendSmsCodeBtn, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = strings.smsSentHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = phoneInput,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = { raw ->
                                otpCode = raw.filter { it.isDigit() }.take(6)
                                errorMessage = null
                            },
                            label = { Text(strings.otpCodeLabel) },
                            placeholder = { Text("123456") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_code_input")
                        )

                        Button(
                            onClick = { triggerVerifyOtp() },
                            enabled = !isBusy && otpCode.length == 6,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("verify_sms_code_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(strings.verifyingSmsCode)
                            } else {
                                Text(strings.verifySmsCodeBtn, style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    verificationId = null
                                    otpCode = ""
                                    errorMessage = null
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("change_phone_button")
                            ) {
                                Text(strings.changePhoneBtn)
                            }

                            TextButton(
                                onClick = { triggerSendCode(useResendToken = true) },
                                enabled = !isBusy && resendSecondsLeft == 0,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("resend_sms_button")
                            ) {
                                Text(
                                    if (resendSecondsLeft > 0) strings.resendCountdownLabel(resendSecondsLeft)
                                    else strings.resendSmsBtn
                                )
                            }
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
                    imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.switchAccountBtn)
            }
        }
    }
}
