package com.dalmia.anicca.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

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

/** A reminder set ahead of time, for the iPhone, which runs no app code when a reminder fires. */
data class UpcomingReminder(
    val slot: ReminderSlot,
    val date: LocalDate,
    val at: Instant,
    val message: ReminderMessage,
)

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

    fun slotOf(time: LocalTime): ReminderSlot = if (time < NOON) ReminderSlot.MORNING else ReminderSlot.EVENING

    /**
     * The next moment strictly after [now] when [reminder] fires, or null when it is off.
     * Keeps the same local clock time across daylight-saving changes.
     */
    fun nextFireTime(
        reminder: Reminder,
        now: Instant,
        zone: TimeZone,
    ): Instant? {
        if (!reminder.enabled) return null
        val today = now.toLocalDateTime(zone).date
        val todayAt = LocalDateTime(today, reminder.time).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE)
        return if (todayAt > now) {
            todayAt
        } else {
            LocalDateTime(
                today.plus(1, DateTimeUnit.DAY),
                reminder.time,
            ).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE)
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
        zone: TimeZone,
        sittings: List<Sitting>,
    ): ReminderMessage? {
        if (!reminderFor(settings, slot).enabled) return null
        val today = now.toLocalDateTime(zone).date
        val satInSlot =
            sittings.any {
                val local = it.startedAt.toLocalDateTime(zone)
                local.date == today && slotOf(local.time) == slot
            }
        if (satInSlot) return null
        if (slot == ReminderSlot.EVENING && today.dayOfWeek == DayOfWeek.SUNDAY) {
            val weekStart = weekStartOf(today)
            val satThisWeek = sittings.any { it.localDate(zone) in weekStart..today }
            val weeks = weeklyStreak(sittings, now, zone)
            if (!satThisWeek && weeks > 0) return ReminderMessage.KeepStreak(weeks)
        }
        return ReminderMessage.Sit(slot)
    }

    /**
     * Every reminder of the [days] days from today on, later than [now], each saying what
     * [messageAt] would say when it fires if no sitting is added before then. Quiet ones are left out.
     */
    fun upcoming(
        settings: ReminderSettings,
        now: Instant,
        zone: TimeZone,
        sittings: List<Sitting>,
        days: Int = UPCOMING_DAYS,
    ): List<UpcomingReminder> {
        val today = now.toLocalDateTime(zone).date
        return (0 until days).flatMap { day ->
            val date = today.plus(day, DateTimeUnit.DAY)
            ReminderSlot.entries.mapNotNull { slot ->
                val at =
                    LocalDateTime(date, reminderFor(settings, slot).time)
                        .toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE)
                if (at <= now) return@mapNotNull null
                messageAt(settings, slot, at, zone, sittings)?.let { UpcomingReminder(slot, date, at, it) }
            }
        }
    }

    /**
     * How far ahead the iPhone sets its reminders. 30 days of 2 reminders stays under iPhone's 64 waiting
     * reminders, and keeps them coming for a month without opening the app.
     */
    const val UPCOMING_DAYS = 30
}

private val NOON = LocalTime(12, 0)
