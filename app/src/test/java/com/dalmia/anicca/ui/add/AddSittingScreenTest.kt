package com.dalmia.anicca.ui.add

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.AppEvent
import com.dalmia.anicca.domain.ManualSittingDraft
import com.dalmia.anicca.domain.ManualSittingProblem
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
class AddSittingScreenTest {
    @get:Rule
    val compose = createComposeRule()

    // FakeAppContainer's clock: 2026-12-14 06:00 UTC = 11:30 AM in Kolkata.
    private val container = FakeAppContainer()
    private val navigator = FakeNavigator()

    private fun showRoute() {
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme { AddRoute(navigator) }
            }
        }
    }

    private fun showScreen(state: AddSittingState) {
        compose.setContent {
            AniccaTheme {
                AddSittingScreen(
                    state = state,
                    onClose = {},
                    onSave = {},
                    onDateChange = {},
                    onTimeChange = {},
                    onDurationChange = {},
                )
            }
        }
    }

    private val today = LocalDate.parse("2026-12-14")

    @Test
    fun `shows the title, Save and the three rows with today, now and 1 hour`() {
        showRoute()

        compose.onNodeWithText("Add a sitting").assertIsDisplayed()
        compose.onNodeWithContentDescription("Close").assertIsDisplayed()
        compose.onNodeWithText("Save").assertIsEnabled()
        compose.onNodeWithText("Date").assertIsDisplayed()
        compose.onNodeWithText("Today").assertIsDisplayed()
        compose.onNodeWithText("Start time").assertIsDisplayed()
        compose.onNodeWithText("11:30 AM").assertIsDisplayed()
        compose.onNodeWithText("Duration").assertIsDisplayed()
        compose.onNodeWithText("1h").assertIsDisplayed()
    }

    @Test
    fun `Save stores a hand-added sitting and opens it in place of the form`() {
        showRoute()

        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()

        val saved = container.sittings.all.value
        assertThat(saved).hasSize(1)
        assertThat(saved.single().copy(id = "x"))
            .isEqualTo(
                Sitting(
                    id = "x",
                    startedAt = Instant.parse("2026-12-14T06:00:00Z"),
                    timeSatSeconds = 3_600,
                    source = SittingSource.MANUAL,
                    startWithAnapana = null,
                ),
            )
        assertThat(navigator.visited).containsExactly("back", "sitting:${saved.single().id}").inOrder()
        assertThat(container.analytics.logged).containsExactly(AppEvent.SITTING_ADDED to 60L)
    }

    @Test
    fun `close goes back without saving`() {
        showRoute()

        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()

        assertThat(container.sittings.all.value).isEmpty()
        assertThat(navigator.visited).containsExactly("back")
        assertThat(container.analytics.logged).isEmpty()
    }

    @Test
    fun `a duration of zero can't be saved`() {
        val draft = ManualSittingDraft(today, LocalTime(11, 0), 0)

        showScreen(AddSittingState(draft, today, ManualSittingProblem.NO_DURATION))

        compose.onNodeWithText("0m").assertIsDisplayed()
        compose.onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test
    fun `a start time later today can't be saved`() {
        val draft = ManualSittingDraft(today, LocalTime(20, 0), 60)

        showScreen(AddSittingState(draft, today, ManualSittingProblem.IN_THE_FUTURE))

        compose.onNodeWithText("8:00 PM").assertIsDisplayed()
        compose.onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test
    fun `an earlier date shows its weekday and date`() {
        val draft = ManualSittingDraft(LocalDate.parse("2026-12-10"), LocalTime(19, 30), 60)

        showScreen(AddSittingState(draft, today, problem = null))

        compose.onNodeWithText("Thu 10 Dec").assertIsDisplayed()
        compose.onNodeWithText("7:30 PM").assertIsDisplayed()
    }

    @Test
    fun `taking the duration down to nothing in the picker disables Save`() {
        showRoute()

        compose.onNodeWithText("Duration").performClick()
        compose.onNodeWithContentDescription("Fewer hours").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("0m").assertIsDisplayed()
        compose.onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test
    fun `changing the duration in the picker saves the new length`() {
        showRoute()

        compose.onNodeWithText("Duration").performClick()
        compose.onNodeWithContentDescription("More minutes").performClick()
        compose.onNodeWithContentDescription("More minutes").performClick()
        compose.onNodeWithContentDescription("More minutes").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("1h 15m").assertIsDisplayed()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()

        assertThat(
            container.sittings.all.value
                .single()
                .timeSatSeconds,
        ).isEqualTo(75 * 60L)
    }

    @Test
    fun `the start time row opens the time picker and Done keeps the time`() {
        showRoute()

        compose.onNodeWithText("Start time").performClick()
        compose.onNodeWithText("Done").performScrollTo().performClick()
        compose.waitForIdle()

        compose.onNodeWithText("11:30 AM").assertIsDisplayed()
    }

    @Test
    fun `the date row opens the date picker`() {
        showRoute()

        compose.onNodeWithText("Date").performClick()
        compose.onNodeWithText("Done").performScrollTo().performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Today").assertIsDisplayed()
    }

    @Test
    fun `picking an earlier day in the date picker saves that day`() {
        showRoute()

        compose.onNodeWithText("Date").performClick()
        compose.onNodeWithText("December 10", substring = true).performClick()
        compose.onNodeWithText("Done").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Thu 10 Dec").assertIsDisplayed()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()

        assertThat(
            container.sittings.all.value
                .single()
                .startedAt,
        ).isEqualTo(Instant.parse("2026-12-10T06:00:00Z"))
    }
}
