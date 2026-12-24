package com.dalmia.anicca.ui.sit

import android.Manifest
import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.PartMinutes
import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.player.PlayerStatus
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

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
        compose.onNodeWithText("Anapana").assertDoesNotExist()
        compose.onNodeWithText("55m").assertExists()
    }

    @Test
    fun `Sit opens with the minutes chosen last time`() {
        container.sitSettings.minutes.value = PartMinutes(anapana = 15, vipassana = 60, metta = 20)
        show()

        compose.onNodeWithText("15 min").assertExists()
        compose.onNodeWithText("60 min").assertExists()
        compose.onNodeWithText("20 min").assertExists()
        compose.onNodeWithText("1h 35m").assertExists()
    }

    @Test
    fun `changing a part's minutes is saved`() {
        show()

        compose.onAllNodesWithContentDescription("Fewer minutes")[1].performClick()
        compose.waitForIdle()

        assertThat(container.sitSettings.minutes.value).isEqualTo(PartMinutes(vipassana = 40))
        compose.onNodeWithText("40 min").assertExists()
    }

    @Test
    fun `two taps before the first save comes back both count`() {
        container.sitSettings.savesArrive = false
        show()

        compose.onAllNodesWithContentDescription("Fewer minutes")[1].performClick()
        compose.onAllNodesWithContentDescription("Fewer minutes")[1].performClick()
        compose.waitForIdle()

        compose.onNodeWithText("35 min").assertExists()
        assertThat(container.sitSettings.lastSaved).isEqualTo(PartMinutes(vipassana = 35))
    }

    @Test
    fun `after a tap is saved, minutes from the account show`() {
        show()
        compose.onAllNodesWithContentDescription("Fewer minutes")[1].performClick()
        compose.waitForIdle()

        container.sitSettings.minutes.value = PartMinutes(vipassana = 90)
        compose.waitForIdle()

        compose.onNodeWithText("90 min").assertExists()
    }

    @Test
    fun `start after the notification question uses the chosen minutes`() {
        shadowOf(ApplicationProvider.getApplicationContext<Application>())
            .grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        container.sitSettings.anapana.value = false
        container.sitSettings.minutes.value = PartMinutes(vipassana = 90, metta = 15)
        show()

        compose.onNodeWithText("START").performClick()
        compose.waitForIdle()

        val status = container.player.current.value as PlayerStatus.Active
        assertThat(status.session.plan).isEqualTo(SittingPlan(false, PartMinutes(vipassana = 90, metta = 15)))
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
