package com.dalmia.anicca.ui.add

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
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
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.minutesSat
import com.dalmia.anicca.domain.storedName
import com.dalmia.anicca.domain.storedNote
import com.dalmia.anicca.domain.timeOfDay
import com.dalmia.anicca.ui.common.AppStrings
import com.dalmia.anicca.ui.common.defaultName
import com.dalmia.anicca.ui.common.rememberAppStrings
import com.dalmia.anicca.ui.common.rememberLeaveGuard
import com.dalmia.anicca.ui.nav.AppNavigator
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Keeps the form across rotation: epoch day, second of day, minutes. */
internal val DraftSaver =
    Saver<ManualSittingDraft, List<Long>>(
        save = { listOf(it.date.toEpochDays(), it.startTime.toSecondOfDay().toLong(), it.durationMinutes.toLong()) },
        restore = {
            ManualSittingDraft(LocalDate.fromEpochDays(it[0]), LocalTime.fromSecondOfDay(it[1].toInt()), it[2].toInt())
        },
    )

/**
 * Add a sitting by hand. ✕ goes back without saving, asking first if anything changed. Save stores it and
 * opens its screen in place of this form, as when a timed sitting ends, so the phone's back button there goes home.
 */
@Composable
fun AddRoute(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
) {
    val container = LocalAppContainer.current
    val clock = container.clock
    val opened = rememberSaveable(saver = DraftSaver) { ManualSittingDraft.startingAt(clock.now(), clock.zone) }
    val res = rememberAppStrings()
    SittingForm(
        navigator = navigator,
        opened = opened,
        openedName = defaultName(res, opened.startAt(clock.zone), clock.zone),
        openedNote = "",
        editing = false,
        editsTime = true,
        save = { draft, at, zone, name, note ->
            val sitting = draft.toSitting(at, zone).withNameAndNote(name, note, res, zone)
            container.sittings.add(sitting)
            container.analytics.log(AppEvent.SITTING_ADDED, minutesSat(sitting.timeSatSeconds))
            navigator.back()
            navigator.sitting(sitting.id)
        },
        modifier = modifier,
    )
}

/**
 * The add and edit forms: the sky, the Date / Start time / Duration card when [editsTime], and the name and note.
 * A name still showing the default name follows the start time; once the person types their own, it stays.
 * ✕ and the phone's Back ask "Discard your changes?" when anything differs from what the form opened with.
 * [save] gets the form's values once Save is tapped and the form can be saved; it runs once.
 */
@Composable
internal fun SittingForm(
    navigator: AppNavigator,
    opened: ManualSittingDraft,
    openedName: String,
    openedNote: String,
    editing: Boolean,
    editsTime: Boolean,
    save: suspend (draft: ManualSittingDraft, at: Instant, zone: TimeZone, name: String, note: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clock = LocalAppContainer.current.clock
    val scope = rememberCoroutineScope()
    val res = rememberAppStrings()
    var draft by rememberSaveable(opened, stateSaver = DraftSaver) { mutableStateOf(opened) }
    val name = rememberTextFieldState(openedName)
    val note = rememberTextFieldState(openedNote)
    var saving by remember { mutableStateOf(false) }
    val now = clock.now()
    val zone = clock.zone

    fun moveTo(next: ManualSittingDraft) {
        if (name.text.toString() == defaultName(res, draft.startAt(zone), zone)) {
            name.setTextAndPlaceCursorAtEnd(defaultName(res, next.startAt(zone), zone))
        }
        draft = next
    }

    val changed = draft != opened || name.text.toString() != openedName || note.text.toString() != openedNote
    val close = rememberLeaveGuard(changed, navigator::back)

    AddSittingScreen(
        state =
            AddSittingState(
                draft = draft,
                today = now.toLocalDateTime(zone).date,
                problem = if (editsTime) draft.problem(now, zone) else null,
                sky = timeOfDay(draft.startAt(zone), zone),
                saving = saving,
                editing = editing,
                editsTime = editsTime,
            ),
        name = name,
        note = note,
        onClose = close,
        onSave = {
            val at = clock.now()
            val atZone = clock.zone
            if (!saving && (!editsTime || draft.problem(at, atZone) == null)) {
                saving = true
                val saved = draft
                scope.launch { save(saved, at, atZone, name.text.toString(), note.text.toString()) }
            }
        },
        onDateChange = { moveTo(draft.copy(date = it)) },
        onTimeChange = { moveTo(draft.copy(startTime = it)) },
        onDurationChange = { draft = draft.copy(durationMinutes = it) },
        modifier = modifier,
    )
}

/** This sitting with the typed name and note as stored: a name equal to its default name is left out. */
internal fun Sitting.withNameAndNote(
    typedName: String,
    typedNote: String,
    res: AppStrings,
    zone: TimeZone,
) = copy(name = storedName(typedName, defaultName(res, startedAt, zone)), note = storedNote(typedNote))
