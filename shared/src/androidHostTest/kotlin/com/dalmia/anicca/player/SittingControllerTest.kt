package com.dalmia.anicca.player

import com.dalmia.anicca.domain.AppEvent
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.domain.SittingRepository
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.testing.FakeAnalytics
import com.dalmia.anicca.testing.FakeSittingRepository
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class SittingControllerTest {
    private var nowMs = Instant.parse("2026-12-15T00:30:00Z").toEpochMilliseconds()
    private val clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(nowMs)
        }
    private val bowls = RecordingBowls()
    private val host = RecordingHost()
    private val sittings = FakeSittingRepository()
    private val scope = TestScope(StandardTestDispatcher())
    private val analytics = FakeAnalytics()
    private val controller = SittingController(clock, sittings, bowls, host, scope, analytics, newId = { "s1" })

    private fun minutes(n: Long) {
        nowMs += n * 60_000
    }

    private fun active() = controller.status.value as PlayerStatus.Active

    @Test
    fun `starting rings the full bell sound and keeps the app awake`() {
        controller.start(SittingPlan(startWithAnapana = true))

        assertThat(bowls.rung).containsExactly("full")
        assertThat(host.alive).isTrue()
        assertThat(active().session.current.section).isEqualTo(Section.ANAPANA)
    }

    @Test
    fun `moving into Vipassana rings the soft bell sound once`() {
        controller.start(SittingPlan(startWithAnapana = true))
        minutes(11)

        controller.tick()
        controller.tick()

        assertThat(bowls.rung).containsExactly("full", "soft").inOrder()
        assertThat(active().session.current.section).isEqualTo(Section.VIPASSANA)
    }

    @Test
    fun `skipping rings the soft bell sound`() {
        controller.start(SittingPlan(startWithAnapana = false))

        controller.skipToNext()

        assertThat(bowls.rung).containsExactly("full", "soft").inOrder()
        assertThat(active().session.current.section).isEqualTo(Section.METTA)
    }

    @Test
    fun `when the time runs out the full bell sound rings and the sitting is saved`() =
        scope.runTest {
            val startedAt = clock.now()
            controller.start(SittingPlan(startWithAnapana = false))
            minutes(66)

            controller.tick()
            runCurrent()

            assertThat(bowls.rung).containsExactly("full", "full").inOrder()
            assertThat(controller.status.value).isEqualTo(PlayerStatus.Completed("s1"))
            val saved = sittings.all.value.single()
            assertThat(saved.timeSatSeconds).isEqualTo(55 * 60)
            assertThat(saved.startedAt).isEqualTo(startedAt)
            assertThat(saved.source).isEqualTo(SittingSource.PLAYER)
            assertThat(saved.startWithAnapana).isFalse()
            assertThat(saved.partSeconds).containsExactly(Section.VIPASSANA, 2700L, Section.METTA, 600L)
            assertThat(saved.noSkips).isTrue()
            assertThat(host.alive).isFalse()
        }

    @Test
    fun `finishing early saves what was sat and rings nothing`() =
        scope.runTest {
            controller.start(SittingPlan(startWithAnapana = true))
            minutes(12)
            controller.pause()

            val id = controller.finish()

            assertThat(id).isEqualTo("s1")
            assertThat(bowls.rung).containsExactly("full", "soft").inOrder()
            assertThat(
                sittings.all.value
                    .single()
                    .timeSatSeconds,
            ).isEqualTo(12 * 60)
            assertThat(
                sittings.all.value
                    .single()
                    .partSeconds,
            ).containsExactly(Section.ANAPANA, 600L, Section.VIPASSANA, 120L, Section.METTA, 0L)
            assertThat(controller.status.value).isEqualTo(PlayerStatus.Idle)
        }

    @Test
    fun `finishing early is saved as not run to the end`() =
        scope.runTest {
            controller.start(SittingPlan(startWithAnapana = true))
            minutes(12)

            controller.finish()

            assertThat(
                sittings.all.value
                    .single()
                    .noSkips,
            ).isFalse()
        }

    @Test
    fun `a sitting run to the end after a skip is saved as not run to the end`() =
        scope.runTest {
            controller.start(SittingPlan(startWithAnapana = true))
            controller.skipToNext()
            minutes(56)

            controller.tick()
            runCurrent()

            assertThat(controller.status.value).isEqualTo(PlayerStatus.Completed("s1"))
            assertThat(
                sittings.all.value
                    .single()
                    .noSkips,
            ).isFalse()
        }

    @Test
    fun `saving a sitting stops a bell sound that is still ringing`() =
        scope.runTest {
            controller.start(SittingPlan(startWithAnapana = true))
            controller.skipToNext()
            controller.skipToNext()

            controller.finish()

            assertThat(bowls.ringing).isEmpty()
        }

    @Test
    fun `deleting a sitting stops a bell sound that is still ringing`() {
        controller.start(SittingPlan(startWithAnapana = true))
        controller.skipToNext()
        controller.skipToNext()

        controller.discard()

        assertThat(bowls.ringing).isEmpty()
    }

    @Test
    fun `the full bell sound at the natural end keeps ringing`() =
        scope.runTest {
            controller.start(SittingPlan(startWithAnapana = false))
            minutes(66)

            controller.tick()
            runCurrent()

            assertThat(bowls.ringing).contains("full")
            assertThat(controller.status.value).isEqualTo(PlayerStatus.Completed("s1"))
        }

    @Test
    fun `paused time does not count`() =
        scope.runTest {
            controller.start(SittingPlan(startWithAnapana = true))
            minutes(5)
            controller.pause()
            minutes(30)
            controller.resume()
            minutes(2)

            controller.finish()

            assertThat(
                sittings.all.value
                    .single()
                    .timeSatSeconds,
            ).isEqualTo(7 * 60)
        }

    @Test
    fun `deleting a sitting saves nothing`() {
        controller.start(SittingPlan(startWithAnapana = true))
        minutes(3)

        controller.discard()

        assertThat(sittings.all.value).isEmpty()
        assertThat(controller.status.value).isEqualTo(PlayerStatus.Idle)
        assertThat(host.alive).isFalse()
    }

    @Test
    fun `starting counts a started sitting`() {
        controller.start(SittingPlan(startWithAnapana = true))

        assertThat(analytics.logged).containsExactly(AppEvent.SITTING_STARTED to null)
    }

    @Test
    fun `a sitting played to the end counts as finished with its minutes`() =
        scope.runTest {
            controller.start(SittingPlan(startWithAnapana = false))
            minutes(66)

            controller.tick()
            runCurrent()

            assertThat(analytics.logged)
                .containsExactly(AppEvent.SITTING_STARTED to null, AppEvent.SITTING_FINISHED to 55L)
                .inOrder()
        }

    @Test
    fun `ending early and saving counts once with the minutes sat`() =
        scope.runTest {
            controller.start(SittingPlan(startWithAnapana = true))
            minutes(12)

            controller.finish()
            controller.finish()

            assertThat(analytics.logged)
                .containsExactly(AppEvent.SITTING_STARTED to null, AppEvent.SITTING_ENDED_SAVED to 12L)
                .inOrder()
        }

    @Test
    fun `tapping Finish many times while it saves keeps one sitting`() =
        scope.runTest {
            var ids = 0
            val hold = CompletableDeferred<Unit>()
            val slow =
                object : SittingRepository by sittings {
                    override suspend fun add(sitting: Sitting) {
                        hold.await()
                        sittings.add(sitting)
                    }
                }
            val controller =
                SittingController(clock, slow, bowls, host, scope, analytics, newId = { "s${++ids}" })
            controller.start(SittingPlan(startWithAnapana = true))
            minutes(12)
            controller.pause()

            val taps = List(10) { async { controller.finish() } }
            runCurrent()
            controller.resume()
            controller.discard()
            hold.complete(Unit)

            assertThat(taps.awaitAll().filterNotNull()).containsExactly("s1")
            assertThat(sittings.all.value.map { it.id }).containsExactly("s1")
            assertThat(controller.status.value).isEqualTo(PlayerStatus.Idle)
        }

    @Test
    fun `if saving fails the sitting is still there, paused`() =
        scope.runTest {
            val failing =
                object : SittingRepository by sittings {
                    override suspend fun add(sitting: Sitting) = error("signed out")
                }
            val controller = SittingController(clock, failing, bowls, host, scope, analytics)
            controller.start(SittingPlan(startWithAnapana = true))
            minutes(12)

            assertThat(runCatching { controller.finish() }.isFailure).isTrue()

            val active = controller.status.value as PlayerStatus.Active
            assertThat(active.saving).isFalse()
            assertThat(active.session.isPaused).isTrue()
        }

    @Test
    fun `tapping Finish as the time runs out keeps one sitting`() =
        scope.runTest {
            controller.start(SittingPlan(startWithAnapana = false))
            minutes(66)
            controller.tick()

            assertThat(controller.finish()).isNull()
            runCurrent()

            assertThat(sittings.all.value).hasSize(1)
            assertThat(controller.status.value).isEqualTo(PlayerStatus.Completed("s1"))
        }

    @Test
    fun `deleting counts once with the minutes sat`() {
        controller.start(SittingPlan(startWithAnapana = true))
        minutes(3)

        controller.discard()
        controller.discard()

        assertThat(analytics.logged)
            .containsExactly(AppEvent.SITTING_STARTED to null, AppEvent.SITTING_ENDED_DELETED to 3L)
            .inOrder()
    }

    private class RecordingBowls : Bowls {
        val rung = mutableListOf<String>()
        val ringing = mutableListOf<String>()

        override fun playFull() {
            rung += "full"
            ringing += "full"
        }

        override fun playSoft() {
            rung += "soft"
            ringing += "soft"
        }

        override fun stop() {
            ringing.clear()
        }
    }

    private class RecordingHost : SittingHost {
        var alive = false

        override fun keepAlive() {
            alive = true
        }

        override fun release() {
            alive = false
        }
    }
}
