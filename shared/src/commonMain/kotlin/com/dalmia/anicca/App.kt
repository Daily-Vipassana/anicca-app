package com.dalmia.anicca

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.domain.ThemeMode
import com.dalmia.anicca.ui.nav.AppNavHost
import com.dalmia.anicca.ui.theme.AniccaTheme

/**
 * The whole app, the same on both phones. [startMode] is the saved theme, read before the first frame.
 * [systemBars] gets whether the app is dark, before the screens; [extras] comes after them.
 */
@Composable
fun App(
    container: AppContainer,
    startMode: ThemeMode,
    systemBars: @Composable (dark: Boolean) -> Unit = {},
    extras: @Composable () -> Unit = {},
) {
    val modes = remember(container) { container.themeSettings.mode() }
    val mode by modes.collectAsStateWithLifecycle(startMode)
    val dark = mode.isDark(phoneDark = isSystemInDarkTheme())
    systemBars(dark)
    CompositionLocalProvider(LocalAppContainer provides container) {
        AniccaTheme(dark = dark) {
            AppNavHost()
            extras()
        }
    }
}
