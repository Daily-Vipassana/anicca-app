package com.dalmia.anicca.ui.sit

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SitRouteTest {
    @get:Rule
    val compose = createComposeRule()

    private val container = FakeAppContainer()

    private fun show() {
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme { SitRoute(FakeNavigator()) }
            }
        }
        compose.waitForIdle()
    }

    private fun anapanaSwitch() = compose.onNode(isToggleable())

    @Test
    fun `Sit opens with Anapana on the first time`() {
        show()

        anapanaSwitch().assertIsOn()
    }

    @Test
    fun `Sit opens with Anapana off when it was last turned off`() {
        container.sitSettings.anapana.value = false
        show()

        anapanaSwitch().assertIsOff()
        compose.onNodeWithText("55 min").assertExists()
    }

    @Test
    fun `turning Anapana off is saved`() {
        show()

        anapanaSwitch().performClick()
        compose.waitForIdle()

        assertThat(container.sitSettings.anapana.value).isFalse()
        anapanaSwitch().assertIsOff()
    }
}
