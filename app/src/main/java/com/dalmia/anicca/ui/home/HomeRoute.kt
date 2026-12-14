package com.dalmia.anicca.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.ui.nav.AppNavigator
import com.dalmia.anicca.ui.theme.AppColors
import kotlinx.coroutines.launch

/** Home: the streak, a paused sitting if there is one, then every sitting, newest first. */
@Composable
fun HomeRoute(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
) {
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    val sittings by remember(container) { container.sittings.sittings() }.collectAsStateWithLifecycle(null)
    val paused by remember(container) { container.pausedSitting.paused() }.collectAsStateWithLifecycle(null)
    val user by remember(container) { container.auth.user }.collectAsStateWithLifecycle(null)

    val loaded = sittings
    if (loaded == null) {
        Box(modifier.fillMaxSize().background(AppColors.Background))
        return
    }
    val now = container.clock.instant()
    HomeScreen(
        state = homeState(loaded, paused, user, now, container.clock.zone),
        onAdd = navigator::add,
        onProfile = navigator::profile,
        onStreak = navigator::calendar,
        onResume = navigator::player,
        onDeletePaused = { scope.launch { container.pausedSitting.clear() } },
        onSitting = navigator::sitting,
        onSit = navigator::sit,
        onProgress = navigator::progress,
        modifier = modifier,
    )
}
