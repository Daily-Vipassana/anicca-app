package com.dalmia.anicca.ui.common

import androidx.compose.runtime.Composable
import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

// ponytail: no question yet; the iPhone asks for notifications when its reminders are wired up.
@Composable
actual fun rememberNotificationAsk(onResult: (granted: Boolean) -> Unit): (() -> Unit)? = null

actual fun phoneLanguages(): List<String> = NSLocale.preferredLanguages.map { (it as String).substringBefore('-') }

@Composable
actual fun shownLanguages(): List<String> = phoneLanguages()
