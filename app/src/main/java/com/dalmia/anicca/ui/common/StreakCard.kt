package com.dalmia.anicca.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.DayMark
import com.dalmia.anicca.domain.StreakWeek
import com.dalmia.anicca.domain.isDone
import com.dalmia.anicca.domain.isToday
import com.dalmia.anicca.domain.showsDate
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import com.dalmia.anicca.ui.theme.LocalPalette
import java.time.DayOfWeek
import java.time.format.TextStyle

/** Test tags, also handy for Maestro. */
object StreakCardTags {
    const val CARD = "streak-card"

    fun day(index: Int) = "day-$index"
}

/** The white streak card in one row: the fire with the week count, this week's 7 days, a chevron. */
@Composable
fun StreakCard(
    state: StreakWeek,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val openLabel = stringResource(R.string.home_open_calendar)
    val letters = stringArrayResource(R.array.home_day_letters)
    Row(
        modifier
            .fillMaxWidth()
            .clip(AppShape.Base)
            .background(AppColors.Surface)
            .testTag(StreakCardTags.CARD)
            .clickable(role = Role.Button, onClickLabel = openLabel, onClick = onClick)
            .padding(AppSpace.LG),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WeekFire(state.weeks)
        Spacer(Modifier.width(AppSpace.SM))
        state.days.forEachIndexed { index, mark ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                DayCircle(mark, state.dates[index], index)
                Spacer(Modifier.height(AppSpace.XS))
                Text(
                    letters[index],
                    style =
                        AppType.Caption.copy(
                            fontWeight = if (mark.isToday) FontWeight.Bold else FontWeight.Normal,
                        ),
                    color = AppColors.Ink,
                )
            }
        }
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = AppColors.Ink,
            modifier = Modifier.size(AppSize.ChevronSmall),
        )
    }
}

/** One day: a filled tick when done, a ring with the date for today and days to come, a grey ring when missed. */
@Composable
private fun DayCircle(
    mark: DayMark,
    date: Int,
    index: Int,
) {
    val palette = LocalPalette.current
    val day = DayOfWeek.of(index + 1).getDisplayName(TextStyle.FULL, LocalLocale.current.platformLocale)
    val spoken = stringResource(if (mark.isDone) R.string.widget_day_done else R.string.widget_day_not_done, day)
    val (drawable, tint) =
        when (mark) {
            DayMark.DONE -> R.drawable.ic_day_done to null
            DayMark.DONE_TODAY -> R.drawable.ic_day_done_today to null
            DayMark.TODAY -> R.drawable.ic_day_ring to AppColors.Accent
            DayMark.FUTURE -> R.drawable.ic_day_ring to palette.futureDay
            DayMark.MISSED -> R.drawable.ic_day_missed to palette.hairline
        }
    Box(
        Modifier
            .size(AppSize.DayCircle)
            .testTag(StreakCardTags.day(index))
            .semantics { contentDescription = spoken },
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(drawable), contentDescription = null, colorFilter = tint?.let(ColorFilter::tint))
        if (mark.showsDate) Text(date.toString(), style = AppType.Caption, color = AppColors.Ink)
    }
}
