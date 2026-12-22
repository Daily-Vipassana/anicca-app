package com.dalmia.anicca.domain

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** Part of the day a session started in, local time. Sets a sitting's title, and the share image's headline and colours. */
enum class PartOfDay { MORNING, AFTERNOON, EVENING, NIGHT }

/** The colours of the share image: one per part of day, plus deep green (gold longest medal). */
enum class ShareTheme { DAWN, DAY, DUSK, NIGHT, DEEP }

/**
 * What the share image says, e.g. DAWN, "Morning Vipassana", "1h", "🔥 6 week streak".
 * A streak milestone has [streakBanner] (e.g. "10 week streak") in place of [line].
 */
data class ShareImage(
    val theme: ShareTheme,
    val headline: String,
    val time: String,
    val line: String?,
    val achievements: List<Achievement>,
    val streakBanner: String? = null,
)

/** Morning 04:00–11:59, Afternoon 12:00–15:59, Evening 16:00–19:59, Night 20:00–03:59. */
fun partOfDay(
    startedAt: Instant,
    zone: ZoneId,
): PartOfDay {
    val time = startedAt.atZone(zone).toLocalTime()
    return when {
        time < MORNING_STARTS -> PartOfDay.NIGHT
        time < AFTERNOON_STARTS -> PartOfDay.MORNING
        time < EVENING_STARTS -> PartOfDay.AFTERNOON
        time < NIGHT_STARTS -> PartOfDay.EVENING
        else -> PartOfDay.NIGHT
    }
}

/** "1h", "45m", "1h 15m": no zero parts, and seconds only under a minute ("34s"). */
fun formatShareTime(totalSeconds: Long): String {
    require(totalSeconds >= 0) { "Duration cannot be negative" }
    if (totalSeconds < SECONDS_PER_MINUTE) return "${totalSeconds}s"
    val totalMinutes = totalSeconds / SECONDS_PER_MINUTE
    val hours = totalMinutes / MINUTES_PER_HOUR
    val minutes = totalMinutes % MINUTES_PER_HOUR
    return when {
        hours == 0L -> "${minutes}m"
        minutes == 0L -> "${hours}h"
        else -> "${hours}h ${minutes}m"
    }
}

/** The share image for [sitting], given every sitting. Later sittings do not change it. */
fun shareImage(
    sitting: Sitting,
    all: List<Sitting>,
    zone: ZoneId,
): ShareImage {
    val withThis = all.filterNot { it.id == sitting.id } + sitting
    val upToThis = withThis.filter { it.startedAt <= sitting.startedAt }
    val achievements = achievementsBySitting(withThis, zone)[sitting.id].orEmpty()
    // Every gold badge is a longest one.
    val goldLongest = achievements.any { it.kind.look == AchievementLook.GOLD }
    val part = partOfDay(sitting.startedAt, zone)
    val bannerWeeks = streakBannersBySitting(withThis, zone)[sitting.id]
    return ShareImage(
        theme = if (goldLongest) ShareTheme.DEEP else part.theme(),
        headline = part.headline(),
        time = formatShareTime(sitting.timeSatSeconds),
        line =
            if (bannerWeeks == null) {
                shareLine(weeklyStreak(upToThis, sitting.startedAt, zone), upToThis.size)
            } else {
                null
            },
        achievements = achievements,
        streakBanner = bannerWeeks?.let(::streakBannerText),
    )
}

/** The streak, or with no streak the sessions so far. */
internal fun shareLine(
    streakWeeks: Int,
    sessionsSoFar: Int,
): String = if (streakWeeks >= 1) "🔥 $streakWeeks week streak" else "$sessionsSoFar sessions so far"

private fun PartOfDay.headline(): String =
    when (this) {
        PartOfDay.MORNING -> "Morning Vipassana"
        PartOfDay.AFTERNOON -> "Afternoon Vipassana"
        PartOfDay.EVENING -> "Evening Vipassana"
        PartOfDay.NIGHT -> "Night Vipassana"
    }

private fun PartOfDay.theme(): ShareTheme =
    when (this) {
        PartOfDay.MORNING -> ShareTheme.DAWN
        PartOfDay.AFTERNOON -> ShareTheme.DAY
        PartOfDay.EVENING -> ShareTheme.DUSK
        PartOfDay.NIGHT -> ShareTheme.NIGHT
    }

private val MORNING_STARTS = LocalTime.of(4, 0)
private val AFTERNOON_STARTS = LocalTime.of(12, 0)
private val EVENING_STARTS = LocalTime.of(16, 0)
private val NIGHT_STARTS = LocalTime.of(20, 0)

private const val SECONDS_PER_MINUTE = 60L
private const val MINUTES_PER_HOUR = 60L
