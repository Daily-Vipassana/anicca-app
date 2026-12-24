package com.dalmia.anicca.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.yearMonth

/** How a badge looks: a gold, silver or bronze medal, or a round badge with an icon. */
enum class AchievementLook { GOLD, SILVER, BRONZE, FIRST, SHOWING_UP, TOTAL, COMEBACK, ANNIVERSARY }

/**
 * Every badge a sitting can earn, in the order they are shown. Each is judged only against the sittings
 * before it, so a sitting keeps its badges when a later one beats it. Never stored: worked out from the list.
 */
enum class AchievementKind(
    val look: AchievementLook,
) {
    LONGEST_MONTH(AchievementLook.GOLD),
    LONGEST_YEAR(AchievementLook.GOLD),
    LONGEST_EVER(AchievementLook.GOLD),
    LONGEST_ANAPANA_MONTH(AchievementLook.GOLD),
    LONGEST_ANAPANA_YEAR(AchievementLook.GOLD),
    LONGEST_ANAPANA_EVER(AchievementLook.GOLD),
    LONGEST_VIPASSANA_MONTH(AchievementLook.GOLD),
    LONGEST_VIPASSANA_YEAR(AchievementLook.GOLD),
    LONGEST_VIPASSANA_EVER(AchievementLook.GOLD),
    LONGEST_METTA_MONTH(AchievementLook.GOLD),
    LONGEST_METTA_YEAR(AchievementLook.GOLD),
    LONGEST_METTA_EVER(AchievementLook.GOLD),
    SECOND_LONGEST_MONTH(AchievementLook.SILVER),
    THIRD_LONGEST_MONTH(AchievementLook.BRONZE),
    FIRST_SITTING(AchievementLook.FIRST),
    FIRST_HOUR(AchievementLook.FIRST),
    FIRST_TWO_HOURS(AchievementLook.FIRST),
    FIRST_NO_SKIPS(AchievementLook.FIRST),
    MORNING_AND_EVENING(AchievementLook.SHOWING_UP),
    TWICE_DAILY_WEEK(AchievementLook.SHOWING_UP),
    EVERY_DAY_WEEK(AchievementLook.SHOWING_UP),
    MOST_DAYS_MONTH(AchievementLook.SHOWING_UP),
    MOST_SITTINGS_MONTH(AchievementLook.SHOWING_UP),
    HOURS_10(AchievementLook.TOTAL),
    HOURS_50(AchievementLook.TOTAL),
    HOURS_100(AchievementLook.TOTAL),
    HOURS_500(AchievementLook.TOTAL),
    HOURS_1000(AchievementLook.TOTAL),
    SITTINGS_100(AchievementLook.TOTAL),
    SITTINGS_365(AchievementLook.TOTAL),
    SITTINGS_1000(AchievementLook.TOTAL),
    METTA_HOURS_10(AchievementLook.TOTAL),
    METTA_HOURS_100(AchievementLook.TOTAL),
    BACK_AFTER_BREAK(AchievementLook.COMEBACK),
    MONTHS_1(AchievementLook.ANNIVERSARY),
    MONTHS_3(AchievementLook.ANNIVERSARY),
    MONTHS_6(AchievementLook.ANNIVERSARY),
    YEARS(AchievementLook.ANNIVERSARY),
}

/** One badge a sitting earned. [years] is set only for [AchievementKind.YEARS]: 1, 2, 3 and so on. */
data class Achievement(
    val kind: AchievementKind,
    val years: Int = 0,
)

/** Each sitting's badges by sitting id, in [AchievementKind] order. Sittings with none are left out. */
fun achievementsBySitting(
    sittings: List<Sitting>,
    zone: TimeZone,
): Map<String, List<Achievement>> {
    val ordered = sittings.sortedWith(compareBy({ it.startedAt }, { it.id }))
    val result = mutableMapOf<String, List<Achievement>>()
    // Longest so far, keyed by month (YearMonth), year (Int) or ever (Unit). One map for the whole time, one per part.
    val longest = mutableMapOf<Any, Long>()
    val longestPart = Section.entries.associateWith { mutableMapOf<Any, Long>() }
    // Every time sat so far, per month (a month holds a few dozen at most).
    val timesInMonth = mutableMapOf<YearMonth, MutableList<Long>>()
    val partsOfDay = mutableMapOf<LocalDate, MutableSet<TimeOfDay>>()
    val twiceDailyDays = mutableMapOf<LocalDate, Int>()
    val daysInWeek = mutableMapOf<LocalDate, Int>()
    val daysInMonth = mutableMapOf<YearMonth, Int>()
    val sittingsInMonth = mutableMapOf<YearMonth, Int>()
    val weeksSat = mutableSetOf<LocalDate>()
    var bestDaysEarlierMonth: Int? = null
    var bestSittingsEarlierMonth: Int? = null
    var maxEver = 0L
    var noSkipsSeen = false
    var totalSeconds = 0L
    var mettaSeconds = 0L
    var first: LocalDate? = null
    var previous: LocalDate? = null

    ordered.forEachIndexed { index, sitting ->
        val earned = mutableListOf<AchievementKind>()
        val years = mutableListOf<Int>()
        val date = sitting.startedAt.toLocalDateTime(zone).date
        val month = date.yearMonth
        val week = weekStartOf(date)
        val time = sitting.timeSatSeconds
        val scopes = listOf<Any>(month, month.year, Unit)

        scopes.forEachIndexed { i, key -> if (longest.beats(key, time)) earned += LONGEST_TIME[i] }
        sitting.partSeconds?.let { parts ->
            Section.entries.forEach { section ->
                val seconds = parts[section] ?: 0L
                scopes.forEachIndexed { i, key ->
                    if (longestPart.getValue(section).beats(key, seconds) && seconds > 0) {
                        earned += LONGEST_PART.getValue(section)[i]
                    }
                }
            }
        }

        val times = timesInMonth.getOrPut(month) { mutableListOf() }
        if (time !in times) {
            when (times.count { it > time }) {
                1 -> earned += AchievementKind.SECOND_LONGEST_MONTH
                2 -> earned += AchievementKind.THIRD_LONGEST_MONTH
            }
        }
        times += time

        if (index == 0) earned += AchievementKind.FIRST_SITTING
        if (time >= HOUR && maxEver < HOUR) earned += AchievementKind.FIRST_HOUR
        if (time >= 2 * HOUR && maxEver < 2 * HOUR) earned += AchievementKind.FIRST_TWO_HOURS
        maxEver = maxOf(maxEver, time)
        if (!noSkipsSeen && sitting.hasNoSkips()) {
            noSkipsSeen = true
            earned += AchievementKind.FIRST_NO_SKIPS
        }

        val dayParts = partsOfDay.getOrPut(date) { mutableSetOf() }
        val newDay = dayParts.isEmpty()
        val hadBoth = dayParts.size == 2
        dayParts += timeOfDay(sitting.startedAt, zone)
        if (!hadBoth && dayParts.size == 2) {
            earned += AchievementKind.MORNING_AND_EVENING
            val count = twiceDailyDays.addOne(week)
            if (count == DAYS_IN_WEEK) earned += AchievementKind.TWICE_DAILY_WEEK
        }
        if (newDay && daysInWeek.addOne(week) == DAYS_IN_WEEK) earned += AchievementKind.EVERY_DAY_WEEK

        // Sittings come oldest first, so on reaching a new month the one before it is complete.
        previous?.let { prev ->
            val prevMonth = prev.yearMonth
            if (prevMonth != month) {
                bestDaysEarlierMonth = maxOf(bestDaysEarlierMonth ?: 0, daysInMonth.getValue(prevMonth))
                bestSittingsEarlierMonth = maxOf(bestSittingsEarlierMonth ?: 0, sittingsInMonth.getValue(prevMonth))
            }
        }
        val daysBefore = daysInMonth[month] ?: 0
        val daysAfter = if (newDay) daysBefore + 1 else daysBefore
        daysInMonth[month] = daysAfter
        bestDaysEarlierMonth?.let { best ->
            if (daysBefore <= best && daysAfter > best) earned += AchievementKind.MOST_DAYS_MONTH
        }
        val sittingsAfter = sittingsInMonth.addOne(month)
        bestSittingsEarlierMonth?.let { best ->
            if (sittingsAfter - 1 <= best && sittingsAfter > best) earned += AchievementKind.MOST_SITTINGS_MONTH
        }

        HOUR_MARKS.forEach { (hours, kind) -> if (crosses(totalSeconds, time, hours * HOUR)) earned += kind }
        totalSeconds += time
        SITTING_MARKS[index + 1]?.let { earned += it }
        val metta = sitting.partSeconds?.get(Section.METTA) ?: 0L
        if (metta > 0) {
            METTA_MARKS.forEach { (hours, kind) -> if (crosses(mettaSeconds, metta, hours * HOUR)) earned += kind }
        }
        mettaSeconds += metta

        if (index > 0 && week !in weeksSat &&
            week.minus(1, DateTimeUnit.WEEK) !in weeksSat
        ) {
            earned += AchievementKind.BACK_AFTER_BREAK
        }
        weeksSat += week

        val start = first
        val prev = previous
        if (start != null && prev != null) {
            MONTH_MARKS.forEach { (months, kind) ->
                val mark = start.plus(months, DateTimeUnit.MONTH)
                if (prev < mark && date >= mark) earned += kind
            }
            var year = 1
            while (start.plus(year, DateTimeUnit.YEAR) <= date) {
                if (prev < start.plus(year, DateTimeUnit.YEAR)) years += year
                year++
            }
        }
        if (first == null) first = date
        previous = date

        val all = earned.map { Achievement(it) } + years.map { Achievement(AchievementKind.YEARS, years = it) }
        if (all.isNotEmpty()) result[sitting.id] = all.sortedBy { it.kind.ordinal }
    }
    return result
}

/** Whether [value] beats an existing best for [key] (ties do not), then records it. */
private fun MutableMap<Any, Long>.beats(
    key: Any,
    value: Long,
): Boolean {
    val best = this[key]
    this[key] = maxOf(best ?: value, value)
    return best != null && value > best
}

/** Adds one to [key]'s count and returns the new count. */
private fun <K> MutableMap<K, Int>.addOne(key: K): Int = ((this[key] ?: 0) + 1).also { this[key] = it }

private fun crosses(
    before: Long,
    added: Long,
    mark: Long,
): Boolean = before < mark && before + added >= mark

/**
 * A timed sitting that ran every part to the end. Sittings saved before [Sitting.noSkips] existed are
 * checked against the plan of that time: Anapana 10, Vipassana 45, Metta 10, or Vipassana 55, Metta 10.
 */
private fun Sitting.hasNoSkips(): Boolean {
    noSkips?.let { return it }
    val parts = partSeconds ?: return false
    val anapana = startWithAnapana ?: return false
    val old = if (anapana) OLD_PLAN_WITH_ANAPANA else OLD_PLAN_WITHOUT_ANAPANA
    return source == SittingSource.PLAYER && old.all { (section, seconds) -> parts[section] == seconds }
}

private val OLD_PLAN_WITH_ANAPANA = mapOf(Section.ANAPANA to 600L, Section.VIPASSANA to 2700L, Section.METTA to 600L)
private val OLD_PLAN_WITHOUT_ANAPANA = mapOf(Section.VIPASSANA to 3300L, Section.METTA to 600L)

private const val HOUR = 3600L
private const val DAYS_IN_WEEK = 7

private val LONGEST_TIME =
    listOf(AchievementKind.LONGEST_MONTH, AchievementKind.LONGEST_YEAR, AchievementKind.LONGEST_EVER)

private val LONGEST_PART =
    mapOf(
        Section.ANAPANA to
            listOf(
                AchievementKind.LONGEST_ANAPANA_MONTH,
                AchievementKind.LONGEST_ANAPANA_YEAR,
                AchievementKind.LONGEST_ANAPANA_EVER,
            ),
        Section.VIPASSANA to
            listOf(
                AchievementKind.LONGEST_VIPASSANA_MONTH,
                AchievementKind.LONGEST_VIPASSANA_YEAR,
                AchievementKind.LONGEST_VIPASSANA_EVER,
            ),
        Section.METTA to
            listOf(
                AchievementKind.LONGEST_METTA_MONTH,
                AchievementKind.LONGEST_METTA_YEAR,
                AchievementKind.LONGEST_METTA_EVER,
            ),
    )

private val HOUR_MARKS =
    listOf(
        10L to AchievementKind.HOURS_10,
        50L to AchievementKind.HOURS_50,
        100L to AchievementKind.HOURS_100,
        500L to AchievementKind.HOURS_500,
        1000L to AchievementKind.HOURS_1000,
    )

private val METTA_MARKS = listOf(10L to AchievementKind.METTA_HOURS_10, 100L to AchievementKind.METTA_HOURS_100)

private val SITTING_MARKS =
    mapOf(
        100 to AchievementKind.SITTINGS_100,
        365 to AchievementKind.SITTINGS_365,
        1000 to AchievementKind.SITTINGS_1000,
    )

private val MONTH_MARKS =
    listOf(1L to AchievementKind.MONTHS_1, 3L to AchievementKind.MONTHS_3, 6L to AchievementKind.MONTHS_6)
