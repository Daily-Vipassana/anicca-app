package com.dalmia.anicca.domain

/** The actions counted in Google Analytics. */
enum class AppEvent {
    SITTING_STARTED,
    SITTING_FINISHED,
    SITTING_ENDED_SAVED,
    SITTING_ENDED_DELETED,
    SITTING_ADDED,
    SITTING_SHARED,
    ;

    /** The name shown in Firebase, e.g. `sitting_started`. */
    val eventName: String get() = name.lowercase()
}

/** Counts what people do in the app. [minutes] is time sat, for events that have one. */
fun interface Analytics {
    fun log(
        event: AppEvent,
        minutes: Long?,
    )
}

/** Whole minutes in [seconds] of time sat. */
fun minutesSat(seconds: Long): Long = seconds / SECONDS_PER_MINUTE

private const val SECONDS_PER_MINUTE = 60L
