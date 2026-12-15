package com.dalmia.anicca.ui.calendar

import androidx.compose.runtime.Immutable
import com.dalmia.anicca.domain.DayKind
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.calendarBubbleSize
import com.dalmia.anicca.domain.streakCalendar
import com.dalmia.anicca.domain.weeklyStreak
import java.time.Instant
import java.time.ZoneId

/** How a calendar dot is drawn. */
enum class DotStyle { SAT, EMPTY, FUTURE }

@Immutable
data class CalendarDot(
    val size: Int,
    val style: DotStyle,
)

@Immutable
data class CalendarWeekRow(
    val days: List<CalendarDot>,
    val keptStreak: Boolean,
)

@Immutable
data class CalendarState(
    val streakWeeks: Int,
    /** This week first. */
    val weeks: List<CalendarWeekRow>,
)

/** Turns saved sittings into the 12-week streak calendar. All rules come from `domain`. */
fun calendarState(
    sittings: List<Sitting>,
    now: Instant,
    zone: ZoneId,
): CalendarState =
    CalendarState(
        streakWeeks = weeklyStreak(sittings, now, zone),
        weeks =
            streakCalendar(sittings, now, zone).map { week ->
                CalendarWeekRow(
                    days =
                        week.days.map { day ->
                            CalendarDot(
                                size = calendarBubbleSize(day),
                                style =
                                    when {
                                        day.sat -> DotStyle.SAT
                                        day.kind == DayKind.FUTURE -> DotStyle.FUTURE
                                        else -> DotStyle.EMPTY
                                    },
                            )
                        },
                    keptStreak = week.keptStreak,
                )
            },
    )
