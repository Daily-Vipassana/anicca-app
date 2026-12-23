package com.dalmia.anicca.ui.common

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.dalmia.anicca.ui.theme.LightPalette
import com.dalmia.anicca.ui.theme.LocalPalette

@Composable
actual fun StatusBarIcons(dark: Boolean) {
    val view = LocalView.current
    val themeDarkIcons = LocalPalette.current == LightPalette
    DisposableEffect(view, dark) {
        val window = (view.context as? Activity)?.window ?: return@DisposableEffect onDispose {}
        val bar = WindowCompat.getInsetsController(window, view)
        val choice = StatusBarChoice(dark)
        bar.isAppearanceLightStatusBars = openChoices.opened(choice)
        onDispose { bar.isAppearanceLightStatusBars = openChoices.closed(choice, themeDarkIcons) }
    }
}
