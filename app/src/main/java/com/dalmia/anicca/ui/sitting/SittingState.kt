package com.dalmia.anicca.ui.sitting

import androidx.compose.runtime.Immutable
import com.dalmia.anicca.domain.Achievement
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.TimeOfDay
import com.dalmia.anicca.domain.achievementsBySitting
import com.dalmia.anicca.domain.formatSittingDuration
import com.dalmia.anicca.domain.sittingTitle
import com.dalmia.anicca.domain.sittingWhen
import com.dalmia.anicca.domain.timeOfDay
import com.dalmia.anicca.domain.weeklyStreak
import java.time.Instant
import java.time.ZoneId

/** What the sitting screen and the share card show. */
@Immutable
data class SittingState(
    val whenLine: String,
    val title: String,
    val sky: TimeOfDay,
    val time: String,
    val streakWeeks: Int,
    /** Every badge this sitting earned, in the order shown. */
    val achievements: List<Achievement> = emptyList(),
    /** Seconds sat in each part, in sitting order, leaving out parts with no time. Empty when not known. */
    val parts: List<Pair<Section, Long>> = emptyList(),
)

/** Turns one saved sitting (and all the others, for streak and achievements) into what the screen shows. */
fun sittingState(
    sitting: Sitting,
    all: List<Sitting>,
    now: Instant,
    zone: ZoneId,
): SittingState =
    SittingState(
        whenLine = sittingWhen(sitting.startedAt, now, zone),
        title = sittingTitle(sitting.startedAt, zone),
        sky = timeOfDay(sitting.startedAt, zone),
        time = formatSittingDuration(sitting.timeSatSeconds),
        streakWeeks = weeklyStreak(all, now, zone),
        achievements = achievementsBySitting(all, zone)[sitting.id].orEmpty(),
        parts =
            Section.entries.mapNotNull { section ->
                sitting.partSeconds?.get(section)?.takeIf { it > 0 }?.let {
                    section to
                        it
                }
            },
    )
