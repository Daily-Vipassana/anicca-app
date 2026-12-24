package com.dalmia.anicca.domain

import kotlinx.datetime.LocalTime
import kotlin.time.Instant

/** The parts of a sitting, in order. */
enum class Section { ANAPANA, VIPASSANA, METTA }

enum class SittingSource { PLAYER, MANUAL }

/** One finished sitting. Morning/evening, week and medals are derived, never stored. */
data class Sitting(
    val id: String,
    val startedAt: Instant,
    val timeSatSeconds: Long,
    val source: SittingSource,
    /** Whether it started with Anapana. Null for a sitting added by hand. */
    val startWithAnapana: Boolean? = null,
    /**
     * Seconds sat in each part, one entry per part of the plan (0 if not reached).
     * Null when not known: added by hand, duration edited, or saved before parts were counted.
     */
    val partSeconds: Map<Section, Long>? = null,
    /**
     * Whether a timed sitting ran every part to the end, with no skip.
     * Null when not known: added by hand, or saved before this was kept.
     */
    val noSkips: Boolean? = null,
    /** The name the person gave it. Null shows the default name from the start time ("Morning Sitting"). */
    val name: String? = null,
    /** What the person wrote about how it went. Null when they wrote nothing. */
    val note: String? = null,
)

/** The signed-in person. */
data class User(
    val id: String,
    val name: String,
    val email: String,
    val photoUrl: String? = null,
)

data class Reminder(
    val enabled: Boolean,
    val time: LocalTime,
)

data class ReminderSettings(
    val morning: Reminder = Reminder(enabled = true, time = LocalTime(6, 0)),
    val evening: Reminder = Reminder(enabled = true, time = LocalTime(19, 0)),
)
