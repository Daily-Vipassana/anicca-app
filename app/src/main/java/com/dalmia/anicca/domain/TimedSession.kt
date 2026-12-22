package com.dalmia.anicca.domain

import kotlin.time.Instant

/**
 * A silent timed sitting, as a pure state machine.
 *
 * Every call takes the current wall-clock time in milliseconds. Time is worked out from
 * timestamps (run time banked so far + time since the last resume), never by counting ticks,
 * so it stays right when the app sleeps in the background.
 *
 * Time sat counts only time actually run: paused time and the skipped rest of a section don't count.
 */
data class TimedSession(
    val plan: SittingPlan,
    /** Index into [SittingPlan.sections] of the section running now (the last one once complete). */
    val sectionIndex: Int = 0,
    /** Run time in the current section, banked up to [runningSinceMs]. */
    val sectionRunMs: Long = 0,
    /** Run time of the whole sitting, banked up to [runningSinceMs]. */
    val timeSatMs: Long = 0,
    /** When it last started or resumed; null while paused or complete. */
    val runningSinceMs: Long? = null,
    /** Sections left early with "Skip to …". */
    val skipped: Set<Section> = emptySet(),
    /** True once the last section's time has run out. */
    val isComplete: Boolean = false,
    /** Run time of each section already left (ran out or skipped). */
    val partMs: Map<Section, Long> = emptyMap(),
) {
    val isRunning: Boolean get() = runningSinceMs != null
    val isPaused: Boolean get() = runningSinceMs == null && !isComplete
    val current: PlanSection get() = plan.sections[sectionIndex]
    val next: PlanSection? get() = plan.sections.getOrNull(sectionIndex + 1)
    val timeSatSeconds: Long get() = timeSatMs / MS_PER_SECOND
    val sectionElapsedSeconds: Long get() = sectionRunMs / MS_PER_SECOND

    /** Sections already behind (ran out or skipped). The last one counts too once complete. */
    val doneSections: List<Section>
        get() = plan.sections.take(if (isComplete) sectionIndex + 1 else sectionIndex).map { it.section }

    /**
     * Seconds sat in each section of the plan, 0 if not reached. Rounded down on the running
     * total, so the parts add up to [timeSatSeconds]. Null when they would not.
     */
    val partSeconds: Map<Section, Long>?
        get() {
            var totalMs = 0L
            val parts =
                plan.sections.associate { (section) ->
                    val before = totalMs / MS_PER_SECOND
                    totalMs += partMs[section] ?: if (section == current.section) sectionRunMs else 0L
                    section to totalMs / MS_PER_SECOND - before
                }
            // A session rebuilt from a paused one has lost its earlier parts: save none rather than wrong ones.
            return parts.takeIf { totalMs == timeSatMs }
        }

    /** Brings the session up to [nowMs]: moves through sections whose time ran out and may complete it. */
    fun advance(nowMs: Long): Step {
        val since = runningSinceMs ?: return Step(this)
        var index = sectionIndex
        var inSection = sectionRunMs
        var sat = timeSatMs
        var parts = partMs
        var left = (nowMs - since).coerceAtLeast(0)
        var changed = false
        while (true) {
            val remaining = plan.sections[index].durationSeconds * MS_PER_SECOND - inSection
            if (left < remaining) {
                inSection += left
                sat += left
                break
            }
            sat += remaining
            left -= remaining
            parts = parts + (plan.sections[index].section to plan.sections[index].durationSeconds * MS_PER_SECOND)
            if (index == plan.sections.lastIndex) {
                val done =
                    copy(
                        sectionIndex = index,
                        sectionRunMs = plan.sections[index].durationSeconds * MS_PER_SECOND,
                        timeSatMs = sat,
                        runningSinceMs = null,
                        isComplete = true,
                        partMs = parts,
                    )
                return Step(done, sectionChanged = changed, completed = true)
            }
            index++
            inSection = 0
            changed = true
        }
        val moved =
            copy(
                sectionIndex = index,
                sectionRunMs = inSection,
                timeSatMs = sat,
                runningSinceMs = nowMs,
                partMs = parts,
            )
        return Step(moved, sectionChanged = changed)
    }

    fun pause(nowMs: Long): Step {
        val step = advance(nowMs)
        return step.copy(session = step.session.copy(runningSinceMs = null))
    }

    fun resume(nowMs: Long): TimedSession = if (isPaused) copy(runningSinceMs = nowMs) else this

    /** Leaves the current section early. Its unrun rest does not count. Nothing happens in the last section. */
    fun skipToNext(nowMs: Long): Step {
        val step = advance(nowMs)
        val session = step.session
        if (session.isComplete || session.next == null) return step
        val moved =
            session.copy(
                sectionIndex = session.sectionIndex + 1,
                sectionRunMs = 0,
                skipped = session.skipped + session.current.section,
                partMs = session.partMs + (session.current.section to session.sectionRunMs),
            )
        return Step(moved, sectionChanged = true)
    }

    /** What one call did, so the caller knows which bowl to ring. */
    data class Step(
        val session: TimedSession,
        /** Moved into a new section (by time or by skipping): ring the soft bowl. */
        val sectionChanged: Boolean = false,
        /** The last section just ran out (reported once): ring the full bowl and save. */
        val completed: Boolean = false,
    )

    companion object {
        fun start(
            plan: SittingPlan,
            nowMs: Long,
        ) = TimedSession(plan = plan, runningSinceMs = nowMs)

        /** Rebuilds a paused session from what was saved. */
        fun fromPaused(paused: PausedSitting) =
            TimedSession(
                plan = SittingPlan(paused.startWithAnapana),
                sectionIndex = paused.sectionIndex,
                sectionRunMs = paused.sectionElapsedSeconds * MS_PER_SECOND,
                timeSatMs = paused.timeSatSeconds * MS_PER_SECOND,
                skipped = paused.skippedSections,
            )

        private const val MS_PER_SECOND = 1_000L
    }
}

/** What to save when a session is paused and left. */
fun TimedSession.toPaused(startedAt: Instant) =
    PausedSitting(
        startedAt = startedAt,
        startWithAnapana = plan.startWithAnapana,
        timeSatSeconds = timeSatSeconds,
        sectionIndex = sectionIndex,
        sectionElapsedSeconds = sectionElapsedSeconds,
        skippedSections = skipped,
    )
