package com.dalmia.anicca.ui.sit

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.player.PlayerStatus
import com.dalmia.anicca.ui.nav.AppNavigator

/** Sit. If a sitting is already going, go straight to it. */
@Composable
fun SitRoute(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
) {
    val player = LocalAppContainer.current.player
    val status by player.status.collectAsStateWithLifecycle()
    var anapana by rememberSaveable { mutableStateOf(true) }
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

    SitScreen(
        startWithAnapana = anapana,
        onToggleAnapana = { anapana = it },
        onStart = { plan ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pending = plan.startWithAnapana
                askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                start(plan)
            }
        },
        onClose = navigator::back,
        modifier = modifier,
    )
}
