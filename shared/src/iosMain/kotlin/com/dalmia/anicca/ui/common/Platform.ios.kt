package com.dalmia.anicca.ui.common

import androidx.compose.runtime.Composable
import com.dalmia.anicca.reminders.rememberIosNotificationAsk
import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

@Composable
actual fun rememberNotificationAsk(onResult: (granted: Boolean) -> Unit): (() -> Unit)? =
    rememberIosNotificationAsk(onResult)

actual fun phoneLanguages(): List<String> = NSLocale.preferredLanguages.map { (it as String).substringBefore('-') }

@Composable
actual fun shownLanguages(): List<String> = phoneLanguages()
