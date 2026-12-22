package com.dalmia.anicca.domain

import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/** How one day of this week is marked in the streak card and the home screen widget. */
enum class DayMark { DONE, DONE_TODAY, TODAY, MISSED, FUTURE }

/** The weekly streak and this week's 7 days, Monday first, with their day of the month. */
data class StreakWeek(
    val weeks: Int,
    val days: List<DayMark>,
    val dates: List<Int>,
)

fun streakWeek(
    sittings: List<Sitting>,
    now: Instant,
    zone: TimeZone,
): StreakWeek =
    daysThisWeek(sittings, now, zone).let { week ->
        StreakWeek(
            weeks = weeklyStreak(sittings, now, zone),
            days = week.map(::dayMark),
            dates = week.map { it.date.day },
        )
    }

fun dayMark(day: DaySat): DayMark =
    when (day.kind) {
        DayKind.TODAY -> if (day.sat) DayMark.DONE_TODAY else DayMark.TODAY
        DayKind.PAST -> if (day.sat) DayMark.DONE else DayMark.MISSED
        DayKind.FUTURE -> DayMark.FUTURE
    }

/** Today until it is done, and the days to come, show their date inside the ring. */
val DayMark.showsDate: Boolean get() = this == DayMark.TODAY || this == DayMark.FUTURE

val DayMark.isToday: Boolean get() = this == DayMark.TODAY || this == DayMark.DONE_TODAY

val DayMark.isDone: Boolean get() = this == DayMark.DONE || this == DayMark.DONE_TODAY
