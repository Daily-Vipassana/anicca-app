package com.dalmia.anicca.ui.sit

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.player.PlayerStatus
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
    val scope = rememberCoroutineScope()
    var pending by rememberSaveable { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(status) { if (status is PlayerStatus.Active) navigator.player() }

    fun start(plan: SittingPlan) {
        player.start(plan)
        navigator.player()
    }

    // The sitting's notification needs permission on Android 13+. Start either way.
    val askNotifications =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            pending?.let { start(SittingPlan(it)) }
            pending = null
        }

    // Black until the saved switch is read, so it never flips on screen.
    Box(modifier.fillMaxSize().background(AppColors.DarkBackground)) {
        val startWithAnapana = anapana ?: return@Box
        SitScreen(
            startWithAnapana = startWithAnapana,
            onToggleAnapana = { scope.launch { container.sitSettings.saveStartWithAnapana(it) } },
            onStart = { plan ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pending = plan.startWithAnapana
                    askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    start(plan)
                }
            },
            onClose = navigator::back,
        )
    }
}
