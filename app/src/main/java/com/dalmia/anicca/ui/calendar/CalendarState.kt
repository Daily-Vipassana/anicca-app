package com.dalmia.anicca.ui.calendar

import androidx.compose.runtime.Immutable
import com.dalmia.anicca.domain.DayKind
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.TimeOfDay
import com.dalmia.anicca.domain.streakCalendar
import com.dalmia.anicca.domain.weeklyStreak
import java.time.Instant
import java.time.ZoneId

/** How a calendar day is drawn: a circle for when it was sat, else a small dot. */
enum class DotStyle { MORNING, EVENING, BOTH, EMPTY, FUTURE }

@Immutable
data class CalendarState(
    val streakWeeks: Int,
    /** This week first, Monday to Sunday. */
    val weeks: List<List<DotStyle>>,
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
                }
            },
    )
