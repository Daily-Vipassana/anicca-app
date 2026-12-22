package com.dalmia.anicca.testing

import com.dalmia.anicca.ui.common.AppStrings
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import java.util.Locale
import androidx.compose.ui.text.intl.Locale as ComposeLocale

/** The app's text in [tag]'s language, the way the screens show it. */
fun appStringsIn(tag: String = "en"): AppStrings {
    val phone = Locale.getDefault()
    // Compose resources pick the language folder from the phone's language.
    Locale.setDefault(Locale.forLanguageTag(tag))
    try {
        return AppStrings(ComposeLocale(tag), getSystemResourceEnvironment())
    } finally {
        Locale.setDefault(phone)
    }
}
