package com.dalmia.anicca.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalProvidableLocaleList
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.LayoutDirection
import platform.Foundation.NSLocale
import platform.Foundation.NSLocaleLanguageDirectionRightToLeft
import platform.Foundation.NSUserDefaults
import platform.Foundation.characterDirectionForLanguage
import platform.Foundation.preferredLanguages

/**
 * Makes [language] (a code such as "hi") the app's own language on this iPhone, as Android's
 * AppCompatDelegate.setApplicationLocales does: the app's `AppleLanguages` setting, the one iOS Settings → Anicca →
 * Language also changes. Compose's text reads it at once; iOS's own sheets (share, Photos) from the next start.
 * Null, none saved, changes nothing: a new install follows the phone, and after sign-out the app stays as it was.
 */
fun applyLanguage(language: String?) {
    if (language != null) NSUserDefaults.standardUserDefaults.setObject(listOf(language), forKey = "AppleLanguages")
}

/** The language the app shows now: the one [applyLanguage] set, else the phone's. A tag such as "hi" or "en-IN". */
internal fun appLanguageTag(): String = NSLocale.preferredLanguages.firstOrNull() as? String ?: "en"

/**
 * Shows [content] in the app's language after [applyLanguage]: dates, numbers and right-to-left layout here, and
 * the text through Compose, which reads the same setting. Pass the saved [language] so a change shows at once.
 */
@Composable
fun InChosenLanguage(
    language: String?,
    content: @Composable () -> Unit,
) {
    val tag = remember(language) { appLanguageTag() }
    CompositionLocalProvider(
        LocalProvidableLocaleList provides LocaleList(tag),
        LocalLayoutDirection provides layoutDirection(tag),
        content = content,
    )
}

internal fun layoutDirection(tag: String): LayoutDirection =
    if (NSLocale.characterDirectionForLanguage(tag.substringBefore('-')) == NSLocaleLanguageDirectionRightToLeft) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }
