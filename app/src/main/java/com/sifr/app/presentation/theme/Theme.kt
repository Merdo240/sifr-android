package com.sifr.app.presentation.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.sifr.app.domain.models.ThemeMode

data class SifrExtendedColors(
    val background: Color,
    val surface: Color,
    val elevatedSurface: Color,
    val accent: Color,
    val onAccent: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val divider: Color,
    val error: Color,
    val isDark: Boolean
)

private val DarkExtendedColors = SifrExtendedColors(
    background = DarkBackground,
    surface = DarkSurface,
    elevatedSurface = DarkElevatedSurface,
    accent = DarkPrimaryAccent,
    onAccent = DarkBackground,
    primaryText = DarkPrimaryText,
    secondaryText = DarkSecondaryText,
    divider = DarkDivider,
    error = DarkError,
    isDark = true
)

private val LightExtendedColors = SifrExtendedColors(
    background = LightBackground,
    surface = LightSurface,
    elevatedSurface = LightElevatedSurface,
    accent = LightPrimaryAccent,
    onAccent = LightSurface,
    primaryText = LightPrimaryText,
    secondaryText = LightSecondaryText,
    divider = LightDivider,
    error = LightError,
    isDark = false
)

val LocalSifrColors = staticCompositionLocalOf { DarkExtendedColors }

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimaryAccent,
    onPrimary = DarkBackground,
    primaryContainer = DarkElevatedSurface,
    onPrimaryContainer = DarkPrimaryAccent,
    secondary = DarkSecondaryText,
    onSecondary = DarkBackground,
    secondaryContainer = DarkElevatedSurface,
    onSecondaryContainer = DarkPrimaryText,
    background = DarkBackground,
    onBackground = DarkPrimaryText,
    surface = DarkSurface,
    onSurface = DarkPrimaryText,
    surfaceVariant = DarkElevatedSurface,
    onSurfaceVariant = DarkSecondaryText,
    outline = DarkDivider,
    outlineVariant = DarkDivider,
    error = DarkError,
    onError = DarkBackground
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimaryAccent,
    onPrimary = LightSurface,
    primaryContainer = LightElevatedSurface,
    onPrimaryContainer = LightPrimaryAccent,
    secondary = LightSecondaryText,
    onSecondary = LightSurface,
    secondaryContainer = LightElevatedSurface,
    onSecondaryContainer = LightPrimaryText,
    background = LightBackground,
    onBackground = LightPrimaryText,
    surface = LightSurface,
    onSurface = LightPrimaryText,
    surfaceVariant = LightElevatedSurface,
    onSurfaceVariant = LightSecondaryText,
    outline = LightDivider,
    outlineVariant = LightDivider,
    error = LightError,
    onError = LightSurface
)

object SifrThemeTokens {
    val colors: SifrExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSifrColors.current
}

@Composable
fun SifrTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val extendedColors = if (isDark) DarkExtendedColors else LightExtendedColors
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalSifrColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SifrTypography,
            shapes = SifrShapes,
            content = content
        )
    }
}
