package com.dalmia.anicca.ui.common

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppType
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StreakFlameTest {
    @get:Rule
    val compose = createComposeRule()

    private fun layoutOf(text: String): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        compose
            .onNodeWithText(
                text,
            ).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { get -> assertThat(get(layouts)).isTrue() }
        return layouts.single()
    }

    @Test
    fun `a three digit streak is drawn smaller so it fits inside the flame`() {
        compose.setContent {
            AniccaTheme {
                Row {
                    FlameNumber(105, AppSize.StreakFlameWidth, AppType.FlameNumber)
                    FlameNumber(27, AppSize.StreakFlameWidth, AppType.FlameNumber)
                }
            }
        }

        val long = layoutOf("105")
        assertThat(long.lineCount).isEqualTo(1)
        assertThat(long.hasVisualOverflow).isFalse()
        assertThat(long.size.height).isLessThan(layoutOf("27").size.height)
    }
}
