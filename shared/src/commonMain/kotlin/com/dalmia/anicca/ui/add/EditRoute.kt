package com.dalmia.anicca.ui.add

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.ManualSittingDraft
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.ui.common.displayName
import com.dalmia.anicca.ui.common.rememberAppStrings
import com.dalmia.anicca.ui.common.withNameAndNote
import com.dalmia.anicca.ui.nav.AppNavigator
import com.dalmia.anicca.ui.theme.AppColors
import kotlinx.coroutines.flow.first

/** The sitting being loaded, or gone (deleted elsewhere). */
private sealed interface Loaded {
    data object Loading : Loaded

    data object Missing : Loaded

    data class Found(
        val sitting: Sitting,
    ) : Loaded
}

/**
 * Edit a saved sitting in the add form. One added by hand can change everything; one tracked in-app only its
 * name and note. ✕ goes back unchanged; Save updates the same sitting and goes back.
 */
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
    val zone = container.clock.zone
    val res = rememberAppStrings()
    val byHand = original.source == SittingSource.MANUAL
    SittingForm(
        navigator = navigator,
        opened = remember(original.id) { ManualSittingDraft.editing(original, zone) },
        openedName = original.displayName(res, zone),
        openedNote = original.note.orEmpty(),
        editing = true,
        editsTime = byHand,
        save = { draft, at, atZone, name, note ->
            val edited = if (byHand) draft.applyTo(original, at, atZone) else original
            container.sittings.save(edited.withNameAndNote(name, note, res, atZone))
            navigator.back()
        },
        modifier = modifier,
    )
}
