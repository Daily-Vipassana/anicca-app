package com.dalmia.anicca.ui.common

import androidx.compose.ui.text.intl.Locale
import kotlinx.coroutines.runBlocking
import platform.Foundation.NSLocale
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter

private val PLACEHOLDER = Regex("""%(\d+)\$([ds])|%%""")

// The text only uses "%1$s", "%1$d" and "%%", the same as Android's String.format for those.
internal actual fun formatText(
    locale: Locale,
    text: String,
    formatArgs: Array<out Any>,
): String {
    val digits =
        NSNumberFormatter().apply {
            this.locale = NSLocale(localeIdentifier = locale.toLanguageTag())
            usesGroupingSeparator = false
        }
    return PLACEHOLDER.replace(text) { match ->
        if (match.value == "%%") return@replace "%"
        val arg = formatArgs[match.groupValues[1].toInt() - 1]
        if (match.groupValues[2] == "d" && arg is Number) {
            digits.stringFromNumber(NSNumber(long = arg.toLong())) ?: arg.toString()
        } else {
            arg.toString()
        }
    }
}

internal actual fun <T> blocking(block: suspend () -> T): T = runBlocking { block() }
