package com.dalmia.anicca.domain

/**
 * Formats a sitting length for cards and stats, e.g. "1h", "1h 15m", "45m", "30m 52s", "45s".
 * Hours drop the seconds; under an hour shows minutes and seconds. Zero parts are left out.
 */
fun formatSittingDuration(totalSeconds: Long): String {
    require(totalSeconds >= 0) { "Duration cannot be negative" }
    val hours = totalSeconds / SECONDS_PER_HOUR
    val minutes = (totalSeconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE
    val seconds = totalSeconds % SECONDS_PER_MINUTE
    return when {
        hours > 0 -> if (minutes > 0) "${hours}h ${minutes}m" else "${hours}h"
        minutes > 0 -> if (seconds > 0) "${minutes}m ${seconds}s" else "${minutes}m"
        else -> "${seconds}s"
    }
}

private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3_600L

/** The big timer on the player: minutes and seconds, minutes always two digits and past 60 if needed, e.g. "03:10", "61:00". */
fun formatTimer(totalSeconds: Long): String {
    require(totalSeconds >= 0) { "Duration cannot be negative" }
    return "${twoDigits(totalSeconds / SECONDS_PER_MINUTE)}:${twoDigits(totalSeconds % SECONDS_PER_MINUTE)}"
}

/** A section's elapsed or total time on the player, e.g. "3:10", "45:00". */
fun formatSectionClock(totalSeconds: Long): String {
    require(totalSeconds >= 0) { "Duration cannot be negative" }
    return "${totalSeconds / SECONDS_PER_MINUTE}:${twoDigits(totalSeconds % SECONDS_PER_MINUTE)}"
}

private fun twoDigits(value: Long) = value.toString().padStart(2, '0')
