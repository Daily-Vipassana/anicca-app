package com.dalmia.anicca.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val colors =
    lightColorScheme(
        primary = AppColors.Accent,
        onPrimary = AppColors.OnAccent,
        background = AppColors.Background,
        onBackground = AppColors.Ink,
        surface = AppColors.Surface,
        onSurface = AppColors.Ink,
        outline = AppColors.Hairline,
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

/** The Anicca look: flat, one orange accent, Inter. Wrap every screen in this. */
@Composable
fun AniccaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}
