package com.dalmia.anicca.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.calendar_back
import com.dalmia.anicca.shared.resources.calendar_day_both
import com.dalmia.anicca.shared.resources.calendar_day_evening
import com.dalmia.anicca.shared.resources.calendar_day_morning
import com.dalmia.anicca.shared.resources.calendar_streak
import com.dalmia.anicca.shared.resources.home_day_letters
import com.dalmia.anicca.shared.resources.home_streak
import com.dalmia.anicca.shared.resources.ic_back
import com.dalmia.anicca.ui.common.WeekFire
import com.dalmia.anicca.ui.common.dayName
import com.dalmia.anicca.ui.common.stringResource
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource

/** Test tags. */
object CalendarTags {
    const val LIST = "calendar-list"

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
    // Rows are drawn only as they scroll into view: the calendar can go back years.
    LazyColumn(
        modifier
            .fillMaxSize()
            .background(AppColors.Surface)
            .statusBarsPadding()
            .testTag(CalendarTags.LIST),
        contentPadding = PaddingValues(start = AppSpace.LG, end = AppSpace.LG, top = AppSpace.MD, bottom = AppSpace.XL),
    ) {
        item { Header(state, onBack) }
        itemsIndexed(state.weeks) { weekIndex, week ->
            WeekRow(weekIndex, week)
            HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.HairlineFaint)
        }
    }
}

@Composable
private fun Header(
    state: CalendarState,
    onBack: () -> Unit,
) {
    val letters = stringArrayResource(Res.array.home_day_letters)
    Column {
        val backLabel = stringResource(Res.string.calendar_back)
        Box(
            Modifier
                .offset(x = -AppSpace.SM)
                .size(AppSize.TouchMin)
                .clip(AppShape.Pill)
                .clickable(role = Role.Button, onClick = onBack)
                .semantics { contentDescription = backLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(Res.drawable.ic_back), contentDescription = null, tint = AppColors.Ink)
        }
        Column(
            Modifier.fillMaxWidth().padding(top = AppSpace.XS),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WeekFire(state.streakWeeks, large = true)
            Spacer(Modifier.height(AppSpace.MD))
            // The number is in the fire, so the words under it leave it out. Screen readers still hear "2 week streak".
            val spoken = stringResource(Res.string.home_streak, state.streakWeeks)
            Text(
                stringResource(Res.string.calendar_streak),
                style = AppType.Stat,
                color = AppColors.Ink,
                modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
            )
        }
        Spacer(Modifier.height(AppSpace.XL))
        Row(Modifier.fillMaxWidth().padding(bottom = AppSpace.SM)) {
            Spacer(Modifier.width(AppSize.CalendarMonthColumn))
            letters.forEach { letter ->
                Text(
                    letter,
                    style = AppType.Caption,
                    color = AppColors.Ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
    }
}

@Composable
private fun WeekRow(
    weekIndex: Int,
    week: CalendarWeekRow,
) {
    val locale = LocalLocale.current
    Row(
        Modifier.fillMaxWidth().height(AppSize.CalendarRow).testTag(CalendarTags.week(weekIndex)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            week.month.orEmpty(),
            style = MonthStyle,
            color = AppColors.Ink,
            // "Nov 2025" with a large phone font is wider than the column: it gets smaller, never a second line.
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = MonthMinSize, maxFontSize = MonthStyle.fontSize),
            modifier = Modifier.width(AppSize.CalendarMonthColumn),
        )
        week.days.forEachIndexed { dayIndex, style ->
            val day = dayName(DayOfWeek(dayIndex + 1), locale)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                // Blank: a day of the other month, where a week splits at the 1st.
                if (style != null) Day(style, day, Modifier.testTag(CalendarTags.day(weekIndex, dayIndex)))
            }
        }
    }
}

/** A day sat is one circle: orange for morning, ink for evening, half and half for both. Else a small dot. */
@Composable
private fun Day(
    style: DotStyle,
    day: String,
    modifier: Modifier = Modifier,
) {
    val spoken =
        when (style) {
            DotStyle.MORNING -> stringResource(Res.string.calendar_day_morning, day)
            DotStyle.EVENING -> stringResource(Res.string.calendar_day_evening, day)
            DotStyle.BOTH -> stringResource(Res.string.calendar_day_both, day)
            DotStyle.EMPTY, DotStyle.FUTURE -> null
        }
    val circle =
        modifier.size(AppSize.CalendarDay).clip(AppShape.Pill).semantics {
            if (spoken != null) contentDescription = spoken
        }
    when (style) {
        DotStyle.MORNING -> {
            Box(circle.background(AppColors.Accent))
        }

        DotStyle.EVENING -> {
            Box(circle.background(AppColors.Ink))
        }

        DotStyle.BOTH -> {
            Row(circle) {
                Box(Modifier.weight(1f).fillMaxHeight().background(AppColors.Accent))
                Box(Modifier.weight(1f).fillMaxHeight().background(AppColors.Ink))
            }
        }

        DotStyle.EMPTY -> {
            Box(modifier.size(AppSize.CalendarDot).clip(AppShape.Pill).background(AppColors.Hairline))
        }

        DotStyle.FUTURE -> {
            Box(modifier.size(AppSize.CalendarDot).clip(AppShape.Pill).background(AppColors.HairlineFaint))
        }
    }
}

private val MonthStyle = AppType.Caption.copy(fontWeight = FontWeight.Bold)
private val MonthMinSize = 8.sp
