package com.dalmia.anicca.ui.add

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import com.dalmia.anicca.domain.ManualSittingDraft
import com.dalmia.anicca.domain.ManualSittingProblem
import com.dalmia.anicca.domain.TimeOfDay
import com.dalmia.anicca.domain.formatManualDuration
import com.dalmia.anicca.domain.manualDay
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.add_close
import com.dalmia.anicca.shared.resources.add_date
import com.dalmia.anicca.shared.resources.add_duration
import com.dalmia.anicca.shared.resources.add_save
import com.dalmia.anicca.shared.resources.add_start_time
import com.dalmia.anicca.shared.resources.add_title
import com.dalmia.anicca.shared.resources.edit_title
import com.dalmia.anicca.shared.resources.ic_close
import com.dalmia.anicca.ui.common.NameAndNoteFields
import com.dalmia.anicca.ui.common.clockTime
import com.dalmia.anicca.ui.common.durationUnits
import com.dalmia.anicca.ui.common.manualDay
import com.dalmia.anicca.ui.common.rememberAppStrings
import com.dalmia.anicca.ui.common.stringResource
import com.dalmia.anicca.ui.sitting.skyImage
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.painterResource

/** What the "Add a sitting" form shows. Rules live in [ManualSittingDraft]. */
@Immutable
data class AddSittingState(
    val draft: ManualSittingDraft,
    val today: LocalDate,
    val problem: ManualSittingProblem?,
    /** The sky under the top bar, for the start time. */
    val sky: TimeOfDay,
    /** True once Save is tapped, so it can't save twice. */
    val saving: Boolean = false,
    /** True when changing a saved sitting: the title says "Edit sitting". */
    val editing: Boolean = false,
    /** False for a sitting tracked in-app: only its name and note can change, so the Date, Start time and Duration rows are hidden. */
    val editsTime: Boolean = true,
) {
    val canSave: Boolean get() = problem == null && !saving
}

private enum class Picker { DATE, TIME, DURATION }

/**
 * Add or edit a sitting: ✕, title, Save; the sky; Date / Start time / Duration rows that open pickers;
 * then the name and note boxes. The page scrolls when the keyboard covers it.
 */
@Composable
fun AddSittingScreen(
    state: AddSittingState,
    name: TextFieldState,
    note: TextFieldState,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onTimeChange: (LocalTime) -> Unit,
    onDurationChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf<Picker?>(null) }

    Column(modifier.fillMaxSize().background(AppColors.Background)) {
        TopBar(editing = state.editing, canSave = state.canSave, onClose = onClose, onSave = onSave)
        Column(
            Modifier
                .weight(1f)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = AppSpace.SM),
        ) {
            Image(
                painterResource(state.sky.skyImage()),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(AppSize.SkyForm),
            )
            if (state.editsTime) TimeCard(state, onOpen = { open = it })
            NameAndNoteFields(
                name,
                note,
                Modifier
                    .padding(start = AppSpace.SM, end = AppSpace.SM, top = AppSpace.SM)
                    .fillMaxWidth()
                    .background(AppColors.Surface, AppShape.Base)
                    .padding(AppSpace.LG),
            )
        }
    }

    val close = { open = null }
    when (open) {
        Picker.DATE -> {
            DatePickerSheet(
                initial = state.draft.date,
                today = state.today,
                onDismiss = close,
                onDone = {
                    onDateChange(it)
                    open = null
                },
            )
        }

        Picker.TIME -> {
            TimePickerSheet(
                title = stringResource(Res.string.add_start_time),
                initial = state.draft.startTime,
                onDismiss = close,
                onDone = {
                    onTimeChange(it)
                    open = null
                },
            )
        }

        Picker.DURATION -> {
            DurationPickerSheet(
                initialMinutes = state.draft.durationMinutes,
                onDismiss = close,
                onDone = {
                    onDurationChange(it)
                    open = null
                },
            )
        }

        null -> {}
    }
}

@Composable
private fun TimeCard(
    state: AddSittingState,
    onOpen: (Picker) -> Unit,
) {
    val res = rememberAppStrings()
    Column(
        Modifier
            .padding(start = AppSpace.SM, end = AppSpace.SM, top = AppSpace.SM)
            .fillMaxWidth()
            .background(AppColors.Surface, AppShape.Base)
            .padding(horizontal = AppSpace.LG),
    ) {
        FormRow(
            label = stringResource(Res.string.add_date),
            value = manualDay(res, manualDay(state.draft.date, state.today)),
            onClick = { onOpen(Picker.DATE) },
        )
        HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
        FormRow(
            label = stringResource(Res.string.add_start_time),
            value = clockTime(res, state.draft.startTime),
            isProblem = state.problem == ManualSittingProblem.IN_THE_FUTURE,
            onClick = { onOpen(Picker.TIME) },
        )
        HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
        FormRow(
            label = stringResource(Res.string.add_duration),
            value = formatManualDuration(state.draft.durationMinutes, durationUnits(res)),
            isProblem =
                state.problem == ManualSittingProblem.NO_DURATION ||
                    state.problem == ManualSittingProblem.TOO_LONG,
            onClick = { onOpen(Picker.DURATION) },
        )
    }
}

@Composable
private fun TopBar(
    editing: Boolean,
    canSave: Boolean,
    onClose: () -> Unit,
    onSave: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().background(AppColors.Surface).statusBarsPadding()) {
        Box(Modifier.fillMaxWidth().padding(horizontal = AppSpace.SM, vertical = AppSpace.XS)) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.align(Alignment.CenterStart).size(AppSize.TouchMin),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_close),
                    contentDescription = stringResource(Res.string.add_close),
                    tint = AppColors.Ink,
                )
            }
            Text(
                stringResource(if (editing) Res.string.edit_title else Res.string.add_title),
                style = AppType.Title,
                color = AppColors.Ink,
                modifier = Modifier.align(Alignment.Center),
            )
            TextButton(
                onClick = onSave,
                enabled = canSave,
                shape = AppShape.Base,
                modifier = Modifier.align(Alignment.CenterEnd).height(AppSize.TouchMin),
            ) {
                Text(
                    stringResource(Res.string.add_save),
                    style = AppType.Body.copy(fontWeight = FontWeight.SemiBold),
                    // Disabled keeps a readable ink colour: high contrast everywhere.
                    color = if (canSave) AppColors.AccentText else AppColors.InkSoft,
                )
            }
        }
        HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
    }
}

@Composable
private fun FormRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    isProblem: Boolean = false,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = label, onClick = onClick)
            .padding(vertical = AppSpace.LG),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = AppType.Body, color = AppColors.Ink)
        Text(
            value,
            style = AppType.Body.copy(fontWeight = FontWeight.SemiBold),
            color = if (isProblem) AppColors.DestructiveText else AppColors.Ink,
        )
    }
}
