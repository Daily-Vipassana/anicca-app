package com.dalmia.anicca.ui.achievements

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.dalmia.anicca.domain.Achievement
import com.dalmia.anicca.domain.AchievementKind
import com.dalmia.anicca.domain.AchievementLook
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.achievement_back_after_break
import com.dalmia.anicca.shared.resources.achievement_every_day_week
import com.dalmia.anicca.shared.resources.achievement_first_hour
import com.dalmia.anicca.shared.resources.achievement_first_no_skips
import com.dalmia.anicca.shared.resources.achievement_first_sitting
import com.dalmia.anicca.shared.resources.achievement_first_two_hours
import com.dalmia.anicca.shared.resources.achievement_hours_10
import com.dalmia.anicca.shared.resources.achievement_hours_100
import com.dalmia.anicca.shared.resources.achievement_hours_1000
import com.dalmia.anicca.shared.resources.achievement_hours_50
import com.dalmia.anicca.shared.resources.achievement_hours_500
import com.dalmia.anicca.shared.resources.achievement_longest_anapana_ever
import com.dalmia.anicca.shared.resources.achievement_longest_anapana_month
import com.dalmia.anicca.shared.resources.achievement_longest_anapana_year
import com.dalmia.anicca.shared.resources.achievement_longest_ever
import com.dalmia.anicca.shared.resources.achievement_longest_metta_ever
import com.dalmia.anicca.shared.resources.achievement_longest_metta_month
import com.dalmia.anicca.shared.resources.achievement_longest_metta_year
import com.dalmia.anicca.shared.resources.achievement_longest_month
import com.dalmia.anicca.shared.resources.achievement_longest_vipassana_ever
import com.dalmia.anicca.shared.resources.achievement_longest_vipassana_month
import com.dalmia.anicca.shared.resources.achievement_longest_vipassana_year
import com.dalmia.anicca.shared.resources.achievement_longest_year
import com.dalmia.anicca.shared.resources.achievement_metta_hours_10
import com.dalmia.anicca.shared.resources.achievement_metta_hours_100
import com.dalmia.anicca.shared.resources.achievement_months_1
import com.dalmia.anicca.shared.resources.achievement_months_3
import com.dalmia.anicca.shared.resources.achievement_months_6
import com.dalmia.anicca.shared.resources.achievement_morning_and_evening
import com.dalmia.anicca.shared.resources.achievement_most_days_month
import com.dalmia.anicca.shared.resources.achievement_most_sittings_month
import com.dalmia.anicca.shared.resources.achievement_second_longest_month
import com.dalmia.anicca.shared.resources.achievement_sittings_100
import com.dalmia.anicca.shared.resources.achievement_sittings_1000
import com.dalmia.anicca.shared.resources.achievement_sittings_365
import com.dalmia.anicca.shared.resources.achievement_third_longest_month
import com.dalmia.anicca.shared.resources.achievement_twice_daily_week
import com.dalmia.anicca.shared.resources.achievement_years
import com.dalmia.anicca.shared.resources.achievements_count
import com.dalmia.anicca.shared.resources.achievements_more
import com.dalmia.anicca.shared.resources.achievements_title
import com.dalmia.anicca.shared.resources.ic_badge_bars
import com.dalmia.anicca.shared.resources.ic_badge_calendar
import com.dalmia.anicca.shared.resources.ic_badge_restart
import com.dalmia.anicca.shared.resources.ic_badge_star
import com.dalmia.anicca.shared.resources.ic_badge_sun_moon
import com.dalmia.anicca.shared.resources.ic_medal_bronze
import com.dalmia.anicca.shared.resources.ic_medal_bronze_round
import com.dalmia.anicca.shared.resources.ic_medal_gold
import com.dalmia.anicca.shared.resources.ic_medal_gold_round
import com.dalmia.anicca.shared.resources.ic_medal_silver
import com.dalmia.anicca.shared.resources.ic_medal_silver_round
import com.dalmia.anicca.ui.common.AppStrings
import com.dalmia.anicca.ui.common.pluralStringResource
import com.dalmia.anicca.ui.common.rememberAppStrings
import com.dalmia.anicca.ui.common.stringResource
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import com.dalmia.anicca.ui.theme.LightPalette
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** Test tags, also handy for Maestro. */
object AchievementTags {
    const val BADGE = "achievement-badge"
}

/** The name of an achievement, e.g. "Longest sitting this month". */
@Composable
fun Achievement.label(): String = label(rememberAppStrings())

/** The name of an achievement, e.g. "Longest sitting this month". */
fun Achievement.label(resources: AppStrings): String {
    val id =
        when (kind) {
            AchievementKind.LONGEST_MONTH -> Res.string.achievement_longest_month
            AchievementKind.LONGEST_YEAR -> Res.string.achievement_longest_year
            AchievementKind.LONGEST_EVER -> Res.string.achievement_longest_ever
            AchievementKind.LONGEST_ANAPANA_MONTH -> Res.string.achievement_longest_anapana_month
            AchievementKind.LONGEST_ANAPANA_YEAR -> Res.string.achievement_longest_anapana_year
            AchievementKind.LONGEST_ANAPANA_EVER -> Res.string.achievement_longest_anapana_ever
            AchievementKind.LONGEST_VIPASSANA_MONTH -> Res.string.achievement_longest_vipassana_month
            AchievementKind.LONGEST_VIPASSANA_YEAR -> Res.string.achievement_longest_vipassana_year
            AchievementKind.LONGEST_VIPASSANA_EVER -> Res.string.achievement_longest_vipassana_ever
            AchievementKind.LONGEST_METTA_MONTH -> Res.string.achievement_longest_metta_month
            AchievementKind.LONGEST_METTA_YEAR -> Res.string.achievement_longest_metta_year
            AchievementKind.LONGEST_METTA_EVER -> Res.string.achievement_longest_metta_ever
            AchievementKind.SECOND_LONGEST_MONTH -> Res.string.achievement_second_longest_month
            AchievementKind.THIRD_LONGEST_MONTH -> Res.string.achievement_third_longest_month
            AchievementKind.FIRST_SITTING -> Res.string.achievement_first_sitting
            AchievementKind.FIRST_HOUR -> Res.string.achievement_first_hour
            AchievementKind.FIRST_TWO_HOURS -> Res.string.achievement_first_two_hours
            AchievementKind.FIRST_NO_SKIPS -> Res.string.achievement_first_no_skips
            AchievementKind.MORNING_AND_EVENING -> Res.string.achievement_morning_and_evening
            AchievementKind.TWICE_DAILY_WEEK -> Res.string.achievement_twice_daily_week
            AchievementKind.EVERY_DAY_WEEK -> Res.string.achievement_every_day_week
            AchievementKind.MOST_DAYS_MONTH -> Res.string.achievement_most_days_month
            AchievementKind.MOST_SITTINGS_MONTH -> Res.string.achievement_most_sittings_month
            AchievementKind.HOURS_10 -> Res.string.achievement_hours_10
            AchievementKind.HOURS_50 -> Res.string.achievement_hours_50
            AchievementKind.HOURS_100 -> Res.string.achievement_hours_100
            AchievementKind.HOURS_500 -> Res.string.achievement_hours_500
            AchievementKind.HOURS_1000 -> Res.string.achievement_hours_1000
            AchievementKind.SITTINGS_100 -> Res.string.achievement_sittings_100
            AchievementKind.SITTINGS_365 -> Res.string.achievement_sittings_365
            AchievementKind.SITTINGS_1000 -> Res.string.achievement_sittings_1000
            AchievementKind.METTA_HOURS_10 -> Res.string.achievement_metta_hours_10
            AchievementKind.METTA_HOURS_100 -> Res.string.achievement_metta_hours_100
            AchievementKind.BACK_AFTER_BREAK -> Res.string.achievement_back_after_break
            AchievementKind.MONTHS_1 -> Res.string.achievement_months_1
            AchievementKind.MONTHS_3 -> Res.string.achievement_months_3
            AchievementKind.MONTHS_6 -> Res.string.achievement_months_6
            AchievementKind.YEARS -> return resources.getQuantityString(Res.plurals.achievement_years, years, years)
        }
    return resources.getString(id)
}

/** The number drawn on a badge: a total ("100h"), or months or years on a calendar. */
private fun Achievement.number(): String? =
    when (kind) {
        AchievementKind.HOURS_10, AchievementKind.METTA_HOURS_10 -> {
            "10h"
        }

        AchievementKind.HOURS_50 -> {
            "50h"
        }

        AchievementKind.HOURS_100, AchievementKind.METTA_HOURS_100 -> {
            "100h"
        }

        AchievementKind.HOURS_500 -> {
            "500h"
        }

        AchievementKind.HOURS_1000 -> {
            "1000h"
        }

        AchievementKind.SITTINGS_100 -> {
            "100"
        }

        AchievementKind.SITTINGS_365 -> {
            "365"
        }

        AchievementKind.SITTINGS_1000 -> {
            "1000"
        }

        AchievementKind.MONTHS_1 -> {
            "1"
        }

        AchievementKind.MONTHS_3 -> {
            "3"
        }

        AchievementKind.MONTHS_6 -> {
            "6"
        }

        AchievementKind.YEARS -> {
            "$years"
        }

        else -> {
            null
        }
    }

/** The 1st, 2nd or 3rd badge art: the whole badge with its ribbon below, or the round part only. */
private fun AchievementLook.medal(whole: Boolean): DrawableResource? =
    when (this) {
        AchievementLook.GOLD -> if (whole) Res.drawable.ic_medal_gold else Res.drawable.ic_medal_gold_round
        AchievementLook.SILVER -> if (whole) Res.drawable.ic_medal_silver else Res.drawable.ic_medal_silver_round
        AchievementLook.BRONZE -> if (whole) Res.drawable.ic_medal_bronze else Res.drawable.ic_medal_bronze_round
        else -> null
    }

// Every badge is drawn in a 72 × 72 box, as in the mockup, and scaled to its size.
private const val DRAWING = 72f

/**
 * One achievement badge: the 1st, 2nd or 3rd badge art, or a round badge with an icon.
 * [whole] draws the 1st, 2nd and 3rd badges with their ribbon (the list on the session screen); rows show the round part.
 */
@Composable
fun Badge(
    achievement: Achievement,
    size: Dp,
    modifier: Modifier = Modifier,
    whole: Boolean = false,
) {
    val look = achievement.kind.look

    fun part(units: Float) = size * (units / DRAWING)
    val medal = look.medal(whole)
    if (medal != null) {
        // Same width as the round badges' circle; the whole badge is taller, its ribbon hangs below.
        Image(
            painterResource(medal),
            contentDescription = null,
            modifier = modifier.width(size).padding(horizontal = part(5f)).testTag(AchievementTags.BADGE),
        )
        return
    }
    Box(modifier.size(size).testTag(AchievementTags.BADGE)) {
        Canvas(Modifier.matchParentSize()) {
            val unit = this.size.width / DRAWING
            val center = Offset(36 * unit, 36 * unit)
            val radius = 31 * unit
            drawCircle(AppColors.MedalFill, radius, center)
            drawCircle(AppColors.MedalBorder, radius, center, style = Stroke(3 * unit))
        }
        Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
            val number = achievement.number()
            when (look) {
                AchievementLook.GOLD, AchievementLook.SILVER, AchievementLook.BRONZE -> {}

                AchievementLook.FIRST -> {
                    BadgeIcon(Res.drawable.ic_badge_star, part(32f))
                }

                AchievementLook.SHOWING_UP -> {
                    BadgeIcon(Res.drawable.ic_badge_sun_moon, part(38f))
                }

                AchievementLook.COMEBACK -> {
                    BadgeIcon(Res.drawable.ic_badge_restart, part(40f))
                }

                AchievementLook.TOTAL -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BadgeIcon(Res.drawable.ic_badge_bars, part(22f))
                        BadgeText(number.orEmpty(), part(16f), LightPalette.ink) // same in both themes: on a light disc
                    }
                }

                AchievementLook.ANNIVERSARY -> {
                    BadgeIcon(Res.drawable.ic_badge_calendar, part(36f))
                    BadgeText(number.orEmpty(), part(14f), AppColors.Accent, Modifier.offset(y = part(5f)))
                }
            }
        }
    }
}

@Composable
private fun BadgeIcon(
    icon: DrawableResource,
    size: Dp,
) {
    Icon(
        painterResource(icon),
        contentDescription = null,
        tint = LightPalette.ink, // same in both themes: on a light disc
        modifier = Modifier.size(size),
    )
}

/** Text that grows with the badge, not with the phone's font size, so it always fits the circle. */
@Composable
private fun BadgeText(
    text: String,
    height: Dp,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val fontSize = with(LocalDensity.current) { height.toSp() }
    Text(
        text,
        style = AppType.Title.copy(fontSize = fontSize, lineHeight = fontSize, fontWeight = FontWeight.Bold),
        color = color,
        modifier = modifier,
    )
}

/** How many badges a row shows before "+N". */
private const val MAX_SHOWN = 3

/**
 * "Achievements", then up to three badges overlapping (first on top), then "+N" for the rest.
 * With one badge, its name follows it. [onShareImage] draws it in white for the share image.
 */
@Composable
fun BadgeRow(
    achievements: List<Achievement>,
    size: Dp,
    modifier: Modifier = Modifier,
    onShareImage: Boolean = false,
) {
    val text = if (onShareImage) AppColors.DarkText else AppColors.Ink
    val outline = if (onShareImage) AppColors.DarkText else AppColors.Surface
    val chip = if (onShareImage) AppColors.DarkText else AppColors.Background
    val count = pluralStringResource(Res.plurals.achievements_count, achievements.size, achievements.size)
    val shown = achievements.take(MAX_SHOWN)
    val more = achievements.size - shown.size
    val ring = size + AppSize.BadgeOutline * 2
    val step = ring - size / 4
    Column(modifier) {
        Text(
            stringResource(Res.string.achievements_title),
            style = if (onShareImage) AppType.Meta.copy(fontWeight = FontWeight.SemiBold) else AppType.Meta,
            color = text,
        )
        Spacer(Modifier.height(if (onShareImage) AppSpace.SM else AppSpace.XS))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.semantics { contentDescription = count }) {
                // Drawn last to first, so the first badge sits on top.
                if (more > 0) {
                    Box(
                        Modifier
                            .padding(start = step * shown.size)
                            .clip(AppShape.Pill)
                            .background(outline)
                            .padding(AppSize.BadgeOutline)
                            .height(size)
                            .widthIn(min = size + size / 4)
                            .clip(AppShape.Pill)
                            .background(chip)
                            .padding(start = size / 4),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            stringResource(Res.string.achievements_more, more),
                            style = AppType.Meta.copy(fontWeight = FontWeight.Bold),
                            color = AppColors.Ink,
                        )
                    }
                }
                shown.indices.reversed().forEach { index ->
                    Box(
                        Modifier
                            .padding(start = step * index)
                            .size(ring)
                            .clip(AppShape.Pill)
                            .background(outline),
                        contentAlignment = Alignment.Center,
                    ) {
                        Badge(shown[index], size)
                    }
                }
            }
            achievements.singleOrNull()?.let {
                Spacer(Modifier.width(AppSpace.SM))
                Text(
                    it.label(),
                    style = if (onShareImage) AppType.Title else AppType.Label.copy(fontWeight = FontWeight.SemiBold),
                    color = text,
                )
            }
        }
    }
}
