package com.dalmia.anicca

import android.content.res.Configuration
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.allPluralStringResources
import com.dalmia.anicca.shared.resources.allStringArrayResources
import com.dalmia.anicca.shared.resources.allStringResources
import com.google.common.truth.Truth.assertWithMessage
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.getStringArray
import org.jetbrains.compose.resources.getSystemResourceEnvironment
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.util.Locale

/**
 * A few words are shown both on a screen (shared/src/commonMain/composeResources/) and in a notification or the
 * widget (app/src/main/res/), so they are kept in both places. Both copies must say the same in every language.
 */
@RunWith(AndroidJUnit4::class)
class TextInBothPlacesTest {
    @Test
    fun `words kept in both places say the same in every language`() {
        val app = RuntimeEnvironment.getApplication()
        val android = File("src/main/res")
        val ids =
            android
                .resolve("values")
                .listFiles()!!
                .filter { it.name.startsWith("strings") }
                .flatMap { file -> NAME.findAll(file.readText()).map { it.groupValues[1] to it.groupValues[2] } }
                .filter { (kind, name) -> name in composeIds(kind) }
        assertWithMessage("words kept in both places").that(ids).isNotEmpty()

        val tags =
            listOf("en") +
                android
                    .listFiles()!!
                    .map { it.name }
                    .filter { it.startsWith("values-") && it != "values-night" }
                    .map { it.removePrefix("values-").removePrefix("b+") }
        tags.forEach { tag ->
            val config = Configuration(app.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
            val res = app.createConfigurationContext(config).resources
            val phone = Locale.getDefault()
            Locale.setDefault(Locale.forLanguageTag(tag))
            val env = getSystemResourceEnvironment()
            Locale.setDefault(phone)
            ids.forEach { (kind, name) ->
                val (onScreen, outside) =
                    runBlocking {
                        when (kind) {
                            "string" -> {
                                getString(env, Res.allStringResources.getValue(name)) to
                                    res.getText(res.getIdentifier(name, "string", app.packageName)).toString()
                            }

                            "plurals" -> {
                                QUANTITIES.map {
                                    getPluralString(
                                        env,
                                        Res.allPluralStringResources.getValue(name),
                                        it,
                                    )
                                } to
                                    QUANTITIES.map {
                                        res
                                            .getQuantityText(
                                                res.getIdentifier(name, "plurals", app.packageName),
                                                it,
                                            ).toString()
                                    }
                            }

                            else -> {
                                getStringArray(env, Res.allStringArrayResources.getValue(name)) to
                                    res.getStringArray(res.getIdentifier(name, "array", app.packageName)).toList()
                            }
                        }
                    }
                assertWithMessage("$name in $tag").that(onScreen).isEqualTo(outside)
            }
        }
    }

    private fun composeIds(kind: String): Set<String> =
        when (kind) {
            "string" -> Res.allStringResources.keys
            "plurals" -> Res.allPluralStringResources.keys
            else -> Res.allStringArrayResources.keys
        }

    private companion object {
        val NAME = Regex("""<(string|plurals|string-array) name="([^"]+)"""")
        val QUANTITIES = 0..200
    }
}
