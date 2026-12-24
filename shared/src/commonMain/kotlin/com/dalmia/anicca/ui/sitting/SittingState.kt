package com.dalmia.anicca.ui.sitting

import androidx.compose.runtime.Immutable
import com.dalmia.anicca.domain.Achievement
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.TimeOfDay
import com.dalmia.anicca.domain.achievementsBySitting
import com.dalmia.anicca.domain.formatSittingDuration
import com.dalmia.anicca.domain.streakBannersBySitting
import com.dalmia.anicca.domain.timeOfDay
import com.dalmia.anicca.ui.common.AppStrings
import com.dalmia.anicca.ui.common.displayName
import com.dalmia.anicca.ui.common.durationUnits
import com.dalmia.anicca.ui.common.sittingWhen
import com.dalmia.anicca.ui.common.streakBanner
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/** What the sitting screen and the share card show. */
@Immutable
data class SittingState(
    val whenLine: String,
    /** The name the person gave it, else the default name. */
    val title: String,
    val sky: TimeOfDay,
    val time: String,
    /** "10 week streak" on the first sitting of a milestone week, else null. */
    val streakBanner: String? = null,
    /** Every badge this sitting earned, in the order shown. */
    val achievements: List<Achievement> = emptyList(),
    /** Seconds sat in each part, in sitting order, leaving out parts with no time. Empty when not known. */
    val parts: List<Pair<Section, Long>> = emptyList(),
    /** What the person wrote about it, or null. */
    val note: String? = null,
)

/** Turns one saved sitting (and all the others, for the streak banner and achievements) into what the screen shows. */
fun sittingState(
    sitting: Sitting,
    all: List<Sitting>,
    now: Instant,
    zone: TimeZone,
    res: AppStrings,
): SittingState =
    SittingState(
        whenLine = sittingWhen(res, sitting.startedAt, now, zone),
        title = sitting.displayName(res, zone),
        note = sitting.note,
        sky = timeOfDay(sitting.startedAt, zone),
        time = formatSittingDuration(sitting.timeSatSeconds, durationUnits(res)),
        streakBanner = streakBannersBySitting(all, zone)[sitting.id]?.let { streakBanner(res, it) },
        achievements = achievementsBySitting(all, zone)[sitting.id].orEmpty(),
        parts =
            Section.entries.mapNotNull { section ->
                sitting.partSeconds?.get(section)?.takeIf { it > 0 }?.let {
                    section to
                        it
                }
            },
    )
