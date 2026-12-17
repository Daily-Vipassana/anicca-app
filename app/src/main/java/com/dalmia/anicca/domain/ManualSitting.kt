package com.dalmia.anicca.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID

/** Why a hand-added sitting can't be saved yet. The form shows it with colour, never words. */
enum class ManualSittingProblem { NO_DURATION, TOO_LONG, IN_THE_FUTURE }

/** What the "Add a sitting" form holds: a date, a start time (phone's time zone) and a length. */
data class ManualSittingDraft(
    val date: LocalDate,
    val startTime: LocalTime,
    val durationMinutes: Int,
) {
    /** The first thing stopping a save, or null when it can be saved. */
    fun problem(now: ZonedDateTime): ManualSittingProblem? =
        when {
            durationMinutes <= 0 -> ManualSittingProblem.NO_DURATION
            durationMinutes > MAX_DURATION_MINUTES -> ManualSittingProblem.TOO_LONG
            startAt(now).isAfter(now) -> ManualSittingProblem.IN_THE_FUTURE
            else -> null
        }

    /** The sitting to save. Only call when [problem] is null. */
    fun toSitting(
        now: ZonedDateTime,
        newId: () -> String = { UUID.randomUUID().toString() },
    ): Sitting {
        val problem = problem(now)
        require(problem == null) { "Can't save a hand-added sitting: $problem" }
        return Sitting(
            id = newId(),
            startedAt = startAt(now).toInstant(),
            timeSatSeconds = durationMinutes * SECONDS_PER_MINUTE,
            source = SittingSource.MANUAL,
            startWithAnapana = null,
        )
    }

    /**
     * The edited [original]: same id, source and plan. Only call when [problem] is null.
     * A field left as the form first showed it keeps its exact saved value (no rounding to the minute).
     */
    fun applyTo(
        original: Sitting,
        now: ZonedDateTime,
    ): Sitting {
        val problem = problem(now)
        require(problem == null) { "Can't save an edited sitting: $problem" }
        val before = editing(original, now.zone)
        val sameStart = date == before.date && startTime == before.startTime
        val sameDuration = durationMinutes == before.durationMinutes
        return original.copy(
            startedAt = if (sameStart) original.startedAt else startAt(now).toInstant(),
            timeSatSeconds = if (sameDuration) original.timeSatSeconds else durationMinutes * SECONDS_PER_MINUTE,
            // The parts no longer add up to a new time sat, so they are dropped.
            partSeconds = if (sameDuration) original.partSeconds else null,
        )
    }

    private fun startAt(now: ZonedDateTime): ZonedDateTime = ZonedDateTime.of(date, startTime, now.zone)

    companion object {
        const val DEFAULT_DURATION_MINUTES = 60
        const val MAX_DURATION_MINUTES = 24 * 60
        const val ROUND_TO_MINUTES = 5

        /** Today, now rounded down to 5 minutes, 1 hour. */
        fun startingAt(now: ZonedDateTime): ManualSittingDraft {
            val minute = now.minute - now.minute % ROUND_TO_MINUTES
            return ManualSittingDraft(
                date = now.toLocalDate(),
                startTime = LocalTime.of(now.hour, minute),
                durationMinutes = DEFAULT_DURATION_MINUTES,
            )
        }

        /** The form for editing [sitting]: its local date, start time to the minute, and time sat to the nearest minute (at least 1). */
        fun editing(
            sitting: Sitting,
            zone: ZoneId,
        ): ManualSittingDraft {
            val start = sitting.startedAt.atZone(zone)
            val minutes = (sitting.timeSatSeconds + SECONDS_PER_MINUTE / 2) / SECONDS_PER_MINUTE
            return ManualSittingDraft(
                date = start.toLocalDate(),
                startTime = start.toLocalTime().truncatedTo(ChronoUnit.MINUTES),
                durationMinutes = minutes.toInt().coerceAtLeast(1),
            )
        }
    }
}

private const val SECONDS_PER_MINUTE = 60L
private const val MINUTES_PER_HOUR = 60

private val weekdayDate = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)
private val weekdayDateYear = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH)
private val clockTime = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

/** The Date row: "Today", "Yesterday", "Thu 10 Dec", or with the year if it's not this year. */
fun formatManualDate(
    date: LocalDate,
    today: LocalDate,
): String =
    when {
        date == today -> "Today"
        date == today.minusDays(1) -> "Yesterday"
        date.year == today.year -> weekdayDate.format(date)
        else -> weekdayDateYear.format(date)
    }

/** The Start time row, e.g. "7:00 PM". */
fun formatManualTime(time: LocalTime): String = clockTime.format(time)

/** The Duration row, e.g. "1h", "1h 35m", "30m". Zero parts are left out. */
fun formatManualDuration(minutes: Int): String {
    val hours = minutes / MINUTES_PER_HOUR
    val rest = minutes % MINUTES_PER_HOUR
    return when {
        hours > 0 && rest > 0 -> "${hours}h ${rest}m"
        hours > 0 -> "${hours}h"
        else -> "${rest}m"
    }
}
