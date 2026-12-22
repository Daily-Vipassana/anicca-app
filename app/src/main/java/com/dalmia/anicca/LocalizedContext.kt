package com.dalmia.anicca

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.LocaleManagerCompat

/**
 * A context in the language chosen in the app, for text shown outside a screen (notifications, the widget).
 * On Android 12 and older the chosen language reaches only the screens, so the rest would stay in the phone's language.
 * Returns this context when the app follows the phone's language.
 */
fun Context.localized(): Context {
    // AppCompatDelegate holds a choice made in this run; LocaleManagerCompat reads the saved one,
    // which on Android 12 and older is all there is when the app starts without a screen (an alarm, the widget).
    val locales =
        AppCompatDelegate.getApplicationLocales().takeUnless { it.isEmpty }
            ?: LocaleManagerCompat.getApplicationLocales(this)
    if (locales.isEmpty) return this
    val config = Configuration(resources.configuration)
    config.setLocales(LocaleList.forLanguageTags(locales.toLanguageTags()))
    return createConfigurationContext(config)
}
