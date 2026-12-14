package com.dalmia.anicca.ui.calendar

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dalmia.anicca.R
import com.dalmia.anicca.ui.common.StreakFlame
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType

/** Test tags. */
object CalendarTags {
    fun week(index: Int) = "week-$index"

    fun day(
        week: Int,
        day: Int,
    ) = "week-$week-day-$day"
}

@Composable
fun CalendarScreen(
    state: CalendarState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val letters = stringArrayResource(R.array.home_day_letters)
    Column(
        modifier
            .fillMaxSize()
            .background(AppColors.Surface)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = AppSpace.LG, end = AppSpace.LG, top = AppSpace.MD, bottom = AppSpace.XL),
    ) {
        val backLabel = stringResource(R.string.calendar_back)
        Box(
            Modifier
                .offset(x = -AppSpace.SM)
                .size(AppSize.TouchMin)
                .clip(AppShape.Pill)
                .clickable(role = Role.Button, onClick = onBack)
                .semantics { contentDescription = backLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_back), contentDescription = null, tint = AppColors.Ink)
        }
        Column(
            Modifier.fillMaxWidth().padding(top = AppSpace.XS),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StreakFlame(state.streakWeeks, large = true)
            Spacer(Modifier.height(AppSpace.MD))
            Text(stringResource(R.string.home_streak, state.streakWeeks), style = AppType.Stat, color = AppColors.Ink)
        }
        Spacer(Modifier.height(AppSpace.XL))
        Row(Modifier.fillMaxWidth().padding(bottom = AppSpace.SM)) {
            letters.forEach { letter ->
                Text(
                    letter,
                    style = AppType.Caption,
                    color = AppColors.Ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.width(AppSize.CalendarFlameColumn))
        }
        HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
        state.weeks.forEachIndexed { weekIndex, week ->
            WeekRow(weekIndex, week)
            HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.HairlineFaint)
        }
    }
}

@Composable
private fun WeekRow(
    weekIndex: Int,
    week: CalendarWeekRow,
) {
    Row(
        Modifier.fillMaxWidth().height(AppSize.CalendarRow).testTag(CalendarTags.week(weekIndex)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        week.days.forEachIndexed { dayIndex, dot ->
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .testTag(CalendarTags.day(weekIndex, dayIndex))
                        .size(dot.size.dp)
                        .clip(AppShape.Pill)
                        .background(
                            when (dot.style) {
                                DotStyle.SAT -> AppColors.Accent
                                DotStyle.EMPTY -> AppColors.Hairline
                                DotStyle.FUTURE -> AppColors.HairlineFaint
                            },
                        ),
                )
            }
        }
        Box(Modifier.width(AppSize.CalendarFlameColumn), contentAlignment = Alignment.Center) {
            if (week.keptStreak) {
                Image(
                    painterResource(R.drawable.ic_flame_small),
                    contentDescription = stringResource(R.string.calendar_week_kept),
                    modifier = Modifier.size(AppSize.WeekFlameWidth, AppSize.WeekFlameHeight),
                )
            }
        }
    }
}
