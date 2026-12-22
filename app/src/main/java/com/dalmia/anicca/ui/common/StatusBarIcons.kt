package com.dalmia.anicca.ui.common

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.dalmia.anicca.ui.theme.LightPalette
import com.dalmia.anicca.ui.theme.LocalPalette

/**
 * While this screen shows, the clock and battery icons at the top are [dark] (for a light picture at the top)
 * or light (for a black screen), whatever the theme.
 *
 * The next screen can open before the last one closes, so each open screen's choice is kept in order:
 * the newest one wins, and with none left the theme decides.
 */
@Composable
fun StatusBarIcons(dark: Boolean) {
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

/** One open screen's choice. A class, not a Boolean, so two screens with the same choice stay apart. */
internal class StatusBarChoice(
    val dark: Boolean,
)

/** The open screens' choices, oldest first. Each call returns what the status bar should show now. */
internal class OpenStatusBarChoices {
    private val open = mutableListOf<StatusBarChoice>()

    fun opened(choice: StatusBarChoice): Boolean {
        open += choice
        return choice.dark
    }

    fun closed(
        choice: StatusBarChoice,
        themeDarkIcons: Boolean,
    ): Boolean {
        open -= choice
        return open.lastOrNull()?.dark ?: themeDarkIcons
    }
}

// ponytail: one list for the app's one window, used only on the main thread.
private val openChoices = OpenStatusBarChoices()
