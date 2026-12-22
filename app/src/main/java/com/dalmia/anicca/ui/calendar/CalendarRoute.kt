package com.dalmia.anicca.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.ui.nav.AppNavigator
import com.dalmia.anicca.ui.theme.AppColors

/** The streak calendar: every week back to the first session, view only. */
@Composable
fun CalendarRoute(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
) {
    val container = LocalAppContainer.current
    val sittings by remember(container) { container.sittings.sittings() }.collectAsStateWithLifecycle(null)

    val loaded = sittings
    if (loaded == null) {
        Box(modifier.fillMaxSize().background(AppColors.Surface))
        return
    }
    CalendarScreen(
        state =
            calendarState(
                loaded,
                container.clock.instant(),
                container.clock.zone,
                LocalLocale.current.platformLocale,
            ),
        onBack = navigator::back,
        modifier = modifier,
    )
}
