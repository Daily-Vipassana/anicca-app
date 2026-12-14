package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class MedalTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    private fun sitting(
        id: String,
        local: String,
        minutes: Long,
    ) = Sitting(
        id = id,
        startedAt = LocalDateTime.parse(local).atZone(zone).toInstant(),
        timeSatSeconds = minutes * 60,
        source = SittingSource.PLAYER,
    )

    @Test
    fun `the longest of several sittings this month earns the medal`() {
        val longest = sitting("a", "2026-12-15T06:00", 60)
        val all = listOf(longest, sitting("b", "2026-12-14T06:00", 45), sitting("c", "2026-12-02T19:00", 30))

        val medal = medalFor(longest, all, zone)

        assertThat(medal).isEqualTo(Medal.LONGEST_THIS_MONTH)
    }

    @Test
    fun `a shorter sitting earns no medal`() {
        val shorter = sitting("b", "2026-12-14T06:00", 45)
        val all = listOf(sitting("a", "2026-12-15T06:00", 60), shorter)

        val medal = medalFor(shorter, all, zone)

        assertThat(medal).isNull()
    }

    @Test
    fun `a tie for longest earns no medal`() {
        val one = sitting("a", "2026-12-15T06:00", 60)
        val all = listOf(one, sitting("b", "2026-12-14T06:00", 60))

        val medal = medalFor(one, all, zone)

        assertThat(medal).isNull()
    }

    @Test
    fun `the first sitting of a month earns no medal`() {
        val first = sitting("a", "2026-12-01T06:00", 60)
        val all = listOf(first, sitting("old", "2026-11-30T06:00", 10))

        val medal = medalFor(first, all, zone)

        assertThat(medal).isNull()
    }

    @Test
    fun `with no other sittings at all there is no medal`() {
        val only = sitting("a", "2026-12-15T06:00", 60)

        val medal = medalFor(only, listOf(only), zone)

        assertThat(medal).isNull()
    }

    @Test
    fun `longer sittings in other months do not count`() {
        val thisMonth = sitting("a", "2026-12-01T00:00", 30)
        val all =
            listOf(
                thisMonth,
                sitting("b", "2026-12-20T06:00", 20),
                sitting("nov", "2026-11-30T23:59", 90),
                sitting("jan", "2027-01-01T00:00", 90),
            )

        val medal = medalFor(thisMonth, all, zone)

        assertThat(medal).isEqualTo(Medal.LONGEST_THIS_MONTH)
    }

    @Test
    fun `months are decided in local time, not UTC`() {
        // 1 December 02:00 in Kolkata is still 30 November in UTC.
        val earlyDecember = sitting("a", "2026-12-01T02:00", 40)
        val all = listOf(earlyDecember, sitting("b", "2026-12-10T06:00", 20), sitting("nov", "2026-11-30T20:00", 90))

        val medal = medalFor(earlyDecember, all, zone)

        assertThat(medal).isEqualTo(Medal.LONGEST_THIS_MONTH)
    }

    @Test
    fun `the same month in another year does not count`() {
        val now = sitting("a", "2026-12-15T06:00", 40)
        val all = listOf(now, sitting("b", "2026-12-16T06:00", 20), sitting("lastYear", "2025-12-15T06:00", 90))

        val medal = medalFor(now, all, zone)

        assertThat(medal).isEqualTo(Medal.LONGEST_THIS_MONTH)
    }

    @Test
    fun `works when the list of sittings leaves out the sitting itself`() {
        val longest = sitting("a", "2026-12-15T06:00", 60)

        val medal = medalFor(longest, listOf(sitting("b", "2026-12-14T06:00", 45)), zone)

        assertThat(medal).isEqualTo(Medal.LONGEST_THIS_MONTH)
    }
}
