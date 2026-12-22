package com.dalmia.anicca.ui.home

import androidx.compose.runtime.Immutable
import com.dalmia.anicca.domain.Achievement
import com.dalmia.anicca.domain.DayKind
import com.dalmia.anicca.domain.PausedSitting
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.domain.TimeOfDay
import com.dalmia.anicca.domain.User
import com.dalmia.anicca.domain.achievementsBySitting
import com.dalmia.anicca.domain.daysThisWeek
import com.dalmia.anicca.domain.formatSectionClock
import com.dalmia.anicca.domain.formatSittingDuration
import com.dalmia.anicca.domain.homeBubbleSize
import com.dalmia.anicca.domain.sittingTitle
import com.dalmia.anicca.domain.sittingWhen
import com.dalmia.anicca.domain.streakBannerText
import com.dalmia.anicca.domain.streakBannersBySitting
import com.dalmia.anicca.domain.timeOfDay
import com.dalmia.anicca.domain.weeklyStreak
import java.time.Instant
import java.time.ZoneId

/** How a day bubble is drawn. */
enum class BubbleStyle { SAT, TODAY_RING, EMPTY, FUTURE }

@Immutable
data class DayBubble(
    val size: Int,
    val style: BubbleStyle,
    val isToday: Boolean,
)

@Immutable
data class StreakCardState(
    val weeks: Int,
    val daysSat: Int,
    val days: List<DayBubble>,
)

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
    val streak: StreakCardState,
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
    zone: ZoneId,
): HomeState {
    val week = daysThisWeek(sittings, now, zone)
    val achievements = achievementsBySitting(sittings, zone)
    val banners = streakBannersBySitting(sittings, zone)
    return HomeState(
        initial = user?.initial().orEmpty(),
        photoUrl = user?.photoUrl,
        streak =
            StreakCardState(
                weeks = weeklyStreak(sittings, now, zone),
                daysSat = week.count { it.sat },
                days =
                    week.map { day ->
                        DayBubble(
                            size = homeBubbleSize(day),
                            style =
                                when {
                                    day.sat -> BubbleStyle.SAT
                                    day.kind == DayKind.TODAY -> BubbleStyle.TODAY_RING
                                    day.kind == DayKind.FUTURE -> BubbleStyle.FUTURE
                                    else -> BubbleStyle.EMPTY
                                },
                            isToday = day.kind == DayKind.TODAY,
                        )
                    },
            ),
        pausedTimeSat = paused?.let { formatSectionClock(it.timeSatSeconds) },
        cards =
            sittings.sortedByDescending { it.startedAt }.map {
                SittingCardState(
                    id = it.id,
                    whenLine = sittingWhen(it.startedAt, now, zone),
                    source = it.source,
                    title = sittingTitle(it.startedAt, zone),
                    time = formatSittingDuration(it.timeSatSeconds),
                    sky = timeOfDay(it.startedAt, zone),
                    parts =
                        Section.entries.mapNotNull { section ->
                            val seconds = it.partSeconds?.get(section) ?: 0
                            if (seconds > 0) section to formatSittingDuration(seconds) else null
                        },
                    achievements = achievements[it.id].orEmpty(),
                    streakBanner = banners[it.id]?.let(::streakBannerText),
                )
            },
    )
}

private fun User.initial(): String =
    (name.firstOrNull { it.isLetterOrDigit() } ?: email.firstOrNull { it.isLetterOrDigit() })
        ?.uppercase()
        .orEmpty()
