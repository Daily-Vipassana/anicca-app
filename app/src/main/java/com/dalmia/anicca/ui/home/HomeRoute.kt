package com.dalmia.anicca.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.nextMidnight
import com.dalmia.anicca.ui.nav.AppNavigator
import com.dalmia.anicca.ui.theme.AppColors
import kotlinx.coroutines.delay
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

    // "Today", the week bubbles and the streak depend on the date: refresh when the app comes back
    // and at each local midnight while Home stays open.
    val clock = container.clock
    var now by remember(clock) { mutableStateOf(clock.instant()) }
    LifecycleResumeEffect(clock) {
        now = clock.instant()
        onPauseOrDispose {}
    }
    LaunchedEffect(now) {
        delay(nextMidnight(now, clock.zone).toEpochMilli() - now.toEpochMilli())
        now = clock.instant()
    }

    val loaded = sittings
    if (loaded == null) {
        Box(modifier.fillMaxSize().background(AppColors.Background))
        return
    }
    HomeScreen(
        state = homeState(loaded, paused, user, now, clock.zone),
        onAdd = navigator::add,
        onProfile = navigator::profile,
        onStreak = navigator::calendar,
        onResume = navigator::player,
        onDeletePaused = { scope.launch { container.pausedSitting.clear() } },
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
