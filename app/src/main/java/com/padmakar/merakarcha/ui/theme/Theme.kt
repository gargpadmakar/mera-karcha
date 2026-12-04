package com.padmakar.merakarcha.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.padmakar.merakarcha.domain.model.ThemeMode

private val MeraDarkColorScheme = darkColorScheme(
    primary = AccentViolet,
    onPrimary = DarkTextPrimary,
    primaryContainer = AccentVioletSoft,
    onPrimaryContainer = DarkTextPrimary,
    secondary = AccentMagenta,
    onSecondary = DarkTextPrimary,
    secondaryContainer = AccentMagentaSoft,
    onSecondaryContainer = DarkTextPrimary,
    background = VoidBlack,
    onBackground = DarkTextPrimary,
    surface = ObsidianSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = ElevatedCharcoal,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkHairline,
    error = DangerRose
)

private val MeraLightColorScheme = lightColorScheme(
    primary = AccentViolet,
    onPrimary = PureCard,
    primaryContainer = AccentVioletSoft,
    onPrimaryContainer = LightTextPrimary,
    secondary = AccentMagenta,
    onSecondary = PureCard,
    secondaryContainer = AccentMagentaSoft,
    onSecondaryContainer = LightTextPrimary,
    background = PorcelainWhite,
    onBackground = LightTextPrimary,
    surface = PureCard,
    onSurface = LightTextPrimary,
    surfaceVariant = SoftMist,
    onSurfaceVariant = LightTextSecondary,
    outline = LightHairline,
    error = DangerRose
)

object MeraTheme {
    val colors: MeraKarchaExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMeraKarchaColors.current
}

@Composable
fun MeraKarchaTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDarkTheme) MeraDarkColorScheme else MeraLightColorScheme
    val extendedColors = if (useDarkTheme) DarkExtendedColors else LightExtendedColors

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

    CompositionLocalProvider(LocalMeraKarchaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MeraKarchaTypography,
            shapes = MeraKarchaShapes,
            content = content
        )
    }
}
