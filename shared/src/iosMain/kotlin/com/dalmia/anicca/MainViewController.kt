package com.dalmia.anicca

import androidx.compose.ui.window.ComposeUIViewController
import com.dalmia.anicca.domain.ThemeMode
import platform.UIKit.UIViewController

/** The iPhone app's screens. Swift builds the [container] and shows what this returns. */
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun MainViewController(
    container: AppContainer,
    startMode: ThemeMode,
): UIViewController = ComposeUIViewController { App(container, startMode) }
