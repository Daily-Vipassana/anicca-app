package com.dalmia.anicca.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

/*
 * The numbers on the Progress screen. A session belongs to the local day it started on.
 * A session added by hand counts the same as a timed one, except in the time per practice.
 */

/** The Week, Month and Year tabs. Weeks run Monday to Sunday. */
enum class Period(
    private val unit: ChronoUnit,
) {
    WEEK(ChronoUnit.WEEKS),
    MONTH(ChronoUnit.MONTHS),
    YEAR(ChronoUnit.YEARS),
    ;

    /** The first day of the week, month or year holding [date]. */
    fun startOf(date: LocalDate): LocalDate =
        when (this) {
            WEEK -> weekStartOf(date)
            MONTH -> date.withDayOfMonth(1)
            YEAR -> date.withDayOfYear(1)
        }

    /** The first day of the period [n] periods after the one starting on [start]; earlier when [n] is negative. */
    fun shift(
        start: LocalDate,
        n: Int,
    ): LocalDate = start.plus(n.toLong(), unit)

    /** The last day of the period starting on [start]. */
    fun endOf(start: LocalDate): LocalDate = shift(start, 1).minusDays(1)
}

/** Total time, number of sessions and number of different days with a session. */
data class Totals(
    val seconds: Long,
    val sessions: Int,
    val days: Int,
) {
    /** Average session length, rounded down to the second. 0 when there are no sessions. */
    val averageSeconds: Long get() = if (sessions == 0) 0 else seconds / sessions
}

fun totals(
    sittings: List<Sitting>,
    zone: ZoneId,
): Totals =
    Totals(
        seconds = sittings.sumOf { it.timeSatSeconds },
        sessions = sittings.size,
        days = sittings.map { it.localDate(zone) }.distinct().size,
    )

/** The sessions that started on a day from [from] to [to], both included. */
fun List<Sitting>.between(
    from: LocalDate,
    to: LocalDate,
    zone: ZoneId,
): List<Sitting> = filter { it.localDate(zone) in from..to }

/**
 * The change from [before] to [now] in whole percent, negative for a drop. Null when [before] is 0
 * (nothing to compare with) or when the change rounds to 0.
 */
fun percentChange(
    before: Long,
    now: Long,
): Int? {
    if (before == 0L) return null
    return ((now - before) * PERCENT / before).roundToInt().takeIf { it != 0 }
}

/** Seconds of practice on each day from [from] to [to]. Null for days after [today]: nothing is drawn for them. */
fun secondsPerDay(
    sittings: List<Sitting>,
    from: LocalDate,
    to: LocalDate,
    today: LocalDate,
    zone: ZoneId,
): List<Long?> {
    val byDay = sittings.byDay(zone)
    return days(from, to).map { date ->
        if (date > today) null else byDay[date].orEmpty().sumOf { it.timeSatSeconds }
    }
}

/** Whether a day had a session before noon ([morning]) and one from noon ([evening]). */
data class DayHalves(
    val morning: Boolean,
    val evening: Boolean,
)

/** Morning and evening for each day from [from] to [to]. The list stops at [today]: later days are left out. */
fun morningEvening(
    sittings: List<Sitting>,
    from: LocalDate,
    to: LocalDate,
    today: LocalDate,
    zone: ZoneId,
): List<DayHalves> {
    val byDay = sittings.byDay(zone)
    return days(from, minOf(to, today)).map { date ->
        val times = byDay[date].orEmpty().map { timeOfDay(it.startedAt, zone) }
        DayHalves(morning = TimeOfDay.MORNING in times, evening = TimeOfDay.EVENING in times)
    }
}

/** Total seconds in each of [count] periods, oldest first, ending with the one starting on [lastStart]. */
fun secondsPerPeriod(
    sittings: List<Sitting>,
    period: Period,
    lastStart: LocalDate,
    count: Int,
    zone: ZoneId,
): List<Long> {
    val byStart = sittings.groupBy { period.startOf(it.localDate(zone)) }
    return (count - 1 downTo 0).map { back ->
        byStart[period.shift(lastStart, -back)].orEmpty().sumOf { it.timeSatSeconds }
    }
}

/** Hours per week, month and year show only when at least 2 of their bars have time. */
fun showsChart(values: List<Long>): Boolean = values.count { it > 0 } >= 2

/**
 * The average seconds per period for the bars of [secondsPerPeriod] with the same arguments. It leaves out the
 * last bar (the current period, not finished yet) and the periods before the first session's period.
 * Empty periods after the first session count as 0. 0 when no finished period is left.
 */
fun averageBeforeLast(
    sittings: List<Sitting>,
    period: Period,
    lastStart: LocalDate,
    count: Int,
    zone: ZoneId,
): Long {
    val firstStart = period.startOf(firstSessionDate(sittings, zone) ?: return 0)
    // Newest first, so the last one is the oldest period kept.
    val finished = (1 until count).map { period.shift(lastStart, -it) }.filter { it >= firstStart }
    if (finished.isEmpty()) return 0
    return sittings.between(finished.last(), lastStart.minusDays(1), zone).sumOf { it.timeSatSeconds } / finished.size
}

/**
 * Average seconds per day over the [AVERAGE_WEEKS] full weeks before the week starting on [weekStart], empty
 * days included. Days before the first session are left out. Null when those days have no sessions, so no
 * average line is drawn.
 */
fun dailyAverageSeconds(
    sittings: List<Sitting>,
    weekStart: LocalDate,
    zone: ZoneId,
): Long? {
    val from = maxOf(weekStart.minusWeeks(AVERAGE_WEEKS), firstSessionDate(sittings, zone) ?: return null)
    val to = weekStart.minusDays(1)
    val before = sittings.between(from, to, zone)
    return if (before.isEmpty()) null else before.sumOf { it.timeSatSeconds } / (ChronoUnit.DAYS.between(from, to) + 1)
}

/** Every month from the month of the first session to the month of [today]. Empty when there are no sessions. */
fun monthsSinceFirst(
    sittings: List<Sitting>,
    today: LocalDate,
    zone: ZoneId,
): List<YearMonth> {
    val first = YearMonth.from(firstSessionDate(sittings, zone) ?: return emptyList())
    return (0..ChronoUnit.MONTHS.between(first, YearMonth.from(today))).map { first.plusMonths(it) }
}

/** Total seconds in each of [months]. */
fun secondsPerMonth(
    sittings: List<Sitting>,
    months: List<YearMonth>,
    zone: ZoneId,
): List<Long> {
    val byMonth = sittings.byMonth(zone)
    return months.map { month -> byMonth[month].orEmpty().sumOf { it.timeSatSeconds } }
}

/** Average session length in each of [months], 0 for a month with no sessions. */
fun averageLengthPerMonth(
    sittings: List<Sitting>,
    months: List<YearMonth>,
    zone: ZoneId,
): List<Long> {
    val byMonth = sittings.byMonth(zone)
    return months.map { month -> totals(byMonth[month].orEmpty(), zone).averageSeconds }
}

/**
 * Seconds in Anapana, Vipassana and Metta, in that order. Only sessions that saved their parts count
 * (sessions added by hand do not). Parts with no time are left out; empty when nothing saved parts.
 */
fun partTotals(sittings: List<Sitting>): Map<Section, Long> =
    Section.entries
        .associateWith { part -> sittings.sumOf { it.partSeconds?.get(part) ?: 0L } }
        .filterValues { it > 0 }

/** Session lengths, each from [fromSeconds] (included) up to the next one's start. */
enum class LengthBucket(
    val fromSeconds: Long,
) {
    UNDER_30M(0),
    FROM_30M_TO_45M(30 * SECONDS_PER_MINUTE),
    FROM_45M_TO_1H(45 * SECONDS_PER_MINUTE),
    FROM_1H_TO_2H(SECONDS_PER_HOUR),
    FROM_2H(2 * SECONDS_PER_HOUR),
}

/** How many sessions fall in each length, shortest first. Lengths with no sessions are left out. */
fun lengthBuckets(sittings: List<Sitting>): List<Pair<LengthBucket, Int>> {
    val counts =
        sittings
            .groupingBy { sitting -> LengthBucket.entries.last { sitting.timeSatSeconds >= it.fromSeconds } }
            .eachCount()
    return LengthBucket.entries.mapNotNull { bucket -> counts[bucket]?.let { bucket to it } }
}

/**
 * Total seconds so far at the end of each month of [year], January to [lastMonth] (1 to 12).
 * This year passes the current month; an earlier year passes 12.
 */
fun runningTotalByMonth(
    sittings: List<Sitting>,
    year: Int,
    lastMonth: Int,
    zone: ZoneId,
): List<Long> = secondsPerMonth(sittings, (1..lastMonth).map { YearMonth.of(year, it) }, zone).runningReduce(Long::plus)

/** The day of the earliest session, or null when there are none. */
fun firstSessionDate(
    sittings: List<Sitting>,
    zone: ZoneId,
): LocalDate? = sittings.minOfOrNull { it.localDate(zone) }

/**
 * The name of the period starting on [start]: "Dec 21 - 27", "Nov 30 - Dec 6" or "Dec 28 - Jan 3" for a week;
 * "December" for a month, "December 2025" when not in [today]'s year; "2026" for a year.
 */
fun periodLabel(
    period: Period,
    start: LocalDate,
    today: LocalDate,
    locale: Locale,
): String =
    when (period) {
        Period.WEEK -> {
            val end = period.endOf(start)
            val endPattern = if (end.month == start.month) "d" else "MMM d"
            "${start.format(pattern("MMM d", locale))} - ${end.format(pattern(endPattern, locale))}"
        }

        Period.MONTH -> {
            start.format(pattern(if (start.year == today.year) "LLLL" else "LLLL yyyy", locale))
        }

        Period.YEAR -> {
            start.year.toString()
        }
    }

/** Weeks the average line on Time each day looks back over. */
private const val AVERAGE_WEEKS = 12L

private const val PERCENT = 100.0
private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3_600L

private fun days(
    from: LocalDate,
    to: LocalDate,
): List<LocalDate> = (0..ChronoUnit.DAYS.between(from, to)).map { from.plusDays(it) }

private fun List<Sitting>.byMonth(zone: ZoneId): Map<YearMonth, List<Sitting>> =
    groupBy {
        YearMonth.from(it.localDate(zone))
    }

private fun pattern(
    text: String,
    locale: Locale,
): DateTimeFormatter = DateTimeFormatter.ofPattern(text, locale)
