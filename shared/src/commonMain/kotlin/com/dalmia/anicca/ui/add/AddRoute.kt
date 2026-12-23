package com.dalmia.anicca.ui.add

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.AppEvent
import com.dalmia.anicca.domain.ManualSittingDraft
import com.dalmia.anicca.domain.minutesSat
import com.dalmia.anicca.ui.nav.AppNavigator
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime

/** Keeps the form across rotation: epoch day, second of day, minutes. */
internal val DraftSaver =
    Saver<ManualSittingDraft, List<Long>>(
        save = { listOf(it.date.toEpochDays(), it.startTime.toSecondOfDay().toLong(), it.durationMinutes.toLong()) },
        restore = {
            ManualSittingDraft(LocalDate.fromEpochDays(it[0]), LocalTime.fromSecondOfDay(it[1].toInt()), it[2].toInt())
        },
    )

/**
 * Add a sitting by hand. ✕ goes back without saving. Save stores it and opens its screen in place
 * of this form, as when a timed sitting ends, so the phone's back button there goes home.
 */
@Composable
fun AddRoute(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
) {
    val container = LocalAppContainer.current
    val clock = container.clock
    val scope = rememberCoroutineScope()
    var draft by rememberSaveable(stateSaver = DraftSaver) {
        mutableStateOf(ManualSittingDraft.startingAt(clock.now(), clock.zone))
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
            ),
        onClose = navigator::back,
        onSave = {
            val at = clock.now()
            val atZone = clock.zone
            if (!saving && draft.problem(at, atZone) == null) {
                saving = true
                val sitting = draft.toSitting(at, atZone)
                scope.launch {
                    container.sittings.add(sitting)
                    container.analytics.log(AppEvent.SITTING_ADDED, minutesSat(sitting.timeSatSeconds))
                    navigator.back()
                    navigator.sitting(sitting.id)
                }
            }
        },
        onDateChange = { draft = draft.copy(date = it) },
        onTimeChange = { draft = draft.copy(startTime = it) },
        onDurationChange = { draft = draft.copy(durationMinutes = it) },
        modifier = modifier,
    )
}
