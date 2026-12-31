package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.ThemeMode

private val TavenLightColorScheme = lightColorScheme(
    primary = TavenIndigo,
    onPrimary = TavenWhite,
    primaryContainer = TavenIndigoSoft,
    onPrimaryContainer = TavenIndigoDeep,
    secondary = TavenSkyCyan,
    onSecondary = TavenObsidian,
    secondaryContainer = TavenSurfaceSoft,
    onSecondaryContainer = TavenObsidian,
    tertiary = TavenCoral,
    onTertiary = TavenWhite,
    tertiaryContainer = TavenCoralSoft,
    onTertiaryContainer = TavenCoral,
    background = TavenWhite,
    onBackground = TavenObsidian,
    surface = TavenWhite,
    onSurface = TavenObsidian,
    surfaceVariant = TavenSurfaceSoft,
    onSurfaceVariant = TavenMutedText,
    outline = TavenOutlineLight,
    outlineVariant = TavenOutlineLight,
    error = TavenError,
    onError = TavenWhite,
    errorContainer = TavenErrorSoft,
    onErrorContainer = TavenError
)

private val TavenShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * Light-only flagship TAVEN 2.0 marketplace theme.
 * [themeMode] parameter is retained for source compatibility and intentionally ignored so the app
 * always renders in the pure-white, Electric Cobalt Indigo palette.
 */
@Composable
fun TavenTheme(
    @Suppress("UNUSED_PARAMETER") themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(view) {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = true
                controller.isAppearanceLightNavigationBars = true
            }
        }
    }

    MaterialTheme(
        colorScheme = TavenLightColorScheme,
        typography = GreenleafTypography,
        shapes = TavenShapes,
        content = content
    )
}

@Composable
fun GreenleafTheme(
    @Suppress("UNUSED_PARAMETER") themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) = TavenTheme(content = content)
