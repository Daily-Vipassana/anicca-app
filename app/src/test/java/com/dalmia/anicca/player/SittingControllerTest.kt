package com.dalmia.anicca.player

import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.testing.FakeSittingRepository
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class SittingControllerTest {
    private var nowMs = Instant.parse("2026-12-15T00:30:00Z").toEpochMilli()
    private val clock =
        object : Clock() {
            override fun getZone(): ZoneId = ZoneOffset.UTC

            override fun withZone(zone: ZoneId?) = this

            override fun instant(): Instant = Instant.ofEpochMilli(nowMs)
        }
    private val bowls = RecordingBowls()
    private val host = RecordingHost()
    private val sittings = FakeSittingRepository()
    private val scope = TestScope(StandardTestDispatcher())
    private val controller = SittingController(clock, sittings, bowls, host, scope, newId = { "s1" })

    private fun minutes(n: Long) {
        nowMs += n * 60_000
    }

    private fun active() = controller.status.value as PlayerStatus.Active

    @Test
    fun `starting rings the full bowl and keeps the app awake`() {
        controller.start(SittingPlan(startWithAnapana = true))

        assertThat(bowls.rung).containsExactly("full")
        assertThat(host.alive).isTrue()
        assertThat(active().session.current.section).isEqualTo(Section.ANAPANA)
    }

    @Test
    fun `moving into Vipassana rings the soft bowl once`() {
        controller.start(SittingPlan(startWithAnapana = true))
        minutes(11)

        controller.tick()
        controller.tick()

        assertThat(bowls.rung).containsExactly("full", "soft").inOrder()
        assertThat(active().session.current.section).isEqualTo(Section.VIPASSANA)
    }

    @Test
    fun `skipping rings the soft bowl`() {
        controller.start(SittingPlan(startWithAnapana = false))

        controller.skipToNext()

        assertThat(bowls.rung).containsExactly("full", "soft").inOrder()
        assertThat(active().session.current.section).isEqualTo(Section.METTA)
    }

    @Test
    fun `when the time runs out the full bowl rings and the sitting is saved`() =
        scope.runTest {
            val startedAt = clock.instant()
            controller.start(SittingPlan(startWithAnapana = false))
            minutes(66)

            controller.tick()
            runCurrent()

            assertThat(bowls.rung).containsExactly("full", "full").inOrder()
            assertThat(controller.status.value).isEqualTo(PlayerStatus.Completed("s1"))
            val saved = sittings.all.value.single()
            assertThat(saved.timeSatSeconds).isEqualTo(65 * 60)
            assertThat(saved.startedAt).isEqualTo(startedAt)
            assertThat(saved.source).isEqualTo(SittingSource.PLAYER)
            assertThat(saved.startWithAnapana).isFalse()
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
            assertThat(controller.status.value).isEqualTo(PlayerStatus.Idle)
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

    private class RecordingBowls : Bowls {
        val rung = mutableListOf<String>()

        override fun playFull() {
            rung += "full"
        }

        override fun playSoft() {
            rung += "soft"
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
