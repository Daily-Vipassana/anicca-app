package com.dalmia.anicca.ui.sit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.PartMinutes
import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.player.PlayerStatus
import com.dalmia.anicca.ui.common.rememberNotificationAsk
import com.dalmia.anicca.ui.nav.AppNavigator
import com.dalmia.anicca.ui.theme.AppColors
import kotlinx.coroutines.launch

/** Sit. If a sitting is already going, go straight to it. */
@Composable
fun SitRoute(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
) {
    val container = LocalAppContainer.current
    val player = container.player
    val status by player.status.collectAsStateWithLifecycle()
    val anapana by remember(container) { container.sitSettings.startWithAnapana() }.collectAsStateWithLifecycle(null)
    val saved by remember(container) { container.sitSettings.partMinutes() }.collectAsStateWithLifecycle(null)
    // Each tap shows at once, so fast taps build on each other before the save comes back.
    var tapped by remember { mutableStateOf<PartMinutes?>(null) }
    val minutes = tapped ?: saved
    // Once the last tap is saved, follow the saved minutes again, e.g. a change from the account.
    LaunchedEffect(saved) { if (saved == tapped) tapped = null }
    val scope = rememberCoroutineScope()
    // START was tapped and waits for the notification question to be answered.
    var pending by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(status) { if (status is PlayerStatus.Active) navigator.player() }

    fun start(plan: SittingPlan) {
        player.start(plan)
        navigator.player()
    }

    // The sitting's notification needs permission on Android 13+. Start either way.
    val askNotifications =
        rememberNotificationAsk {
            if (pending) {
                val on = anapana
                val chosen = minutes
                if (on != null && chosen != null) start(SittingPlan(on, chosen))
            }
            pending = false
        }

    // Black until the saved switch and minutes are read, so they never change on screen.
    Box(modifier.fillMaxSize().background(AppColors.DarkBackground)) {
        val startWithAnapana = anapana ?: return@Box
        val partMinutes = minutes ?: return@Box
        SitScreen(
            startWithAnapana = startWithAnapana,
            onToggleAnapana = { scope.launch { container.sitSettings.saveStartWithAnapana(it) } },
            minutes = partMinutes,
            onChangeMinutes = {
                tapped = it
                scope.launch { container.sitSettings.savePartMinutes(it) }
            },
            onStart = { plan ->
                if (askNotifications != null) {
                    pending = true
                    askNotifications()
                } else {
                    start(plan)
                }
            },
            onClose = navigator::back,
        )
    }
}
