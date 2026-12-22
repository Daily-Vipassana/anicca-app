package com.dalmia.anicca.ui.calendar

import androidx.compose.runtime.Immutable
import com.dalmia.anicca.domain.DayKind
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.TimeOfDay
import com.dalmia.anicca.domain.streakCalendar
import com.dalmia.anicca.domain.weeklyStreak
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** How a calendar day is drawn: a circle for when it was sat, else a small dot. */
enum class DotStyle { MORNING, EVENING, BOTH, EMPTY, FUTURE }

/** One week, Monday to Sunday, and the month named on it ("Dec", or "Dec 2025" for an earlier year). */
@Immutable
data class CalendarWeekRow(
    val month: String?,
    val days: List<DotStyle>,
)

@Immutable
data class CalendarState(
    val streakWeeks: Int,
    /** This week first. */
    val weeks: List<CalendarWeekRow>,
)

/** Turns saved sittings into the streak calendar. All rules come from `domain`. */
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
                    week.monthNamed?.let { monthName(it, now.atZone(zone).year) },
                    week.days.map { day ->
                        val morning = TimeOfDay.MORNING in day.times
                        val evening = TimeOfDay.EVENING in day.times
                        when {
                            morning && evening -> DotStyle.BOTH
                            morning -> DotStyle.MORNING
                            evening -> DotStyle.EVENING
                            day.kind == DayKind.FUTURE -> DotStyle.FUTURE
                            else -> DotStyle.EMPTY
                        }
                    },
                )
            },
    )

private val ThisYear = DateTimeFormatter.ofPattern("MMM")
private val EarlierYear = DateTimeFormatter.ofPattern("MMM yyyy")

private fun monthName(
    first: LocalDate,
    thisYear: Int,
): String = (if (first.year == thisYear) ThisYear else EarlierYear).format(first)
