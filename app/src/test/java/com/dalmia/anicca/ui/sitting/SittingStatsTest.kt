package com.dalmia.anicca.ui.sitting

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDateTime
import java.time.ZoneOffset

/** Real text widths (native graphics), to check that Time and the streak banner fit. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h844dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SittingStatsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a 104 week streak banner and a long time each stay on one line`() {
        val today = LocalDateTime.parse("2026-12-18T06:00").atZone(ZoneOffset.UTC)
        val weekly =
            (0L until 104L).map { Sitting("w$it", today.minusWeeks(it).toInstant(), 4500, SittingSource.MANUAL) }
        val res = RuntimeEnvironment.getApplication().resources
        val state = sittingState(weekly.first(), weekly, today.toInstant(), ZoneOffset.UTC, res)
        compose.setContent { AniccaTheme { SittingScreen(state, onBack = {}, onShare = {}, onDone = {}) } }

        assertThat(layoutOf("104 week streak").lineCount).isEqualTo(1)
        assertOneFullLine("1h 15m")
    }

    private fun layoutOf(text: String): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        compose
            .onNodeWithText(text)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { get -> assertThat(get(layouts)).isTrue() }
        return layouts.single()
    }

    private fun assertOneFullLine(text: String) {
        val layout = layoutOf(text)
        assertThat(layout.lineCount).isEqualTo(1)
        assertThat(layout.hasVisualOverflow).isFalse()
    }
}
