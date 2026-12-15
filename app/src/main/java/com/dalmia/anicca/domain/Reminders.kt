package com.dalmia.anicca.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** Morning = before 12:00 local time, evening = from 12:00. */
enum class ReminderSlot { MORNING, EVENING }

/** What a reminder says when it fires. The words live in strings_profile.xml. */
sealed interface ReminderMessage {
    /** "Your morning sitting" / "Your evening sitting". */
    data class Sit(
        val slot: ReminderSlot,
    ) : ReminderMessage

    /** Sunday evening, nothing yet this week: "Keep your N week streak". */
    data class KeepStreak(
        val weeks: Int,
    ) : ReminderMessage
}

/** When reminders fire and what they say. All times are the phone's local time. */
object Reminders {
    fun reminderFor(
        settings: ReminderSettings,
        slot: ReminderSlot,
    ): Reminder =
        when (slot) {
            ReminderSlot.MORNING -> settings.morning
            ReminderSlot.EVENING -> settings.evening
        }

    fun withReminder(
        settings: ReminderSettings,
        slot: ReminderSlot,
        reminder: Reminder,
    ): ReminderSettings =
        when (slot) {
            ReminderSlot.MORNING -> settings.copy(morning = reminder)
            ReminderSlot.EVENING -> settings.copy(evening = reminder)
        }

    fun slotOf(time: LocalTime): ReminderSlot =
        if (time.isBefore(LocalTime.NOON)) ReminderSlot.MORNING else ReminderSlot.EVENING

    /**
     * The next moment strictly after [now] when [reminder] fires, or null when it is off.
     * Keeps the same local clock time across daylight-saving changes.
     */
    fun nextFireTime(
        reminder: Reminder,
        now: Instant,
        zone: ZoneId,
    ): Instant? {
        if (!reminder.enabled) return null
        val today = now.atZone(zone).toLocalDate()
        val todayAt = ZonedDateTime.of(today, reminder.time, zone).toInstant()
        return if (todayAt.isAfter(
                now,
            )
        ) {
            todayAt
        } else {
            ZonedDateTime.of(today.plusDays(1), reminder.time, zone).toInstant()
        }
    }

    /**
     * What the [slot] reminder should say at [now], or null if it should stay quiet:
     * switched off, or you already sat in that slot today.
     * On Sunday evening, with nothing yet this week and a streak to keep, it asks you to keep the streak.
     * The Sunday morning reminder stays the usual one.
     */
    fun messageAt(
        settings: ReminderSettings,
        slot: ReminderSlot,
        now: Instant,
        zone: ZoneId,
        sittings: List<Sitting>,
    ): ReminderMessage? {
        if (!reminderFor(settings, slot).enabled) return null
        val today = now.atZone(zone).toLocalDate()
        val satInSlot =
            sittings.any {
                val local = it.startedAt.atZone(zone)
                local.toLocalDate() == today && slotOf(local.toLocalTime()) == slot
            }
        if (satInSlot) return null
        if (slot == ReminderSlot.EVENING && today.dayOfWeek == DayOfWeek.SUNDAY) {
            val weekStart = weekStart(today)
            val satThisWeek = sittings.any { it.startedAt.atZone(zone).toLocalDate() in weekStart..today }
            val weeks = streakWeeks(sittings, today, zone)
            if (!satThisWeek && weeks > 0) return ReminderMessage.KeepStreak(weeks)
        }
        return ReminderMessage.Sit(slot)
    }

    /**
     * Weeks in a row (Monday to Sunday) with at least one sitting, counting back from this week,
     * or from last week when this week has none yet. Kept here so reminders don't depend on other screens.
     */
    fun streakWeeks(
        sittings: List<Sitting>,
        today: LocalDate,
        zone: ZoneId,
    ): Int {
        val weeks = sittings.map { weekStart(it.startedAt.atZone(zone).toLocalDate()) }.toSet()
        var week = weekStart(today)
        if (week !in weeks) week = week.minusWeeks(1)
        var count = 0
        while (week in weeks) {
            count++
            week = week.minusWeeks(1)
        }
        return count
    }

    /** "6:00 AM". */
    fun formatTime(time: LocalTime): String = TIME_FORMAT.format(time)

    private fun weekStart(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private val TIME_FORMAT = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
}

/** A time as the picker shows it: hour 1–12, minute in quarter hours, AM or PM. */
data class PickerTime(
    val hour: Int,
    val minute: Int,
    val pm: Boolean,
) {
    fun toLocalTime(): LocalTime = LocalTime.of(hour % HOURS + if (pm) HOURS else 0, minute)

    fun stepHour(by: Int): PickerTime = copy(hour = Math.floorMod(hour - 1 + by, HOURS) + 1)

    fun stepMinute(by: Int): PickerTime = copy(minute = Math.floorMod(minute + by * MINUTE_STEP, MINUTES))

    companion object {
        const val MINUTE_STEP = 15
        private const val HOURS = 12
        private const val MINUTES = 60

        fun from(time: LocalTime): PickerTime =
            PickerTime(
                hour = (time.hour % HOURS).let { if (it == 0) HOURS else it },
                minute = time.minute / MINUTE_STEP * MINUTE_STEP,
                pm = time.hour >= HOURS,
            )
    }
}
