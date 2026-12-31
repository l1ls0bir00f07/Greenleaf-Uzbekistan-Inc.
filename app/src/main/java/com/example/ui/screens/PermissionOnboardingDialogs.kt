package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.location.LocationFetcher
import com.example.location.LocationSettingsCheckResult
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.TavenIndigo
import com.example.ui.theme.TavenIndigoSoft
import com.example.ui.theme.TavenMutedText
import com.example.ui.theme.TavenObsidian
import com.example.ui.theme.TavenWhite
import kotlinx.coroutines.launch

/**
 * Shared check for push notification permission status across API levels.
 */
fun isPushNotificationGranted(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
}

private enum class OnboardingPermStep {
    NOTIFICATIONS,
    LOCATION,
    DONE
}

/**
 * Sequential post-login permission onboarding:
 * 1) Push notifications prompt (API 33+ if not yet granted)
 * 2) Foreground location prompt (if not yet granted), followed by auto-enabling GPS via SettingsClient.
 */
@Composable
fun PostLoginPermissionOnboardingFlow(
    strings: AppStrings,
    onCompleted: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentStep by remember {
        val needsNotif = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !isPushNotificationGranted(context)
        val needsLoc = !LocationFetcher.hasForegroundLocationPermission(context)
        mutableStateOf(
            when {
                needsNotif -> OnboardingPermStep.NOTIFICATIONS
                needsLoc -> OnboardingPermStep.LOCATION
                else -> OnboardingPermStep.DONE
            }
        )
    }

    LaunchedEffect(currentStep) {
        if (currentStep == OnboardingPermStep.DONE) {
            onCompleted()
        }
    }

    fun advanceFromNotifications() {
        currentStep = if (!LocationFetcher.hasForegroundLocationPermission(context)) {
            OnboardingPermStep.LOCATION
        } else {
            OnboardingPermStep.DONE
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        advanceFromNotifications()
    }

    val gpsResolutionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { _ ->
        currentStep = OnboardingPermStep.DONE
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                when (val check = LocationFetcher.checkLocationSettings(context)) {
                    is LocationSettingsCheckResult.ResolutionRequired -> {
                        gpsResolutionLauncher.launch(check.intentSenderRequest)
                    }
                    else -> currentStep = OnboardingPermStep.DONE
                }
            }
        } else {
            currentStep = OnboardingPermStep.DONE
        }
    }

    when (currentStep) {
        OnboardingPermStep.NOTIFICATIONS -> {
            AlertDialog(
                onDismissRequest = { advanceFromNotifications() },
                containerColor = TavenWhite,
                shape = RoundedCornerShape(24.dp),
                icon = {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = TavenIndigoSoft,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = TavenIndigo,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = strings.permNotifTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TavenObsidian
                    )
                },
                text = {
                    Text(
                        text = strings.permNotifBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TavenMutedText
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                advanceFromNotifications()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TavenIndigo,
                            contentColor = TavenWhite
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_perm_notif_allow")
                    ) {
                        Text(strings.permAllowBtn)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { advanceFromNotifications() },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_perm_notif_later")
                    ) {
                        Text(strings.permLaterBtn, color = TavenMutedText)
                    }
                }
            )
        }

        OnboardingPermStep.LOCATION -> {
            AlertDialog(
                onDismissRequest = { currentStep = OnboardingPermStep.DONE },
                containerColor = TavenWhite,
                shape = RoundedCornerShape(24.dp),
                icon = {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = TavenIndigoSoft,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = TavenIndigo,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = strings.permLocationTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TavenObsidian
                    )
                },
                text = {
                    Text(
                        text = strings.permLocationBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TavenMutedText
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TavenIndigo,
                            contentColor = TavenWhite
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_perm_loc_allow")
                    ) {
                        Text(strings.permAllowBtn)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { currentStep = OnboardingPermStep.DONE },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .padding(end = 4.dp)
                            .testTag("onboarding_perm_loc_later")
                    ) {
                        Text(strings.permLaterBtn, color = TavenMutedText)
                    }
                }
            )
        }

        OnboardingPermStep.DONE -> Unit
    }
}
