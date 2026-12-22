package com.dalmia.anicca.ui.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.dalmia.anicca.domain.Period
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.Totals
import com.dalmia.anicca.domain.averageBeforeLast
import com.dalmia.anicca.domain.averageLengthPerMonth
import com.dalmia.anicca.domain.between
import com.dalmia.anicca.domain.dailyAverageSeconds
import com.dalmia.anicca.domain.firstSessionDate
import com.dalmia.anicca.domain.lengthBuckets
import com.dalmia.anicca.domain.monthsSinceFirst
import com.dalmia.anicca.domain.morningEvening
import com.dalmia.anicca.domain.partTotals
import com.dalmia.anicca.domain.percentChange
import com.dalmia.anicca.domain.runningTotalByMonth
import com.dalmia.anicca.domain.secondsPerDay
import com.dalmia.anicca.domain.secondsPerPeriod
import com.dalmia.anicca.domain.showsChart
import com.dalmia.anicca.domain.streakWeek
import com.dalmia.anicca.domain.totals
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.home_day_letters
import com.dalmia.anicca.shared.resources.ic_arrow_up
import com.dalmia.anicca.shared.resources.ic_back
import com.dalmia.anicca.shared.resources.ic_chevron_right
import com.dalmia.anicca.shared.resources.progress_average
import com.dalmia.anicca.shared.resources.progress_average_length
import com.dalmia.anicca.shared.resources.progress_days
import com.dalmia.anicca.shared.resources.progress_down
import com.dalmia.anicca.shared.resources.progress_hours_per_month
import com.dalmia.anicca.shared.resources.progress_hours_per_week
import com.dalmia.anicca.shared.resources.progress_hours_per_year
import com.dalmia.anicca.shared.resources.progress_last_year
import com.dalmia.anicca.shared.resources.progress_morning_evening
import com.dalmia.anicca.shared.resources.progress_next
import com.dalmia.anicca.shared.resources.progress_percent
import com.dalmia.anicca.shared.resources.progress_previous
import com.dalmia.anicca.shared.resources.progress_session_length
import com.dalmia.anicca.shared.resources.progress_sessions
import com.dalmia.anicca.shared.resources.progress_this_year
import com.dalmia.anicca.shared.resources.progress_time_each_day
import com.dalmia.anicca.shared.resources.progress_time_per_practice
import com.dalmia.anicca.shared.resources.progress_total_time
import com.dalmia.anicca.shared.resources.progress_up
import com.dalmia.anicca.shared.resources.progress_year_total
import com.dalmia.anicca.ui.common.PartSplit
import com.dalmia.anicca.ui.common.StreakCard
import com.dalmia.anicca.ui.common.durationUnits
import com.dalmia.anicca.ui.common.monthLetter
import com.dalmia.anicca.ui.common.periodLabel
import com.dalmia.anicca.ui.common.rememberAppStrings
import com.dalmia.anicca.ui.common.shortMonthName
import com.dalmia.anicca.ui.common.stringResource
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import kotlin.math.abs
import kotlin.time.Instant

/** Test tags on Progress: the arrow and percentage next to each number on the totals card, and the pages. */
object ProgressTags {
    const val CHANGE_TOTAL = "change-total"
    const val CHANGE_SESSIONS = "change-sessions"
    const val CHANGE_DAYS = "change-days"
    const val CHANGE_AVERAGE = "change-average"

    /** The pages under the tabs, swiped left and right. */
    const val PAGES = "progress-pages"
}

/** All time: the totals, the streak card, then hours per month and average session length since the first session. */
@Composable
internal fun AllTimeCards(
    sittings: List<Sitting>,
    now: Instant,
    zone: TimeZone,
    onStreak: () -> Unit,
) {
    val today = now.toLocalDateTime(zone).date
    val all = remember(sittings) { totals(sittings, zone) }
    val streak = remember(sittings, now) { streakWeek(sittings, now, zone) }
    val months = remember(sittings, today) { monthsSinceFirst(sittings, today, zone) }
    val hours =
        remember(sittings, months) {
            secondsPerPeriod(sittings, Period.MONTH, LocalDate(today.year, today.month, 1), months.size, zone)
        }
    val lengths = remember(sittings, months) { averageLengthPerMonth(sittings, months, zone) }
    val years = months.mapIndexed { i, month -> "${month.year}".takeIf { i == 0 || month.month == Month.JANUARY } }
    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.MD)) {
        TotalsCard(all, before = null)
        if (sittings.isNotEmpty()) StreakCard(streak, onClick = onStreak)
        if (showsChart(hours)) TrendCard(Res.string.progress_hours_per_month, hours, years)
        if (showsChart(lengths.map { it ?: 0L })) TrendCard(Res.string.progress_average_length, lengths, years)
    }
}

/**
 * Week, Month or Year: the period row, the totals against the whole period before, then the period's cards.
 * [back] is how many periods before the current one are shown.
 */
@Composable
internal fun PeriodCards(
    period: Period,
    sittings: List<Sitting>,
    today: LocalDate,
    zone: TimeZone,
    back: Int,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    val current = period.startOf(today)
    val start = period.shift(current, -back)
    val first = remember(sittings) { firstSessionDate(sittings, zone) }

    fun totalsOf(from: LocalDate) = totals(sittings.between(from, period.endOf(from), zone), zone)
    val now = remember(sittings, period, start) { totalsOf(start) }
    val before = remember(sittings, period, start) { totalsOf(period.shift(start, -1)) }
    val locale = LocalLocale.current
    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.MD)) {
        PeriodRow(
            label = periodLabel(period, start, today, locale),
            onBack = onBack.takeIf { first != null && start > period.startOf(first) },
            onNext = onNext.takeIf { start < current },
        )
        TotalsCard(now, before)
        if (sittings.isNotEmpty()) {
            when (period) {
                Period.WEEK -> WeekCards(sittings, start, today, zone)
                Period.MONTH -> MonthCards(sittings, start, today, zone)
                Period.YEAR -> YearCards(sittings, start, today, zone, firstYear = first?.year ?: start.year)
            }
        }
    }
}

@Composable
private fun WeekCards(
    sittings: List<Sitting>,
    start: LocalDate,
    today: LocalDate,
    zone: TimeZone,
) {
    val end = Period.WEEK.endOf(start)
    val days = remember(sittings, start, today) { secondsPerDay(sittings, start, end, today, zone) }
    val dayAverage = remember(sittings, start) { dailyAverageSeconds(sittings, start, zone) }
    val halves = remember(sittings, start, today) { morningEvening(sittings, start, end, today, zone) }
    val parts = remember(sittings, start) { partTotals(sittings.between(start, end, zone)) }
    val todayIndex = start.daysUntil(today).takeIf { it < DAYS_PER_WEEK }
    val letters = stringArrayResource(Res.array.home_day_letters).toList()
    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.MD)) {
        ChartCard(Res.string.progress_time_each_day) {
            BarChart(
                days,
                letters,
                accent = todayIndex,
                boldBelow = todayIndex,
                labelBars = true,
                average = dayAverage,
            )
        }
        RecentCard(Period.WEEK, Res.string.progress_hours_per_week, sittings, start, zone)
        ChartCard(Res.string.progress_morning_evening) { WeekHalves(halves, todayIndex, letters) }
        PracticeCard(parts)
    }
}

@Composable
private fun MonthCards(
    sittings: List<Sitting>,
    start: LocalDate,
    today: LocalDate,
    zone: TimeZone,
) {
    val end = Period.MONTH.endOf(start)
    val days = remember(sittings, start, today) { secondsPerDay(sittings, start, end, today, zone) }
    val halves = remember(sittings, start, today) { morningEvening(sittings, start, end, today, zone) }
    val inMonth = remember(sittings, start) { sittings.between(start, end, zone) }
    val lengths = lengthBuckets(inMonth)
    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.MD)) {
        ChartCard(Res.string.progress_time_each_day) {
            MonthCalendar(start, days, today)
            HeatLegend()
        }
        RecentCard(Period.MONTH, Res.string.progress_hours_per_month, sittings, start, zone)
        ChartCard(Res.string.progress_morning_evening) { MonthHalves(halves) }
        PracticeCard(partTotals(inMonth))
        if (lengths.isNotEmpty()) ChartCard(Res.string.progress_session_length) { SessionLengths(lengths) }
    }
}

@Composable
private fun YearCards(
    sittings: List<Sitting>,
    start: LocalDate,
    today: LocalDate,
    zone: TimeZone,
    firstYear: Int,
) {
    val year = start.year
    val years = remember(sittings, start) { secondsPerPeriod(sittings, Period.YEAR, start, year - firstYear + 1, zone) }
    val lastMonth = if (year == today.year) today.month.number else MONTHS
    val thisYear = remember(sittings, year, lastMonth) { runningTotalByMonth(sittings, year, lastMonth, zone) }
    // Left out in the first year of practice: there is nothing to compare with.
    val lastYear =
        remember(sittings, year) { runningTotalByMonth(sittings, year - 1, MONTHS, zone).takeIf { it.last() > 0 } }
    val days =
        remember(sittings, start, today) { secondsPerDay(sittings, start, Period.YEAR.endOf(start), today, zone) }
    val locale = LocalLocale.current
    val letters = Month.entries.map { monthLetter(it, locale) }
    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.MD)) {
        if (showsChart(years)) {
            ChartCard(Res.string.progress_hours_per_year) {
                BarChart(years, years.indices.map { "${firstYear + it}" }, labelBars = true)
            }
        }
        ChartCard(Res.string.progress_year_total) {
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.LG)) {
                // A past year is named by its number: "2025" against "2024".
                val current = year == today.year
                KeyItem(if (current) stringResource(Res.string.progress_this_year) else "$year", dashed = false)
                if (lastYear != null) {
                    KeyItem(
                        if (current) stringResource(Res.string.progress_last_year) else "${year - 1}",
                        dashed = true,
                    )
                }
            }
            Spacer(Modifier.height(AppSpace.LG))
            RunningTotalChart(thisYear, lastYear, letters)
        }
        ChartCard(Res.string.progress_time_each_day) {
            YearGrid(start, days, letters)
            HeatLegend()
        }
    }
}

/** Hours per week or month: the 12 periods up to the one shown, with their average as a dashed line and a tag. */
@Composable
private fun RecentCard(
    period: Period,
    title: StringResource,
    sittings: List<Sitting>,
    start: LocalDate,
    zone: TimeZone,
) {
    val values = remember(sittings, period, start) { secondsPerPeriod(sittings, period, start, RECENT, zone) }
    if (!showsChart(values)) return
    val average = remember(sittings, period, start) { averageBeforeLast(sittings, period, start, RECENT, zone) }
    val starts = (RECENT - 1 downTo 0).map { period.shift(start, -it) }
    val locale = LocalLocale.current
    val labels =
        starts.mapIndexed { i, date ->
            val show = if (period == Period.WEEK) i == 0 || date.month != starts[i - 1].month else i in MONTH_LABELS
            shortMonthName(date.month, locale).takeIf { show }
        }
    ChartCard(title) { BarChart(values, labels, average = average) }
}

/** One bar per month with an orange line through their tops; the percentage from the first month to the latest. */
@Composable
private fun TrendCard(
    title: StringResource,
    values: List<Long?>,
    years: List<String?>,
) {
    // The chart and its percentage end at the latest month with time: on the 1st, before the first session,
    // an empty month would otherwise show as a 100% drop.
    val end = values.indexOfLast { (it ?: 0L) > 0 } + 1
    val shown = values.take(end)
    val first = shown.first() ?: 0L
    val last = shown.last() ?: 0L
    // Compared in whole minutes, as the values at the ends of the line are written.
    ChartCard(title, change = percentChange(first / SECONDS_PER_MINUTE, last / SECONDS_PER_MINUTE)) {
        BarChart(shown, years.take(end), trend = true)
    }
}

@Composable
private fun PracticeCard(parts: Map<Section, Long>) {
    if (parts.isEmpty()) return
    val units = durationUnits(rememberAppStrings())
    ChartCard(Res.string.progress_time_per_practice) { PartSplit(parts.toList(), time = { progressTime(it, units) }) }
}

@Composable
private fun KeyItem(
    label: String,
    dashed: Boolean,
) {
    val color = if (dashed) AppColors.Ink else AppColors.Accent
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppSpace.SM)) {
        Canvas(Modifier.size(AppSpace.LG, AppSpace.XS)) {
            drawLine(
                color,
                Offset(0f, size.height / 2),
                Offset(size.width, size.height / 2),
                size.height,
                cap = if (dashed) StrokeCap.Butt else StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(size.width / 3, size.width / 3)).takeIf { dashed },
            )
        }
        Text(label, style = SmallBold, color = AppColors.Ink)
    }
}

/** The ‹ period › row. A null action hides its arrow but keeps its room, so the name stays centred. */
@Composable
private fun PeriodRow(
    label: String,
    onBack: (() -> Unit)?,
    onNext: (() -> Unit)?,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        PeriodArrow(Res.drawable.ic_back, Res.string.progress_previous, onBack, Alignment.CenterStart)
        Text(label, Modifier.weight(1f), style = PeriodLabel, color = AppColors.Ink, textAlign = TextAlign.Center)
        PeriodArrow(Res.drawable.ic_chevron_right, Res.string.progress_next, onNext, Alignment.CenterEnd)
    }
}

@Composable
private fun PeriodArrow(
    icon: DrawableResource,
    description: StringResource,
    onClick: (() -> Unit)?,
    alignment: Alignment,
) {
    Box(
        Modifier
            .size(AppSize.TouchMin)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        contentAlignment = alignment,
    ) {
        if (onClick != null) {
            Box(
                Modifier.size(AppSpace.XXL).border(AppSize.Hairline, AppColors.Hairline, AppShape.Base),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(icon),
                    contentDescription = stringResource(description),
                    modifier = Modifier.size(AppSize.ChevronSmall),
                    tint = AppColors.Ink,
                )
            }
        }
    }
}

/** Total time, then Sessions, Days and Average. With [before], each number shows its change from it. */
@Composable
private fun TotalsCard(
    now: Totals,
    before: Totals?,
) {
    val locale = LocalLocale.current
    val units = durationUnits(rememberAppStrings())
    Card {
        Text(stringResource(Res.string.progress_total_time), style = SmallBold, color = AppColors.Ink)
        Row(
            Modifier.padding(top = AppSpace.SM),
            horizontalArrangement = Arrangement.spacedBy(AppSpace.MD),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(progressTime(now.seconds, units), style = AppType.StatHero, color = AppColors.Ink, maxLines = 1)
            // Times are compared in whole minutes, as written, so "1h" against "1h" shows no change.
            Change(
                before?.let { percentChange(it.seconds / SECONDS_PER_MINUTE, now.seconds / SECONDS_PER_MINUTE) },
                Modifier.testTag(ProgressTags.CHANGE_TOTAL),
                big = true,
            )
        }
        HorizontalDivider(Modifier.padding(vertical = AppSpace.LG), AppSize.Hairline, AppColors.Hairline)
        Row {
            Stat(
                Res.string.progress_sessions,
                count(now.sessions, locale),
                before?.let { percentChange(it.sessions.toLong(), now.sessions.toLong()) },
                ProgressTags.CHANGE_SESSIONS,
                Modifier.weight(1f),
            )
            Stat(
                Res.string.progress_days,
                count(now.days, locale),
                before?.let { percentChange(it.days.toLong(), now.days.toLong()) },
                ProgressTags.CHANGE_DAYS,
                Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(AppSpace.LG))
        Stat(
            Res.string.progress_average,
            progressTime(now.averageSeconds, units),
            // With no sessions in this period there is no average to compare.
            before?.takeIf { now.sessions > 0 }?.let {
                percentChange(it.averageSeconds / SECONDS_PER_MINUTE, now.averageSeconds / SECONDS_PER_MINUTE)
            },
            ProgressTags.CHANGE_AVERAGE,
        )
    }
}

@Composable
private fun Stat(
    label: StringResource,
    value: String,
    percent: Int?,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(stringResource(label), style = AppType.Caption, color = AppColors.Ink)
        Row(
            Modifier.padding(top = AppSpace.XS),
            horizontalArrangement = Arrangement.spacedBy(AppSpace.SM),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(value, style = StatValue, color = AppColors.Ink)
            Change(percent, Modifier.testTag(tag))
        }
    }
}

/** A green up or red down arrow in a circle, then the percentage. Nothing when [percent] is null. */
@Composable
private fun Change(
    percent: Int?,
    modifier: Modifier = Modifier,
    big: Boolean = false,
) {
    if (percent == null) return
    val up = percent > 0
    Row(
        modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(AppSpace.XS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(Res.drawable.ic_arrow_up),
            contentDescription = stringResource(if (up) Res.string.progress_up else Res.string.progress_down),
            modifier =
                Modifier
                    .size(if (big) AppSize.ChevronSmall else AppSpace.LG)
                    .clip(AppShape.Pill)
                    .background(if (up) AppColors.Done else AppColors.Destructive)
                    .rotate(if (up) 0f else 180f),
            // White on the green or red circle in both themes.
            tint = AppColors.OnAccent,
        )
        Text(
            stringResource(Res.string.progress_percent, abs(percent)),
            style = if (big) PeriodLabel else SmallBold,
            color = AppColors.Ink,
        )
    }
}

/** A white card with a title, and the percentage on the right when [change] is given. */
@Composable
private fun ChartCard(
    title: StringResource,
    change: Int? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(title), Modifier.weight(1f), style = AppType.Title, color = AppColors.Ink)
            Change(change, big = true)
        }
        Spacer(Modifier.height(AppSpace.LG))
        content()
    }
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(AppColors.Surface, AppShape.Base)
            .padding(AppSpace.LG),
        content = content,
    )
}

internal val PeriodLabel = AppType.Label.copy(fontWeight = FontWeight.SemiBold)
private val StatValue = AppType.Stat.copy(fontWeight = FontWeight.Normal)

/** Hours per week and Hours per month show this many periods. */
private const val RECENT = 12

/** Hours per month names its first, middle and last month. */
private val MONTH_LABELS = setOf(0, 5, 11)

private const val SECONDS_PER_MINUTE = 60L
