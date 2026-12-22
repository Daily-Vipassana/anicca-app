package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

class StreakTest {
    private val zone: ZoneId = ZoneId.of("Asia/Kolkata")

    /** Friday 18 December 2026, 9:00 AM in Kolkata. */
    private val friday: Instant = at("2026-12-18T09:00")

    private fun at(local: String): Instant = LocalDateTime.parse(local).atZone(zone).toInstant()

    private fun sat(
        local: String,
        minutes: Long = 60,
        id: String = local,
    ) = Sitting(
        id = id,
        startedAt = at(local),
        timeSatSeconds = minutes * 60,
        source = SittingSource.PLAYER,
    )

    // --- Week start ---

    @Test
    fun `a week starts on Monday`() {
        val start = weekStartOf(LocalDate.parse("2026-12-18"))

        assertThat(start).isEqualTo(LocalDate.parse("2026-12-14"))
        assertThat(start.dayOfWeek).isEqualTo(DayOfWeek.MONDAY)
    }

    @Test
    fun `a Monday is the start of its own week`() {
        assertThat(weekStartOf(LocalDate.parse("2026-12-14"))).isEqualTo(LocalDate.parse("2026-12-14"))
    }

    @Test
    fun `a Sunday belongs to the week that began six days before`() {
        assertThat(weekStartOf(LocalDate.parse("2026-12-20"))).isEqualTo(LocalDate.parse("2026-12-14"))
    }

    // --- Weekly streak ---

    @Test
    fun `no sittings means no streak`() {
        assertThat(weeklyStreak(emptyList(), friday, zone)).isEqualTo(0)
    }

    @Test
    fun `one sitting this week is a one week streak`() {
        val sittings = listOf(sat("2026-12-15T06:00"))

        assertThat(weeklyStreak(sittings, friday, zone)).isEqualTo(1)
    }

    @Test
    fun `an empty current week does not break the streak yet`() {
        val sittings = listOf(sat("2026-12-08T06:00"), sat("2026-12-01T06:00"))

        assertThat(weeklyStreak(sittings, friday, zone)).isEqualTo(2)
    }

    @Test
    fun `a whole empty week breaks the streak`() {
        val sittings = listOf(sat("2026-12-01T06:00"))

        assertThat(weeklyStreak(sittings, friday, zone)).isEqualTo(0)
    }

    @Test
    fun `six weeks in a row with a sitting is a six week streak`() {
        val sittings = (0L..5L).map { sat(LocalDateTime.parse("2026-12-14T06:00").minusWeeks(it).toString()) }

        assertThat(weeklyStreak(sittings, friday, zone)).isEqualTo(6)
    }

    @Test
    fun `an empty week in the middle stops counting there`() {
        val sittings =
            listOf(
                sat("2026-12-16T06:00"),
                sat("2026-12-09T06:00"),
                // the week of 30 November is empty
                sat("2026-11-25T06:00"),
                sat("2026-11-18T06:00"),
            )

        assertThat(weeklyStreak(sittings, friday, zone)).isEqualTo(2)
    }

    @Test
    fun `many sittings in one week count as one week`() {
        val sittings = listOf(sat("2026-12-14T06:00"), sat("2026-12-15T06:00"), sat("2026-12-15T19:00"))

        assertThat(weeklyStreak(sittings, friday, zone)).isEqualTo(1)
    }

    @Test
    fun `a sitting on Sunday just before midnight counts for the week that is ending`() {
        val sittings = listOf(sat("2026-12-13T23:59"))

        val streak = weeklyStreak(sittings, at("2026-12-14T00:00"), zone)

        assertThat(streak).isEqualTo(1)
        assertThat(daysThisWeek(sittings, at("2026-12-14T00:00"), zone).count { it.sat }).isEqualTo(0)
    }

    @Test
    fun `a sitting at Monday midnight counts for the new week`() {
        val sittings = listOf(sat("2026-12-14T00:00"))

        assertThat(daysThisWeek(sittings, friday, zone).count { it.sat }).isEqualTo(1)
        assertThat(weeklyStreak(sittings, friday, zone)).isEqualTo(1)
    }

    @Test
    fun `weeks follow local time, not UTC`() {
        // Monday 01:30 in Kolkata is still Sunday evening in UTC.
        val sittings = listOf(sat("2026-12-14T01:30"))

        assertThat(daysThisWeek(sittings, friday, zone).count { it.sat }).isEqualTo(1)
        assertThat(daysThisWeek(sittings, friday, ZoneId.of("UTC")).count { it.sat }).isEqualTo(0)
    }

    @Test
    fun `on Monday morning with nothing yet last week's streak still shows`() {
        val sittings = listOf(sat("2026-12-12T19:00"), sat("2026-12-05T19:00"))

        assertThat(weeklyStreak(sittings, at("2026-12-14T00:01"), zone)).isEqualTo(2)
    }

    @Test
    fun `sittings in a later week than now are ignored`() {
        val sittings = listOf(sat("2026-12-22T06:00"))

        assertThat(weeklyStreak(sittings, friday, zone)).isEqualTo(0)
    }

    // --- This week ---

    @Test
    fun `this week has seven days from Monday to Sunday`() {
        val days = daysThisWeek(emptyList(), friday, zone)

        assertThat(days.map { it.date.dayOfWeek })
            .containsExactlyElementsIn(DayOfWeek.entries)
            .inOrder()
        assertThat(days.first().date).isEqualTo(LocalDate.parse("2026-12-14"))
    }

    @Test
    fun `days before today are past, today is today, and later days are future`() {
        val days = daysThisWeek(emptyList(), friday, zone)

        assertThat(days.map { it.kind })
            .containsExactly(
                DayKind.PAST,
                DayKind.PAST,
                DayKind.PAST,
                DayKind.PAST,
                DayKind.TODAY,
                DayKind.FUTURE,
                DayKind.FUTURE,
            ).inOrder()
    }

    @Test
    fun `on Sunday every other day of the week is past`() {
        val days = daysThisWeek(emptyList(), at("2026-12-20T21:00"), zone)

        assertThat(days.count { it.kind == DayKind.PAST }).isEqualTo(6)
        assertThat(days.last().kind).isEqualTo(DayKind.TODAY)
    }

    @Test
    fun `sittings on the same day are counted together`() {
        val sittings = listOf(sat("2026-12-15T06:00", minutes = 60), sat("2026-12-15T19:00", minutes = 30))

        val tuesday = daysThisWeek(sittings, friday, zone)[1]

        assertThat(tuesday.sittings).isEqualTo(2)
        assertThat(tuesday.sat).isTrue()
    }

    @Test
    fun `a day with no sitting is not sat`() {
        val monday = daysThisWeek(emptyList(), friday, zone)[0]

        assertThat(monday.sat).isFalse()
    }

    @Test
    fun `days sat counts days, not sittings`() {
        val sittings =
            listOf(
                sat("2026-12-14T06:00"),
                sat("2026-12-14T19:00"),
                sat("2026-12-16T06:00"),
                sat("2026-12-18T06:00"),
            )

        assertThat(daysThisWeek(sittings, friday, zone).count { it.sat }).isEqualTo(3)
    }

    @Test
    fun `sittings from last week are not part of this week`() {
        val sittings = listOf(sat("2026-12-11T06:00"))

        assertThat(daysThisWeek(sittings, friday, zone).none { it.sat }).isTrue()
    }

    // --- 12-week calendar ---

    @Test
    fun `the calendar has twelve weeks, newest first`() {
        val weeks = streakCalendar(emptyList(), friday, zone)

        assertThat(weeks).hasSize(12)
        assertThat(weeks.first().start).isEqualTo(LocalDate.parse("2026-12-14"))
        assertThat(weeks.last().start).isEqualTo(LocalDate.parse("2026-09-28"))
        assertThat(weeks.all { it.days.size == 7 }).isTrue()
    }

    @Test
    fun `the calendar puts each sitting on its local day`() {
        val sittings = listOf(sat("2026-12-10T19:00", minutes = 45))

        val thursday = streakCalendar(sittings, friday, zone)[1].days[3]

        assertThat(thursday.date).isEqualTo(LocalDate.parse("2026-12-10"))
        assertThat(thursday.sittings).isEqualTo(1)
        assertThat(thursday.kind).isEqualTo(DayKind.PAST)
    }

    @Test
    fun `later days of the current week are future in the calendar`() {
        val current = streakCalendar(emptyList(), friday, zone)[0]

        assertThat(current.days[4].kind).isEqualTo(DayKind.TODAY)
        assertThat(current.days[5].kind).isEqualTo(DayKind.FUTURE)
        assertThat(current.days[6].kind).isEqualTo(DayKind.FUTURE)
    }

    @Test
    fun `the calendar reaches back to the week of the first sitting`() {
        // Sunday 27 September is in the week of Monday 21 September, 12 weeks before this one.
        val sittings = listOf(sat("2026-09-27T06:00"), sat("2026-12-15T06:00"))

        val weeks = streakCalendar(sittings, friday, zone)

        assertThat(weeks).hasSize(13)
        assertThat(weeks.last().start).isEqualTo(LocalDate.parse("2026-09-21"))
        assertThat(weeks.last().days[6].sat).isTrue()
    }

    @Test
    fun `with less history the calendar still shows twelve weeks`() {
        assertThat(streakCalendar(listOf(sat("2026-12-15T06:00")), friday, zone)).hasSize(12)
    }

    @Test
    fun `a week holding a 1st splits into the new month on top and the old month under it`() {
        // The week of Monday 30 November holds Tuesday 1 December.
        val rows = calendarRows(streakCalendar(emptyList(), friday, zone, weeks = 3))

        val (december, november) = rows[2] to rows[3]
        assertThat(december.month).isEqualTo(YearMonth.of(2026, 12))
        assertThat(december.days.map { it?.date?.dayOfMonth }).containsExactly(null, 1, 2, 3, 4, 5, 6).inOrder()
        assertThat(december.namesMonth).isTrue()
        assertThat(november.month).isEqualTo(YearMonth.of(2026, 11))
        assertThat(november.days.map { it?.date?.dayOfMonth })
            .containsExactly(30, null, null, null, null, null, null)
            .inOrder()
    }

    @Test
    fun `a week without a 1st stays one row and names no month`() {
        val rows = calendarRows(streakCalendar(emptyList(), friday, zone, weeks = 2))

        assertThat(rows).hasSize(2)
        assertThat(rows[0].namesMonth).isFalse()
        assertThat(rows[0].days.none { it == null }).isTrue()
    }

    @Test
    fun `a month starting on a Monday does not split its week`() {
        // Monday 1 June 2026.
        val june = streakCalendar(emptyList(), at("2026-06-03T09:00"), zone, weeks = 1)

        val rows = calendarRows(june)

        assertThat(rows).hasSize(1)
        assertThat(rows[0].namesMonth).isTrue()
    }

    @Test
    fun `the oldest row names its month even without a 1st`() {
        // Over 2 weeks the oldest starts on Monday 7 December and holds no 1st.
        val rows = calendarRows(streakCalendar(emptyList(), friday, zone, weeks = 2))

        assertThat(rows.last().namesMonth).isTrue()
        assertThat(rows.last().month).isEqualTo(YearMonth.of(2026, 12))
    }

    // --- Morning and evening ---

    /** Last week's Thursday, 10 December, with sittings starting at [times]. */
    private fun thursdayWith(vararg times: String) =
        streakCalendar(times.map { sat("2026-12-10T$it") }, friday, zone)[1].days[3].times

    @Test
    fun `a sitting before noon makes the day a morning`() {
        assertThat(thursdayWith("11:59")).containsExactly(TimeOfDay.MORNING)
    }

    @Test
    fun `a sitting at noon makes the day an evening`() {
        assertThat(thursdayWith("12:00")).containsExactly(TimeOfDay.EVENING)
    }

    @Test
    fun `sittings before and after noon make the day both`() {
        assertThat(thursdayWith("06:00", "06:30", "19:00")).containsExactly(TimeOfDay.MORNING, TimeOfDay.EVENING)
    }

    @Test
    fun `a day with no sitting is neither morning nor evening`() {
        assertThat(thursdayWith()).isEmpty()
    }

    // --- Streak banner ---

    /** One sitting at 06:00 on the Monday of each of [weeks] weeks in a row, ending the week of 2026-12-14. */
    private fun weeksInARow(weeks: Int): List<Sitting> =
        (0 until weeks).map { back -> sat("${LocalDate.parse("2026-12-14").minusWeeks(back.toLong())}T06:00") }

    private fun bannerWeeks(
        sittings: List<Sitting>,
        id: String,
    ): Int? = streakBannersBySitting(sittings, zone)[id]

    @Test
    fun `the first sitting of every week in a row gets a banner with the streak so far`() {
        val sittings = weeksInARow(104)

        assertThat(streakBannersBySitting(sittings, zone).values.sorted()).isEqualTo((1..104).toList())
    }

    @Test
    fun `each week's banner counts the weeks so far`() {
        val sittings = weeksInARow(5)

        assertThat(bannerWeeks(sittings, "2026-12-14T06:00")).isEqualTo(5)
        assertThat(bannerWeeks(sittings, "2026-12-07T06:00")).isEqualTo(4)
    }

    @Test
    fun `the second sitting of a week gets no banner`() {
        val sittings = weeksInARow(4) + sat("2026-12-16T06:00")

        assertThat(bannerWeeks(sittings, "2026-12-14T06:00")).isEqualTo(4)
        assertThat(bannerWeeks(sittings, "2026-12-16T06:00")).isNull()
    }

    @Test
    fun `when the first sitting of a week is deleted the next one gets the banner`() {
        val sittings = weeksInARow(4).filterNot { it.id == "2026-12-14T06:00" } + sat("2026-12-16T06:00")

        assertThat(bannerWeeks(sittings, "2026-12-16T06:00")).isEqualTo(4)
    }

    @Test
    fun `a sitting added by hand earlier in the week takes the banner`() {
        val sittings = weeksInARow(4) + sat("2026-12-14T05:00").copy(source = SittingSource.MANUAL)

        assertThat(bannerWeeks(sittings, "2026-12-14T05:00")).isEqualTo(4)
        assertThat(bannerWeeks(sittings, "2026-12-14T06:00")).isNull()
    }

    @Test
    fun `two sittings at the same time are ordered by id`() {
        val sittings = weeksInARow(3) + sat("2026-12-21T06:00", id = "b0") + sat("2026-12-21T06:00", id = "a1")

        assertThat(bannerWeeks(sittings, "a1")).isEqualTo(4)
        assertThat(bannerWeeks(sittings, "b0")).isNull()
    }

    @Test
    fun `a week with no sitting starts the count again`() {
        // Three weeks, a week with nothing, then one more: a 1 week streak, not 4.
        val sittings = weeksInARow(5).filterNot { it.id == "2026-12-07T06:00" }

        assertThat(bannerWeeks(sittings, "2026-12-14T06:00")).isEqualTo(1)
    }

    @Test
    fun `later sittings never change an earlier banner`() {
        val sittings = weeksInARow(4)
        val later = sittings + sat("2026-12-21T06:00") + sat("2026-12-28T06:00")

        assertThat(bannerWeeks(later, "2026-12-14T06:00")).isEqualTo(4)
    }

    @Test
    fun `no sittings means no banners`() {
        assertThat(streakBannersBySitting(emptyList(), zone)).isEmpty()
    }

    @Test
    fun `banner text is always in weeks, also past a year`() {
        assertThat(streakBannerText(4)).isEqualTo("4 week streak")
        assertThat(streakBannerText(10)).isEqualTo("10 week streak")
        assertThat(streakBannerText(25)).isEqualTo("25 week streak")
        assertThat(streakBannerText(52)).isEqualTo("52 week streak")
        assertThat(streakBannerText(104)).isEqualTo("104 week streak")
    }
}
