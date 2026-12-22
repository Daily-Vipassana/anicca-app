package com.dalmia.anicca

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.domain.ThemeMode
import com.dalmia.anicca.reminders.KeepRemindersSet
import com.dalmia.anicca.ui.common.InChosenLanguage
import com.dalmia.anicca.ui.common.applyLanguage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking
import platform.UIKit.UIViewController

/**
 * The iPhone app's screens. Swift builds the [container] and shows what this returns.
 * They follow the account's saved language, and switch as soon as it changes (Profile, or sign-in).
 */
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun MainViewController(
    container: AppContainer,
    startMode: ThemeMode,
): UIViewController {
    // ponytail: one blocking read of the settings file, already open for the theme, so the first frame has the language.
    val startLanguage = runBlocking { container.themeSettings.language().first() }
    applyLanguage(startLanguage)
    return ComposeUIViewController {
        // Applied before the screens hear of it, so they read the new language when they redraw.
        val languages = remember(container) { container.themeSettings.language().onEach(::applyLanguage) }
        val language by languages.collectAsStateWithLifecycle(startLanguage)
        InChosenLanguage(language) { App(container, startMode, extras = { KeepRemindersSet(container) }) }
    }
}
