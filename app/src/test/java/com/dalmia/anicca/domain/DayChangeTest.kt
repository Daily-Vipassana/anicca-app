package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class DayChangeTest {
    private val kolkata = ZoneId.of("Asia/Kolkata")

    @Test
    fun `just before midnight the next midnight is a minute away`() {
        val now = Instant.parse("2026-12-14T18:29:00Z") // 23:59 in Kolkata

        val next = nextMidnight(now, kolkata)

        assertThat(next).isEqualTo(Instant.parse("2026-12-14T18:30:00Z"))
    }

    @Test
    fun `exactly at midnight the next one is a day later`() {
        val now = Instant.parse("2026-12-14T18:30:00Z") // 00:00 on the 15th in Kolkata

        val next = nextMidnight(now, kolkata)

        assertThat(next).isEqualTo(Instant.parse("2026-12-15T18:30:00Z"))
    }

    @Test
    fun `Sunday night rolls into Monday, the start of a new week`() {
        val sundayEvening = Instant.parse("2026-12-20T15:00:00Z") // Sunday 20:30 in Kolkata

        val next = nextMidnight(sundayEvening, kolkata)

        assertThat(next.atZone(kolkata).dayOfWeek).isEqualTo(java.time.DayOfWeek.MONDAY)
        assertThat(next.atZone(kolkata).toLocalTime()).isEqualTo(java.time.LocalTime.MIDNIGHT)
    }

    @Test
    fun `a clock change day still lands on local midnight`() {
        val newYork = ZoneId.of("America/New_York")
        val beforeChange = Instant.parse("2026-03-08T04:00:00Z") // 23:00 on 7 March, clocks spring forward on the 8th

        val next = nextMidnight(beforeChange, newYork)

        assertThat(next.atZone(newYork).toLocalTime()).isEqualTo(java.time.LocalTime.MIDNIGHT)
        assertThat(next.atZone(newYork).dayOfMonth).isEqualTo(8)
    }
}
