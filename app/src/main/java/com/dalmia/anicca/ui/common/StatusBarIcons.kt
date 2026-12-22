package com.dalmia.anicca.ui.common

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * While this screen shows, the clock and battery icons at the top are [dark] (for a light picture at the top)
 * or light (for a black screen), whatever the theme. They go back as they were when the screen closes.
 */
@Composable
fun StatusBarIcons(dark: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, dark) {
        val window = (view.context as? Activity)?.window ?: return@DisposableEffect onDispose {}
        val bar = WindowCompat.getInsetsController(window, view)
        val before = bar.isAppearanceLightStatusBars
        bar.isAppearanceLightStatusBars = dark
        onDispose { bar.isAppearanceLightStatusBars = before }
    }
}
