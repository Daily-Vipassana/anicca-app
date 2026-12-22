package com.dalmia.anicca.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.ui.common.rememberNow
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
    // Starts as seen, so the tips never flash up while the saved answer is read.
    val tipsSeen by remember(container) { container.tips.seen() }.collectAsStateWithLifecycle(true)

    val clock = container.clock
    val now = rememberNow(clock)

    val loaded = sittings
    if (loaded == null) {
        Box(modifier.fillMaxSize().background(AppColors.Background))
        return
    }
    HomeScreen(
        state = homeState(loaded, paused, user, now, clock.zone, LocalResources.current),
        onAdd = navigator::add,
        onProfile = navigator::profile,
        onStreak = navigator::calendar,
        onResume = {
            paused?.let(container.player::resumeKept)
            navigator.player()
        },
        onDeletePaused = container.player::discard,
        onSit = navigator::sit,
        onProgress = navigator::progress,
        onEdit = navigator::edit,
        onDelete = { id -> scope.launch { container.sittings.delete(id) } },
        onShare = navigator::share,
        onOpen = { id -> navigator.sitting(id, petals = false) },
        showTips = !tipsSeen,
        onTipsDone = { scope.launch { container.tips.markSeen() } },
        modifier = modifier,
    )
}
