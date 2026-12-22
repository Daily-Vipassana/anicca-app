package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

class ProgressTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    /** Tuesday 22 Dec 2026. Its week runs Monday 21 to Sunday 27 Dec. */
    private val today = LocalDate.of(2026, 12, 22)
    private val thisWeek = LocalDate.of(2026, 12, 21)

    private fun at(
        year: Int,
        month: Int,
        day: Int,
        hour: Int = 6,
        minute: Int = 0,
        second: Int = 0,
    ): Instant = LocalDateTime.of(year, month, day, hour, minute, second).atZone(zone).toInstant()

    private var nextId = 0

    private fun session(
        startedAt: Instant,
        seconds: Long,
        parts: Map<Section, Long>? = null,
        source: SittingSource = SittingSource.PLAYER,
    ) = Sitting(
        id = "s${nextId++}",
        startedAt = startedAt,
        timeSatSeconds = seconds,
        source = source,
        partSeconds = parts,
    )

    private fun minutes(n: Long) = n * 60

    private fun date(
        year: Int,
        month: Int,
        day: Int,
    ) = LocalDate.of(year, month, day)

    // Periods

    @Test
    fun `a week starts on Monday, so Sunday belongs to the week before`() {
        val sunday = date(2026, 12, 27)

        val start = Period.WEEK.startOf(sunday)

        assertThat(start).isEqualTo(thisWeek)
    }

    @Test
    fun `a month starts on the 1st and a year on 1 January`() {
        assertThat(Period.MONTH.startOf(today)).isEqualTo(date(2026, 12, 1))
        assertThat(Period.YEAR.startOf(today)).isEqualTo(date(2026, 1, 1))
    }

    @Test
    fun `shifting a week back crosses into the month before`() {
        val start = Period.WEEK.shift(thisWeek, -3)

        assertThat(start).isEqualTo(date(2026, 11, 30))
    }

    @Test
    fun `shifting forward moves to the next month and the next year`() {
        assertThat(Period.WEEK.shift(thisWeek, 1)).isEqualTo(date(2026, 12, 28))
        assertThat(Period.MONTH.shift(date(2026, 12, 1), 1)).isEqualTo(date(2027, 1, 1))
        assertThat(Period.YEAR.shift(date(2026, 1, 1), -1)).isEqualTo(date(2025, 1, 1))
    }

    @Test
    fun `a week ends on Sunday, also in the next year`() {
        val end = Period.WEEK.endOf(date(2026, 12, 28))

        assertThat(end).isEqualTo(date(2027, 1, 3))
    }

    @Test
    fun `February 2027 ends on the 28th and a year ends on 31 December`() {
        assertThat(Period.MONTH.endOf(date(2027, 2, 1))).isEqualTo(date(2027, 2, 28))
        assertThat(Period.YEAR.endOf(date(2026, 1, 1))).isEqualTo(date(2026, 12, 31))
    }

    // Totals

    @Test
    fun `no sessions gives zero totals and a zero average`() {
        val totals = totals(emptyList(), zone)

        assertThat(totals).isEqualTo(Totals(seconds = 0, sessions = 0, days = 0))
        assertThat(totals.averageSeconds).isEqualTo(0)
    }

    @Test
    fun `totals add up time and sessions and count each day once`() {
        val sessions =
            listOf(
                session(at(2026, 12, 21, 6), minutes(60)),
                session(at(2026, 12, 21, 19), minutes(30)),
                session(at(2026, 12, 22, 6), minutes(50), source = SittingSource.MANUAL),
            )

        val totals = totals(sessions, zone)

        assertThat(totals).isEqualTo(Totals(seconds = minutes(140), sessions = 3, days = 2))
    }

    @Test
    fun `the average session length is rounded down to the second`() {
        val sessions = listOf(session(at(2026, 12, 21), 100), session(at(2026, 12, 22), 101))

        val average = totals(sessions, zone).averageSeconds

        assertThat(average).isEqualTo(100)
    }

    @Test
    fun `a session at 3 AM local time counts on the local day, not the UTC day`() {
        // 3:00 AM on 22 Dec in India is still 21 Dec in UTC.
        val early = session(at(2026, 12, 22, 3), minutes(40))

        val onTheDay = listOf(early).between(today, today, zone)

        assertThat(onTheDay).containsExactly(early)
    }

    @Test
    fun `between includes both its first and last day`() {
        val first = session(at(2026, 12, 21, 0, 0, 0), minutes(10))
        val last = session(at(2026, 12, 27, 23, 59, 59), minutes(10))
        val nextMonday = session(at(2026, 12, 28, 0, 0, 0), minutes(10))
        val sundayBefore = session(at(2026, 12, 20, 23, 59, 59), minutes(10))

        val inWeek =
            listOf(sundayBefore, first, last, nextMonday).between(thisWeek, Period.WEEK.endOf(thisWeek), zone)

        assertThat(inWeek).containsExactly(first, last).inOrder()
    }

    // Percent change

    @Test
    fun `percent change is the rise in whole percent`() {
        val change = percentChange(before = minutes(101), now = minutes(160))

        assertThat(change).isEqualTo(58)
    }

    @Test
    fun `percent change is negative for a drop`() {
        assertThat(percentChange(before = 6, now = 4)).isEqualTo(-33)
        assertThat(percentChange(before = 10, now = 0)).isEqualTo(-100)
    }

    @Test
    fun `percent change rounds to the nearest whole percent`() {
        assertThat(percentChange(before = 3, now = 5)).isEqualTo(67)
        assertThat(percentChange(before = 3, now = 4)).isEqualTo(33)
    }

    @Test
    fun `no percent change when the period before had nothing`() {
        assertThat(percentChange(before = 0, now = minutes(30))).isNull()
        assertThat(percentChange(before = 0, now = 0)).isNull()
    }

    @Test
    fun `no percent change when the number is the same or the change rounds to zero`() {
        assertThat(percentChange(before = 3, now = 3)).isNull()
        assertThat(percentChange(before = 1000, now = 1004)).isNull()
        assertThat(percentChange(before = 1000, now = 996)).isNull()
    }

    // Time each day

    @Test
    fun `time each day has one entry per day, with nothing for days after today`() {
        val sessions =
            listOf(
                session(at(2026, 12, 21, 6), minutes(50)),
                session(at(2026, 12, 21, 19), minutes(60)),
                session(at(2026, 12, 22, 6), minutes(50)),
            )

        val days = secondsPerDay(sessions, thisWeek, Period.WEEK.endOf(thisWeek), today, zone)

        assertThat(days).containsExactly(minutes(110), minutes(50), null, null, null, null, null).inOrder()
    }

    @Test
    fun `a past day with no session is zero, not missing`() {
        val days = secondsPerDay(emptyList(), date(2026, 12, 14), date(2026, 12, 20), today, zone)

        assertThat(days).containsExactly(0L, 0L, 0L, 0L, 0L, 0L, 0L)
    }

    @Test
    fun `time each day in February 2027 has 28 days`() {
        val days = secondsPerDay(emptyList(), date(2027, 2, 1), Period.MONTH.endOf(date(2027, 2, 1)), today, zone)

        assertThat(days).hasSize(28)
    }

    // Morning and evening

    @Test
    fun `morning is before noon and evening is from noon`() {
        val sessions =
            listOf(
                session(at(2026, 12, 21, 11, 59, 59), minutes(30)),
                session(at(2026, 12, 22, 12, 0, 0), minutes(30)),
            )

        val days = morningEvening(sessions, thisWeek, Period.WEEK.endOf(thisWeek), today, zone)

        assertThat(days).containsExactly(setOf(TimeOfDay.MORNING), setOf(TimeOfDay.EVENING)).inOrder()
    }

    @Test
    fun `morning and evening stops at today`() {
        val days = morningEvening(emptyList(), thisWeek, Period.WEEK.endOf(thisWeek), today, zone)

        assertThat(days).hasSize(2)
    }

    @Test
    fun `a day with both a morning and an evening session shows both`() {
        val sessions =
            listOf(
                session(at(2026, 12, 14, 6), minutes(30)),
                session(at(2026, 12, 14, 19), minutes(30)),
            )

        val days = morningEvening(sessions, date(2026, 12, 14), date(2026, 12, 20), today, zone)

        assertThat(days.first()).containsExactly(TimeOfDay.MORNING, TimeOfDay.EVENING)
        assertThat(days.drop(1).toSet()).containsExactly(emptySet<TimeOfDay>())
    }

    // Hours per week, month and year

    @Test
    fun `hours per week lists the weeks oldest first, ending with this week`() {
        val sessions =
            listOf(
                session(at(2026, 12, 20, 23, 59, 59), minutes(45)),
                session(at(2026, 12, 21, 0, 0, 0), minutes(30)),
                session(at(2026, 12, 7), minutes(20)),
            )

        val weeks = secondsPerPeriod(sessions, Period.WEEK, thisWeek, 3, zone)

        assertThat(weeks).containsExactly(minutes(20), minutes(45), minutes(30)).inOrder()
    }

    @Test
    fun `hours per month and per year group sessions by their month and year`() {
        val sessions =
            listOf(
                session(at(2025, 12, 31, 23), minutes(60)),
                session(at(2026, 1, 1, 0), minutes(30)),
                session(at(2026, 12, 22), minutes(10)),
            )

        val months = secondsPerPeriod(sessions, Period.MONTH, date(2026, 1, 1), 2, zone)
        val years = secondsPerPeriod(sessions, Period.YEAR, date(2026, 1, 1), 2, zone)

        assertThat(months).containsExactly(minutes(60), minutes(30)).inOrder()
        assertThat(years).containsExactly(minutes(60), minutes(40)).inOrder()
    }

    @Test
    fun `a chart shows only when at least two bars have time`() {
        assertThat(showsChart(emptyList())).isFalse()
        assertThat(showsChart(listOf(0, 0, 300))).isFalse()
        assertThat(showsChart(listOf(60, 0, 300))).isTrue()
    }

    @Test
    fun `someone who started 3 weeks ago at 5h a week sees a weekly average of 5h`() {
        val sessions =
            listOf(
                session(at(2026, 11, 30), minutes(300)),
                session(at(2026, 12, 7), minutes(300)),
                session(at(2026, 12, 14), minutes(300)),
                session(at(2026, 12, 21), minutes(60)),
            )

        val average = averageBeforeLast(sessions, Period.WEEK, thisWeek, 12, zone)

        assertThat(average).isEqualTo(minutes(300))
    }

    @Test
    fun `empty weeks after the first session count as zero in the weekly average`() {
        val sessions =
            listOf(
                session(at(2026, 8, 3), minutes(600)),
                session(at(2026, 12, 14), minutes(660)),
                session(at(2026, 12, 21), minutes(60)),
            )

        val average = averageBeforeLast(sessions, Period.WEEK, thisWeek, 12, zone)

        assertThat(average).isEqualTo(minutes(60))
    }

    @Test
    fun `the monthly average starts at the month of the first session`() {
        val sessions =
            listOf(
                session(at(2026, 10, 15), minutes(120)),
                session(at(2026, 12, 1), minutes(600)),
            )

        val average = averageBeforeLast(sessions, Period.MONTH, date(2026, 12, 1), 12, zone)

        assertThat(average).isEqualTo(minutes(60))
    }

    @Test
    fun `the average is zero with no sessions or with sessions only in this period`() {
        val thisWeekOnly = listOf(session(at(2026, 12, 22), minutes(40)))

        assertThat(averageBeforeLast(emptyList(), Period.WEEK, thisWeek, 12, zone)).isEqualTo(0)
        assertThat(averageBeforeLast(thisWeekOnly, Period.WEEK, thisWeek, 12, zone)).isEqualTo(0)
    }

    // Average time per day

    @Test
    fun `someone who started 3 weeks ago gets a daily average over those 3 weeks only`() {
        val sessions =
            listOf(
                session(at(2026, 11, 30), minutes(300)),
                session(at(2026, 12, 7), minutes(300)),
                session(at(2026, 12, 14), minutes(300)),
                session(at(2026, 12, 21), minutes(60)),
            )

        val average = dailyAverageSeconds(sessions, thisWeek, zone)

        assertThat(average).isEqualTo(minutes(900) / 21)
    }

    @Test
    fun `the daily average starts on the day of the first session, not on its Monday`() {
        val wednesday = session(at(2026, 12, 16), minutes(70))

        val average = dailyAverageSeconds(listOf(wednesday), thisWeek, zone)

        assertThat(average).isEqualTo(minutes(14))
    }

    @Test
    fun `the daily average spreads the 12 weeks before this week over 84 days`() {
        val sessions =
            listOf(
                session(at(2026, 9, 28), minutes(42)),
                session(at(2026, 12, 20, 23), minutes(42)),
            )

        val average = dailyAverageSeconds(sessions, thisWeek, zone)

        assertThat(average).isEqualTo(minutes(84) / 84)
    }

    @Test
    fun `the daily average leaves out this week and weeks older than 12`() {
        val sessions =
            listOf(
                session(at(2026, 9, 27, 23), minutes(600)),
                session(at(2026, 12, 21), minutes(600)),
                session(at(2026, 12, 1), minutes(84)),
            )

        val average = dailyAverageSeconds(sessions, thisWeek, zone)

        assertThat(average).isEqualTo(60)
    }

    @Test
    fun `there is no daily average in the first week`() {
        val sessions = listOf(session(at(2026, 12, 22), minutes(40)))

        val average = dailyAverageSeconds(sessions, thisWeek, zone)

        assertThat(average).isNull()
    }

    // All time charts

    @Test
    fun `the months run from the first session's month to this month, across years`() {
        val sessions = listOf(session(at(2026, 2, 10), minutes(30)), session(at(2025, 11, 30), minutes(30)))

        val months = monthsSinceFirst(sessions, date(2026, 2, 1), zone)

        assertThat(months)
            .containsExactly(
                YearMonth.of(2025, 11),
                YearMonth.of(2025, 12),
                YearMonth.of(2026, 1),
                YearMonth.of(2026, 2),
            ).inOrder()
    }

    @Test
    fun `no sessions means no months and one session this month means one`() {
        assertThat(monthsSinceFirst(emptyList(), today, zone)).isEmpty()
        assertThat(monthsSinceFirst(listOf(session(at(2026, 12, 22), 60)), today, zone))
            .containsExactly(YearMonth.of(2026, 12))
    }

    @Test
    fun `hours per month is zero for a month with no sessions`() {
        val sessions = listOf(session(at(2026, 10, 5), minutes(30)), session(at(2026, 12, 1), minutes(20)))

        val seconds = secondsPerPeriod(sessions, Period.MONTH, date(2026, 12, 1), 3, zone)

        assertThat(seconds).containsExactly(minutes(30), 0L, minutes(20)).inOrder()
    }

    @Test
    fun `the average session length is worked out for each month, zero when empty`() {
        val sessions =
            listOf(
                session(at(2026, 10, 5), minutes(30)),
                session(at(2026, 10, 6), minutes(60)),
                session(at(2026, 12, 1), minutes(20)),
            )
        val months = listOf(YearMonth.of(2026, 10), YearMonth.of(2026, 11), YearMonth.of(2026, 12))

        val lengths = averageLengthPerMonth(sessions, months, zone)

        assertThat(lengths).containsExactly(minutes(45), null, minutes(20)).inOrder()
    }

    // Time per practice

    @Test
    fun `time per practice adds up the parts in order`() {
        val sessions =
            listOf(
                session(
                    at(2026, 12, 21),
                    minutes(65),
                    mapOf(
                        Section.METTA to minutes(10),
                        Section.ANAPANA to minutes(10),
                    ),
                ),
                session(at(2026, 12, 22), minutes(55), mapOf(Section.VIPASSANA to minutes(45), Section.METTA to 0L)),
            )

        val parts = partTotals(sessions)

        assertThat(parts)
            .containsExactly(Section.ANAPANA, minutes(10), Section.VIPASSANA, minutes(45), Section.METTA, minutes(10))
            .inOrder()
    }

    @Test
    fun `a session added by hand counts in the totals but not in time per practice`() {
        val timed = session(at(2026, 12, 21), minutes(65), mapOf(Section.VIPASSANA to minutes(55)))
        val byHand = session(at(2026, 12, 22), minutes(30), source = SittingSource.MANUAL)

        val parts = partTotals(listOf(timed, byHand))
        val total = totals(listOf(timed, byHand), zone).seconds

        assertThat(parts).containsExactly(Section.VIPASSANA, minutes(55))
        assertThat(total).isEqualTo(minutes(95))
    }

    @Test
    fun `parts with no time are left out and nothing saved means no parts`() {
        val zeroParts = session(at(2026, 12, 21), minutes(5), mapOf(Section.ANAPANA to 0L, Section.VIPASSANA to 0L))

        assertThat(partTotals(listOf(zeroParts))).isEmpty()
        assertThat(partTotals(listOf(session(at(2026, 12, 21), minutes(30))))).isEmpty()
    }

    @Test
    fun `a part under a minute is left out of time per practice`() {
        val cutShort =
            session(
                at(2026, 12, 21),
                minutes(11),
                mapOf(Section.ANAPANA to 59L, Section.VIPASSANA to minutes(10), Section.METTA to 60L),
            )

        val parts = partTotals(listOf(cutShort))

        assertThat(parts).containsExactly(Section.VIPASSANA, minutes(10), Section.METTA, 60L).inOrder()
    }

    // Session length

    @Test
    fun `each length starts at its lower edge`() {
        val seconds = listOf(0L, 1799, 1800, 2699, 2700, 3599, 3600, 7199, 7200, 86400)
        val sessions = seconds.map { session(at(2026, 12, 21), it) }

        val buckets = lengthBuckets(sessions)

        assertThat(buckets)
            .containsExactly(
                LengthBucket.UNDER_30M to 2,
                LengthBucket.FROM_30M_TO_45M to 2,
                LengthBucket.FROM_45M_TO_1H to 2,
                LengthBucket.FROM_1H_TO_2H to 2,
                LengthBucket.FROM_2H to 2,
            ).inOrder()
    }

    @Test
    fun `lengths with no sessions are left out`() {
        val sessions = listOf(session(at(2026, 12, 21), minutes(65)), session(at(2026, 12, 22), minutes(20)))

        val buckets = lengthBuckets(sessions)

        assertThat(buckets).containsExactly(LengthBucket.UNDER_30M to 1, LengthBucket.FROM_1H_TO_2H to 1).inOrder()
        assertThat(lengthBuckets(emptyList())).isEmpty()
    }

    // Total time over the year

    @Test
    fun `the running total grows month by month and stops at the last month`() {
        val sessions =
            listOf(
                session(at(2025, 12, 31, 23), minutes(600)),
                session(at(2026, 1, 1, 0), minutes(60)),
                session(at(2026, 3, 15), minutes(30)),
                session(at(2026, 5, 2), minutes(600)),
            )

        val total = runningTotalByMonth(sessions, 2026, 4, zone)

        assertThat(total).containsExactly(minutes(60), minutes(60), minutes(90), minutes(90)).inOrder()
    }

    @Test
    fun `last year's running total covers all 12 months`() {
        val total = runningTotalByMonth(listOf(session(at(2025, 12, 31, 23), minutes(60))), 2025, 12, zone)

        assertThat(total).hasSize(12)
        assertThat(total.last()).isEqualTo(minutes(60))
        assertThat(total.dropLast(1).toSet()).containsExactly(0L)
    }

    // First session

    @Test
    fun `the first session date is the earliest local day`() {
        val sessions = listOf(session(at(2026, 12, 22), 60), session(at(2026, 11, 1, 3), 60))

        assertThat(firstSessionDate(sessions, zone)).isEqualTo(date(2026, 11, 1))
        assertThat(firstSessionDate(emptyList(), zone)).isNull()
    }

    // Names of periods

    @Test
    fun `a week inside one month names the month once`() {
        val label = periodLabel(Period.WEEK, thisWeek, today, Locale.ENGLISH)

        assertThat(label).isEqualTo("Dec 21 - 27")
    }

    @Test
    fun `a week across two months or two years names both months`() {
        assertThat(periodLabel(Period.WEEK, date(2026, 11, 30), today, Locale.ENGLISH)).isEqualTo("Nov 30 - Dec 6")
        assertThat(periodLabel(Period.WEEK, date(2026, 12, 28), today, Locale.ENGLISH)).isEqualTo("Dec 28 - Jan 3")
    }

    @Test
    fun `a month in this year has no year and an earlier one does`() {
        assertThat(periodLabel(Period.MONTH, date(2026, 12, 1), today, Locale.ENGLISH)).isEqualTo("December")
        assertThat(periodLabel(Period.MONTH, date(2026, 1, 1), today, Locale.ENGLISH)).isEqualTo("January")
        assertThat(periodLabel(Period.MONTH, date(2025, 12, 1), today, Locale.ENGLISH)).isEqualTo("December 2025")
    }

    @Test
    fun `a year is named by its number`() {
        val label = periodLabel(Period.YEAR, date(2026, 1, 1), today, Locale.ENGLISH)

        assertThat(label).isEqualTo("2026")
    }
}
