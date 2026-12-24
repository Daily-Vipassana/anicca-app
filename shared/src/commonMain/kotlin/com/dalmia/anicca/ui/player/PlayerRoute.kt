package com.dalmia.anicca.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.shouldAskBeforeEnding
import com.dalmia.anicca.player.PlayerStatus
import com.dalmia.anicca.ui.nav.AppNavigator
import kotlinx.coroutines.launch

/**
 * The running sitting. Finish under the threshold asks first (Save / Continue / Delete);
 * otherwise it saves. When the time runs out by itself, the sitting is saved too. Either way the note screen opens.
 */
@Composable
fun PlayerRoute(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
) {
    val player = LocalAppContainer.current.player
    val status by player.status.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var endSheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(status) {
        when (val now = status) {
            is PlayerStatus.Completed -> {
                player.acknowledgeCompleted()
                navigator.note(now.sittingId)
            }

            PlayerStatus.Idle -> {
                navigator.home()
            }

            is PlayerStatus.Active -> {
                // Still sitting: stay here.
            }
        }
    }

    val active = status as? PlayerStatus.Active ?: return

    fun saveAndNote() {
        scope.launch { player.finish()?.let(navigator::note) }
    }

    PlayerScreen(
        session = active.session,
        saving = active.saving,
        showEndSheet = endSheet,
        actions =
            PlayerActions(
                onMinimise = navigator::home,
                onSkip = player::skipToNext,
                onPause = player::pause,
                onResume = player::resume,
                onFinish = {
                    if (shouldAskBeforeEnding(active.session.timeSatSeconds)) endSheet = true else saveAndNote()
                },
                onSave = {
                    endSheet = false
                    saveAndNote()
                },
                onContinue = {
                    endSheet = false
                    player.resume()
                },
                onDelete = {
                    endSheet = false
                    player.discard()
                },
            ),
        modifier = modifier,
    )
}
