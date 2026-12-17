package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.ThemeMode

private val GreenleafLightColorScheme = lightColorScheme(
    primary = GreenleafPrimaryGreen,
    onPrimary = GreenleafWhite,
    primaryContainer = GreenleafVeryLightGreen,
    onPrimaryContainer = GreenleafTextPrimary,
    secondary = GreenleafSoftGreen,
    onSecondary = GreenleafTextPrimary,
    secondaryContainer = GreenleafSecondaryBg,
    onSecondaryContainer = GreenleafTextPrimary,
    tertiary = GreenleafDeepMintAccent,
    onTertiary = GreenleafWhite,
    tertiaryContainer = GreenleafLightSage,
    onTertiaryContainer = GreenleafTextPrimary,
    background = GreenleafBackground,
    onBackground = GreenleafTextPrimary,
    surface = GreenleafWhite,
    onSurface = GreenleafTextPrimary,
    surfaceVariant = GreenleafSecondaryBg,
    onSurfaceVariant = GreenleafTextSecondary,
    outline = GreenleafOutline,
    outlineVariant = GreenleafOutline,
    error = GreenleafError,
    onError = GreenleafWhite
)

private val ColorErrorDark = Color(0xFFF2B8B5)

private val GreenleafDarkColorScheme = darkColorScheme(
    primary = GreenleafDarkPrimary,
    onPrimary = GreenleafDarkOnPrimary,
    primaryContainer = GreenleafDarkSurfaceVariant,
    onPrimaryContainer = GreenleafDarkTextPrimary,
    secondary = GreenleafDarkSoftGreen,
    onSecondary = GreenleafDarkOnPrimary,
    secondaryContainer = GreenleafDarkSurfaceVariant,
    onSecondaryContainer = GreenleafDarkTextPrimary,
    tertiary = GreenleafSoftGreen,
    onTertiary = GreenleafDarkOnPrimary,
    background = GreenleafDarkBg,
    onBackground = GreenleafDarkTextPrimary,
    surface = GreenleafDarkSurface,
    onSurface = GreenleafDarkTextPrimary,
    surfaceVariant = GreenleafDarkSurfaceVariant,
    onSurfaceVariant = GreenleafDarkTextSecondary,
    outline = GreenleafDarkOutline,
    outlineVariant = GreenleafDarkOutline,
    error = ColorErrorDark,
    onError = GreenleafDarkOnPrimary
)

private val GreenleafShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GreenleafTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> false
    }
    val colorScheme = if (useDarkTheme) GreenleafDarkColorScheme else GreenleafLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDarkTheme
                controller.isAppearanceLightNavigationBars = !useDarkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GreenleafTypography,
        shapes = GreenleafShapes,
        content = content
    )
}
