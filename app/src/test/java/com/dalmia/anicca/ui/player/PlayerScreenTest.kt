package com.dalmia.anicca.ui.player

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.AppContainer
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.domain.SittingRepository
import com.dalmia.anicca.domain.TimedSession
import com.dalmia.anicca.player.Bowls
import com.dalmia.anicca.player.PlayerStatus
import com.dalmia.anicca.player.SittingController
import com.dalmia.anicca.player.SittingHost
import com.dalmia.anicca.player.SittingPlayer
import com.dalmia.anicca.testing.FakeAnalytics
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.testing.FakePausedSittingRepository
import com.dalmia.anicca.testing.FakeSittingPlayer
import com.dalmia.anicca.testing.FakeSittingRepository
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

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
        saving: Boolean = false,
        actions: PlayerActions = PlayerActions(),
    ) {
        compose.setContent { AniccaTheme { PlayerScreen(session, saving, endSheet, actions) } }
    }

    private fun showRoute(
        player: SittingPlayer,
        navigator: FakeNavigator,
    ) {
        val container =
            object : AppContainer by FakeAppContainer() {
                override val player = player
            }
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme { PlayerRoute(navigator) }
            }
        }
    }

    @Test
    fun `in Anapana it shows the timer with no title or label, the section progress and Skip to Vipassana`() {
        showScreen(session(anapana = true, atMs = minutes(3) + 10_000))

        compose.onNodeWithText("03:10").assertIsDisplayed()
        compose.onNodeWithText("Sitting").assertDoesNotExist()
        compose.onNodeWithText("TIME SAT").assertDoesNotExist()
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
    fun `while saving there is only a spinner, nothing to tap`() {
        showScreen(session(anapana = true, atMs = minutes(25), paused = true), saving = true)

        compose.onNode(hasContentDescription("Saving")).assertIsDisplayed()
        compose.onNodeWithText("25:00").assertIsDisplayed()
        compose.onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test
    fun `nothing on the screen moves when saving starts`() {
        val saving = mutableStateOf(false)
        val paused = session(anapana = true, atMs = minutes(25), paused = true)
        compose.setContent { AniccaTheme { PlayerScreen(paused, saving.value, false, PlayerActions()) } }

        fun places() = listOf("Paused", "25:00").map { compose.onNodeWithText(it).getUnclippedBoundsInRoot() }
        val before = places()
        saving.value = true
        compose.waitForIdle()

        assertThat(places()).isEqualTo(before)
    }

    @Test
    fun `when the time runs out there is only a spinner until it is saved`() {
        showScreen(session(anapana = true, atMs = minutes(24)), saving = true)

        compose.onNode(hasContentDescription("Saving")).assertIsDisplayed()
        compose.onAllNodes(hasClickAction()).assertCountEquals(0)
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
            PlayerStatus.Active(
                Instant.fromEpochMilliseconds(0),
                session(anapana = true, atMs = minutes(6), paused = true),
            )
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
            PlayerStatus.Active(
                Instant.fromEpochMilliseconds(0),
                session(anapana = true, atMs = minutes(25), paused = true),
            )
        val navigator = FakeNavigator()
        showRoute(player, navigator)

        compose.onNodeWithText("FINISH").performClick()
        compose.waitForIdle()

        assertThat(player.calls).containsExactly("finish")
        assertThat(navigator.visited).containsExactly("sitting:saved-1")
    }

    @Test
    fun `tapping FINISH ten times while it saves keeps one sitting and opens it`() {
        val stored = FakeSittingRepository()
        val hold = CompletableDeferred<Unit>()
        val slow =
            object : SittingRepository by stored {
                override suspend fun add(sitting: Sitting) {
                    hold.await()
                    stored.add(sitting)
                }
            }
        var now = Instant.parse("2026-12-14T06:00:00Z")
        val clock =
            object : Clock {
                override fun now(): Instant = now
            }
        val player =
            SittingController(
                clock,
                slow,
                FakePausedSittingRepository(),
                SilentBowls,
                NoHost,
                TestScope(),
                FakeAnalytics(),
            )
        player.start(SittingPlan(startWithAnapana = true))
        now += (25 * 60).seconds
        player.pause()
        val navigator = FakeNavigator()
        showRoute(player, navigator)

        compose.onNodeWithText("FINISH").performTouchInput { repeat(10) { click() } }
        compose.onNode(hasContentDescription("Saving")).assertIsDisplayed()
        hold.complete(Unit)
        compose.waitForIdle()

        val id =
            stored.all.value
                .single()
                .id
        assertThat(navigator.visited.filter { it.startsWith("sitting:") }).containsExactly("sitting:$id")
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

    private object SilentBowls : Bowls {
        override fun playFull() = Unit

        override fun playSoft() = Unit

        override fun stop() = Unit
    }

    private object NoHost : SittingHost {
        override fun keepAlive() = Unit

        override fun release() = Unit
    }
}
