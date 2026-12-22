package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.time.Instant

class TimedSessionTest {
    private val withAnapana = SittingPlan(startWithAnapana = true)
    private val withoutAnapana = SittingPlan(startWithAnapana = false)
    private val t0 = 1_000_000L

    private fun min(m: Long) = m * 60_000

    private fun sec(s: Long) = s * 1_000

    @Test
    fun `a new sitting starts running in its first section with nothing sat`() {
        val session = TimedSession.start(withAnapana, t0)

        assertThat(session.isRunning).isTrue()
        assertThat(session.current.section).isEqualTo(Section.ANAPANA)
        assertThat(session.timeSatSeconds).isEqualTo(0)
        assertThat(session.doneSections).isEmpty()
        assertThat(session.next?.section).isEqualTo(Section.VIPASSANA)
    }

    @Test
    fun `time sat follows the clock while running`() {
        val session = TimedSession.start(withAnapana, t0)

        val step = session.advance(t0 + min(3) + sec(10))

        assertThat(step.session.timeSatSeconds).isEqualTo(190)
        assertThat(step.session.sectionElapsedSeconds).isEqualTo(190)
        assertThat(step.sectionChanged).isFalse()
    }

    @Test
    fun `advancing twice to the same moment gives the same time sat`() {
        val session = TimedSession.start(withAnapana, t0)

        val once = session.advance(t0 + min(5)).session
        val twice = once.advance(t0 + min(5)).session

        assertThat(twice.timeSatSeconds).isEqualTo(once.timeSatSeconds)
    }

    @Test
    fun `just before the end of Anapana it is still Anapana`() {
        val session = TimedSession.start(withAnapana, t0)

        val step = session.advance(t0 + min(10) - 1)

        assertThat(step.session.current.section).isEqualTo(Section.ANAPANA)
        assertThat(step.sectionChanged).isFalse()
    }

    @Test
    fun `when Anapana's time runs out Vipassana begins and a change is reported`() {
        val session = TimedSession.start(withAnapana, t0)

        val step = session.advance(t0 + min(10))

        assertThat(step.session.current.section).isEqualTo(Section.VIPASSANA)
        assertThat(step.session.sectionElapsedSeconds).isEqualTo(0)
        assertThat(step.session.doneSections).containsExactly(Section.ANAPANA)
        assertThat(step.sectionChanged).isTrue()
    }

    @Test
    fun `a long time in the background moves through several sections at once`() {
        val session = TimedSession.start(withAnapana, t0)

        val step = session.advance(t0 + min(58) + sec(30))

        assertThat(step.session.current.section).isEqualTo(Section.METTA)
        assertThat(step.session.sectionElapsedSeconds).isEqualTo(210)
        assertThat(step.session.timeSatSeconds).isEqualTo(58 * 60 + 30)
        assertThat(step.session.doneSections).containsExactly(Section.ANAPANA, Section.VIPASSANA).inOrder()
        assertThat(step.sectionChanged).isTrue()
    }

    @Test
    fun `paused time does not count toward time sat`() {
        val paused = TimedSession.start(withAnapana, t0).pause(t0 + min(2)).session

        val resumed = paused.resume(t0 + min(30))
        val later = resumed.advance(t0 + min(31)).session

        assertThat(paused.isPaused).isTrue()
        assertThat(later.timeSatSeconds).isEqualTo(3 * 60)
    }

    @Test
    fun `a paused sitting stays still however long it waits`() {
        val paused = TimedSession.start(withAnapana, t0).pause(t0 + min(2)).session

        val step = paused.advance(t0 + min(120))

        assertThat(step.session).isEqualTo(paused)
        assertThat(step.completed).isFalse()
    }

    @Test
    fun `several pauses and resumes count only the running time`() {
        var session = TimedSession.start(withAnapana, t0)

        session = session.pause(t0 + min(1)).session
        session = session.resume(t0 + min(5))
        session = session.pause(t0 + min(7)).session
        session = session.resume(t0 + min(20))
        session = session.advance(t0 + min(21) + sec(30)).session

        assertThat(session.timeSatSeconds).isEqualTo(4 * 60 + 30)
        assertThat(session.current.section).isEqualTo(Section.ANAPANA)
    }

    @Test
    fun `resuming a running sitting changes nothing`() {
        val running = TimedSession.start(withAnapana, t0)

        val again = running.resume(t0 + min(3))

        assertThat(again).isEqualTo(running)
    }

    @Test
    fun `skipped section does not count toward time sat`() {
        val session = TimedSession.start(withAnapana, t0)

        val skipped = session.skipToNext(t0 + min(3)).session
        val later = skipped.advance(t0 + min(5)).session

        assertThat(later.current.section).isEqualTo(Section.VIPASSANA)
        assertThat(later.sectionElapsedSeconds).isEqualTo(2 * 60)
        assertThat(later.timeSatSeconds).isEqualTo(5 * 60)
    }

    @Test
    fun `skipping reports a change and marks the section as skipped and done`() {
        val session = TimedSession.start(withAnapana, t0)

        val step = session.skipToNext(t0 + min(3))

        assertThat(step.sectionChanged).isTrue()
        assertThat(step.session.skipped).containsExactly(Section.ANAPANA)
        assertThat(step.session.doneSections).containsExactly(Section.ANAPANA)
    }

    @Test
    fun `skipping while paused moves on but stays paused`() {
        val paused = TimedSession.start(withAnapana, t0).pause(t0 + min(3)).session

        val step = paused.skipToNext(t0 + min(9))

        assertThat(step.session.current.section).isEqualTo(Section.VIPASSANA)
        assertThat(step.session.isPaused).isTrue()
        assertThat(step.session.timeSatSeconds).isEqualTo(3 * 60)
    }

    @Test
    fun `there is nothing to skip to in the last section`() {
        val inMetta = TimedSession.start(withoutAnapana, t0).skipToNext(t0 + min(1)).session

        val step = inMetta.skipToNext(t0 + min(2))

        assertThat(inMetta.next).isNull()
        assertThat(step.session.current.section).isEqualTo(Section.METTA)
        assertThat(step.sectionChanged).isFalse()
    }

    @Test
    fun `the sitting completes when the last section's time runs out`() {
        val session = TimedSession.start(withAnapana, t0)

        val step = session.advance(t0 + min(65))

        assertThat(step.completed).isTrue()
        assertThat(step.session.isComplete).isTrue()
        assertThat(step.session.isRunning).isFalse()
        assertThat(step.session.isPaused).isFalse()
        assertThat(step.session.timeSatSeconds).isEqualTo(65 * 60)
        assertThat(step.session.doneSections)
            .containsExactly(Section.ANAPANA, Section.VIPASSANA, Section.METTA)
            .inOrder()
    }

    @Test
    fun `time sat stops at the end of the plan however late the check comes`() {
        val session = TimedSession.start(withAnapana, t0)

        val step = session.advance(t0 + min(200))

        assertThat(step.session.timeSatSeconds).isEqualTo(65 * 60)
    }

    @Test
    fun `completion is reported once`() {
        val done = TimedSession.start(withAnapana, t0).advance(t0 + min(65)).session

        val later = done.advance(t0 + min(66))
        val pausedAfter = done.pause(t0 + min(67))
        val skippedAfter = done.skipToNext(t0 + min(68))

        assertThat(later.completed).isFalse()
        assertThat(pausedAfter.completed).isFalse()
        assertThat(skippedAfter.completed).isFalse()
        assertThat(skippedAfter.sectionChanged).isFalse()
    }

    @Test
    fun `one second before the end the sitting is not complete`() {
        val session = TimedSession.start(withAnapana, t0)

        val step = session.advance(t0 + min(65) - sec(1))

        assertThat(step.completed).isFalse()
        assertThat(step.session.current.section).isEqualTo(Section.METTA)
    }

    @Test
    fun `skipping to Metta then finishing Metta completes with only the run time`() {
        val session = TimedSession.start(withAnapana, t0)

        val inVipassana = session.skipToNext(t0 + min(2)).session
        val inMetta = inVipassana.skipToNext(t0 + min(4)).session
        val step = inMetta.advance(t0 + min(14))

        assertThat(step.completed).isTrue()
        assertThat(step.session.timeSatSeconds).isEqualTo(14 * 60)
        assertThat(step.session.skipped).containsExactly(Section.ANAPANA, Section.VIPASSANA)
    }

    @Test
    fun `without Anapana Vipassana runs 55 minutes then Metta`() {
        val session = TimedSession.start(withoutAnapana, t0)

        val beforeChange = session.advance(t0 + min(55) - 1)
        val afterChange = session.advance(t0 + min(55))
        val end = session.advance(t0 + min(65))

        assertThat(session.current.section).isEqualTo(Section.VIPASSANA)
        assertThat(beforeChange.session.current.section).isEqualTo(Section.VIPASSANA)
        assertThat(afterChange.session.current.section).isEqualTo(Section.METTA)
        assertThat(afterChange.sectionChanged).isTrue()
        assertThat(end.completed).isTrue()
    }

    @Test
    fun `pausing exactly at a section change still reports the change`() {
        val session = TimedSession.start(withAnapana, t0)

        val step = session.pause(t0 + min(10))

        assertThat(step.sectionChanged).isTrue()
        assertThat(step.session.current.section).isEqualTo(Section.VIPASSANA)
        assertThat(step.session.isPaused).isTrue()
    }

    @Test
    fun `a paused sitting can be saved and rebuilt`() {
        val startedAt = Instant.parse("2026-12-15T06:00:00Z")
        val session =
            TimedSession
                .start(withAnapana, t0)
                .skipToNext(t0 + min(1))
                .session
                .pause(t0 + min(3))
                .session

        val saved = session.toPaused(startedAt)
        val rebuilt = TimedSession.fromPaused(saved)

        assertThat(saved)
            .isEqualTo(
                PausedSitting(
                    startedAt = startedAt,
                    startWithAnapana = true,
                    timeSatSeconds = 180,
                    sectionIndex = 1,
                    sectionElapsedSeconds = 120,
                    skippedSections = setOf(Section.ANAPANA),
                ),
            )
        // A paused sitting does not keep the time sat in each part, so a resumed one is saved without it.
        assertThat(rebuilt).isEqualTo(session.copy(partMs = emptyMap()))
    }

    @Test
    fun `a sitting rebuilt from a paused one saves no part times rather than wrong ones`() {
        val paused =
            TimedSession
                .start(withAnapana, t0)
                .pause(t0 + min(15))
                .session
        val rebuilt = TimedSession.fromPaused(paused.toPaused(Instant.parse("2026-12-15T06:00:00Z")))

        val finished = rebuilt.resume(t0 + min(20)).advance(t0 + min(25)).session

        assertThat(finished.timeSatSeconds).isEqualTo(20 * 60)
        assertThat(finished.partSeconds).isNull()
    }

    // Time sat in each part

    @Test
    fun `a part that runs out counts its full length`() {
        val session = TimedSession.start(withAnapana, t0)

        val parts = session.advance(t0 + min(12)).session.partSeconds

        assertThat(parts)
            .containsExactly(Section.ANAPANA, 600L, Section.VIPASSANA, 120L, Section.METTA, 0L)
            .inOrder()
    }

    @Test
    fun `a sitting run to the end counts every part in full`() {
        val session = TimedSession.start(withAnapana, t0)

        val parts = session.advance(t0 + min(70)).session.partSeconds

        assertThat(parts).containsExactly(Section.ANAPANA, 600L, Section.VIPASSANA, 2700L, Section.METTA, 600L)
    }

    @Test
    fun `skipping partway keeps the time already sat in that part`() {
        val session = TimedSession.start(withAnapana, t0)

        val skipped = session.skipToNext(t0 + min(3)).session
        val parts = skipped.advance(t0 + min(4)).session.partSeconds

        assertThat(parts).containsExactly(Section.ANAPANA, 180L, Section.VIPASSANA, 60L, Section.METTA, 0L)
    }

    @Test
    fun `ending early leaves the parts not reached at 0`() {
        val session = TimedSession.start(withAnapana, t0)

        val parts = session.pause(t0 + min(5)).session.partSeconds

        assertThat(parts).containsExactly(Section.ANAPANA, 300L, Section.VIPASSANA, 0L, Section.METTA, 0L)
    }

    @Test
    fun `a sitting without Anapana has no Anapana part`() {
        val session = TimedSession.start(withoutAnapana, t0)

        val parts = session.advance(t0 + min(70)).session.partSeconds

        assertThat(parts).containsExactly(Section.VIPASSANA, 3300L, Section.METTA, 600L)
    }

    @Test
    fun `the parts add up to the time sat even with parts of a second`() {
        val session = TimedSession.start(withAnapana, t0)

        val skipped = session.skipToNext(t0 + 3_600).session
        val after = skipped.advance(t0 + 6_200).session

        assertThat(after.timeSatSeconds).isEqualTo(6)
        assertThat(after.partSeconds!!.values.sum()).isEqualTo(6)
    }
}
