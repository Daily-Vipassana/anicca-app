package com.dalmia.anicca.ui.note

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.storedName
import com.dalmia.anicca.domain.storedNote
import com.dalmia.anicca.domain.timeOfDay
import com.dalmia.anicca.ui.common.defaultName
import com.dalmia.anicca.ui.common.displayName
import com.dalmia.anicca.ui.common.rememberAppStrings
import com.dalmia.anicca.ui.common.rememberLeaveGuard
import com.dalmia.anicca.ui.nav.AppNavigator
import com.dalmia.anicca.ui.theme.AppColors
import kotlinx.coroutines.launch

/**
 * Right after a timed session is saved: name it and write how it went. Save stores both and opens the
 * session screen in place of this one; the phone's Back opens it without saving, asking first if
 * something was typed. If the session no longer exists (deleted), goes home.
 */
@Composable
fun NoteRoute(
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

    val res = rememberAppStrings()
    val zone = container.clock.zone
    val defaultName = defaultName(res, sitting.startedAt, zone)
    val openedName = remember { sitting.displayName(res, zone) }
    val openedNote = remember { sitting.note.orEmpty() }
    val name = rememberTextFieldState(openedName)
    val note = rememberTextFieldState(openedNote)
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }

    fun openSitting() {
        navigator.back()
        navigator.sitting(id)
    }
    val changed = name.text.toString() != openedName || note.text.toString() != openedNote
    rememberLeaveGuard(changed, onLeave = ::openSitting)
    // With nothing changed the guard leaves Back alone; here it must still open the session, not the player.
    NavigationBackHandler(
        rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = !changed,
        onBackCompleted = ::openSitting,
    )

    NoteScreen(
        sky = timeOfDay(sitting.startedAt, zone),
        name = name,
        note = note,
        saving = saving,
        // NoteScreen turns Save off while saving, so it cannot run twice.
        onSave = {
            saving = true
            val named =
                sitting.copy(
                    name = storedName(name.text.toString(), defaultName),
                    note = storedNote(note.text.toString()),
                )
            scope.launch {
                container.sittings.save(named)
                openSitting()
            }
        },
        modifier = modifier,
    )
}
