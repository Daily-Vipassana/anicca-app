package com.dalmia.anicca.ui.home

import android.content.res.Resources
import androidx.compose.runtime.Immutable
import com.dalmia.anicca.domain.Achievement
import com.dalmia.anicca.domain.PausedSitting
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.domain.StreakWeek
import com.dalmia.anicca.domain.TimeOfDay
import com.dalmia.anicca.domain.User
import com.dalmia.anicca.domain.achievementsBySitting
import com.dalmia.anicca.domain.formatSectionClock
import com.dalmia.anicca.domain.formatSittingDuration
import com.dalmia.anicca.domain.partOfDay
import com.dalmia.anicca.domain.streakBannersBySitting
import com.dalmia.anicca.domain.streakWeek
import com.dalmia.anicca.domain.timeOfDay
import com.dalmia.anicca.ui.common.durationUnits
import com.dalmia.anicca.ui.common.sittingWhen
import com.dalmia.anicca.ui.common.streakBanner
import com.dalmia.anicca.ui.common.title
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

@Immutable
data class SittingCardState(
    val id: String,
    val whenLine: String,
    /** Whether it was tracked in the app or added manually, shown after [whenLine]. */
    val source: SittingSource,
    val title: String,
    val time: String,
    val sky: TimeOfDay,
    /** Time in each part sat, e.g. Anapana to "10m", in sitting order. Empty when the parts are not known. */
    val parts: List<Pair<Section, String>> = emptyList(),
    /** Every badge this sitting earned, in the order shown. */
    val achievements: List<Achievement> = emptyList(),
    /** "10 week streak" on the first sitting of a milestone week, else null. */
    val streakBanner: String? = null,
)

@Immutable
data class HomeState(
    /** The letter in the avatar circle. */
    val initial: String,
    /** The Google photo, or null to show only the letter. */
    val photoUrl: String?,
    val streak: StreakWeek,
    /** "6:40", or null when nothing is paused. */
    val pausedTimeSat: String?,
    /** Newest first. */
    val cards: List<SittingCardState>,
)

/** Turns saved data into what Home shows. All rules come from `domain`. */
fun homeState(
    sittings: List<Sitting>,
    paused: PausedSitting?,
    user: User?,
    now: Instant,
    zone: TimeZone,
    res: Resources,
): HomeState {
    val units = durationUnits(res)
    val achievements = achievementsBySitting(sittings, zone)
    val banners = streakBannersBySitting(sittings, zone)
    return HomeState(
        initial = user?.initial().orEmpty(),
        photoUrl = user?.photoUrl,
        streak = streakWeek(sittings, now, zone),
        pausedTimeSat = paused?.let { formatSectionClock(it.timeSatSeconds) },
        cards =
            sittings.sortedByDescending { it.startedAt }.map {
                SittingCardState(
                    id = it.id,
                    whenLine = sittingWhen(res, it.startedAt, now, zone),
                    source = it.source,
                    title = partOfDay(it.startedAt, zone).title(res),
                    time = formatSittingDuration(it.timeSatSeconds, units),
                    sky = timeOfDay(it.startedAt, zone),
                    parts =
                        Section.entries.mapNotNull { section ->
                            val seconds = it.partSeconds?.get(section) ?: 0
                            if (seconds > 0) section to formatSittingDuration(seconds, units) else null
                        },
                    achievements = achievements[it.id].orEmpty(),
                    streakBanner = banners[it.id]?.let { weeks -> streakBanner(res, weeks) },
                )
            },
    )
}

private fun User.initial(): String =
    (name.firstOrNull { it.isLetterOrDigit() } ?: email.firstOrNull { it.isLetterOrDigit() })
        ?.uppercase()
        .orEmpty()
