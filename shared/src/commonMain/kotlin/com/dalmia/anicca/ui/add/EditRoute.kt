package com.dalmia.anicca.ui.add

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.ManualSittingDraft
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.ui.nav.AppNavigator
import com.dalmia.anicca.ui.theme.AppColors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime

/** The sitting being loaded, or gone (deleted elsewhere). */
private sealed interface Loaded {
    data object Loading : Loaded

    data object Missing : Loaded

    data class Found(
        val sitting: Sitting,
    ) : Loaded
}

/** Edit a saved sitting in the add form. ✕ goes back unchanged; Save updates the same sitting and goes back. */
@Composable
fun EditRoute(
    navigator: AppNavigator,
    id: String,
    modifier: Modifier = Modifier,
) {
    val container = LocalAppContainer.current
    val loaded by produceState<Loaded>(Loaded.Loading, container, id) {
        value = container.sittings
            .sitting(id)
            .first()
            ?.let { Loaded.Found(it) } ?: Loaded.Missing
    }
    when (val state = loaded) {
        Loaded.Loading -> Box(modifier.fillMaxSize().background(AppColors.Background))
        Loaded.Missing -> LaunchedEffect(Unit) { navigator.back() }
        is Loaded.Found -> EditForm(navigator, state.sitting, modifier)
    }
}

@Composable
private fun EditForm(
    navigator: AppNavigator,
    original: Sitting,
    modifier: Modifier = Modifier,
) {
    val container = LocalAppContainer.current
    val clock = container.clock
    val scope = rememberCoroutineScope()
    var draft by rememberSaveable(original.id, stateSaver = DraftSaver) {
        mutableStateOf(ManualSittingDraft.editing(original, clock.zone))
    }
    var saving by remember { mutableStateOf(false) }
    val now = clock.now()
    val zone = clock.zone

    AddSittingScreen(
        state =
            AddSittingState(
                draft = draft,
                today = now.toLocalDateTime(zone).date,
                problem = draft.problem(now, zone),
                saving = saving,
                editing = true,
            ),
        onClose = navigator::back,
        onSave = {
            val at = clock.now()
            val atZone = clock.zone
            if (!saving && draft.problem(at, atZone) == null) {
                saving = true
                val edited = draft.applyTo(original, at, atZone)
                scope.launch {
                    container.sittings.save(edited)
                    navigator.back()
                }
            }
        },
        onDateChange = { draft = draft.copy(date = it) },
        onTimeChange = { draft = draft.copy(startTime = it) },
        onDurationChange = { draft = draft.copy(durationMinutes = it) },
        modifier = modifier,
    )
}
