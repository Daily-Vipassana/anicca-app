package com.dalmia.anicca.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.dalmia.anicca.R
import com.dalmia.anicca.ui.nav.BottomBar
import com.dalmia.anicca.ui.nav.Tab
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType

/** What the Progress screen shows, already formatted. */
data class ProgressState(
    val weekTime: String,
    val weekSittings: String,
    val weekDays: String,
    /** Bar heights as a share of the chart, oldest first; the last bar is this week. */
    val bars: List<Float>,
    /** Short month names under the chart, e.g. "Sep", "Oct". */
    val months: List<String>,
    val allTime: String,
    val allSittings: String,
    val average: String,
)

/** Progress: this week, the last 12 weeks as bars, and all time. Null state while loading. */
@Composable
fun ProgressScreen(
    state: ProgressState?,
    onHome: () -> Unit,
    onSit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().background(AppColors.Background)) {
        Box(Modifier.fillMaxWidth().background(AppColors.Surface).statusBarsPadding()) {
            Text(
                stringResource(R.string.progress_title),
                style = AppType.Title,
                color = AppColors.Ink,
                modifier = Modifier.padding(horizontal = AppSpace.LG, vertical = AppSpace.MD),
            )
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(AppSpace.SM),
            verticalArrangement = Arrangement.spacedBy(AppSpace.SM),
        ) {
            if (state != null) {
                StatsCard(
                    title = stringResource(R.string.progress_this_week),
                    stats =
                        listOf(
                            stringResource(R.string.progress_time) to state.weekTime,
                            stringResource(R.string.progress_sittings) to state.weekSittings,
                            stringResource(R.string.progress_days) to state.weekDays,
                        ),
                )
                ChartCard(bars = state.bars, months = state.months)
                StatsCard(
                    title = stringResource(R.string.progress_all_time),
                    stats =
                        listOf(
                            stringResource(R.string.progress_time) to state.allTime,
                            stringResource(R.string.progress_sittings) to state.allSittings,
                            stringResource(R.string.progress_average) to state.average,
                        ),
                )
            }
        }
        BottomBar(Tab.PROGRESS, onHome = onHome, onSit = onSit, onProgress = {})
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(AppColors.Surface, AppShape.Base)
            .padding(AppSpace.LG),
    ) {
        content()
    }
}

@Composable
private fun StatsCard(
    title: String,
    stats: List<Pair<String, String>>,
) {
    Card {
        Text(title, style = AppType.Title, color = AppColors.Ink)
        Spacer(Modifier.height(AppSpace.MD))
        Row(Modifier.fillMaxWidth()) {
            stats.forEach { (label, value) ->
                Column(Modifier.weight(1f)) {
                    Text(label, style = AppType.Caption, color = AppColors.Ink)
                    Text(value, style = AppType.Stat.copy(fontWeight = FontWeight.Normal), color = AppColors.Ink)
                }
            }
        }
    }
}

@Composable
private fun ChartCard(
    bars: List<Float>,
    months: List<String>,
) {
    Card {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text(
                stringResource(R.string.progress_last_12_weeks),
                style = AppType.Title,
                color = AppColors.Ink,
                modifier = Modifier.weight(1f),
            )
            Text(stringResource(R.string.progress_hours_a_week), style = AppType.Caption, color = AppColors.Ink)
        }
        Spacer(Modifier.height(AppSpace.LG))
        Row(
            Modifier.fillMaxWidth().height(AppSize.ChartHeight),
            horizontalArrangement = Arrangement.spacedBy(AppSize.ChartBarGap),
            verticalAlignment = Alignment.Bottom,
        ) {
            bars.forEachIndexed { index, height ->
                val current = index == bars.lastIndex
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(height.coerceIn(0f, 1f))
                        .background(if (current) AppColors.BarCurrent else AppColors.BarPast)
                        .testTag(if (current) TAG_BAR_CURRENT else TAG_BAR_PAST),
                )
            }
        }
        HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
        Spacer(Modifier.height(AppSpace.XS))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            months.forEach { Text(it, style = AppType.Caption, color = AppColors.Ink) }
        }
    }
}

internal const val TAG_BAR_PAST = "bar_past"
internal const val TAG_BAR_CURRENT = "bar_current"
