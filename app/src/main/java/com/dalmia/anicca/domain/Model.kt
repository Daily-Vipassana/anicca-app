package com.dalmia.anicca.domain

import java.time.Instant
import java.time.LocalTime

/** Which of the 4 recordings: picked with the two switches on the Sit screen. */
data class RecordingChoice(
    val startWithAnapana: Boolean,
    val briefInstructions: Boolean,
)

/** The parts of a recording, in playing order. */
enum class Section { ANAPANA, VIPASSANA, METTA }

enum class SittingSource { PLAYER, MANUAL }

/** One finished sitting. Morning/evening, week and medals are derived, never stored. */
data class Sitting(
    val id: String,
    val startedAt: Instant,
    val timeSatSeconds: Long,
    val source: SittingSource,
    /** Null for a sitting added by hand. */
    val recording: RecordingChoice? = null,
)

/** A sitting paused and left; at most one exists. */
data class PausedSitting(
    val startedAt: Instant,
    val recording: RecordingChoice,
    val positionMs: Long,
    val timeSatSeconds: Long,
    val skippedSections: Set<Section> = emptySet(),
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
    val morning: Reminder = Reminder(enabled = true, time = LocalTime.of(6, 0)),
    val evening: Reminder = Reminder(enabled = true, time = LocalTime.of(19, 0)),
)
