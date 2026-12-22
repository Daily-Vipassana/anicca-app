package com.dalmia.anicca.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * The weekly streak (Strava rule): a calendar week, Monday 00:00 local time to Sunday 23:59,
 * keeps the streak if it has at least one sitting. The current week counts once it has a
 * sitting; while it is still empty it doesn't break the streak yet.
 */

/** The Monday of the week holding [date]. */
fun weekStartOf(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/** Where a day sits relative to today. */
enum class DayKind { PAST, TODAY, FUTURE }

/** One day: how long was sat and in how many sittings. */
data class DaySat(
    val date: LocalDate,
    val kind: DayKind,
    val secondsSat: Long,
    val sittings: Int,
) {
    val sat: Boolean get() = sittings > 0
}

/** One row of the streak calendar: Monday to Sunday. */
data class CalendarWeek(
    val start: LocalDate,
    val days: List<DaySat>,
) {
    val keptStreak: Boolean get() = days.any { it.sat }
}

/** Number of weeks in a row with a sitting, ending this week (or last week while this one is empty). */
fun weeklyStreak(
    sittings: List<Sitting>,
    now: Instant,
    zone: ZoneId,
): Int {
    val weeksSat = sittings.map { weekStartOf(it.localDate(zone)) }.toSet()
    val thisWeek = weekStartOf(now.atZone(zone).toLocalDate())
    var week = if (thisWeek in weeksSat) thisWeek else thisWeek.minusWeeks(1)
    var streak = 0
    while (week in weeksSat) {
        streak++
        week = week.minusWeeks(1)
    }
    return streak
}

/**
 * The streak banner: the first sitting of a week (earliest by start, then by id) gets one when the
 * weekly streak at that week reaches 4, 10 or 25 weeks, or any whole number of years (52 weeks).
 * Returns the week count by sitting id; sittings with no banner are left out. Later sittings never change it.
 */
fun streakBannersBySitting(
    sittings: List<Sitting>,
    zone: ZoneId,
): Map<String, Int> {
    val banners = mutableMapOf<String, Int>()
    var lastWeek: LocalDate? = null
    var streak = 0
    sittings.sortedWith(compareBy({ it.startedAt }, { it.id })).forEach { sitting ->
        val week = weekStartOf(sitting.localDate(zone))
        if (week == lastWeek) return@forEach
        streak = if (lastWeek == week.minusWeeks(1)) streak + 1 else 1
        lastWeek = week
        if (streak in BANNER_WEEKS || streak % WEEKS_IN_YEAR == 0) banners[sitting.id] = streak
    }
    return banners
}

/** "10 week streak", or "1 year streak" for 52 weeks, "2 year streak" for 104. */
fun streakBannerText(weeks: Int): String =
    if (weeks % WEEKS_IN_YEAR == 0) "${weeks / WEEKS_IN_YEAR} year streak" else "$weeks week streak"

private val BANNER_WEEKS = setOf(4, 10, 25)
private const val WEEKS_IN_YEAR = 52

/** This week, Monday to Sunday. */
fun daysThisWeek(
    sittings: List<Sitting>,
    now: Instant,
    zone: ZoneId,
): List<DaySat> {
    val today = now.atZone(zone).toLocalDate()
    return weekDays(weekStartOf(today), today, sittings.byDay(zone))
}

/** The streak calendar: [weeks] weeks, this week first. */
fun streakCalendar(
    sittings: List<Sitting>,
    now: Instant,
    zone: ZoneId,
    weeks: Int = CALENDAR_WEEKS,
): List<CalendarWeek> {
    val today = now.atZone(zone).toLocalDate()
    val thisWeek = weekStartOf(today)
    val byDay = sittings.byDay(zone)
    return (0 until weeks).map { back ->
        val start = thisWeek.minusWeeks(back.toLong())
        CalendarWeek(start, weekDays(start, today, byDay))
    }
}

/** Size of a day bubble in the Home streak card: 12–30 by minutes sat, a 24 ring for today, else a 6 dot. */
fun homeBubbleSize(day: DaySat): Int =
    when {
        day.sat -> grow(day.secondsSat, HOME_MIN, HOME_MAX)
        day.kind == DayKind.TODAY -> HOME_TODAY
        else -> HOME_DOT
    }

/** Size of a day bubble in the streak calendar: 10–28 by minutes sat, else a 4 dot. */
fun calendarBubbleSize(day: DaySat): Int =
    if (day.sat) grow(day.secondsSat, CALENDAR_MIN, CALENDAR_MAX) else CALENDAR_DOT

const val CALENDAR_WEEKS = 12

private const val HOME_MIN = 12
private const val HOME_MAX = 30
private const val HOME_TODAY = 24
private const val HOME_DOT = 6
private const val CALENDAR_MIN = 10
private const val CALENDAR_MAX = 28
private const val CALENDAR_DOT = 4

/** Bubbles grow up to two hours, then stay the same size. */
private const val FULL_SIZE_MINUTES = 120.0
private const val DAYS_IN_WEEK = 7L

private fun grow(
    seconds: Long,
    smallest: Int,
    largest: Int,
): Int {
    val minutes = min(seconds / 60.0, FULL_SIZE_MINUTES)
    return (smallest + minutes / FULL_SIZE_MINUTES * (largest - smallest)).roundToInt()
}

/** The local day [this] sitting started on. */
fun Sitting.localDate(zone: ZoneId): LocalDate = startedAt.atZone(zone).toLocalDate()

private fun List<Sitting>.byDay(zone: ZoneId): Map<LocalDate, List<Sitting>> = groupBy { it.localDate(zone) }

private fun weekDays(
    start: LocalDate,
    today: LocalDate,
    byDay: Map<LocalDate, List<Sitting>>,
): List<DaySat> =
    (0 until DAYS_IN_WEEK).map { offset ->
        val date = start.plusDays(offset)
        val onDay = byDay[date].orEmpty()
        DaySat(
            date = date,
            kind =
                when {
                    date < today -> DayKind.PAST
                    date == today -> DayKind.TODAY
                    else -> DayKind.FUTURE
                },
            secondsSat = onDay.sumOf { it.timeSatSeconds },
            sittings = onDay.size,
        )
    }
