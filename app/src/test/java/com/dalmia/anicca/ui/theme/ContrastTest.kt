package com.dalmia.anicca.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

/** Text colours stay readable on the screen colours, in light and dark (WCAG: at least 4.5 to 1). */
class ContrastTest {
    @Test
    fun `text is readable on cards and screens in both themes`() {
        listOf("light" to LightPalette, "dark" to NightPalette).forEach { (theme, p) ->
            val text =
                mapOf(
                    "ink" to p.ink,
                    "accentText" to p.accentText,
                    "destructiveText" to p.destructiveText,
                    "hintText" to p.hintText,
                )
            val backgrounds = mapOf("surface" to p.surface, "background" to p.background)
            text.forEach { (textName, textColour) ->
                backgrounds.forEach { (bgName, bg) ->
                    assertWithMessage("$theme theme: $textName on $bgName")
                        .that(contrast(textColour, bg))
                        .isAtLeast(MIN_TEXT_CONTRAST)
                }
            }
        }
    }

    @Test
    fun `contrast is worked out the standard way`() {
        assertWithMessage("black on white").that(contrast(Color.Black, Color.White)).isWithin(0.01).of(21.0)
        assertWithMessage("same colour").that(contrast(Color.White, Color.White)).isWithin(0.01).of(1.0)
    }

    private fun contrast(
        a: Color,
        b: Color,
    ): Double {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + 0.05) / (dark + 0.05)
    }

    private companion object {
        const val MIN_TEXT_CONTRAST = 4.5
    }
}
