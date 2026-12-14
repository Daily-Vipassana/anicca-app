package com.dalmia.anicca.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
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

/** The Duration row, e.g. "1h 0m", "30m". */
fun formatManualDuration(minutes: Int): String {
    val hours = minutes / MINUTES_PER_HOUR
    val rest = minutes % MINUTES_PER_HOUR
    return if (hours > 0) "${hours}h ${rest}m" else "${rest}m"
}
