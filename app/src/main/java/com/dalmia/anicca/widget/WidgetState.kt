package com.dalmia.anicca.widget

import com.dalmia.anicca.domain.DayKind
import com.dalmia.anicca.domain.DaySat
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.daysThisWeek
import com.dalmia.anicca.domain.weeklyStreak
import java.time.Instant
import java.time.ZoneId

/** How one day of this week looks on the home screen widget. */
enum class WidgetDay { DONE, DONE_TODAY, TODAY, MISSED, FUTURE }

/** What the widget shows: the weekly streak and this week's 7 days, Monday first, with their day of the month. */
data class WidgetState(
    val weeks: Int,
    val days: List<WidgetDay>,
    val dates: List<Int>,
)

fun widgetState(
    sittings: List<Sitting>,
    now: Instant,
    zone: ZoneId,
): WidgetState =
    daysThisWeek(sittings, now, zone).let { week ->
        WidgetState(
            weeks = weeklyStreak(sittings, now, zone),
            days = week.map(::widgetDay),
            dates = week.map { it.date.dayOfMonth },
        )
    }

fun widgetDay(day: DaySat): WidgetDay =
    when (day.kind) {
        DayKind.TODAY -> if (day.sat) WidgetDay.DONE_TODAY else WidgetDay.TODAY
        DayKind.PAST -> if (day.sat) WidgetDay.DONE else WidgetDay.MISSED
        DayKind.FUTURE -> WidgetDay.FUTURE
    }
