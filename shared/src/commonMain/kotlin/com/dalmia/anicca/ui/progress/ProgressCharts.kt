package com.dalmia.anicca.ui.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.dalmia.anicca.domain.DurationUnits
import com.dalmia.anicca.domain.LengthBucket
import com.dalmia.anicca.domain.Period
import com.dalmia.anicca.domain.TimeOfDay
import com.dalmia.anicca.domain.formatShareTime
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.home_day_letters
import com.dalmia.anicca.shared.resources.ic_theme_dark
import com.dalmia.anicca.shared.resources.ic_theme_light
import com.dalmia.anicca.shared.resources.progress_1h_to_2h
import com.dalmia.anicca.shared.resources.progress_2h_or_more
import com.dalmia.anicca.shared.resources.progress_30m_to_45m
import com.dalmia.anicca.shared.resources.progress_45m_to_1h
import com.dalmia.anicca.shared.resources.progress_average
import com.dalmia.anicca.shared.resources.progress_less
import com.dalmia.anicca.shared.resources.progress_more
import com.dalmia.anicca.shared.resources.progress_under_30m
import com.dalmia.anicca.ui.common.durationUnits
import com.dalmia.anicca.ui.common.rememberAppStrings
import com.dalmia.anicca.ui.common.stringResource
import com.dalmia.anicca.ui.common.wholeNumber
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import com.dalmia.anicca.ui.theme.LightPalette
import com.dalmia.anicca.ui.theme.LocalPalette
import com.dalmia.anicca.ui.theme.Palette
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource

/** "2h 40m", "37m", "1,250h": like formatShareTime, but whole minutes only, so "0m" under a minute. */
fun progressTime(
    seconds: Long,
    units: DurationUnits,
): String {
    val minutes = seconds / SECONDS_PER_MINUTE
    return if (minutes == 0L) units.minutes(0) else formatShareTime(minutes * SECONDS_PER_MINUTE, units)
}

/** A whole number grouped for [locale]: "2,140". */
fun count(
    n: Int,
    locale: Locale,
): String = wholeNumber(locale, n.toLong())

/** A day's shade on the month calendar and the year grid: none, under 45m, under 1h 15m, under 2h, 2h or more. */
fun heat(
    seconds: Long,
    none: Color,
): Color =
    when {
        seconds <= 0 -> none
        seconds < HEAT_1_UNDER_MINUTES * SECONDS_PER_MINUTE -> AppColors.Heat1
        seconds < HEAT_2_UNDER_MINUTES * SECONDS_PER_MINUTE -> AppColors.Heat2
        seconds < HEAT_3_UNDER_MINUTES * SECONDS_PER_MINUTE -> AppColors.Heat3
        else -> AppColors.Heat4
    }

/**
 * Bars for [values] on one baseline, scaled to the tallest. A null value draws nothing (a day after today).
 * [accent] is orange, the rest pale. [below] are the labels under the bars; where two would touch, the left one
 * is left out. [labelBars] writes each bar's time on top. [average] draws a dashed line and a dark tag on the
 * right, unless it is under a minute. [trend] joins the bar tops with an orange line and writes the first and last
 * values at its ends.
 */
@Composable
internal fun BarChart(
    values: List<Long?>,
    below: List<String?>,
    modifier: Modifier = Modifier,
    accent: Int? = values.lastIndex,
    boldBelow: Int? = null,
    labelBars: Boolean = false,
    average: Long? = null,
    trend: Boolean = false,
) {
    val measurer = rememberTextMeasurer()
    val units = durationUnits(rememberAppStrings())
    val averageWord = stringResource(Res.string.progress_average)
    // Drawing cannot read the theme, so its colours are read here once.
    val palette = LocalPalette.current
    Canvas(modifier.fillMaxWidth().height(AppSize.ChartHeight)) {
        val gap = AppSpace.XS.toPx()
        val line = measurer.measure("0", BarLabel).size.height
        val bottom = size.height - line - gap
        // An average under a minute would read "0m", so it gets no line and no tag.
        val tag = barLabel(average, units)?.let { measurer.measure(it, BoldMeta) }
        val tagWord = measurer.measure(averageWord, AppType.Tab)
        val tagWidth = tag?.let { maxOf(it.size.width, tagWord.size.width) + 2 * AppSpace.SM.toPx() } ?: 0f
        val tagHeight = tag?.let { it.size.height + gap } ?: 0f
        val right = if (tag == null) size.width else size.width - tagWidth - AppSpace.SM.toPx()
        // Bar labels may need two rows when neighbouring times are too wide to sit side by side.
        val barsTop =
            when {
                labelBars -> 2 * line + 3 * gap
                trend -> line + 2 * gap
                else -> 0f
            }
        val top = maxOf(barsTop, if (tag != null) tagWord.size.height + tagHeight / 2 else 0f)
        val max = maxOf(values.maxOf { it ?: 0L }, average?.takeIf { tag != null } ?: 0L).coerceAtLeast(1L)
        val barGap = minOf(AppSize.ChartBarGap.toPx(), right / values.size / BAR_GAP_SHARE)
        val barWidth = (right - barGap * (values.size - 1)) / values.size

        fun center(i: Int) = i * (barWidth + barGap) + barWidth / 2

        fun y(v: Long) = bottom - v.toFloat() / max * (bottom - top)

        values.forEachIndexed { i, v ->
            if (v == null || v <= 0) return@forEachIndexed
            val color = if (i == accent) AppColors.BarCurrent else AppColors.BarPast
            drawRect(color, Offset(center(i) - barWidth / 2, y(v)), Size(barWidth, bottom - y(v)))
        }
        drawRect(palette.hairline, Offset(0f, bottom), Size(right, AppSize.Hairline.toPx()))

        // Right to left, so the label dropped when two touch is the older one.
        var limit = size.width
        for (i in below.indices.reversed()) {
            val text = measurer.measure(below[i] ?: continue, if (i == boldBelow) BoldCaption else AppType.Caption)
            val left = fit(center(i) - text.size.width / 2f, text)
            if (left + text.size.width > limit) continue
            drawText(text, palette.ink, Offset(left, bottom + gap))
            limit = left - gap
        }

        if (average != null && tag != null) {
            val at = y(average)
            drawLine(
                palette.ink,
                Offset(0f, at),
                Offset(right, at),
                AppSize.ChartDashedLine.toPx(),
                pathEffect = dashes(),
            )
            val box = Offset(size.width - tagWidth, at - tagHeight / 2)
            drawRoundRect(palette.ink, box, Size(tagWidth, tagHeight), CornerRadius(gap))
            drawText(
                tag,
                palette.surface,
                box + Offset((tagWidth - tag.size.width) / 2, (tagHeight - tag.size.height) / 2),
            )
            drawText(
                tagWord,
                palette.ink,
                box + Offset((tagWidth - tagWord.size.width) / 2, -tagWord.size.height.toFloat()),
            )
        }

        // Bar labels go on top of the dashed line, with a white edge, so the line never crosses one out.
        // Where labels would touch, some move up one row.
        if (labelBars) {
            val lift = line + gap
            val labels =
                values.mapIndexed { i, v ->
                    val label = barLabel(v, units) ?: return@mapIndexed null
                    val text = measurer.measure(label, BarLabel)
                    val left = fit(center(i) - text.size.width / 2f, text)
                    // barLabel is null for a missing value, so v is set here.
                    val top = y(v ?: 0L) - gap - text.size.height
                    text to Rect(left, top, left + text.size.width, top + text.size.height)
                }
            val raised = raisedLabels(labels.map { it?.second }, lift, gap)
            labels.forEachIndexed { i, label ->
                val (text, box) = label ?: return@forEachIndexed
                drawLabel(text, if (raised[i]) box.topLeft - Offset(0f, lift) else box.topLeft, palette)
            }
        }

        if (trend) {
            // A missing value (a month with no average) is left out, so the line joins the months either side.
            val points = values.mapIndexedNotNull { i, v -> v?.let { i to Offset(center(i), y(it)) } }
            drawPath(polyline(points.map { it.second }), AppColors.Accent, style = solidLine())
            listOf(points.first(), points.last()).forEachIndexed { end, (i, point) ->
                drawCircle(palette.surface, gap + AppSize.Hairline.toPx(), point)
                drawCircle(AppColors.Accent, gap, point)
                val text = measurer.measure(progressTime(values[i] ?: 0L, units), BoldMeta)
                val left = if (end == 0) 0f else size.width - text.size.width
                drawLabel(text, Offset(left, point.y - 2 * gap - text.size.height), palette)
            }
        }
    }
}

/**
 * This year's running total ([thisYear], January to now) as a solid orange line, against last year's
 * ([lastYear], 12 months, dashed; null to leave it out). Faint grid lines with hours, month letters under.
 */
@Composable
internal fun RunningTotalChart(
    thisYear: List<Long>,
    lastYear: List<Long>?,
    letters: List<String>,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val measurer = rememberTextMeasurer()
    val units = durationUnits(rememberAppStrings())
    Canvas(modifier.fillMaxWidth().height(AppSize.ChartHeight)) {
        val gap = AppSpace.XS.toPx()
        val bottom = size.height - measurer.measure(letters[0], AppType.Caption).size.height - gap
        val thisEnd = measurer.measure(progressTime(thisYear.last(), units), BoldMeta)
        val lastEnd = lastYear?.let { measurer.measure(progressTime(it.last(), units), AppType.Meta) }
        val right = size.width - maxOf(thisEnd.size.width, lastEnd?.size?.width ?: 0) - AppSpace.SM.toPx()
        val top = thisEnd.size.height / 2f
        val max = maxOf(thisYear.last(), lastYear?.last() ?: 0L).coerceAtLeast(1L)

        fun x(month: Int) = right * month / (MONTHS - 1)

        fun y(v: Long) = bottom - v.toFloat() / max * (bottom - top)

        fun line(values: List<Long>) = polyline(values.mapIndexed { i, v -> Offset(x(i), y(v)) })

        val step = gridStep(max)
        generateSequence(step) { it + step }.takeWhile { it < max }.forEach { hours ->
            drawLine(palette.hairlineFaint, Offset(0f, y(hours)), Offset(right, y(hours)), AppSize.Hairline.toPx())
            val text = measurer.measure(progressTime(hours, units), AppType.Caption)
            drawText(text, palette.ink, Offset(0f, y(hours) - text.size.height))
        }
        drawRect(palette.hairline, Offset(0f, bottom), Size(right, AppSize.Hairline.toPx()))

        if (lastYear != null) {
            drawPath(
                line(lastYear),
                palette.ink,
                style = Stroke(AppSize.ChartDashedLine.toPx(), pathEffect = dashes()),
            )
        }
        drawPath(line(thisYear), AppColors.Accent, style = solidLine())
        val end = Offset(x(thisYear.lastIndex), y(thisYear.last()))
        drawCircle(AppColors.Accent, gap, end)
        // Both totals sit in the right margin, level with their line's end. When they would touch, the lower one
        // moves down, and both move up together if that would go below the chart.
        val labelX = right + AppSpace.SM.toPx()
        val thisWanted = end.y - thisEnd.size.height / 2f
        if (lastYear != null && lastEnd != null) {
            val (thisTop, lastTop) =
                stackedTops(
                    thisWanted,
                    thisEnd.size.height.toFloat(),
                    y(lastYear.last()) - lastEnd.size.height / 2f,
                    lastEnd.size.height.toFloat(),
                    bottom,
                )
            drawLabel(lastEnd, Offset(labelX, lastTop), palette)
            drawLabel(thisEnd, Offset(labelX, thisTop), palette)
        } else {
            drawLabel(thisEnd, Offset(labelX, thisWanted.coerceIn(0f, bottom - thisEnd.size.height)), palette)
        }
        letters.forEachIndexed { i, letter ->
            val text = measurer.measure(letter, AppType.Caption)
            drawText(text, palette.ink, Offset(fit(x(i) - text.size.width / 2f, text), bottom + gap))
        }
    }
}

/** One small square per day of the year starting on [start], a column per week, shaded by [days]. */
@Composable
internal fun YearGrid(
    start: LocalDate,
    days: List<Long?>,
    letters: List<String>,
    modifier: Modifier = Modifier,
) {
    val gridStart = Period.WEEK.startOf(start)
    val columns = gridStart.daysUntil(start.plus(days.size - 1, DateTimeUnit.DAY)) / DAYS_PER_WEEK + 1
    val measurer = rememberTextMeasurer()
    val letterHeight =
        with(LocalDensity.current) {
            measurer
                .measure(letters[0], AppType.Caption)
                .size.height
                .toDp()
        }

    fun column(date: LocalDate) = gridStart.daysUntil(date) / DAYS_PER_WEEK

    val palette = LocalPalette.current

    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(columns.toFloat() / DAYS_PER_WEEK)) {
            val cell = size.width / columns
            val square = Size(cell - AppSize.Hairline.toPx(), cell - AppSize.Hairline.toPx())
            val corner = CornerRadius(AppSize.Hairline.toPx())
            days.forEachIndexed { i, seconds ->
                val date = start.plus(i, DateTimeUnit.DAY)
                val at = Offset(column(date) * cell, (date.dayOfWeek.isoDayNumber - 1) * cell)
                // Nothing is drawn for days after today.
                if (seconds != null) drawRoundRect(heat(seconds, palette.hairlineFaint), at, square, corner)
            }
        }
        Canvas(Modifier.fillMaxWidth().height(letterHeight + AppSpace.XS)) {
            val cell = size.width / columns
            letters.forEachIndexed { i, letter ->
                val text = measurer.measure(letter, AppType.Caption)
                drawText(
                    text,
                    palette.ink,
                    Offset(fit(column(LocalDate(start.year, i + 1, start.day)) * cell, text), AppSpace.XS.toPx()),
                )
            }
        }
    }
}

/** The month as a calendar from Monday: one cell per date, shaded by [days] (null after today), today outlined. */
@Composable
internal fun MonthCalendar(
    start: LocalDate,
    days: List<Long?>,
    today: LocalDate,
    modifier: Modifier = Modifier,
) {
    val letters = stringArrayResource(Res.array.home_day_letters)
    val cells: List<Int?> = List(start.dayOfWeek.isoDayNumber - 1) { null } + days.indices
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AppSize.ChartBarGap)) {
        Row(horizontalArrangement = Arrangement.spacedBy(AppSize.ChartBarGap)) {
            letters.forEach {
                Text(
                    it,
                    Modifier.weight(1f),
                    style = AppType.Caption,
                    color = AppColors.Ink,
                    textAlign = TextAlign.Center,
                )
            }
        }
        cells.chunked(DAYS_PER_WEEK).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(AppSize.ChartBarGap)) {
                repeat(DAYS_PER_WEEK) { i ->
                    Box(Modifier.weight(1f).height(AppSize.DayCell)) {
                        week.getOrNull(i)?.let { day ->
                            DayCell(
                                day + 1,
                                days[day],
                                start.plus(day, DateTimeUnit.DAY) == today,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: Int,
    seconds: Long?,
    isToday: Boolean,
) {
    val none = AppColors.HairlineFaint
    val shade = seconds?.let { heat(it, none) }
    Box(
        Modifier
            .fillMaxSize()
            .then(if (isToday) Modifier.todayRing(AppColors.Ink) else Modifier)
            .then(if (shade != null) Modifier.background(shade, AppShape.Base) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        val number = dayNumberColor(shade, none, AppColors.Ink)
        Text("$day", style = BarLabel, color = number)
    }
}

/** An ink ring just outside the cell, with a white gap, like the mockup's today. */
private fun Modifier.todayRing(color: Color) =
    drawBehind {
        val ring = AppSize.TodayRing.toPx()
        // The stroke is centred on its path: a gap of one ring width, then half the ring.
        val out = ring + ring / 2
        drawRoundRect(
            color,
            Offset(-out, -out),
            Size(size.width + 2 * out, size.height + 2 * out),
            CornerRadius(AppSpace.XS.toPx() + out),
            style = Stroke(ring),
        )
    }

/** "Less", the five shades, "More", on the right. */
@Composable
internal fun HeatLegend(modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(top = AppSpace.MD),
        horizontalArrangement = Arrangement.spacedBy(AppSpace.XS, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(Res.string.progress_less), style = AppType.Caption, color = AppColors.Ink)
        listOf(AppColors.HairlineFaint, AppColors.Heat1, AppColors.Heat2, AppColors.Heat3, AppColors.Heat4).forEach {
            Box(Modifier.size(AppSpace.MD).background(it, AppShape.Base))
        }
        Text(stringResource(Res.string.progress_more), style = AppType.Caption, color = AppColors.Ink)
    }
}

/** Morning and evening for one week: day letters, then a sun row and a moon row of dots. */
@Composable
internal fun WeekHalves(
    halves: List<Set<TimeOfDay>>,
    todayIndex: Int?,
    letters: List<String>,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Row {
            Spacer(Modifier.width(IconColumn))
            letters.forEachIndexed { i, letter ->
                Text(
                    letter,
                    Modifier.weight(1f),
                    style = if (i == todayIndex) BoldCaption else AppType.Caption,
                    color = AppColors.Ink,
                    textAlign = TextAlign.Center,
                )
            }
        }
        HalfRow(Res.drawable.ic_theme_light, halves.map { TimeOfDay.MORNING in it }, DAYS_PER_WEEK, AppSpace.LG)
        HalfRow(Res.drawable.ic_theme_dark, halves.map { TimeOfDay.EVENING in it }, DAYS_PER_WEEK, AppSpace.LG)
    }
}

/** Morning and evening for one month up to today: two rows of small dots, dates 1, 8, 15, 22, 29 under. */
@Composable
internal fun MonthHalves(
    halves: List<Set<TimeOfDay>>,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        HalfRow(Res.drawable.ic_theme_light, halves.map { TimeOfDay.MORNING in it }, halves.size, AppSpace.SM)
        HalfRow(Res.drawable.ic_theme_dark, halves.map { TimeOfDay.EVENING in it }, halves.size, AppSpace.SM)
        Row {
            Spacer(Modifier.width(IconColumn))
            repeat(halves.size) { i ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (i % DAYS_PER_WEEK == 0) {
                        Text(
                            "${i + 1}",
                            Modifier.wrapContentWidth(unbounded = true),
                            style = AppType.Caption,
                            color = AppColors.Ink,
                        )
                    }
                }
            }
        }
    }
}

/** An icon, then [columns] slots: a filled dot where [dots] is true, a ring where false, nothing past its end. */
@Composable
private fun HalfRow(
    icon: DrawableResource,
    dots: List<Boolean>,
    columns: Int,
    dot: Dp,
) {
    Row(Modifier.fillMaxWidth().height(AppSpace.XXL), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(IconColumn)) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                Modifier.size(AppSize.ChevronSmall),
                tint = AppColors.Ink,
            )
        }
        repeat(columns) { i ->
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                dots.getOrNull(i)?.let { filled ->
                    Box(
                        Modifier
                            .size(dot)
                            .clip(AppShape.Pill)
                            .then(
                                if (filled) {
                                    Modifier.background(AppColors.Accent)
                                } else {
                                    Modifier.border(AppSize.Hairline, AppColors.Hairline, AppShape.Pill)
                                },
                            ),
                    )
                }
            }
        }
    }
}

/** A row per session length with a bar and how many; the longest bar is orange. */
@Composable
internal fun SessionLengths(
    buckets: List<Pair<LengthBucket, Int>>,
    modifier: Modifier = Modifier,
) {
    val most = buckets.maxOf { it.second }
    val locale = LocalLocale.current
    Column(modifier) {
        buckets.forEach { (bucket, n) ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = AppSpace.SM),
                horizontalArrangement = Arrangement.spacedBy(AppSpace.SM),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(bucket.label()), Modifier.weight(1f), style = AppType.Meta, color = AppColors.Ink)
                Box(Modifier.weight(2f)) {
                    Box(
                        Modifier
                            .fillMaxWidth(n.toFloat() / most)
                            .height(AppSpace.MD)
                            .background(if (n == most) AppColors.BarCurrent else AppColors.BarPast, AppShape.Base),
                    )
                }
                Text(
                    count(n, locale),
                    Modifier.width(AppSpace.XXL),
                    style = SmallBold,
                    color = AppColors.Ink,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

private fun LengthBucket.label(): StringResource =
    when (this) {
        LengthBucket.UNDER_30M -> Res.string.progress_under_30m
        LengthBucket.FROM_30M_TO_45M -> Res.string.progress_30m_to_45m
        LengthBucket.FROM_45M_TO_1H -> Res.string.progress_45m_to_1h
        LengthBucket.FROM_1H_TO_2H -> Res.string.progress_1h_to_2h
        LengthBucket.FROM_2H -> Res.string.progress_2h_or_more
    }

/** A round number of hours between grid lines, so that about [GRID_LINES] fit under [max] seconds. */
private fun gridStep(max: Long): Long {
    val hours = max.toDouble() / SECONDS_PER_HOUR / GRID_LINES
    val step = generateSequence(1L) { it * 10 }.flatMap { sequenceOf(it, it * 2, it * 5) }.first { it >= hours }
    return step * SECONDS_PER_HOUR
}

private fun polyline(points: List<Offset>) =
    Path().apply {
        moveTo(points[0].x, points[0].y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }

private fun DrawScope.solidLine() = Stroke(AppSize.ChartLine.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

private fun DrawScope.dashes() = PathEffect.dashPathEffect(floatArrayOf(AppSpace.XS.toPx(), AppSpace.XS.toPx()))

/** Ink text with a white edge, so it reads on top of a line. */
private fun DrawScope.drawLabel(
    text: TextLayoutResult,
    topLeft: Offset,
    palette: Palette,
) {
    drawText(text, palette.surface, topLeft, drawStyle = Stroke(AppSpace.XS.toPx()))
    // Fill must be named: without it the text keeps the stroke style from the line above.
    drawText(text, palette.ink, topLeft, drawStyle = Fill)
}

/** The time written over a bar or on the average tag, or null under a minute: it would read "0m". */
fun barLabel(
    seconds: Long?,
    units: DurationUnits,
): String? = seconds?.takeIf { it >= SECONDS_PER_MINUTE }?.let { progressTime(it, units) }

/**
 * Which labels above the bars move up one row ([lift]), so that no label touches the one before it. Each entry is
 * the label's box at its normal height, or null for a bar with no label. Two labels touch when they overlap up and
 * down and come within [gap] of each other sideways. Of every way to place the labels, this takes the one with the
 * fewest touching, then the fewest moved up.
 */
fun raisedLabels(
    boxes: List<Rect?>,
    lift: Float,
    gap: Float,
): List<Boolean> {
    val shown = boxes.filterNotNull()

    fun at(
        box: Rect,
        up: Boolean,
    ) = if (up) box.translate(0f, -lift) else box

    // Up and down, labels may sit flush: each line of text already has room above and below its numbers.
    fun touch(
        a: Rect,
        b: Rect,
    ) = Rect(a.left - gap, a.top, a.right + gap, a.bottom).overlaps(b)

    // One touching pair costs more than moving every label up.
    fun cost(
        up: Boolean,
        touching: Boolean,
    ) = (if (up) 1 else 0) + if (touching) shown.size + 1 else 0

    // For the latest label down (false) and up (true): the cheapest rows so far that end that way, and their cost.
    var best = listOf(false, true).associateWith { up -> listOf(up) to cost(up, touching = false) }
    for ((before, box) in shown.zipWithNext()) {
        best =
            listOf(false, true).associateWith { up ->
                best
                    .map { (was, sofar) ->
                        val touching = touch(at(box, up), at(before, was))
                        sofar.first + up to sofar.second + cost(up, touching)
                    }.minBy { it.second }
            }
    }
    // On a tie, down wins: it comes first.
    val rows =
        best.values
            .minBy { it.second }
            .first
            .iterator()
    return boxes.map { it != null && rows.next() }
}

/**
 * Tops for two labels in one column, each wanted level with its line's end ([a], [b]). They never overlap: the
 * lower one moves down. Neither goes above 0 or below [bottom]: if the pair would go below, both move up together.
 * Returns the tops in the same order as given.
 */
fun stackedTops(
    a: Float,
    aHeight: Float,
    b: Float,
    bHeight: Float,
    bottom: Float,
): Pair<Float, Float> {
    var aTop = a.coerceAtLeast(0f)
    var bTop = b.coerceAtLeast(0f)
    if (aTop <= bTop) bTop = maxOf(bTop, aTop + aHeight) else aTop = maxOf(aTop, bTop + bHeight)
    val overflow = maxOf(aTop + aHeight, bTop + bHeight) - bottom
    if (overflow > 0) {
        aTop = (aTop - overflow).coerceAtLeast(0f)
        bTop = (bTop - overflow).coerceAtLeast(0f)
    }
    return aTop to bTop
}

/**
 * The colour of a day's number on the month calendar. With no time (or no shade) it follows the theme's [ink].
 * On the darkest shade it is white. On the lighter shades it stays dark in both themes, so it can be read.
 */
fun dayNumberColor(
    shade: Color?,
    none: Color,
    ink: Color,
): Color =
    when (shade) {
        null, none -> ink
        AppColors.Heat4 -> AppColors.OnAccent
        else -> LightPalette.ink // same in both themes: dark numbers stay readable on the light orange shades
    }

/** [left] moved so [text] stays inside the chart. */
private fun DrawScope.fit(
    left: Float,
    text: TextLayoutResult,
) = left.coerceAtMost(size.width - text.size.width).coerceAtLeast(0f)

private val IconColumn = AppSize.Icon + AppSpace.XS

internal val SmallBold = AppType.Meta.copy(fontWeight = FontWeight.SemiBold)
internal val BoldCaption = AppType.Caption.copy(fontWeight = FontWeight.Bold)
private val BarLabel: TextStyle = AppType.Caption.copy(fontWeight = FontWeight.SemiBold)
private val BoldMeta = AppType.Meta.copy(fontWeight = FontWeight.Bold)

internal const val DAYS_PER_WEEK = 7
internal const val MONTHS = 12
private const val SECONDS_PER_MINUTE = 60L
private const val SECONDS_PER_HOUR = 3_600L
private const val HEAT_1_UNDER_MINUTES = 45
private const val HEAT_2_UNDER_MINUTES = 75
private const val HEAT_3_UNDER_MINUTES = 120
private const val GRID_LINES = 4

/** A gap between bars is at most a quarter of a bar's room, so many thin bars stay visible. */
private const val BAR_GAP_SHARE = 4
