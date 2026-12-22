package com.dalmia.anicca.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.previousOrSame
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.until
import kotlinx.datetime.yearMonth
import kotlin.time.Instant

/*
 * The weekly streak (Strava rule): a calendar week, Monday 00:00 local time to Sunday 23:59,
 * keeps the streak if it has at least one sitting. The current week counts once it has a
 * sitting; while it is still empty it doesn't break the streak yet.
 */

/** The Monday of the week holding [date]. */
fun weekStartOf(date: LocalDate): LocalDate = date.previousOrSame(DayOfWeek.MONDAY)

/** Where a day sits relative to today. */
enum class DayKind { PAST, TODAY, FUTURE }

/** One day: in how many sittings, and whether any were in the morning or evening. */
data class DaySat(
    val date: LocalDate,
    val kind: DayKind,
    val sittings: Int,
    val times: Set<TimeOfDay> = emptySet(),
) {
    val sat: Boolean get() = sittings > 0
}

/** One row of the streak calendar: Monday to Sunday. */
data class CalendarWeek(
    val start: LocalDate,
    val days: List<DaySat>,
)

/**
 * One row on screen: a week, or the part of a week in one month. [days] runs Monday to Sunday,
 * with null for a day of the other month. [namesMonth] when the row holds its month's 1st, or is the oldest row.
 */
data class CalendarRow(
    val month: YearMonth,
    val days: List<DaySat?>,
    val namesMonth: Boolean,
)

/** A week that holds a 1st, not on Monday, splits in two: the new month's row on top, the old month's under it. */
fun calendarRows(weeks: List<CalendarWeek>): List<CalendarRow> {
    val rows =
        weeks.flatMap { week ->
            week.days.map { it.date.yearMonth }.distinct().reversed().map { month ->
                CalendarRow(
                    month = month,
                    days = week.days.map { day -> day.takeIf { it.date.yearMonth == month } },
                    namesMonth = week.days.any { it.date == month.firstDay },
                )
            }
        }
    return rows.mapIndexed { index, row -> if (index == rows.lastIndex) row.copy(namesMonth = true) else row }
}

/** Number of weeks in a row with a sitting, ending this week (or last week while this one is empty). */
fun weeklyStreak(
    sittings: List<Sitting>,
    now: Instant,
    zone: TimeZone,
): Int {
    val weeksSat = sittings.map { weekStartOf(it.localDate(zone)) }.toSet()
    val thisWeek = weekStartOf(now.toLocalDateTime(zone).date)
    var week = if (thisWeek in weeksSat) thisWeek else thisWeek.minus(1, DateTimeUnit.WEEK)
    var streak = 0
    while (week in weeksSat) {
        streak++
        week = week.minus(1, DateTimeUnit.WEEK)
    }
    return streak
}

/**
 * The streak banner: the first sitting of each week (earliest by start, then by id) gets one, with the
 * weekly streak at that week. Returns the week count by sitting id; other sittings are left out.
 * Later sittings never change it.
 */
fun streakBannersBySitting(
    sittings: List<Sitting>,
    zone: TimeZone,
): Map<String, Int> {
    val banners = mutableMapOf<String, Int>()
    var lastWeek: LocalDate? = null
    var streak = 0
    sittings.sortedWith(compareBy({ it.startedAt }, { it.id })).forEach { sitting ->
        val week = weekStartOf(sitting.localDate(zone))
        if (week == lastWeek) return@forEach
        streak = if (lastWeek == week.minus(1, DateTimeUnit.WEEK)) streak + 1 else 1
        lastWeek = week
        banners[sitting.id] = streak
    }
    return banners
}

/** This week, Monday to Sunday. */
fun daysThisWeek(
    sittings: List<Sitting>,
    now: Instant,
    zone: TimeZone,
): List<DaySat> {
    val today = now.toLocalDateTime(zone).date
    return weekDays(weekStartOf(today), today, sittings.byDay(zone), zone)
}

/**
 * The streak calendar, this week first: back to the week of the first sitting,
 * and never fewer than [CALENDAR_WEEKS] weeks.
 */
fun streakCalendar(
    sittings: List<Sitting>,
    now: Instant,
    zone: TimeZone,
    weeks: Int = calendarWeeks(sittings, now, zone),
): List<CalendarWeek> {
    val today = now.toLocalDateTime(zone).date
    val thisWeek = weekStartOf(today)
    val byDay = sittings.byDay(zone)
    return (0 until weeks).map { back ->
        val start = thisWeek.minus(back, DateTimeUnit.WEEK)
        CalendarWeek(start, weekDays(start, today, byDay, zone))
    }
}

const val CALENDAR_WEEKS = 12

private fun calendarWeeks(
    sittings: List<Sitting>,
    now: Instant,
    zone: TimeZone,
): Int {
    val first = sittings.minOfOrNull { it.localDate(zone) } ?: return CALENDAR_WEEKS
    val back = weekStartOf(first).until(weekStartOf(now.toLocalDateTime(zone).date), DateTimeUnit.WEEK)
    return maxOf(CALENDAR_WEEKS, back.toInt() + 1)
}

private const val DAYS_IN_WEEK = 7L

/** The local day [this] sitting started on. */
fun Sitting.localDate(zone: TimeZone): LocalDate = startedAt.toLocalDateTime(zone).date

internal fun List<Sitting>.byDay(zone: TimeZone): Map<LocalDate, List<Sitting>> = groupBy { it.localDate(zone) }

private fun weekDays(
    start: LocalDate,
    today: LocalDate,
    byDay: Map<LocalDate, List<Sitting>>,
    zone: TimeZone,
): List<DaySat> =
    (0 until DAYS_IN_WEEK).map { offset ->
        val date = start.plus(offset, DateTimeUnit.DAY)
        val onDay = byDay[date].orEmpty()
        DaySat(
            date = date,
            kind =
                when {
                    date < today -> DayKind.PAST
                    date == today -> DayKind.TODAY
                    else -> DayKind.FUTURE
                },
            sittings = onDay.size,
            times = onDay.mapTo(mutableSetOf()) { timeOfDay(it.startedAt, zone) },
        )
    }
