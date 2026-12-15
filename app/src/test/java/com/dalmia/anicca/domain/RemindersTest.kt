package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class RemindersTest {
    private val india = ZoneId.of("Asia/Kolkata")
    private val london = ZoneId.of("Europe/London")

    private fun at(
        text: String,
        zone: ZoneId = india,
    ): Instant = LocalDateTime.parse(text).atZone(zone).toInstant()

    private fun sitting(
        startedAt: String,
        zone: ZoneId = india,
    ) = Sitting(
        id = startedAt,
        startedAt = at(startedAt, zone),
        timeSatSeconds = 3600,
        source = SittingSource.PLAYER,
    )

    private val morningAt6 = Reminder(enabled = true, time = LocalTime.of(6, 0))
    private val settings = ReminderSettings()

    // When the next reminder fires

    @Test
    fun `before the time, the reminder fires later today`() {
        val next = Reminders.nextFireTime(morningAt6, at("2026-12-15T05:30"), india)

        assertThat(next).isEqualTo(at("2026-12-15T06:00"))
    }

    @Test
    fun `exactly at the time, the next reminder is tomorrow`() {
        val next = Reminders.nextFireTime(morningAt6, at("2026-12-15T06:00"), india)

        assertThat(next).isEqualTo(at("2026-12-16T06:00"))
    }

    @Test
    fun `one minute before the time, the reminder fires today`() {
        val next = Reminders.nextFireTime(morningAt6, at("2026-12-15T05:59"), india)

        assertThat(next).isEqualTo(at("2026-12-15T06:00"))
    }

    @Test
    fun `after the time, the reminder fires tomorrow`() {
        val next = Reminders.nextFireTime(morningAt6, at("2026-12-15T06:03"), india)

        assertThat(next).isEqualTo(at("2026-12-16T06:00"))
    }

    @Test
    fun `just before midnight, an evening reminder fires tomorrow evening`() {
        val evening = Reminder(enabled = true, time = LocalTime.of(19, 0))

        val next = Reminders.nextFireTime(evening, at("2026-12-31T23:59"), india)

        assertThat(next).isEqualTo(at("2027-01-01T19:00"))
    }

    @Test
    fun `a switched off reminder never fires`() {
        val next = Reminders.nextFireTime(morningAt6.copy(enabled = false), at("2026-12-15T05:00"), india)

        assertThat(next).isNull()
    }

    @Test
    fun `the reminder stays at the same local time across a clock change`() {
        // UK clocks go back one hour on 25 October 2026 at 02:00.
        val next = Reminders.nextFireTime(morningAt6, at("2026-10-24T07:00", london), london)

        assertThat(next).isEqualTo(at("2026-10-25T06:00", london))
        assertThat(next!!.atZone(london).toLocalTime()).isEqualTo(LocalTime.of(6, 0))
    }

    @Test
    fun `a reminder set inside the skipped hour fires just after the clocks go forward`() {
        // UK clocks go forward on 28 March 2027 at 01:00, so 01:30 does not exist that night.
        val late = Reminder(enabled = true, time = LocalTime.of(1, 30))

        val next = Reminders.nextFireTime(late, at("2027-03-27T23:00", london), london)

        assertThat(next!!.atZone(london).toLocalDateTime()).isEqualTo(LocalDateTime.parse("2027-03-28T02:30"))
    }

    // Slots

    @Test
    fun `before noon is the morning slot`() {
        assertThat(Reminders.slotOf(LocalTime.of(11, 59))).isEqualTo(ReminderSlot.MORNING)
    }

    @Test
    fun `noon itself is the evening slot`() {
        assertThat(Reminders.slotOf(LocalTime.NOON)).isEqualTo(ReminderSlot.EVENING)
    }

    @Test
    fun `midnight is the morning slot`() {
        assertThat(Reminders.slotOf(LocalTime.MIDNIGHT)).isEqualTo(ReminderSlot.MORNING)
    }

    // What to say when a reminder fires

    @Test
    fun `the morning reminder asks for the morning sitting`() {
        val message = Reminders.messageAt(settings, ReminderSlot.MORNING, at("2026-12-15T06:00"), india, emptyList())

        assertThat(message).isEqualTo(ReminderMessage.Sit(ReminderSlot.MORNING))
    }

    @Test
    fun `the evening reminder asks for the evening sitting`() {
        val message = Reminders.messageAt(settings, ReminderSlot.EVENING, at("2026-12-15T19:00"), india, emptyList())

        assertThat(message).isEqualTo(ReminderMessage.Sit(ReminderSlot.EVENING))
    }

    @Test
    fun `no morning reminder if you already sat this morning`() {
        val sittings = listOf(sitting("2026-12-15T05:10"))

        val message = Reminders.messageAt(settings, ReminderSlot.MORNING, at("2026-12-15T06:00"), india, sittings)

        assertThat(message).isNull()
    }

    @Test
    fun `no evening reminder if you already sat this afternoon`() {
        val sittings = listOf(sitting("2026-12-15T12:00"))

        val message = Reminders.messageAt(settings, ReminderSlot.EVENING, at("2026-12-15T19:00"), india, sittings)

        assertThat(message).isNull()
    }

    @Test
    fun `a morning sitting does not silence the evening reminder`() {
        val sittings = listOf(sitting("2026-12-15T06:05"))

        val message = Reminders.messageAt(settings, ReminderSlot.EVENING, at("2026-12-15T19:00"), india, sittings)

        assertThat(message).isEqualTo(ReminderMessage.Sit(ReminderSlot.EVENING))
    }

    @Test
    fun `yesterday's morning sitting does not silence today's morning reminder`() {
        val sittings = listOf(sitting("2026-12-14T06:05"))

        val message = Reminders.messageAt(settings, ReminderSlot.MORNING, at("2026-12-15T06:00"), india, sittings)

        assertThat(message).isEqualTo(ReminderMessage.Sit(ReminderSlot.MORNING))
    }

    @Test
    fun `a sitting late last night does not silence this morning's reminder`() {
        val sittings = listOf(sitting("2026-12-14T23:30"))

        val message = Reminders.messageAt(settings, ReminderSlot.MORNING, at("2026-12-15T06:00"), india, sittings)

        assertThat(message).isEqualTo(ReminderMessage.Sit(ReminderSlot.MORNING))
    }

    @Test
    fun `a switched off reminder says nothing when it fires`() {
        val off = settings.copy(morning = morningAt6.copy(enabled = false))

        val message = Reminders.messageAt(off, ReminderSlot.MORNING, at("2026-12-15T06:00"), india, emptyList())

        assertThat(message).isNull()
    }

    // Sunday

    @Test
    fun `on Sunday with no sitting this week, the evening reminder asks to keep the streak`() {
        // Sunday 20 December. Sittings in each of the 6 weeks before this one.
        val sittings =
            (1..6).map {
                sitting(
                    LocalDateTime.parse("2026-12-16T06:00").minusWeeks(it.toLong()).toString(),
                )
            }

        val message = Reminders.messageAt(settings, ReminderSlot.EVENING, at("2026-12-20T19:00"), india, sittings)

        assertThat(message).isEqualTo(ReminderMessage.KeepStreak(weeks = 6))
    }

    @Test
    fun `on Sunday with no sitting this week, the morning reminder stays the usual one`() {
        val sittings = listOf(sitting("2026-12-09T06:00"), sitting("2026-12-02T06:00"))

        val message = Reminders.messageAt(settings, ReminderSlot.MORNING, at("2026-12-20T06:00"), india, sittings)

        assertThat(message).isEqualTo(ReminderMessage.Sit(ReminderSlot.MORNING))
    }

    @Test
    fun `on Sunday the streak counts only weeks in a row`() {
        val sittings = listOf(sitting("2026-12-09T06:00"), sitting("2026-12-02T06:00"), sitting("2026-11-18T06:00"))

        val message = Reminders.messageAt(settings, ReminderSlot.EVENING, at("2026-12-20T19:00"), india, sittings)

        assertThat(message).isEqualTo(ReminderMessage.KeepStreak(weeks = 2))
    }

    @Test
    fun `on Sunday with a sitting earlier this week, the usual reminder fires`() {
        val sittings = listOf(sitting("2026-12-14T00:00"), sitting("2026-12-09T06:00"))

        val message = Reminders.messageAt(settings, ReminderSlot.EVENING, at("2026-12-20T19:00"), india, sittings)

        assertThat(message).isEqualTo(ReminderMessage.Sit(ReminderSlot.EVENING))
    }

    @Test
    fun `on Sunday with no streak to keep, the usual reminder fires`() {
        val sittings = listOf(sitting("2026-11-25T06:00"))

        val message = Reminders.messageAt(settings, ReminderSlot.EVENING, at("2026-12-20T19:00"), india, sittings)

        assertThat(message).isEqualTo(ReminderMessage.Sit(ReminderSlot.EVENING))
    }

    @Test
    fun `on Sunday with no sittings at all, the usual reminder fires`() {
        val message = Reminders.messageAt(settings, ReminderSlot.EVENING, at("2026-12-20T19:00"), india, emptyList())

        assertThat(message).isEqualTo(ReminderMessage.Sit(ReminderSlot.EVENING))
    }

    @Test
    fun `a sitting late on the Sunday before does not count for this week`() {
        // Sunday 13 December 23:59 is last week. This week (from Monday 14) has nothing yet.
        val sittings = listOf(sitting("2026-12-13T23:59"))

        val message = Reminders.messageAt(settings, ReminderSlot.EVENING, at("2026-12-20T19:00"), india, sittings)

        assertThat(message).isEqualTo(ReminderMessage.KeepStreak(weeks = 1))
    }

    @Test
    fun `on Saturday with no sitting this week, the usual reminder fires`() {
        val sittings = listOf(sitting("2026-12-09T06:00"))

        val message = Reminders.messageAt(settings, ReminderSlot.MORNING, at("2026-12-19T06:00"), india, sittings)

        assertThat(message).isEqualTo(ReminderMessage.Sit(ReminderSlot.MORNING))
    }

    // Streak helper

    @Test
    fun `the streak includes this week when you sat this week`() {
        val sittings = listOf(sitting("2026-12-15T06:00"), sitting("2026-12-08T06:00"))

        val weeks = Reminders.streakWeeks(sittings, at("2026-12-16T06:00").atZone(india).toLocalDate(), india)

        assertThat(weeks).isEqualTo(2)
    }

    @Test
    fun `many sittings in one week count as one week`() {
        val sittings = listOf(sitting("2026-12-08T06:00"), sitting("2026-12-09T06:00"), sitting("2026-12-10T19:00"))

        val weeks = Reminders.streakWeeks(sittings, at("2026-12-16T06:00").atZone(india).toLocalDate(), india)

        assertThat(weeks).isEqualTo(1)
    }

    // Settings and the time picker

    @Test
    fun `changing the evening reminder leaves the morning one alone`() {
        val changed = Reminders.withReminder(settings, ReminderSlot.EVENING, Reminder(false, LocalTime.of(20, 0)))

        assertThat(changed.morning).isEqualTo(settings.morning)
        assertThat(Reminders.reminderFor(changed, ReminderSlot.EVENING)).isEqualTo(Reminder(false, LocalTime.of(20, 0)))
    }

    @Test
    fun `changing the morning reminder leaves the evening one alone`() {
        val changed = Reminders.withReminder(settings, ReminderSlot.MORNING, Reminder(true, LocalTime.of(5, 0)))

        assertThat(changed.evening).isEqualTo(settings.evening)
        assertThat(Reminders.reminderFor(changed, ReminderSlot.MORNING)).isEqualTo(Reminder(true, LocalTime.of(5, 0)))
    }

    @Test
    fun `reminder times read like a clock`() {
        assertThat(Reminders.formatTime(LocalTime.of(6, 0))).isEqualTo("6:00 AM")
        assertThat(Reminders.formatTime(LocalTime.of(19, 0))).isEqualTo("7:00 PM")
        assertThat(Reminders.formatTime(LocalTime.of(0, 15))).isEqualTo("12:15 AM")
        assertThat(Reminders.formatTime(LocalTime.of(12, 30))).isEqualTo("12:30 PM")
    }

    @Test
    fun `the picker shows a morning time as hour, minute and AM`() {
        assertThat(PickerTime.from(LocalTime.of(6, 0))).isEqualTo(PickerTime(hour = 6, minute = 0, pm = false))
    }

    @Test
    fun `the picker shows noon as 12 PM and midnight as 12 AM`() {
        assertThat(PickerTime.from(LocalTime.NOON)).isEqualTo(PickerTime(hour = 12, minute = 0, pm = true))
        assertThat(PickerTime.from(LocalTime.MIDNIGHT)).isEqualTo(PickerTime(hour = 12, minute = 0, pm = false))
    }

    @Test
    fun `the picker rounds an odd minute down to its quarter hour`() {
        assertThat(PickerTime.from(LocalTime.of(19, 40))).isEqualTo(PickerTime(hour = 7, minute = 30, pm = true))
    }

    @Test
    fun `picker times turn back into clock times`() {
        assertThat(PickerTime(hour = 7, minute = 15, pm = true).toLocalTime()).isEqualTo(LocalTime.of(19, 15))
        assertThat(PickerTime(hour = 12, minute = 0, pm = false).toLocalTime()).isEqualTo(LocalTime.MIDNIGHT)
        assertThat(PickerTime(hour = 12, minute = 45, pm = true).toLocalTime()).isEqualTo(LocalTime.of(12, 45))
    }

    @Test
    fun `stepping the hour wraps from 12 to 1 and back`() {
        assertThat(PickerTime(hour = 12, minute = 0, pm = false).stepHour(1).hour).isEqualTo(1)
        assertThat(PickerTime(hour = 1, minute = 0, pm = false).stepHour(-1).hour).isEqualTo(12)
    }

    @Test
    fun `stepping the minute moves by a quarter hour and wraps`() {
        assertThat(PickerTime(hour = 6, minute = 45, pm = false).stepMinute(1).minute).isEqualTo(0)
        assertThat(PickerTime(hour = 6, minute = 0, pm = false).stepMinute(-1).minute).isEqualTo(45)
        assertThat(PickerTime(hour = 6, minute = 0, pm = false).stepMinute(1).minute).isEqualTo(15)
    }
}
