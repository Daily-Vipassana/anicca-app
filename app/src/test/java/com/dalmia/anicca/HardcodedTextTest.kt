package com.dalmia.anicca

import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.io.File

/**
 * The app is translated, so every word a person sees comes from `values/strings_*.xml` (the screens' in
 * `shared/src/commonMain/composeResources/`, notifications' and the widget's in `app/src/main/res/`)
 * and its copy in each language folder. English typed into Kotlin would show in every language.
 * Dates, times and numbers follow the phone's language, so `Locale.ENGLISH` and `Locale.US` are not used.
 *
 * `domain/Language.kt` (in shared/) holds each language's own name, so it is left out.
 */
class HardcodedTextTest {
    @Test
    fun `no English text is typed into the code`() {
        val files =
            listOf("src/main/java", "../shared/src/commonMain", "../shared/src/androidMain", "../shared/src/iosMain")
                .flatMap { File(it).walkTopDown() }
                .filter { it.extension == "kt" && !it.path.endsWith(ALLOWED_FILE) }
                .toList()
        assertWithMessage("source files found").that(files).isNotEmpty()

        val typed =
            files.flatMap { file ->
                file.readLines().mapIndexedNotNull { index, line ->
                    if (hasTypedText(line)) "${file.name}:${index + 1}: ${line.trim()}" else null
                }
            }

        assertWithMessage("Put this text in values/strings_*.xml and every language folder")
            .that(typed)
            .isEmpty()
    }

    @Test
    fun `the check spots text typed in directly`() {
        listOf(
            """Text("Delete")""",
            """Text(text = "Save it")""",
            """contentDescription = "Close",""",
            """Text("${'$'}count sat")""",
            """String.format(Locale.US, "%d", n)""",
            """DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)""",
        ).forEach { assertWithMessage(it).that(hasTypedText(it)).isTrue() }
        listOf(
            """Text(stringResource(R.string.home_delete))""",
            """Text("·")""",
            """Text("${'$'}count")""",
            """Text("${'$'}{a.b} · ${'$'}c")""",
            """contentDescription = null""",
            """// Text("Example in a comment")""",
        ).forEach { assertWithMessage(it).that(hasTypedText(it)).isFalse() }
    }

    private companion object {
        const val ALLOWED_FILE = "domain/Language.kt"
        val TEXT_LITERAL = Regex("""(\bText\(\s*(text\s*=\s*)?|contentDescription\s*=\s*)"([^"]*)"""")
        val TEMPLATE = Regex("""\$\{[^}]*\}|\$\w+""")
        val LETTER = Regex("""\p{L}""")
        val FIXED_LOCALE = Regex("""\bLocale\.(ENGLISH|US|UK)\b""")

        fun hasTypedText(line: String): Boolean {
            val code = line.trim()
            if (code.startsWith("//") || code.startsWith("*")) return false
            return FIXED_LOCALE.containsMatchIn(code) ||
                TEXT_LITERAL.findAll(code).any { LETTER.containsMatchIn(TEMPLATE.replace(it.groupValues[3], "")) }
        }
    }
}
