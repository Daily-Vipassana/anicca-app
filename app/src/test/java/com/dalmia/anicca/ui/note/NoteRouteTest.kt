package com.dalmia.anicca.ui.note

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.AppContainer
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingRepository
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.ui.common.NameAndNoteTags
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h844dp")
class NoteRouteTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val fake = FakeAppContainer()
    private var container: AppContainer = fake
    private val navigator = FakeNavigator()

    // 6:00 in the morning in Kolkata, the fake clock's zone.
    private val saved = Sitting("abc", Instant.parse("2026-12-14T00:30:00Z"), 3600, SittingSource.PLAYER)

    private fun open(sitting: Sitting? = saved) {
        fake.sittings.all.value = listOfNotNull(sitting)
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme { NoteRoute(navigator, "abc") }
            }
        }
        compose.waitForIdle()
    }

    private fun stored() =
        fake.sittings.all.value
            .single()

    /** Waits first, so the screen has caught up with what was typed before Back is pressed. */
    private fun pressBack() {
        compose.waitForIdle()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    @Test
    fun `opens with the default name and an empty note`() {
        open()

        compose.onNodeWithTag(NameAndNoteTags.NAME).assertTextEquals("Morning Sitting")
        // What was typed, not the hint inside the empty box
        compose.onNodeWithTag(NameAndNoteTags.NOTE, useUnmergedTree = true).assertTextEquals("")
        compose.onNodeWithText("Save").assertIsDisplayed()
    }

    private val hints =
        listOf(
            "Was the mind calm or wandering? Could you stay equanimous?",
            "Which sensations did you feel? Did you react to them?",
        )

    private fun hintsShown() =
        hints.filter {
            compose.onAllNodesWithText(it, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    @Test
    fun `the empty note box shows one of the two hints under How did you feel`() {
        open()

        compose.onNodeWithText("How did you feel?").assertIsDisplayed()
        assertThat(hintsShown()).hasSize(1)
    }

    @Test
    fun `the hint goes away while typing, comes back when the note is cleared, and is never saved`() {
        open()

        compose.onNodeWithTag(NameAndNoteTags.NOTE).performTextInput("Calm")
        assertThat(hintsShown()).isEmpty()

        compose.onNodeWithTag(NameAndNoteTags.NOTE).performTextClearance()
        assertThat(hintsShown()).hasSize(1)

        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        assertThat(stored().note).isNull()
    }

    @Test
    fun `Save stores the trimmed name and note and opens the session in place of this screen`() {
        open()

        compose.onNodeWithTag(NameAndNoteTags.NAME).performTextReplacement("  Before work ")
        compose.onNodeWithTag(NameAndNoteTags.NOTE).performTextInput("  Calm after the bowl  ")
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()

        assertThat(stored().name).isEqualTo("Before work")
        assertThat(stored().note).isEqualTo("Calm after the bowl")
        assertThat(navigator.visited).containsExactly("back", "sitting:abc").inOrder()
    }

    @Test
    fun `Save with the default name and no note stores neither`() {
        open()

        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()

        assertThat(stored().name).isNull()
        assertThat(stored().note).isNull()
        assertThat(navigator.visited).containsExactly("back", "sitting:abc").inOrder()
    }

    @Test
    fun `Back with something typed asks first, and Cancel stays`() {
        open()
        compose.onNodeWithTag(NameAndNoteTags.NOTE).performTextInput("Calm")

        pressBack()
        compose.onNodeWithText("Discard your changes?").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Discard your changes?").assertDoesNotExist()
        compose.onNodeWithTag(NameAndNoteTags.NOTE).assertTextEquals("Calm")
        assertThat(navigator.visited).isEmpty()
    }

    @Test
    fun `Discard opens the session without saving`() {
        open()
        compose.onNodeWithTag(NameAndNoteTags.NAME).performTextClearance()

        pressBack()
        compose.onNodeWithText("Discard").performClick()
        compose.waitForIdle()

        assertThat(stored()).isEqualTo(saved)
        assertThat(navigator.visited).containsExactly("back", "sitting:abc").inOrder()
    }

    @Test
    fun `Back with nothing typed opens the session at once`() {
        open()

        pressBack()

        compose.onNodeWithText("Discard your changes?").assertDoesNotExist()
        assertThat(navigator.visited).containsExactly("back", "sitting:abc").inOrder()
    }

    @Test
    fun `tapping Save twice while it saves saves once, and Save stays on screen`() {
        val hold = CompletableDeferred<Unit>()
        var saves = 0
        val slow =
            object : SittingRepository by fake.sittings {
                override suspend fun save(sitting: Sitting) {
                    saves++
                    hold.await()
                    fake.sittings.save(sitting)
                }
            }
        container =
            object : AppContainer by fake {
                override val sittings = slow
            }
        open()

        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Save").assertIsDisplayed()
        hold.complete(Unit)
        compose.waitForIdle()

        assertThat(saves).isEqualTo(1)
        assertThat(navigator.visited).containsExactly("back", "sitting:abc").inOrder()
    }

    @Test
    fun `a session that no longer exists goes home`() {
        open(sitting = null)

        assertThat(navigator.visited).containsExactly("home")
    }
}
