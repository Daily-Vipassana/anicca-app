package com.dalmia.anicca.domain

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Morning before noon local time, evening from noon. Decides the sky (dawn or dusk). */
enum class TimeOfDay { MORNING, EVENING }

fun timeOfDay(
    startedAt: Instant,
    zone: TimeZone,
): TimeOfDay = if (startedAt.toLocalDateTime(zone).time < NOON) TimeOfDay.MORNING else TimeOfDay.EVENING

/** The day a sitting started, as its card names it. The words live in strings.xml. */
sealed interface SittingDay {
    data object Today : SittingDay

    data object Yesterday : SittingDay

    /** 2 to 6 days ago. */
    data class Weekday(
        val day: DayOfWeek,
    ) : SittingDay

    data class Date(
        val date: LocalDate,
        /** Not this year. */
        val withYear: Boolean,
    ) : SittingDay
}

/** Today, yesterday, the weekday within the last week, else the date (with the year if it isn't this year). */
fun sittingDay(
    startedAt: Instant,
    now: Instant,
    zone: TimeZone,
): SittingDay {
    val today = now.toLocalDateTime(zone).date
    val day = startedAt.toLocalDateTime(zone).date
    val daysAgo = day.daysUntil(today)
    return when {
        daysAgo == 0 -> SittingDay.Today
        daysAgo == 1 -> SittingDay.Yesterday
        daysAgo in 2 until DAYS_IN_A_WEEK -> SittingDay.Weekday(day.dayOfWeek)
        else -> SittingDay.Date(day, withYear = day.year != today.year)
    }
}

private val NOON = LocalTime(12, 0)
private const val DAYS_IN_A_WEEK = 7
