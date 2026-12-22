package com.dalmia.anicca.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.DayKind
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.daysThisWeek
import com.dalmia.anicca.domain.homeBubbleSize
import com.dalmia.anicca.domain.weeklyStreak
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import com.dalmia.anicca.ui.theme.LocalPalette
import com.dalmia.anicca.ui.theme.Palette
import java.time.Instant
import java.time.ZoneId

/** Test tags, also handy for Maestro. */
object StreakCardTags {
    const val CARD = "streak-card"

    fun day(index: Int) = "day-$index"
}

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
    val days: List<DayBubble>,
)

/** The streak and this week's day bubbles. All rules come from `domain`. */
fun streakCardState(
    sittings: List<Sitting>,
    now: Instant,
    zone: ZoneId,
): StreakCardState =
    StreakCardState(
        weeks = weeklyStreak(sittings, now, zone),
        days =
            daysThisWeek(sittings, now, zone).map { day ->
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
    )

/** The white streak card: flame, "N week streak", a chevron, then this week's day bubbles. */
@Composable
fun StreakCard(
    state: StreakCardState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val openLabel = stringResource(R.string.home_open_calendar)
    val letters = stringArrayResource(R.array.home_day_letters)
    Column(
        modifier
            .fillMaxWidth()
            .clip(AppShape.Base)
            .background(AppColors.Surface)
            .testTag(StreakCardTags.CARD)
            .clickable(role = Role.Button, onClickLabel = openLabel, onClick = onClick)
            .padding(AppSpace.LG),
        verticalArrangement = Arrangement.spacedBy(AppSpace.LG),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StreakFlame(state.weeks)
            Spacer(Modifier.width(AppSpace.MD))
            Text(
                stringResource(R.string.home_streak, state.weeks),
                style = AppType.Title,
                color = AppColors.Ink,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = AppColors.Ink,
                modifier = Modifier.size(AppSize.ChevronSmall),
            )
        }
        val palette = LocalPalette.current
        Row(Modifier.fillMaxWidth()) {
            state.days.forEachIndexed { index, day ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(AppSize.DayBubbleSlot), contentAlignment = Alignment.Center) {
                        Box(Modifier.testTag(StreakCardTags.day(index)).size(day.size.dp).bubble(day.style, palette))
                    }
                    Spacer(Modifier.height(AppSpace.XS))
                    Text(
                        letters[index],
                        style =
                            AppType.Caption.copy(
                                fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                            ),
                        color = AppColors.Ink,
                    )
                }
            }
        }
    }
}

/** [palette] is read in the composable that calls this, since a modifier cannot read the theme itself. */
private fun Modifier.bubble(
    style: BubbleStyle,
    palette: Palette,
): Modifier =
    clip(AppShape.Pill).then(
        when (style) {
            BubbleStyle.SAT -> Modifier.background(AppColors.Accent)
            BubbleStyle.TODAY_RING -> Modifier.border(AppSize.TodayRing, AppColors.Accent, AppShape.Pill)
            BubbleStyle.EMPTY -> Modifier.background(palette.hairline)
            BubbleStyle.FUTURE -> Modifier.background(palette.futureDay)
        },
    )
