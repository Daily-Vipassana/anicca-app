package com.dalmia.anicca.ui.sit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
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

    private fun show(startOn: Boolean = true) {
        compose.setContent {
            var anapana by remember { mutableStateOf(startOn) }
            AniccaTheme {
                SitScreen(
                    startWithAnapana = anapana,
                    onToggleAnapana = { anapana = it },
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
    fun `turning Anapana off gives 55 minutes of Vipassana and 10 of Metta`() {
        show(startOn = true)

        compose.onNodeWithText("Start with Anapana").performClick()

        compose.onNodeWithText("Anapana").assertDoesNotExist()
        compose.onNodeWithText("55 min").assertIsDisplayed()
        compose.onNodeWithText("10 min").assertIsDisplayed()
        compose.onNodeWithText("1h 5m").assertIsDisplayed()
    }

    @Test
    fun `start begins the plan that is shown`() {
        show(startOn = true)
        compose.onNodeWithText("Start with Anapana").performClick()

        compose.onNodeWithText("START").performClick()

        assertThat(started).isEqualTo(SittingPlan(startWithAnapana = false))
    }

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
