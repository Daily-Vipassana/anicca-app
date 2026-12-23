package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import org.junit.Test
import kotlin.time.Instant

class SittingTitleTest {
    private val zone: TimeZone = TimeZoneContext.System.get("Asia/Kolkata")

    /** Friday 18 December 2026, 9:00 PM in Kolkata. */
    private val now: Instant = at("2026-12-18T21:00")

    private fun at(local: String): Instant =
        LocalDateTime.parse(local).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE)

    // --- Morning, afternoon, evening or night ---

    @Test
    fun `a sitting before noon is a Morning Sitting`() {
        assertThat(partOfDay(at("2026-12-18T06:02"), zone)).isEqualTo(PartOfDay.MORNING)
    }

    @Test
    fun `a sitting at 11 59 is still a Morning Sitting`() {
        assertThat(partOfDay(at("2026-12-18T11:59:59"), zone)).isEqualTo(PartOfDay.MORNING)
    }

    @Test
    fun `a sitting from noon is an Afternoon Sitting`() {
        assertThat(partOfDay(at("2026-12-18T12:00"), zone)).isEqualTo(PartOfDay.AFTERNOON)
        assertThat(partOfDay(at("2026-12-18T15:59:59"), zone)).isEqualTo(PartOfDay.AFTERNOON)
    }

    @Test
    fun `a sitting from 4 PM is an Evening Sitting`() {
        assertThat(partOfDay(at("2026-12-18T16:00"), zone)).isEqualTo(PartOfDay.EVENING)
        assertThat(partOfDay(at("2026-12-18T19:59:59"), zone)).isEqualTo(PartOfDay.EVENING)
    }

    @Test
    fun `a sitting from 8 PM until 4 AM is a Night Sitting`() {
        assertThat(partOfDay(at("2026-12-18T20:00"), zone)).isEqualTo(PartOfDay.NIGHT)
        assertThat(partOfDay(at("2026-12-18T03:59:59"), zone)).isEqualTo(PartOfDay.NIGHT)
        assertThat(partOfDay(at("2026-12-18T04:00"), zone)).isEqualTo(PartOfDay.MORNING)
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
        assertThat(timeOfDay(instant, TimeZone.UTC)).isEqualTo(TimeOfDay.MORNING)
    }

    // --- When-line ---

    @Test
    fun `a sitting today says Today`() {
        assertThat(sittingDay(at("2026-12-18T06:02"), now, zone)).isEqualTo(SittingDay.Today)
    }

    @Test
    fun `a sitting yesterday says Yesterday`() {
        assertThat(sittingDay(at("2026-12-17T19:30"), now, zone)).isEqualTo(SittingDay.Yesterday)
    }

    @Test
    fun `just after midnight, a sitting from late last night says Yesterday`() {
        val justAfterMidnight = at("2026-12-19T00:10")

        assertThat(sittingDay(at("2026-12-18T23:50"), justAfterMidnight, zone)).isEqualTo(SittingDay.Yesterday)
    }

    @Test
    fun `a sitting two days ago says the weekday`() {
        assertThat(sittingDay(at("2026-12-16T06:05"), now, zone)).isEqualTo(SittingDay.Weekday(DayOfWeek.WEDNESDAY))
    }

    @Test
    fun `a sitting six days ago says the weekday`() {
        assertThat(sittingDay(at("2026-12-12T19:30"), now, zone)).isEqualTo(SittingDay.Weekday(DayOfWeek.SATURDAY))
    }

    @Test
    fun `a sitting a week ago says the date`() {
        assertThat(sittingDay(at("2026-12-11T06:02"), now, zone))
            .isEqualTo(SittingDay.Date(LocalDate.parse("2026-12-11"), withYear = false))
    }

    @Test
    fun `a sitting from an earlier year says the year too`() {
        assertThat(sittingDay(at("2025-12-30T06:02"), now, zone))
            .isEqualTo(SittingDay.Date(LocalDate.parse("2025-12-30"), withYear = true))
    }

    @Test
    fun `a sitting dated after today says the date`() {
        assertThat(sittingDay(at("2026-12-19T06:00"), now, zone))
            .isEqualTo(SittingDay.Date(LocalDate.parse("2026-12-19"), withYear = false))
    }
}
