package com.dalmia.anicca.ui.common

import androidx.compose.ui.text.intl.Locale
import kotlinx.coroutines.runBlocking

// Android's Resources.getString(id, args) does exactly this.
internal actual fun formatText(
    locale: Locale,
    text: String,
    formatArgs: Array<out Any>,
): String = String.format(locale.platformLocale, text, *formatArgs)

internal actual fun <T> blocking(block: suspend () -> T): T = runBlocking { block() }
