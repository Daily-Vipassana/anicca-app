package com.dalmia.anicca.domain

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Morning before noon local time, evening from noon. Decides the sky (dawn or dusk). */
enum class TimeOfDay { MORNING, EVENING }

fun timeOfDay(
    startedAt: Instant,
    zone: ZoneId,
): TimeOfDay = if (startedAt.atZone(zone).toLocalTime() < NOON) TimeOfDay.MORNING else TimeOfDay.EVENING

/** "Morning Sitting" before noon, "Afternoon Sitting" from noon, "Evening Sitting" from 4 PM, local time. */
fun sittingTitle(
    startedAt: Instant,
    zone: ZoneId,
): String =
    startedAt.atZone(zone).toLocalTime().let { time ->
        when {
            time < NOON -> "Morning Sitting"
            time < EVENING_STARTS -> "Afternoon Sitting"
            else -> "Evening Sitting"
        }
    }

/**
 * When a sitting started, for its card: "Today at 6:02 AM", "Yesterday at 7:30 PM",
 * the weekday within the last week ("Thursday at 7:30 PM"), else the date ("December 3 at 6:02 AM",
 * with the year if it isn't this year).
 */
fun sittingWhen(
    startedAt: Instant,
    now: Instant,
    zone: ZoneId,
): String {
    val started = startedAt.atZone(zone)
    val today = now.atZone(zone).toLocalDate()
    val day = started.toLocalDate()
    val daysAgo = ChronoUnit.DAYS.between(day, today)
    val dayText =
        when {
            daysAgo == 0L -> "Today"
            daysAgo == 1L -> "Yesterday"
            daysAgo in 2L until DAYS_IN_A_WEEK -> day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
            day.year == today.year -> started.format(MONTH_DAY)
            else -> started.format(MONTH_DAY_YEAR)
        }
    return "$dayText at ${started.format(CLOCK)}"
}

/** Shared with the share image, so both use the same name for the afternoon. */
internal val NOON: LocalTime = LocalTime.NOON
internal val EVENING_STARTS: LocalTime = LocalTime.of(16, 0)
private const val DAYS_IN_A_WEEK = 7L
private val CLOCK = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
private val MONTH_DAY = DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH)
private val MONTH_DAY_YEAR = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH)
