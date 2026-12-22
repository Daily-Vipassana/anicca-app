package com.dalmia.anicca.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.intl.Locale
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.StringArrayResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.rememberResourceEnvironment
import org.jetbrains.compose.resources.pluralStringResource as composePluralStringResource
import org.jetbrains.compose.resources.stringArrayResource as composeStringArrayResource
import org.jetbrains.compose.resources.stringResource as composeStringResource

/**
 * The app's text in the language the screens show, for text put together outside a composable
 * (a sitting card's lines, a badge's name). On Android this is what `Resources` did before.
 */
class AppStrings(
    /** The language the screens show. */
    val locale: Locale,
    private val environment: ResourceEnvironment,
) {
    fun getString(
        id: StringResource,
        vararg formatArgs: Any,
    ): String = withArgs(locale, blocking { getString(environment, id) }, formatArgs)

    fun getQuantityString(
        id: PluralStringResource,
        quantity: Int,
        vararg formatArgs: Any,
    ): String = withArgs(locale, blocking { getPluralString(environment, id, quantity) }, formatArgs)
}

/** The app's text in the language the screens show right now. */
@Composable
fun rememberAppStrings(): AppStrings {
    val environment = rememberResourceEnvironment()
    val locale = LocalLocale.current
    return remember(environment, locale) { AppStrings(locale, environment) }
}

/** Like Android's stringResource: "%1$d" and the like are filled in the way the phone writes numbers. */
@Composable
fun stringResource(
    id: StringResource,
    vararg formatArgs: Any,
): String = withArgs(LocalLocale.current, composeStringResource(id), formatArgs)

/** Like Android's pluralStringResource. */
@Composable
fun pluralStringResource(
    id: PluralStringResource,
    count: Int,
    vararg formatArgs: Any,
): String = withArgs(LocalLocale.current, composePluralStringResource(id, count), formatArgs)

/**
 * Like Compose's stringArrayResource, but redrawn when the language changes: the iPhone switches language
 * without restarting the screens (see InChosenLanguage), and reading the locale here is what tells Compose to.
 */
@Composable
fun stringArrayResource(id: StringArrayResource): List<String> {
    LocalLocale.current
    return composeStringArrayResource(id)
}

/** Text with no arguments is shown as it is, "%%" included, as on Android. */
private fun withArgs(
    locale: Locale,
    text: String,
    formatArgs: Array<out Any>,
): String = if (formatArgs.isEmpty()) text else formatText(locale, text, formatArgs)

/** [text] with "%1$s", "%1$d" and "%%" filled in, numbers written the way [locale] writes them. */
internal expect fun formatText(
    locale: Locale,
    text: String,
    formatArgs: Array<out Any>,
): String

/** Reads a resource right away. Compose's own text functions read them the same way on both phones. */
internal expect fun <T> blocking(block: suspend () -> T): T
