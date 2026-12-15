package com.dalmia.anicca.domain

/** The actions counted in Google Analytics. */
enum class AppEvent {
    SITTING_STARTED,
    SITTING_FINISHED,
    SITTING_ENDED_SAVED,
    SITTING_ENDED_DELETED,
    SITTING_ADDED,
    SITTING_SHARED,
    REMINDER_SHOWN,
    REMINDER_OPENED,
    ;

    /** The name shown in Firebase, e.g. `sitting_started`. */
    val eventName: String get() = name.lowercase()
}

/**
 * Counts what people do in the app. [minutes] is time sat, for sitting events.
 * [reminder] says which reminder, for reminder events: see [reminderName].
 */
interface Analytics {
    fun log(
        event: AppEvent,
        minutes: Long? = null,
        reminder: String? = null,
    )
}

/** `morning`, `evening`, or `streak` for the Sunday "Keep your streak" reminder. */
fun reminderName(message: ReminderMessage): String =
    when (message) {
        is ReminderMessage.Sit -> message.slot.name.lowercase()
        is ReminderMessage.KeepStreak -> "streak"
    }

/** Whole minutes in [seconds] of time sat. */
fun minutesSat(seconds: Long): Long = seconds / SECONDS_PER_MINUTE

private const val SECONDS_PER_MINUTE = 60L
