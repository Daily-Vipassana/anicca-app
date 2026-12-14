package com.dalmia.anicca.ui.player

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.domain.TimedSession
import com.dalmia.anicca.player.PlayerStatus
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.testing.FakeSittingPlayer
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class PlayerScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private fun minutes(n: Long) = n * 60_000

    /** A session started at 0 ms, looked at [atMs] later, then paused if asked. */
    private fun session(
        anapana: Boolean,
        atMs: Long,
        paused: Boolean = false,
    ): TimedSession {
        val running = TimedSession.start(SittingPlan(anapana), 0).advance(atMs).session
        return if (paused) running.pause(atMs).session else running
    }

    private fun showScreen(
        session: TimedSession,
        endSheet: Boolean = false,
        actions: PlayerActions = PlayerActions(),
    ) {
        compose.setContent { AniccaTheme { PlayerScreen(session, endSheet, actions) } }
    }

    private fun showRoute(
        player: FakeSittingPlayer,
        navigator: FakeNavigator,
    ) {
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides FakeAppContainer(player = player)) {
                AniccaTheme { PlayerRoute(navigator) }
            }
        }
    }

    @Test
    fun `in Anapana it shows time sat, the section progress and Skip to Vipassana`() {
        showScreen(session(anapana = true, atMs = minutes(3) + 10_000))

        compose.onNodeWithText("Sitting").assertIsDisplayed()
        compose.onNodeWithText("TIME SAT").assertIsDisplayed()
        compose.onNodeWithText("03:10").assertIsDisplayed()
        compose.onNodeWithText("3:10 / 10:00").assertIsDisplayed()
        compose.onNodeWithText("45 min").assertIsDisplayed()
        compose.onNodeWithText("Skip to Vipassana").assertIsDisplayed()
    }

    @Test
    fun `in Vipassana Anapana shows a done tick`() {
        showScreen(session(anapana = true, atMs = minutes(24) + 5_000))

        compose.onNode(hasContentDescription("Done")).assertIsDisplayed()
        compose.onNodeWithText("14:05 / 45:00").assertIsDisplayed()
        compose.onNodeWithText("Skip to Metta").assertIsDisplayed()
    }

    @Test
    fun `in Metta there is nothing left to skip to`() {
        showScreen(session(anapana = false, atMs = minutes(61)))

        compose.onNodeWithText("6:00 / 10:00").assertIsDisplayed()
        compose.onNodeWithText("Skip to", substring = true).assertDoesNotExist()
    }

    @Test
    fun `paused shows RESUME and FINISH instead of pause`() {
        showScreen(session(anapana = true, atMs = minutes(6), paused = true))

        compose.onNodeWithText("Paused").assertIsDisplayed()
        compose.onNodeWithText("RESUME").assertIsDisplayed()
        compose.onNodeWithText("FINISH").assertIsDisplayed()
        compose.onNode(hasContentDescription("Pause")).assertDoesNotExist()
    }

    @Test
    fun `the end sheet offers save, continue and delete`() {
        var tapped = ""
        showScreen(
            session(anapana = true, atMs = minutes(6), paused = true),
            endSheet = true,
            actions = PlayerActions(onSave = { tapped = "save" }),
        )

        compose.onNodeWithText("End this sitting?").assertIsDisplayed()
        compose.onNodeWithText("Continue sitting").assertIsDisplayed()
        compose.onNodeWithText("Delete sitting").assertIsDisplayed()
        compose.onNodeWithText("Save sitting").performClick()

        assertThat(tapped).isEqualTo("save")
    }

    @Test
    fun `finishing a short sitting asks first, and delete goes home`() {
        val player = FakeSittingPlayer()
        player.current.value =
            PlayerStatus.Active(Instant.EPOCH, session(anapana = true, atMs = minutes(6), paused = true))
        val navigator = FakeNavigator()
        showRoute(player, navigator)

        compose.onNodeWithText("FINISH").performClick()
        compose.onNodeWithText("Delete sitting").performClick()
        compose.waitForIdle()

        assertThat(player.calls).containsExactly("discard")
        assertThat(navigator.visited).containsExactly("home")
    }

    @Test
    fun `finishing a long sitting saves it and opens it`() {
        val player = FakeSittingPlayer()
        player.current.value =
            PlayerStatus.Active(Instant.EPOCH, session(anapana = true, atMs = minutes(25), paused = true))
        val navigator = FakeNavigator()
        showRoute(player, navigator)

        compose.onNodeWithText("FINISH").performClick()
        compose.waitForIdle()

        assertThat(player.calls).containsExactly("finish")
        assertThat(navigator.visited).containsExactly("sitting:saved-1")
    }

    @Test
    fun `when the sitting completes its screen opens`() {
        val player = FakeSittingPlayer()
        player.current.value = PlayerStatus.Completed("done-7")
        val navigator = FakeNavigator()

        showRoute(player, navigator)
        compose.waitForIdle()

        assertThat(navigator.visited).containsExactly("sitting:done-7")
    }
}
