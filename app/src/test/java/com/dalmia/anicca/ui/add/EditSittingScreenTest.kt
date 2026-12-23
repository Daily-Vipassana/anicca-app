package com.dalmia.anicca.ui.add

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.ManualSittingDraft
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EditSittingScreenTest {
    @get:Rule
    val compose = createComposeRule()

    // FakeAppContainer's clock: 2026-12-14 06:00 UTC = 11:30 AM in Kolkata.
    private val container = FakeAppContainer()
    private val navigator = FakeNavigator()
    private val zone = TimeZoneContext.System.get("Asia/Kolkata")

    /** Today at 6:02 AM, a timed sitting of 1 hour, as in the mockups. */
    private val morning =
        Sitting(
            id = "morning-1",
            startedAt = LocalDateTime.parse("2026-12-14T06:02:20").toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE),
            timeSatSeconds = 3_600,
            source = SittingSource.PLAYER,
            startWithAnapana = true,
        )

    private fun show(id: String = morning.id) {
        container.sittings.all.value = listOf(morning)
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme { EditRoute(navigator, id) }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `shows Edit sitting filled in with the sitting's date, start time and duration`() {
        show()

        compose.onNodeWithText("Edit sitting").assertIsDisplayed()
        compose.onNodeWithText("Add a sitting").assertDoesNotExist()
        compose.onNodeWithContentDescription("Close").assertIsDisplayed()
        compose.onNodeWithText("Save").assertIsEnabled()
        compose.onNodeWithText("Today").assertIsDisplayed()
        compose.onNodeWithText("6:02 AM").assertIsDisplayed()
        compose.onNodeWithText("1h").assertIsDisplayed()
    }

    @Test
    fun `Save after changing the duration updates the same sitting and goes back`() {
        show()

        compose.onNodeWithText("Duration").performClick()
        compose.onNodeWithContentDescription("Fewer minutes").assertIsNotEnabled()
        compose.onNodeWithContentDescription("More minutes").performClick()
        compose.onNodeWithContentDescription("More minutes").performClick()
        compose.onNodeWithContentDescription("More minutes").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("1h 15m").assertIsDisplayed()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()

        val saved = container.sittings.all.value
        assertThat(saved).containsExactly(morning.copy(timeSatSeconds = 75 * 60L))
        assertThat(navigator.visited).containsExactly("back")
    }

    @Test
    fun `close goes back and changes nothing`() {
        show()

        compose.onNodeWithText("Duration").performClick()
        compose.onNodeWithContentDescription("More minutes").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()

        assertThat(container.sittings.all.value).containsExactly(morning)
        assertThat(navigator.visited).containsExactly("back")
    }

    @Test
    fun `a start time later today can't be saved`() {
        compose.setContent {
            AniccaTheme {
                AddSittingScreen(
                    state =
                        AddSittingState(
                            draft = ManualSittingDraft(LocalDate.parse("2026-12-14"), LocalTime(19, 0), 60),
                            today = LocalDate.parse("2026-12-14"),
                            problem =
                                ManualSittingDraft(LocalDate.parse("2026-12-14"), LocalTime(19, 0), 60)
                                    .problem(container.clock.now(), zone),
                            editing = true,
                        ),
                    onClose = {},
                    onSave = {},
                    onDateChange = {},
                    onTimeChange = {},
                    onDurationChange = {},
                )
            }
        }

        compose.onNodeWithText("Edit sitting").assertIsDisplayed()
        compose.onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test
    fun `a sitting that no longer exists goes straight back`() {
        show(id = "gone")

        assertThat(navigator.visited).containsExactly("back")
        assertThat(container.sittings.all.value).containsExactly(morning)
    }
}
