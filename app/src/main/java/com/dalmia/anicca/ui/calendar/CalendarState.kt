package com.dalmia.anicca.ui.calendar

import androidx.compose.runtime.Immutable
import com.dalmia.anicca.domain.DayKind
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.TimeOfDay
import com.dalmia.anicca.domain.calendarRows
import com.dalmia.anicca.domain.streakCalendar
import com.dalmia.anicca.domain.weeklyStreak
import com.dalmia.anicca.ui.common.format
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

/** How a calendar day is drawn: a circle for when it was sat, else a small dot. */
enum class DotStyle { MORNING, EVENING, BOTH, EMPTY, FUTURE }

/**
 * One row, Monday to Sunday, with null for a day of the other month where a week splits,
 * and the month named on it ("Dec", or "Dec 2025" for an earlier year).
 */
@Immutable
data class CalendarWeekRow(
    val month: String?,
    val days: List<DotStyle?>,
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
    locale: Locale = Locale.getDefault(),
): CalendarState =
    CalendarState(
        streakWeeks = weeklyStreak(sittings, now, zone),
        weeks =
            calendarRows(streakCalendar(sittings, now, zone)).map { row ->
                CalendarWeekRow(
                    if (row.namesMonth) monthName(locale, row.month, now.atZone(zone).year) else null,
                    row.days.map { day ->
                        if (day == null) return@map null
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

private fun monthName(
    locale: Locale,
    month: YearMonth,
    thisYear: Int,
): String =
    if (month.year == thisYear) format(locale, month, "MMM", "MMM") else format(locale, month, "yMMM", "MMM yyyy")
