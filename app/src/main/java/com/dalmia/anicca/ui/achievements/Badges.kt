package com.dalmia.anicca.ui.achievements

import android.content.res.Resources
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.Achievement
import com.dalmia.anicca.domain.AchievementKind
import com.dalmia.anicca.domain.AchievementLook
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType

/** Test tags, also handy for Maestro. */
object AchievementTags {
    const val BADGE = "achievement-badge"
}

/** The name of an achievement, e.g. "Longest sitting this month". */
@Composable
fun Achievement.label(): String = label(LocalResources.current)

/** The name of an achievement, e.g. "Longest sitting this month". */
fun Achievement.label(resources: Resources): String {
    val id =
        when (kind) {
            AchievementKind.LONGEST_MONTH -> R.string.achievement_longest_month
            AchievementKind.LONGEST_YEAR -> R.string.achievement_longest_year
            AchievementKind.LONGEST_EVER -> R.string.achievement_longest_ever
            AchievementKind.LONGEST_ANAPANA_MONTH -> R.string.achievement_longest_anapana_month
            AchievementKind.LONGEST_ANAPANA_YEAR -> R.string.achievement_longest_anapana_year
            AchievementKind.LONGEST_ANAPANA_EVER -> R.string.achievement_longest_anapana_ever
            AchievementKind.LONGEST_VIPASSANA_MONTH -> R.string.achievement_longest_vipassana_month
            AchievementKind.LONGEST_VIPASSANA_YEAR -> R.string.achievement_longest_vipassana_year
            AchievementKind.LONGEST_VIPASSANA_EVER -> R.string.achievement_longest_vipassana_ever
            AchievementKind.LONGEST_METTA_MONTH -> R.string.achievement_longest_metta_month
            AchievementKind.LONGEST_METTA_YEAR -> R.string.achievement_longest_metta_year
            AchievementKind.LONGEST_METTA_EVER -> R.string.achievement_longest_metta_ever
            AchievementKind.SECOND_LONGEST_MONTH -> R.string.achievement_second_longest_month
            AchievementKind.THIRD_LONGEST_MONTH -> R.string.achievement_third_longest_month
            AchievementKind.FIRST_SITTING -> R.string.achievement_first_sitting
            AchievementKind.FIRST_HOUR -> R.string.achievement_first_hour
            AchievementKind.FIRST_TWO_HOURS -> R.string.achievement_first_two_hours
            AchievementKind.FIRST_NO_SKIPS -> R.string.achievement_first_no_skips
            AchievementKind.MORNING_AND_EVENING -> R.string.achievement_morning_and_evening
            AchievementKind.TWICE_DAILY_WEEK -> R.string.achievement_twice_daily_week
            AchievementKind.EVERY_DAY_WEEK -> R.string.achievement_every_day_week
            AchievementKind.MOST_DAYS_MONTH -> R.string.achievement_most_days_month
            AchievementKind.MOST_SITTINGS_MONTH -> R.string.achievement_most_sittings_month
            AchievementKind.HOURS_10 -> R.string.achievement_hours_10
            AchievementKind.HOURS_50 -> R.string.achievement_hours_50
            AchievementKind.HOURS_100 -> R.string.achievement_hours_100
            AchievementKind.HOURS_500 -> R.string.achievement_hours_500
            AchievementKind.HOURS_1000 -> R.string.achievement_hours_1000
            AchievementKind.SITTINGS_100 -> R.string.achievement_sittings_100
            AchievementKind.SITTINGS_365 -> R.string.achievement_sittings_365
            AchievementKind.SITTINGS_1000 -> R.string.achievement_sittings_1000
            AchievementKind.METTA_HOURS_10 -> R.string.achievement_metta_hours_10
            AchievementKind.METTA_HOURS_100 -> R.string.achievement_metta_hours_100
            AchievementKind.BACK_AFTER_BREAK -> R.string.achievement_back_after_break
            AchievementKind.MONTHS_1 -> R.string.achievement_months_1
            AchievementKind.MONTHS_3 -> R.string.achievement_months_3
            AchievementKind.MONTHS_6 -> R.string.achievement_months_6
            AchievementKind.YEARS -> return resources.getQuantityString(R.plurals.achievement_years, years, years)
        }
    return resources.getString(id)
}

/** The number drawn on a badge: 1, 2 or 3 on a medal, a total ("100h"), or months or years on a calendar. */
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
            when (kind.look) {
                AchievementLook.GOLD -> "1"
                AchievementLook.SILVER -> "2"
                AchievementLook.BRONZE -> "3"
                else -> null
            }
        }
    }

private val MEDALS = setOf(AchievementLook.GOLD, AchievementLook.SILVER, AchievementLook.BRONZE)

/** Disc and border colours. */
private fun AchievementLook.colors(): Pair<Color, Color> =
    when (this) {
        AchievementLook.GOLD -> AppColors.MedalGold to AppColors.MedalGoldBorder
        AchievementLook.SILVER -> AppColors.MedalSilver to AppColors.MedalSilverBorder
        AchievementLook.BRONZE -> AppColors.MedalBronze to AppColors.MedalBronzeBorder
        else -> AppColors.MedalFill to AppColors.MedalBorder
    }

// Every badge is drawn in a 72 × 72 box, as in the mockup, and scaled to its size.
private const val DRAWING = 72f

/**
 * One achievement badge: a gold, silver or bronze medal with its number, or a round badge with an icon.
 * [showRibbon] adds the ribbon above a medal (the list on the sitting screen); small rows leave it off.
 */
@Composable
fun Badge(
    achievement: Achievement,
    size: Dp,
    modifier: Modifier = Modifier,
    showRibbon: Boolean = false,
) {
    val look = achievement.kind.look
    val ribbon = showRibbon && look in MEDALS
    val (fill, border) = look.colors()

    fun part(units: Float) = size * (units / DRAWING)
    Box(modifier.size(size).testTag(AchievementTags.BADGE)) {
        Canvas(Modifier.matchParentSize()) {
            val unit = this.size.width / DRAWING
            val center = Offset(36 * unit, (if (ribbon) 44 else 36) * unit)
            val radius = (if (ribbon) 24 else 31) * unit
            if (ribbon) drawPath(ribbonPath(unit), AppColors.Accent)
            drawCircle(fill, radius, center)
            drawCircle(border, radius, center, style = Stroke(3 * unit))
        }
        Box(
            Modifier.matchParentSize().offset(y = if (ribbon) part(8f) else part(0f)),
            contentAlignment = Alignment.Center,
        ) {
            val number = achievement.number()
            when (look) {
                AchievementLook.GOLD, AchievementLook.SILVER, AchievementLook.BRONZE -> {
                    BadgeText(number.orEmpty(), part(if (ribbon) 22f else 26f), AppColors.Ink)
                }

                AchievementLook.FIRST -> {
                    BadgeIcon(R.drawable.ic_badge_star, part(32f))
                }

                AchievementLook.SHOWING_UP -> {
                    BadgeIcon(R.drawable.ic_badge_sun_moon, part(38f))
                }

                AchievementLook.COMEBACK -> {
                    BadgeIcon(R.drawable.ic_badge_restart, part(40f))
                }

                AchievementLook.TOTAL -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BadgeIcon(R.drawable.ic_badge_bars, part(22f))
                        BadgeText(number.orEmpty(), part(16f), AppColors.Ink)
                    }
                }

                AchievementLook.ANNIVERSARY -> {
                    BadgeIcon(R.drawable.ic_badge_calendar, part(36f))
                    BadgeText(number.orEmpty(), part(14f), AppColors.Accent, Modifier.offset(y = part(5f)))
                }
            }
        }
    }
}

/** The two ribbon tails above a medal, from the mockup. */
private fun ribbonPath(unit: Float): Path =
    Path().apply {
        moveTo(22 * unit, 4 * unit)
        lineTo(32 * unit, 4 * unit)
        lineTo(40 * unit, 26 * unit)
        lineTo(31 * unit, 30 * unit)
        close()
        moveTo(50 * unit, 4 * unit)
        lineTo(40 * unit, 4 * unit)
        lineTo(32 * unit, 26 * unit)
        lineTo(41 * unit, 30 * unit)
        close()
    }

@Composable
private fun BadgeIcon(
    @DrawableRes icon: Int,
    size: Dp,
) {
    Icon(painterResource(icon), contentDescription = null, tint = AppColors.Ink, modifier = Modifier.size(size))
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
    val count = pluralStringResource(R.plurals.achievements_count, achievements.size, achievements.size)
    val shown = achievements.take(MAX_SHOWN)
    val more = achievements.size - shown.size
    val ring = size + AppSize.BadgeOutline * 2
    val step = ring - size / 4
    Column(modifier) {
        Text(
            stringResource(R.string.achievements_title),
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
                            stringResource(R.string.achievements_more, more),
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
