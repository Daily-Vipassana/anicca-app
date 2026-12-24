package com.dalmia.anicca.ui.sit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.domain.PartMinutes
import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SitScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var started: SittingPlan? = null
    private var closed = false

    private fun show(
        startOn: Boolean = true,
        startMinutes: PartMinutes = PartMinutes(),
    ) {
        compose.setContent {
            var anapana by remember { mutableStateOf(startOn) }
            var minutes by remember { mutableStateOf(startMinutes) }
            AniccaTheme {
                SitScreen(
                    startWithAnapana = anapana,
                    onToggleAnapana = { anapana = it },
                    minutes = minutes,
                    onChangeMinutes = { minutes = it },
                    onStart = { started = it },
                    onClose = { closed = true },
                )
            }
        }
    }

    @Test
    fun `with Anapana the plan is 10, 45 and 10 minutes`() {
        show(startOn = true)

        compose.onNodeWithText("Start with Anapana").assertIsDisplayed()
        compose.onNodeWithText("Anapana").assertIsDisplayed()
        compose.onNodeWithText("Vipassana").assertIsDisplayed()
        compose.onNodeWithText("45 min").assertIsDisplayed()
        compose.onNodeWithText("Metta").assertIsDisplayed()
        compose.onAllNodesWithText("10 min").assertCountEquals(2)
        compose.onNodeWithText("1h 5m").assertIsDisplayed()
    }

    @Test
    fun `turning Anapana off hides its row and leaves Vipassana and Metta as they were`() {
        show(startOn = true)

        compose.onNodeWithText("Start with Anapana").performClick()

        compose.onNodeWithText("Anapana").assertDoesNotExist()
        compose.onNodeWithText("45 min").assertIsDisplayed()
        compose.onNodeWithText("10 min").assertIsDisplayed()
        compose.onNodeWithText("55m").assertIsDisplayed()
    }

    @Test
    fun `turning Anapana off and on again keeps its minutes`() {
        show(startOn = true, startMinutes = PartMinutes(anapana = 20))

        compose.onNodeWithText("Start with Anapana").performClick()
        compose.onNodeWithText("20 min").assertDoesNotExist()
        compose.onNodeWithText("Start with Anapana").performClick()

        compose.onNodeWithText("20 min").assertIsDisplayed()
    }

    @Test
    fun `minus on Vipassana takes 5 minutes off the row and the total`() {
        show(startOn = true)

        fewer()[1].performClick()

        compose.onNodeWithText("40 min").assertIsDisplayed()
        compose.onNodeWithText("1h").assertIsDisplayed()
    }

    @Test
    fun `plus on Metta adds 5 minutes to the row and the total`() {
        show(startOn = true)

        more()[2].performClick()

        compose.onNodeWithText("15 min").assertIsDisplayed()
        compose.onNodeWithText("1h 10m").assertIsDisplayed()
    }

    @Test
    fun `at 5 minutes minus is off and plus is on`() {
        show(startOn = true, startMinutes = PartMinutes(metta = 5))

        fewer()[2].assertIsNotEnabled()
        more()[2].assertIsEnabled()
        fewer()[1].assertIsEnabled()
    }

    @Test
    fun `at 180 minutes plus is off and minus is on`() {
        show(startOn = true, startMinutes = PartMinutes(vipassana = 180))

        compose.onNodeWithText("180 min").assertIsDisplayed()
        more()[1].assertIsNotEnabled()
        fewer()[1].assertIsEnabled()
        more()[2].assertIsEnabled()
    }

    @Test
    fun `start begins the plan that is shown`() {
        show(startOn = true)
        compose.onNodeWithText("Start with Anapana").performClick()
        fewer()[0].performClick()

        compose.onNodeWithText("START").performClick()

        assertThat(started).isEqualTo(SittingPlan(startWithAnapana = false, minutes = PartMinutes(vipassana = 40)))
    }

    private fun fewer() = compose.onAllNodesWithContentDescription("Fewer minutes")

    private fun more() = compose.onAllNodesWithContentDescription("More minutes")

    @Test
    fun `the cross closes Sit`() {
        show()

        compose.onNode(hasContentDescription("Close")).performClick()

        assertThat(closed).isTrue()
    }

    @Test
    fun `the top bar has no title`() {
        show()

        compose.onNodeWithText("Sit").assertDoesNotExist()
    }
}
