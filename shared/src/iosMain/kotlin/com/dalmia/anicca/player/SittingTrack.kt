package com.dalmia.anicca.player

import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.domain.TimedSession

/** Which of the two bell sounds. */
enum class Bowl { FULL, SOFT }

/** A bell sound at [atMs] on a track. */
data class BowlAt(
    val atMs: Long,
    val bowl: Bowl,
)

/**
 * The sitting's whole track, as long as the plan: the full bell sound at the start and at the end,
 * the soft bell sound at the start of every later section, silence in between.
 */
fun bowlsOnTrack(plan: SittingPlan): List<BowlAt> {
    var atMs = 0L
    val changes =
        plan.sections.dropLast(1).map {
            atMs += it.durationSeconds * MS_PER_SECOND
            BowlAt(atMs, Bowl.SOFT)
        }
    return listOf(BowlAt(0, Bowl.FULL)) + changes + BowlAt(plan.totalSeconds * MS_PER_SECOND, Bowl.FULL)
}

/**
 * Where on the track the session is at [nowMs]: the start of its section plus the time run in it.
 * After "Skip to …" that is the start of the next section, where its soft bell sound is.
 */
fun trackPositionMs(
    session: TimedSession,
    nowMs: Long,
): Long {
    val now = session.advance(nowMs).session
    return sectionStartMs(now) + now.sectionRunMs
}

/** Where on the track the session's current section starts. */
fun sectionStartMs(session: TimedSession): Long =
    session.plan.sections
        .take(session.sectionIndex)
        .sumOf { it.durationSeconds * MS_PER_SECOND }

/**
 * The bell sounds still to play when the track starts from [positionMs], with [BowlAt.atMs] counted
 * from there. The bell sound at [lateFromMs] (the start, or the section just skipped to) still
 * plays, at once, if it was due up to [LATE_MS] ago, so it is not lost to the moment it takes
 * to start the sound.
 */
fun bowlsFrom(
    plan: SittingPlan,
    positionMs: Long,
    lateFromMs: Long = 0,
): List<BowlAt> =
    bowlsOnTrack(plan)
        // Only that bell sound may be late: one just behind a resume has already rung.
        .filter { it.atMs >= positionMs || (it.atMs == lateFromMs && positionMs - it.atMs < LATE_MS) }
        .map { it.copy(atMs = (it.atMs - positionMs).coerceAtLeast(0)) }

internal const val LATE_MS = 1_000L
private const val MS_PER_SECOND = 1_000L
