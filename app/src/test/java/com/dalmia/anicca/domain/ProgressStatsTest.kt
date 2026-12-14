package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month
import java.time.ZoneId

class ProgressStatsTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    /** Tuesday 15 Dec 2026, 9:00 AM in Bengaluru. The week started Monday 14 Dec. */
    private val now = local(2026, 12, 15, 9, 0)

    private fun local(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int = 0,
    ) = LocalDateTime.of(year, month, day, hour, minute, second).atZone(zone).toInstant()

    private var nextId = 0

    private fun sitting(
        at: java.time.Instant,
        minutes: Long,
        source: SittingSource = SittingSource.PLAYER,
    ) = Sitting(id = "s${nextId++}", startedAt = at, timeSatSeconds = minutes * 60, source = source)

    @Test
    fun `no sittings gives zeros everywhere and twelve empty weeks`() {
        val stats = progressStats(emptyList(), now, zone)

        assertThat(stats.thisWeek).isEqualTo(WeekTotals(timeSatSeconds = 0, sittings = 0, days = 0))
        assertThat(stats.allTime).isEqualTo(AllTimeTotals(timeSatSeconds = 0, sittings = 0, averageSeconds = 0))
        assertThat(stats.weeks).hasSize(12)
        assertThat(stats.weeks.map { it.timeSatSeconds }.toSet()).containsExactly(0L)
    }

    @Test
    fun `this week adds up time, sittings and distinct days`() {
        val sittings =
            listOf(
                sitting(local(2026, 12, 14, 6, 0), 60),
                sitting(local(2026, 12, 14, 19, 0), 30),
                sitting(local(2026, 12, 15, 6, 0), 62),
            )

        val stats = progressStats(sittings, now, zone)

        assertThat(stats.thisWeek).isEqualTo(WeekTotals(timeSatSeconds = 152 * 60, sittings = 3, days = 2))
    }

    @Test
    fun `a sitting on Sunday night belongs to last week`() {
        val sundayNight = sitting(local(2026, 12, 13, 23, 59, 59), 45)

        val stats = progressStats(listOf(sundayNight), now, zone)

        assertThat(stats.thisWeek.sittings).isEqualTo(0)
        assertThat(stats.weeks[10].timeSatSeconds).isEqualTo(45 * 60)
    }

    @Test
    fun `a sitting at Monday midnight belongs to this week`() {
        val mondayMidnight = sitting(local(2026, 12, 14, 0, 0), 45)

        val stats = progressStats(listOf(mondayMidnight), now, zone)

        assertThat(stats.thisWeek.sittings).isEqualTo(1)
        assertThat(stats.weeks.last().timeSatSeconds).isEqualTo(45 * 60)
    }

    @Test
    fun `sittings either side of midnight count as two days`() {
        val sittings =
            listOf(
                sitting(local(2026, 12, 14, 23, 59), 20),
                sitting(local(2026, 12, 15, 0, 1), 20),
            )

        val stats = progressStats(sittings, now, zone)

        assertThat(stats.thisWeek.days).isEqualTo(2)
    }

    @Test
    fun `weeks use local time, not UTC`() {
        // Monday 14 Dec, 2:00 AM in Bengaluru is still Sunday 13 Dec in UTC.
        val earlyMonday = sitting(local(2026, 12, 14, 2, 0), 30)

        val stats = progressStats(listOf(earlyMonday), now, zone)

        assertThat(stats.thisWeek.sittings).isEqualTo(1)
        assertThat(stats.thisWeek.days).isEqualTo(1)
    }

    @Test
    fun `a sitting added by hand counts the same as one from the player`() {
        val sittings =
            listOf(
                sitting(local(2026, 12, 14, 6, 0), 60, SittingSource.PLAYER),
                sitting(local(2026, 12, 15, 6, 0), 60, SittingSource.MANUAL),
            )

        val stats = progressStats(sittings, now, zone)

        assertThat(stats.thisWeek).isEqualTo(WeekTotals(timeSatSeconds = 120 * 60, sittings = 2, days = 2))
        assertThat(stats.allTime.sittings).isEqualTo(2)
    }

    @Test
    fun `the chart runs oldest to newest and ends with this week`() {
        val stats = progressStats(emptyList(), now, zone)

        assertThat(stats.weeks.first().weekStart).isEqualTo(LocalDate.of(2026, 9, 28))
        assertThat(stats.weeks.last().weekStart).isEqualTo(LocalDate.of(2026, 12, 14))
    }

    @Test
    fun `each week in the chart sums its own sittings`() {
        val sittings =
            listOf(
                sitting(local(2026, 9, 28, 6, 0), 60),
                sitting(local(2026, 10, 4, 20, 0), 30),
                sitting(local(2026, 10, 5, 6, 0), 45),
                sitting(local(2026, 12, 15, 6, 0), 61),
            )

        val stats = progressStats(sittings, now, zone)

        assertThat(stats.weeks[0].minutes).isEqualTo(90)
        assertThat(stats.weeks[1].minutes).isEqualTo(45)
        assertThat(stats.weeks[11].minutes).isEqualTo(61)
    }

    @Test
    fun `sittings older than twelve weeks count toward all time but not the chart`() {
        val old = sitting(local(2026, 9, 27, 6, 0), 60)

        val stats = progressStats(listOf(old), now, zone)

        assertThat(stats.weeks.sumOf { it.timeSatSeconds }).isEqualTo(0)
        assertThat(stats.allTime.timeSatSeconds).isEqualTo(60 * 60)
    }

    @Test
    fun `all time adds every sitting and averages their length`() {
        val sittings =
            listOf(
                sitting(local(2025, 1, 1, 6, 0), 60),
                sitting(local(2026, 6, 1, 6, 0), 50),
                sitting(local(2026, 12, 15, 6, 0), 45),
            )

        val stats = progressStats(sittings, now, zone)

        assertThat(stats.allTime).isEqualTo(
            AllTimeTotals(timeSatSeconds = 155 * 60, sittings = 3, averageSeconds = 155 * 60 / 3),
        )
    }

    @Test
    fun `week minutes drop leftover seconds`() {
        val bar = WeekBar(LocalDate.of(2026, 12, 14), timeSatSeconds = 119)

        assertThat(bar.minutes).isEqualTo(1)
    }

    @Test
    fun `bars scale to the longest week rounded up to a whole hour`() {
        val weeks =
            listOf(
                WeekBar(LocalDate.of(2026, 12, 7), timeSatSeconds = 3 * 3_600),
                WeekBar(LocalDate.of(2026, 12, 14), timeSatSeconds = 3 * 3_600 + 1_800),
            )

        val heights = barHeights(weeks)

        assertThat(heights[0]).isWithin(0.001f).of(0.75f)
        assertThat(heights[1]).isWithin(0.001f).of(0.875f)
    }

    @Test
    fun `bars are empty when nothing was sat`() {
        val weeks = listOf(WeekBar(LocalDate.of(2026, 12, 14), timeSatSeconds = 0))

        assertThat(barHeights(weeks)).containsExactly(0f)
    }

    @Test
    fun `chart months list each month once, in order`() {
        val stats = progressStats(emptyList(), now, zone)

        assertThat(chartMonths(stats.weeks))
            .containsExactly(Month.SEPTEMBER, Month.OCTOBER, Month.NOVEMBER, Month.DECEMBER)
            .inOrder()
    }

    @Test
    fun `Monday of a Sunday is the Monday before`() {
        val sunday = local(2026, 12, 20, 12, 0)

        assertThat(mondayOf(sunday, zone)).isEqualTo(LocalDate.of(2026, 12, 14))
    }
}
