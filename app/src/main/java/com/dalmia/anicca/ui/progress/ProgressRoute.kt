package com.dalmia.anicca.ui.progress

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.ProgressStats
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.barHeights
import com.dalmia.anicca.domain.chartMonths
import com.dalmia.anicca.domain.formatSittingDuration
import com.dalmia.anicca.domain.progressStats
import com.dalmia.anicca.ui.nav.AppNavigator
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.format.TextStyle
import java.util.Locale

/** Progress: reads every sitting and shows this week, the last 12 weeks and all time. */
@Composable
fun ProgressRoute(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
) {
    val container = LocalAppContainer.current
    val clock = container.clock
    val stateFlow =
        remember(container) {
            container.sittings.sittings().map { progressState(it, clock) }
        }
    val state by stateFlow.collectAsStateWithLifecycle(initialValue = null)

    ProgressScreen(state = state, onHome = navigator::home, onSit = navigator::sit, modifier = modifier)
}

private fun progressState(
    sittings: List<Sitting>,
    clock: Clock,
): ProgressState = progressStats(sittings, clock.instant(), clock.zone).toState(Locale.getDefault())

/** Formats the numbers for the screen. No rules here: they live in domain/ProgressStats. */
internal fun ProgressStats.toState(locale: Locale): ProgressState =
    ProgressState(
        weekTime = formatSittingDuration(thisWeek.timeSatSeconds),
        weekSittings = thisWeek.sittings.toString(),
        weekDays = thisWeek.days.toString(),
        bars = barHeights(weeks),
        months = chartMonths(weeks).map { it.getDisplayName(TextStyle.SHORT, locale) },
        allTime = formatSittingDuration(allTime.timeSatSeconds),
        allSittings = allTime.sittings.toString(),
        average = formatSittingDuration(allTime.averageSeconds),
    )
