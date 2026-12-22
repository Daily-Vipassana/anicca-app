package com.dalmia.anicca.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth
import kotlin.math.roundToInt

/*
 * The numbers on the Progress screen. A session belongs to the local day it started on.
 * A session added by hand counts the same as a timed one, except in the time per practice.
 */

/** The Week, Month and Year tabs. Weeks run Monday to Sunday. */
enum class Period(
    private val unit: DateTimeUnit.DateBased,
) {
    WEEK(DateTimeUnit.WEEK),
    MONTH(DateTimeUnit.MONTH),
    YEAR(DateTimeUnit.YEAR),
    ;

    /** The first day of the week, month or year holding [date]. */
    fun startOf(date: LocalDate): LocalDate =
        when (this) {
            WEEK -> weekStartOf(date)
            MONTH -> LocalDate(date.year, date.month, 1)
            YEAR -> LocalDate(date.year, 1, 1)
        }

    /** The first day of the period [n] periods after the one starting on [start]; earlier when [n] is negative. */
    fun shift(
        start: LocalDate,
        n: Int,
    ): LocalDate = start.plus(n, unit)

    /** The last day of the period starting on [start]. */
    fun endOf(start: LocalDate): LocalDate = shift(start, 1).minus(1, DateTimeUnit.DAY)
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
    zone: TimeZone,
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
    zone: TimeZone,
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
    zone: TimeZone,
): List<Long?> {
    val byDay = sittings.byDay(zone)
    return days(from, to).map { date ->
        if (date > today) null else byDay[date].orEmpty().sumOf { it.timeSatSeconds }
    }
}

/**
 * For each day from [from] to [to], whether it had a session in the morning (before noon) and in the evening.
 * The list stops at [today]: later days are left out.
 */
fun morningEvening(
    sittings: List<Sitting>,
    from: LocalDate,
    to: LocalDate,
    today: LocalDate,
    zone: TimeZone,
): List<Set<TimeOfDay>> {
    val byDay = sittings.byDay(zone)
    return days(from, minOf(to, today)).map { date ->
        byDay[date].orEmpty().map { timeOfDay(it.startedAt, zone) }.toSet()
    }
}

/** Total seconds in each of [count] periods, oldest first, ending with the one starting on [lastStart]. */
fun secondsPerPeriod(
    sittings: List<Sitting>,
    period: Period,
    lastStart: LocalDate,
    count: Int,
    zone: TimeZone,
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
    zone: TimeZone,
): Long {
    val firstStart = period.startOf(firstSessionDate(sittings, zone) ?: return 0)
    // Newest first, so the last one is the oldest period kept.
    val finished = (1 until count).map { period.shift(lastStart, -it) }.filter { it >= firstStart }
    if (finished.isEmpty()) return 0
    return sittings.between(finished.last(), lastStart.minus(1, DateTimeUnit.DAY), zone).sumOf { it.timeSatSeconds } /
        finished.size
}

/**
 * Average seconds per day with a session, over the [AVERAGE_WEEKS] full weeks before the week starting on
 * [weekStart]. Days with no session are left out. Null when those weeks have no sessions, so no average line is drawn.
 */
fun dailyAverageSeconds(
    sittings: List<Sitting>,
    weekStart: LocalDate,
    zone: TimeZone,
): Long? {
    val before =
        totals(
            sittings.between(
                weekStart.minus(AVERAGE_WEEKS, DateTimeUnit.WEEK),
                weekStart.minus(1, DateTimeUnit.DAY),
                zone,
            ),
            zone,
        )
    return if (before.days == 0) null else before.seconds / before.days
}

/** Every month from the month of the first session to the month of [today]. Empty when there are no sessions. */
fun monthsSinceFirst(
    sittings: List<Sitting>,
    today: LocalDate,
    zone: TimeZone,
): List<YearMonth> {
    val first = (firstSessionDate(sittings, zone) ?: return emptyList()).yearMonth
    return (0..first.monthsUntil(today.yearMonth)).map { first.plus(it, DateTimeUnit.MONTH) }
}

/** Average session length in each of [months]; null for a month with no sessions, which has no average. */
fun averageLengthPerMonth(
    sittings: List<Sitting>,
    months: List<YearMonth>,
    zone: TimeZone,
): List<Long?> {
    val byMonth = sittings.groupBy { it.localDate(zone).yearMonth }
    return months.map { month -> byMonth[month]?.let { totals(it, zone).averageSeconds } }
}

/**
 * Seconds in Anapana, Vipassana and Metta, in that order. Only sessions that saved their parts count
 * (sessions added by hand do not). Parts under a minute are left out, as times are written in whole minutes and
 * they would read "0m". Empty when nothing is left.
 */
fun partTotals(sittings: List<Sitting>): Map<Section, Long> =
    Section.entries
        .associateWith { part -> sittings.sumOf { it.partSeconds?.get(part) ?: 0L } }
        .filterValues { it >= SECONDS_PER_MINUTE }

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
fun lengthBuckets(sittings: List<Sitting>): List<Pair<LengthBucket, Int>> =
    sittings
        .groupingBy { sitting -> LengthBucket.entries.last { sitting.timeSatSeconds >= it.fromSeconds } }
        .eachCount()
        .toList()
        .sortedBy { it.first }

/**
 * Total seconds so far at the end of each month of [year], January to [lastMonth] (1 to 12).
 * This year passes the current month; an earlier year passes 12.
 */
fun runningTotalByMonth(
    sittings: List<Sitting>,
    year: Int,
    lastMonth: Int,
    zone: TimeZone,
): List<Long> =
    secondsPerPeriod(sittings, Period.MONTH, LocalDate(year, lastMonth, 1), lastMonth, zone)
        .runningReduce(Long::plus)

/** The day of the earliest session, or null when there are none. */
fun firstSessionDate(
    sittings: List<Sitting>,
    zone: TimeZone,
): LocalDate? = sittings.minOfOrNull { it.localDate(zone) }

/** Weeks the average line on Time each day looks back over. */
private const val AVERAGE_WEEKS = 12

private const val PERCENT = 100.0
private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3_600L

private fun days(
    from: LocalDate,
    to: LocalDate,
): List<LocalDate> = (0..from.daysUntil(to)).map { from.plus(it, DateTimeUnit.DAY) }
