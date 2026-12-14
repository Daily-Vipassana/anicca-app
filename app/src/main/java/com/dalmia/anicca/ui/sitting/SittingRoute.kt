package com.dalmia.anicca.ui.sitting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.ui.nav.AppNavigator
import com.dalmia.anicca.ui.theme.AppColors

/** One sitting, after it ends or when opened from Home. If it no longer exists (deleted), goes home. */
@Composable
fun SittingRoute(
    navigator: AppNavigator,
    id: String,
    modifier: Modifier = Modifier,
) {
    val container = LocalAppContainer.current
    val sittings by remember(container) { container.sittings.sittings() }.collectAsStateWithLifecycle(null)
    val loaded: List<Sitting>? = sittings
    val sitting = loaded?.firstOrNull { it.id == id }

    if (loaded != null && sitting == null) {
        LaunchedEffect(id) { navigator.home() }
    }
    if (loaded == null || sitting == null) {
        Box(modifier.fillMaxSize().background(AppColors.Surface))
        return
    }
    SittingScreen(
        state = sittingState(sitting, loaded, container.clock.instant(), container.clock.zone),
        // The back arrow leaves the sitting the same way Done does, as in the mockups.
        onBack = navigator::home,
        onShare = { navigator.share(id) },
        onDone = navigator::home,
        modifier = modifier,
    )
}
