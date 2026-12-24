package com.dalmia.anicca.ui.add

import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.ManualSittingDraft
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.domain.TimeOfDay
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.ui.common.NameAndNoteTags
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
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h844dp")
class EditSittingScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    // FakeAppContainer's clock: 2026-12-14 06:00 UTC = 11:30 AM in Kolkata.
    private val container = FakeAppContainer()
    private val navigator = FakeNavigator()
    private val zone = TimeZoneContext.System.get("Asia/Kolkata")

    /** Today at 6:02 AM, a sitting of 1 hour added by hand. */
    private val morning =
        Sitting(
            id = "morning-1",
            startedAt = LocalDateTime.parse("2026-12-14T06:02:20").toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE),
            timeSatSeconds = 3_600,
            source = SittingSource.MANUAL,
            startWithAnapana = null,
        )

    /** The same, tracked in-app, with a name and a note. */
    private val timed =
        morning.copy(
            source = SittingSource.PLAYER,
            startWithAnapana = true,
            name = "Before work",
            note = "Calm",
        )

    private fun name() = compose.onNodeWithTag(NameAndNoteTags.NAME)

    private fun note() = compose.onNodeWithTag(NameAndNoteTags.NOTE)

    private fun show(
        id: String = morning.id,
        sitting: Sitting = morning,
    ) {
        container.sittings.all.value = listOf(sitting)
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
    fun `close after a change asks first, and Discard goes back and changes nothing`() {
        show()

        compose.onNodeWithText("Duration").performClick()
        compose.onNodeWithContentDescription("More minutes").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithContentDescription("Close").performClick()
        compose.onNodeWithText("Discard your changes?").assertIsDisplayed()
        compose.onNodeWithText("Discard").performClick()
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
                            sky = TimeOfDay.EVENING,
                            editing = true,
                        ),
                    name = TextFieldState(),
                    note = TextFieldState(),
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

    @Test
    fun `a sitting added by hand opens with its default name and no note`() {
        show()

        name().assertTextEquals("Morning Sitting")
        // What was typed, not the hint inside the empty box
        compose.onNodeWithTag(NameAndNoteTags.NOTE, useUnmergedTree = true).assertTextEquals("")
    }

    @Test
    fun `Save stores a changed name and note with the new duration`() {
        show()
        name().performTextClearance()
        name().performTextInput(" On the way to work ")
        note().performTextInput("Restless at first")
        compose.onNodeWithText("Duration").performClick()
        compose.onNodeWithContentDescription("More minutes").performClick()
        compose.onNodeWithText("Done").performClick()

        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()

        assertThat(container.sittings.all.value).containsExactly(
            morning.copy(timeSatSeconds = 65 * 60L, name = "On the way to work", note = "Restless at first"),
        )
    }

    @Test
    fun `close with nothing changed goes back at once`() {
        show(sitting = timed)

        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Discard your changes?").assertDoesNotExist()
        assertThat(navigator.visited).containsExactly("back")
    }

    @Test
    fun `a sitting tracked in-app shows only its name and note`() {
        show(sitting = timed)

        compose.onNodeWithText("Edit sitting").assertIsDisplayed()
        compose.onNodeWithText("Date").assertDoesNotExist()
        compose.onNodeWithText("Start time").assertDoesNotExist()
        compose.onNodeWithText("Duration").assertDoesNotExist()
        name().assertTextEquals("Before work")
        note().assertTextEquals("Calm")
    }

    @Test
    fun `Save on a sitting tracked in-app changes only its name and note`() {
        show(sitting = timed)
        name().performTextClearance()
        note().performTextClearance()
        note().performTextInput("Steady")

        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()

        assertThat(container.sittings.all.value).containsExactly(timed.copy(name = null, note = "Steady"))
        assertThat(navigator.visited).containsExactly("back")
    }

    @Test
    fun `typing in a sitting tracked in-app and tapping close asks first`() {
        show(sitting = timed)
        note().performTextInput(" more")

        compose.onNodeWithContentDescription("Close").performClick()

        compose.onNodeWithText("Discard your changes?").assertIsDisplayed()
        assertThat(navigator.visited).isEmpty()
    }
}
