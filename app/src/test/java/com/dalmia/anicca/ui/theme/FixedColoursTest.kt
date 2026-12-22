package com.dalmia.anicca.ui.theme

import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.io.File

/**
 * Screens take their colours from the theme (`AppColors.Ink`, `Surface`, …), so they work in light and dark.
 * A colour typed in directly stays the same in both, and is usually unreadable in one of them.
 *
 * Sit, the player and the share image look the same in both themes on purpose, so they are left out.
 * Anywhere else, a line that really must keep one colour ends with `// same in both themes: <reason>`.
 */
class FixedColoursTest {
    @Test
    fun `screens use only theme colours`() {
        // The screens are in shared/, for both phones.
        val files =
            listOf("commonMain", "androidMain", "iosMain")
                .flatMap { File("../shared/src/$it/kotlin/com/dalmia/anicca/ui").walkTopDown() }
                .filter { it.extension == "kt" && it.parentFile?.name !in SAME_IN_BOTH_THEMES }
                .toList()
        assertWithMessage("screen files found").that(files).isNotEmpty()

        val fixed =
            files.flatMap { file ->
                file.readLines().mapIndexedNotNull { index, line ->
                    if (FIXED_COLOUR.containsMatchIn(line) &&
                        ALLOWED !in line
                    ) {
                        "${file.name}:${index + 1}: ${line.trim()}"
                    } else {
                        null
                    }
                }
            }

        assertWithMessage("Use a theme colour from AppColors instead, or explain with '$ALLOWED <reason>'")
            .that(fixed)
            .isEmpty()
    }

    @Test
    fun `the check spots colours typed in directly`() {
        listOf(
            "Color(0xFF21211F)",
            "tint = Color.White",
            "color = Color.Black",
            "LightPalette.ink",
            "NightPalette.surface",
        ).forEach { assertWithMessage(it).that(FIXED_COLOUR.containsMatchIn(it)).isTrue() }
        listOf("AppColors.Ink", "Color.Transparent", "Color.Unspecified", "LocalPalette.current == LightPalette")
            .forEach { assertWithMessage(it).that(FIXED_COLOUR.containsMatchIn(it)).isFalse() }
    }

    private companion object {
        /** Folders under ui/ that look the same in both themes on purpose, plus the theme itself. */
        val SAME_IN_BOTH_THEMES = setOf("theme", "sit", "player", "share")
        const val ALLOWED = "// same in both themes:"
        val FIXED_COLOUR =
            Regex(
                """Color\(0x|Color\.(White|Black|Red|Green|Blue|Yellow|Cyan|Magenta|Gray|DarkGray|LightGray)\b|""" +
                    """(Light|Night)Palette\.\w""",
            )
    }
}
