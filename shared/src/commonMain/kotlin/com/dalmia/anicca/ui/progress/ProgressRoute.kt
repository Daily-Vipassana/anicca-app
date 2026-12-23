package com.dalmia.anicca.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.Period
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.progress_tab_all_time
import com.dalmia.anicca.shared.resources.progress_tab_month
import com.dalmia.anicca.shared.resources.progress_tab_week
import com.dalmia.anicca.shared.resources.progress_tab_year
import com.dalmia.anicca.shared.resources.progress_title
import com.dalmia.anicca.ui.common.rememberNow
import com.dalmia.anicca.ui.common.stringResource
import com.dalmia.anicca.ui.nav.AppNavigator
import com.dalmia.anicca.ui.nav.BottomBar
import com.dalmia.anicca.ui.nav.Tab
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource

/** The tabs at the top of Progress. All time has no period. */
internal enum class ProgressTab(
    val label: StringResource,
    val period: Period?,
) {
    ALL_TIME(Res.string.progress_tab_all_time, null),
    WEEK(Res.string.progress_tab_week, Period.WEEK),
    MONTH(Res.string.progress_tab_month, Period.MONTH),
    YEAR(Res.string.progress_tab_year, Period.YEAR),
}

/** Progress: All time, Week, Month and Year, worked out from every session. All time opens first. */
@Composable
fun ProgressRoute(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
) {
    val container = LocalAppContainer.current
    val sittings by remember(container) { container.sittings.sittings() }.collectAsStateWithLifecycle(null)
    val now = rememberNow(container.clock)
    val zone = container.clock.zone
    val pages = rememberPagerState { ProgressTab.entries.size }
    // How many weeks, months or years before the current one the tab shows. A new tab starts at the current one.
    var back by rememberSaveable { mutableIntStateOf(0) }
    // drop(1): the first value is the page already open, which must keep its [back] after the screen turns.
    LaunchedEffect(pages) { snapshotFlow { pages.settledPage }.drop(1).collect { back = 0 } }
    val scope = rememberCoroutineScope()

    Column(modifier.fillMaxSize().background(AppColors.Background)) {
        Header(ProgressTab.entries[pages.targetPage]) { picked ->
            // Tapping the open tab goes back to the current period; another tab resets it once it settles.
            if (picked.ordinal == pages.settledPage) back = 0
            scope.launch { pages.animateScrollToPage(picked.ordinal) }
        }
        val loaded = sittings
        HorizontalPager(
            pages,
            Modifier.weight(1f).fillMaxWidth().testTag(ProgressTags.PAGES),
            verticalAlignment = Alignment.Top,
        ) { page ->
            val period = ProgressTab.entries[page].period
            val scroll = rememberScrollState()
            // A tab sliding in opens at the top; the open tab keeps its place when the screen turns.
            LaunchedEffect(Unit) { if (page != pages.settledPage) scroll.scrollTo(0) }
            Box(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(AppSpace.MD),
            ) {
                if (loaded != null) {
                    if (period == null) {
                        AllTimeCards(loaded, now, zone, onStreak = navigator::calendar)
                    } else {
                        PeriodCards(
                            period,
                            loaded,
                            now.toLocalDateTime(zone).date,
                            zone,
                            // A tab sliding in shows the current period, as it will once it settles.
                            back = if (page == pages.settledPage) back else 0,
                            onBack = { back++ },
                            onNext = { back-- },
                        )
                    }
                }
            }
        }
        BottomBar(Tab.PROGRESS, onHome = navigator::home, onSit = navigator::sit, onProgress = {})
    }
}

/** The white bar: "Progress", then All time, Week, Month and Year. The selected one is ink with white text. */
@Composable
private fun Header(
    selected: ProgressTab,
    onSelect: (ProgressTab) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(AppColors.Surface)
            .statusBarsPadding()
            .padding(horizontal = AppSpace.LG, vertical = AppSpace.MD),
    ) {
        Text(stringResource(Res.string.progress_title), style = AppType.Title, color = AppColors.Ink)
        Spacer(Modifier.height(AppSpace.MD))
        Row(
            Modifier
                .fillMaxWidth()
                .height(AppSize.TouchMin)
                .border(AppSize.Hairline, AppColors.Hairline, AppShape.Base)
                .padding(AppSpace.XS / 2)
                .selectableGroup(),
        ) {
            ProgressTab.entries.forEach { tab ->
                val isSelected = tab == selected
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(AppShape.Base)
                        .then(if (isSelected) Modifier.background(AppColors.Ink) else Modifier)
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(tab.label),
                        style = SmallBold,
                        color = if (isSelected) AppColors.Surface else AppColors.Ink,
                    )
                }
            }
        }
    }
}
