package com.dalmia.anicca.domain

import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Part of the day a session started in, local time. Sets a sitting's title, and the share image's headline and colours. */
enum class PartOfDay { MORNING, AFTERNOON, EVENING, NIGHT }

/** The colours of the share image: one per part of day, plus deep green (gold longest medal). */
enum class ShareTheme { DAWN, DAY, DUSK, NIGHT, DEEP }

/** What the share image shows: e.g. DAWN, "Morning Vipassana" (from [part]), the time sat, the badges, the streak. */
data class ShareImage(
    val theme: ShareTheme,
    val part: PartOfDay,
    val timeSatSeconds: Long,
    val achievements: List<Achievement>,
    /** The weekly streak at this sitting, in weeks. Null with no streak. */
    val streakWeeks: Int?,
)

/** Morning 04:00–11:59, Afternoon 12:00–15:59, Evening 16:00–19:59, Night 20:00–03:59. */
fun partOfDay(
    startedAt: Instant,
    zone: TimeZone,
): PartOfDay {
    val time = startedAt.toLocalDateTime(zone).time
    return when {
        time < MORNING_STARTS -> PartOfDay.NIGHT
        time < AFTERNOON_STARTS -> PartOfDay.MORNING
        time < EVENING_STARTS -> PartOfDay.AFTERNOON
        time < NIGHT_STARTS -> PartOfDay.EVENING
        else -> PartOfDay.NIGHT
    }
}

/** "1h", "45m", "1h 15m": no zero parts, and seconds only under a minute ("34s"). */
fun formatShareTime(
    totalSeconds: Long,
    units: DurationUnits,
): String {
    require(totalSeconds >= 0) { "Duration cannot be negative" }
    if (totalSeconds < SECONDS_PER_MINUTE) return units.seconds(totalSeconds)
    val totalMinutes = totalSeconds / SECONDS_PER_MINUTE
    val hours = totalMinutes / MINUTES_PER_HOUR
    val minutes = totalMinutes % MINUTES_PER_HOUR
    return when {
        hours == 0L -> units.minutes(minutes)
        minutes == 0L -> units.hours(hours)
        else -> "${units.hours(hours)} ${units.minutes(minutes)}"
    }
}

/** The share image for [sitting], given every sitting. Later sittings do not change it. */
fun shareImage(
    sitting: Sitting,
    all: List<Sitting>,
    zone: TimeZone,
): ShareImage {
    val withThis = all.filterNot { it.id == sitting.id } + sitting
    val upToThis = withThis.filter { it.startedAt <= sitting.startedAt }
    val achievements = achievementsBySitting(withThis, zone)[sitting.id].orEmpty()
    // Every gold badge is a longest one.
    val goldLongest = achievements.any { it.kind.look == AchievementLook.GOLD }
    val part = partOfDay(sitting.startedAt, zone)
    val streakWeeks = weeklyStreak(upToThis, sitting.startedAt, zone)
    return ShareImage(
        theme = if (goldLongest) ShareTheme.DEEP else part.theme(),
        part = part,
        timeSatSeconds = sitting.timeSatSeconds,
        achievements = achievements,
        streakWeeks = streakWeeks.takeIf { it > 0 },
    )
}

private fun PartOfDay.theme(): ShareTheme =
    when (this) {
        PartOfDay.MORNING -> ShareTheme.DAWN
        PartOfDay.AFTERNOON -> ShareTheme.DAY
        PartOfDay.EVENING -> ShareTheme.DUSK
        PartOfDay.NIGHT -> ShareTheme.NIGHT
    }

private val MORNING_STARTS = LocalTime(4, 0)
private val AFTERNOON_STARTS = LocalTime(12, 0)
private val EVENING_STARTS = LocalTime(16, 0)
private val NIGHT_STARTS = LocalTime(20, 0)

private const val SECONDS_PER_MINUTE = 60L
private const val MINUTES_PER_HOUR = 60L
