package com.dalmia.anicca.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Morning before noon local time, evening from noon. Decides the sky (dawn or dusk). */
enum class TimeOfDay { MORNING, EVENING }

fun timeOfDay(
    startedAt: Instant,
    zone: ZoneId,
): TimeOfDay = if (startedAt.atZone(zone).toLocalTime() < NOON) TimeOfDay.MORNING else TimeOfDay.EVENING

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
    zone: ZoneId,
): SittingDay {
    val today = now.atZone(zone).toLocalDate()
    val day = startedAt.atZone(zone).toLocalDate()
    val daysAgo = ChronoUnit.DAYS.between(day, today)
    return when {
        daysAgo == 0L -> SittingDay.Today
        daysAgo == 1L -> SittingDay.Yesterday
        daysAgo in 2L until DAYS_IN_A_WEEK -> SittingDay.Weekday(day.dayOfWeek)
        else -> SittingDay.Date(day, withYear = day.year != today.year)
    }
}

private val NOON: LocalTime = LocalTime.NOON
private const val DAYS_IN_A_WEEK = 7L
