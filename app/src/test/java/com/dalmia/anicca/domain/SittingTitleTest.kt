package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class SittingTitleTest {
    private val zone: ZoneId = ZoneId.of("Asia/Kolkata")

    /** Friday 18 December 2026, 9:00 PM in Kolkata. */
    private val now: Instant = at("2026-12-18T21:00")

    private fun at(local: String): Instant = LocalDateTime.parse(local).atZone(zone).toInstant()

    // --- Morning, afternoon, evening or night ---

    @Test
    fun `a sitting before noon is a Morning Sitting`() {
        assertThat(sittingTitle(at("2026-12-18T06:02"), zone)).isEqualTo("Morning Sitting")
    }

    @Test
    fun `a sitting at 11 59 is still a Morning Sitting`() {
        assertThat(sittingTitle(at("2026-12-18T11:59:59"), zone)).isEqualTo("Morning Sitting")
    }

    @Test
    fun `a sitting from noon is an Afternoon Sitting`() {
        assertThat(sittingTitle(at("2026-12-18T12:00"), zone)).isEqualTo("Afternoon Sitting")
        assertThat(sittingTitle(at("2026-12-18T15:59:59"), zone)).isEqualTo("Afternoon Sitting")
    }

    @Test
    fun `a sitting from 4 PM is an Evening Sitting`() {
        assertThat(sittingTitle(at("2026-12-18T16:00"), zone)).isEqualTo("Evening Sitting")
        assertThat(sittingTitle(at("2026-12-18T19:59:59"), zone)).isEqualTo("Evening Sitting")
    }

    @Test
    fun `a sitting from 8 PM until 4 AM is a Night Sitting`() {
        assertThat(sittingTitle(at("2026-12-18T20:00"), zone)).isEqualTo("Night Sitting")
        assertThat(sittingTitle(at("2026-12-18T03:59:59"), zone)).isEqualTo("Night Sitting")
        assertThat(sittingTitle(at("2026-12-18T04:00"), zone)).isEqualTo("Morning Sitting")
    }

    @Test
    fun `a sitting just after midnight has the morning sky`() {
        assertThat(timeOfDay(at("2026-12-18T00:00"), zone)).isEqualTo(TimeOfDay.MORNING)
    }

    @Test
    fun `a sitting late at night has the evening sky`() {
        assertThat(timeOfDay(at("2026-12-18T23:59"), zone)).isEqualTo(TimeOfDay.EVENING)
    }

    @Test
    fun `morning and evening follow local time`() {
        // 07:00 UTC is 12:30 PM in Kolkata.
        val instant = Instant.parse("2026-12-18T07:00:00Z")

        assertThat(timeOfDay(instant, zone)).isEqualTo(TimeOfDay.EVENING)
        assertThat(timeOfDay(instant, ZoneId.of("UTC"))).isEqualTo(TimeOfDay.MORNING)
    }

    // --- When-line ---

    @Test
    fun `a sitting today says Today`() {
        assertThat(sittingWhen(at("2026-12-18T06:02"), now, zone)).isEqualTo("Today at 6:02 AM")
    }

    @Test
    fun `a sitting yesterday says Yesterday`() {
        assertThat(sittingWhen(at("2026-12-17T19:30"), now, zone)).isEqualTo("Yesterday at 7:30 PM")
    }

    @Test
    fun `just after midnight, a sitting from late last night says Yesterday`() {
        val justAfterMidnight = at("2026-12-19T00:10")

        assertThat(sittingWhen(at("2026-12-18T23:50"), justAfterMidnight, zone)).isEqualTo("Yesterday at 11:50 PM")
    }

    @Test
    fun `a sitting two days ago says the weekday`() {
        assertThat(sittingWhen(at("2026-12-16T06:05"), now, zone)).isEqualTo("Wednesday at 6:05 AM")
    }

    @Test
    fun `a sitting six days ago says the weekday`() {
        assertThat(sittingWhen(at("2026-12-12T19:30"), now, zone)).isEqualTo("Saturday at 7:30 PM")
    }

    @Test
    fun `a sitting a week ago says the date`() {
        assertThat(sittingWhen(at("2026-12-11T06:02"), now, zone)).isEqualTo("December 11 at 6:02 AM")
    }

    @Test
    fun `a sitting from an earlier year says the year too`() {
        assertThat(sittingWhen(at("2025-12-30T06:02"), now, zone)).isEqualTo("December 30, 2025 at 6:02 AM")
    }

    @Test
    fun `noon and midnight read as 12 PM and 12 AM`() {
        assertThat(sittingWhen(at("2026-12-18T12:00"), now, zone)).isEqualTo("Today at 12:00 PM")
        assertThat(sittingWhen(at("2026-12-18T00:00"), now, zone)).isEqualTo("Today at 12:00 AM")
    }

    @Test
    fun `a sitting dated after today says the date`() {
        assertThat(sittingWhen(at("2026-12-19T06:00"), now, zone)).isEqualTo("December 19 at 6:00 AM")
    }
}
