package com.dalmia.anicca.ui.nav

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BottomBarTest {
    @get:Rule
    val compose = createComposeRule()

    private var tapped = ""

    private fun show(selected: Tab = Tab.HOME) {
        compose.setContent {
            AniccaTheme {
                BottomBar(
                    selected = selected,
                    onHome = { tapped = "home" },
                    onSit = { tapped = "sit" },
                    onProgress = { tapped = "progress" },
                )
            }
        }
    }

    @Test
    fun `shows Home, Sit and Progress`() {
        show()

        compose.onNodeWithText("Home").assertIsDisplayed()
        compose.onNodeWithText("Sit").assertIsDisplayed()
        compose.onNodeWithText("Progress").assertIsDisplayed()
    }

    @Test
    fun `tapping Sit opens Sit`() {
        show()

        compose.onNodeWithText("Sit").performClick()

        assertThat(tapped).isEqualTo("sit")
    }

    @Test
    fun `tapping Progress opens Progress`() {
        show()

        compose.onNodeWithText("Progress").performClick()

        assertThat(tapped).isEqualTo("progress")
    }

    @Test
    fun `tapping Home on Progress goes home`() {
        show(Tab.PROGRESS)

        compose.onNodeWithText("Home").performClick()

        assertThat(tapped).isEqualTo("home")
    }

    @Test
    fun `on Home, Home is marked selected`() {
        show(Tab.HOME)

        compose.onNodeWithText("Home").assertIsSelected()
        compose.onNodeWithText("Progress").assertIsNotSelected()
    }

    @Test
    fun `on Progress, Progress is marked selected`() {
        show(Tab.PROGRESS)

        compose.onNodeWithText("Progress").assertIsSelected()
        compose.onNodeWithText("Home").assertIsNotSelected()
    }
}
