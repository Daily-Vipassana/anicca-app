package com.dalmia.anicca.player

import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.domain.TimedSession
import kotlin.test.Test
import kotlin.test.assertEquals

class SittingTrackTest {
    private val minute = 60_000L
    private val withAnapana = SittingPlan(startWithAnapana = true)
    private val withoutAnapana = SittingPlan(startWithAnapana = false)

    @Test
    fun `with Anapana the track has the full bell sound at 0 and 65 minutes and soft bell sounds at 10 and 55`() {
        assertEquals(
            listOf(
                BowlAt(0, Bowl.FULL),
                BowlAt(10 * minute, Bowl.SOFT),
                BowlAt(55 * minute, Bowl.SOFT),
                BowlAt(65 * minute, Bowl.FULL),
            ),
            bowlsOnTrack(withAnapana),
        )
    }

    @Test
    fun `without Anapana the track has one soft bell sound at 45 minutes`() {
        assertEquals(
            listOf(BowlAt(0, Bowl.FULL), BowlAt(45 * minute, Bowl.SOFT), BowlAt(55 * minute, Bowl.FULL)),
            bowlsOnTrack(withoutAnapana),
        )
    }

    @Test
    fun `resuming just after a soft bell sound does not ring it again`() {
        assertEquals(
            listOf(BowlAt(45 * minute - 300, Bowl.SOFT), BowlAt(55 * minute - 300, Bowl.FULL)),
            bowlsFrom(withAnapana, 10 * minute + 300),
        )
    }

    @Test
    fun `the start bell sound still rings when the sound starts a moment late`() {
        assertEquals(Bowl.FULL, bowlsFrom(withAnapana, 300).first().bowl)
    }

    @Test
    fun `the track follows the clock while running`() {
        val session = TimedSession.start(withAnapana, 0)
        assertEquals(12 * minute, trackPositionMs(session, 12 * minute))
    }

    @Test
    fun `a paused session stays where it paused`() {
        val paused = TimedSession.start(withAnapana, 0).pause(3 * minute).session
        assertEquals(3 * minute, trackPositionMs(paused, 50 * minute))
    }

    @Test
    fun `skipping Anapana jumps the track to the start of Vipassana and its soft bell sound plays at once`() {
        val skipped = TimedSession.start(withAnapana, 0).skipToNext(3 * minute).session
        val position = trackPositionMs(skipped, 3 * minute)
        assertEquals(10 * minute, position)
        assertEquals(BowlAt(0, Bowl.SOFT), bowlsFrom(withAnapana, position).first())
    }

    @Test
    fun `after a skip the soft bell sound still rings when the sound starts a moment late`() {
        val skipped = TimedSession.start(withAnapana, 0).skipToNext(3 * minute).session
        val position = trackPositionMs(skipped, 3 * minute + 40)
        assertEquals(
            BowlAt(0, Bowl.SOFT),
            bowlsFrom(withAnapana, position, lateFromMs = sectionStartMs(skipped)).first(),
        )
    }

    @Test
    fun `skipping Vipassana jumps the track to the start of Metta`() {
        val skipped = TimedSession.start(withoutAnapana, 0).skipToNext(20 * minute).session
        assertEquals(45 * minute, trackPositionMs(skipped, 20 * minute))
    }

    @Test
    fun `starting the track a moment late still plays the start bell sound`() {
        assertEquals(BowlAt(0, Bowl.FULL), bowlsFrom(withAnapana, 200).first())
    }

    @Test
    fun `resuming after a bell sound does not play it again`() {
        assertEquals(
            listOf(BowlAt(7 * minute, Bowl.SOFT), BowlAt(52 * minute, Bowl.SOFT), BowlAt(62 * minute, Bowl.FULL)),
            bowlsFrom(withAnapana, 3 * minute),
        )
    }
}
