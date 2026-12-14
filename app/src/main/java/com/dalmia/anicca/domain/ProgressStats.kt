package com.dalmia.anicca.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** Totals for the Progress screen. Weeks start Monday 00:00 local time. */
data class ProgressStats(
    val thisWeek: WeekTotals,
    /** Total time sat per week for the last [WEEKS_IN_CHART] weeks, oldest first, this week last. */
    val weeks: List<WeekBar>,
    val allTime: AllTimeTotals,
) {
    companion object {
        const val WEEKS_IN_CHART = 12
    }
}

data class WeekTotals(
    val timeSatSeconds: Long,
    val sittings: Int,
    /** Distinct calendar days with at least one sitting. */
    val days: Int,
)

data class WeekBar(
    /** The Monday the week starts on. */
    val weekStart: LocalDate,
    val timeSatSeconds: Long,
) {
    val minutes: Long get() = timeSatSeconds / SECONDS_PER_MINUTE
}

data class AllTimeTotals(
    val timeSatSeconds: Long,
    val sittings: Int,
    /** Average sitting length, rounded down to the second. Zero with no sittings. */
    val averageSeconds: Long,
)

/**
 * Works out the Progress numbers from every saved sitting. A sitting added by hand counts the same
 * as one from the player. A sitting belongs to the week and day it started in.
 */
fun progressStats(
    sittings: List<Sitting>,
    now: Instant,
    zone: ZoneId,
): ProgressStats {
    val thisMonday = mondayOf(now, zone)
    val firstMonday = thisMonday.minusWeeks((ProgressStats.WEEKS_IN_CHART - 1).toLong())
    val byWeek = sittings.groupBy { mondayOf(it.startedAt, zone) }

    val thisWeek = byWeek[thisMonday].orEmpty()
    val weeks =
        (0 until ProgressStats.WEEKS_IN_CHART).map { i ->
            val monday = firstMonday.plusWeeks(i.toLong())
            WeekBar(monday, byWeek[monday].orEmpty().sumOf { it.timeSatSeconds })
        }
    val total = sittings.sumOf { it.timeSatSeconds }

    return ProgressStats(
        thisWeek =
            WeekTotals(
                timeSatSeconds = thisWeek.sumOf { it.timeSatSeconds },
                sittings = thisWeek.size,
                days = thisWeek.map { it.startedAt.atZone(zone).toLocalDate() }.distinct().size,
            ),
        weeks = weeks,
        allTime =
            AllTimeTotals(
                timeSatSeconds = total,
                sittings = sittings.size,
                averageSeconds = if (sittings.isEmpty()) 0 else total / sittings.size,
            ),
    )
}

/**
 * Each bar's height as a share of the chart, 0..1. The chart tops out at the longest week rounded
 * up to a whole hour, so bars never touch the top unless a week is a whole number of hours.
 */
fun barHeights(weeks: List<WeekBar>): List<Float> {
    val longest = weeks.maxOfOrNull { it.timeSatSeconds } ?: 0L
    if (longest == 0L) return weeks.map { 0f }
    val topHours = (longest + SECONDS_PER_HOUR - 1) / SECONDS_PER_HOUR
    val top = (topHours * SECONDS_PER_HOUR).toFloat()
    return weeks.map { it.timeSatSeconds / top }
}

/** The months under the chart, in order, each once (the month each week's Monday falls in). */
fun chartMonths(weeks: List<WeekBar>): List<Month> = weeks.map { it.weekStart.month }.distinct()

/** The Monday of the week [instant] falls in, in [zone]. */
fun mondayOf(
    instant: Instant,
    zone: ZoneId,
): LocalDate = instant.atZone(zone).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3_600L
