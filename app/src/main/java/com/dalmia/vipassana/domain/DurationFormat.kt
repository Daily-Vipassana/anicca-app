package com.dalmia.vipassana.domain

/**
 * Formats a sitting length for cards and stats, e.g. "1h 0m", "30m 52s", "45s".
 * Hours drop the seconds; under an hour shows minutes and seconds.
 */
fun formatSittingDuration(totalSeconds: Long): String {
    require(totalSeconds >= 0) { "Duration cannot be negative" }
    val hours = totalSeconds / SECONDS_PER_HOUR
    val minutes = (totalSeconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE
    val seconds = totalSeconds % SECONDS_PER_MINUTE
    return when {
        hours > 0 -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes}m ${seconds}s"
        else -> "${seconds}s"
    }
}

private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3_600L
