package com.dalmia.anicca.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val lightColors =
    lightColorScheme(
        primary = AppColors.Accent,
        onPrimary = AppColors.OnAccent,
        background = LightPalette.background,
        onBackground = LightPalette.ink,
        surface = LightPalette.surface,
        onSurface = LightPalette.ink,
        outline = LightPalette.hairline,
        error = AppColors.Destructive,
    )

private val darkColors =
    darkColorScheme(
        primary = AppColors.Accent,
        onPrimary = AppColors.OnAccent,
        background = NightPalette.background,
        onBackground = NightPalette.ink,
        surface = NightPalette.surface,
        onSurface = NightPalette.ink,
        outline = NightPalette.hairline,
        error = AppColors.Destructive,
    )

private val typography =
    Typography(
        bodyLarge = AppType.Body,
        bodyMedium = AppType.Meta,
        bodySmall = AppType.Caption,
        titleLarge = AppType.SheetTitle,
        titleMedium = AppType.Title,
        labelLarge = AppType.Title,
        labelMedium = AppType.Label,
        labelSmall = AppType.Tab,
    )

/** The Anicca look: flat, one orange accent, Inter. Wrap every screen in this. [dark] picks the dark grey colours. */
@Composable
fun AniccaTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalPalette provides if (dark) NightPalette else LightPalette) {
        MaterialTheme(colorScheme = if (dark) darkColors else lightColors, typography = typography, content = content)
    }
}
