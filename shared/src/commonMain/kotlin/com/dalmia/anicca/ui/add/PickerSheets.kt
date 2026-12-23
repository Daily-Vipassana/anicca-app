package com.dalmia.anicca.ui.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Shapes
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.dalmia.anicca.domain.ManualSittingDraft
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.add_date
import com.dalmia.anicca.shared.resources.add_done
import com.dalmia.anicca.shared.resources.add_duration
import com.dalmia.anicca.shared.resources.add_fewer_hours
import com.dalmia.anicca.shared.resources.add_fewer_minutes
import com.dalmia.anicca.shared.resources.add_hours
import com.dalmia.anicca.shared.resources.add_minutes
import com.dalmia.anicca.shared.resources.add_more_hours
import com.dalmia.anicca.shared.resources.add_more_minutes
import com.dalmia.anicca.shared.resources.ic_add
import com.dalmia.anicca.shared.resources.ic_remove
import com.dalmia.anicca.ui.common.stringResource
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import kotlin.time.Instant

private const val MINUTES_PER_HOUR = 60
private const val MAX_HOURS = ManualSittingDraft.MAX_DURATION_MINUTES / MINUTES_PER_HOUR
private const val MINUTE_STEP = ManualSittingDraft.ROUND_TO_MINUTES
private const val LAST_MINUTE_MARK = MINUTES_PER_HOUR - MINUTE_STEP

/** Material's pickers, made flat: every container corner is our 4 dp. */
private val flatShapes =
    Shapes(
        extraSmall = AppShape.Base,
        small = AppShape.Base,
        medium = AppShape.Base,
        large = AppShape.Base,
        extraLarge = AppShape.Base,
    )

/** The picker sheet: title, the picker, then one primary button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickerSheet(
    title: String,
    onDismiss: () -> Unit,
    onDone: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // Opens straight to full height: no half-open step.
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
        shape = AppShape.SheetTop,
        containerColor = AppColors.Surface,
        contentColor = AppColors.Ink,
        scrimColor = AppColors.ScrimLight,
        dragHandle = null,
    ) {
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme,
            shapes = flatShapes,
            typography = MaterialTheme.typography,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    // The clock and calendar are tall: small phones scroll to Done.
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(AppSpace.LG),
            ) {
                Text(title, style = AppType.SheetTitle, color = AppColors.Ink)
                content()
                Button(
                    onClick = onDone,
                    shape = AppShape.Base,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = AppColors.Accent,
                            contentColor = AppColors.OnAccent,
                        ),
                    modifier = Modifier.fillMaxWidth().height(AppSize.ButtonHeight),
                ) {
                    Text(stringResource(Res.string.add_done), style = AppType.Title)
                }
            }
        }
    }
}

/** Material's date picker. Days after today can't be picked. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DatePickerSheet(
    initial: LocalDate,
    today: LocalDate,
    onDismiss: () -> Unit,
    onDone: (LocalDate) -> Unit,
) {
    val lastDay = today.toUtcMillis()
    val pickerState =
        rememberDatePickerState(
            initialSelectedDateMillis = initial.toUtcMillis(),
            yearRange = (today.year - 100)..today.year,
            selectableDates =
                remember(lastDay) {
                    object : SelectableDates {
                        override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= lastDay

                        override fun isSelectableYear(year: Int) = year <= today.year
                    }
                },
        )
    PickerSheet(
        title = stringResource(Res.string.add_date),
        onDismiss = onDismiss,
        onDone = { onDone(pickerState.selectedDateMillis?.toUtcDate() ?: initial) },
    ) {
        DatePicker(
            state = pickerState,
            title = null,
            headline = null,
            showModeToggle = false,
            colors =
                DatePickerDefaults.colors(
                    containerColor = AppColors.Surface,
                    weekdayContentColor = AppColors.Ink,
                    navigationContentColor = AppColors.Ink,
                    yearContentColor = AppColors.Ink,
                    currentYearContentColor = AppColors.AccentText,
                    selectedYearContainerColor = AppColors.Accent,
                    selectedYearContentColor = AppColors.OnAccent,
                    dayContentColor = AppColors.Ink,
                    selectedDayContainerColor = AppColors.Accent,
                    selectedDayContentColor = AppColors.OnAccent,
                    todayContentColor = AppColors.AccentText,
                    todayDateBorderColor = AppColors.Accent,
                    dividerColor = AppColors.Hairline,
                ),
        )
    }
}

/** Material's time picker on a 12 hour clock. Also picks the reminder times on Profile. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimePickerSheet(
    title: String,
    initial: LocalTime,
    onDismiss: () -> Unit,
    onDone: (LocalTime) -> Unit,
) {
    val pickerState =
        rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = false)
    PickerSheet(
        title = title,
        onDismiss = onDismiss,
        onDone = { onDone(LocalTime(pickerState.hour, pickerState.minute)) },
    ) {
        TimePicker(
            state = pickerState,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = AppSpace.LG),
            colors =
                TimePickerDefaults.colors(
                    clockDialColor = AppColors.Background,
                    clockDialSelectedContentColor = AppColors.OnAccent,
                    clockDialContentColor = AppColors.Ink,
                    selectorColor = AppColors.Accent,
                    containerColor = AppColors.Surface,
                    periodSelectorBorderColor = AppColors.Hairline,
                    periodSelectorSelectedContainerColor = AppColors.Accent,
                    periodSelectorContainerColor = AppColors.Surface,
                    periodSelectorSelectedContentColor = AppColors.OnAccent,
                    periodSelectorContentColor = AppColors.Ink,
                    timeSelectorSelectedContainerColor = AppColors.Accent,
                    timeSelectorContainerColor = AppColors.Background,
                    timeSelectorSelectedContentColor = AppColors.OnAccent,
                    timeSelectorContentColor = AppColors.Ink,
                ),
        )
    }
}

/** Hours (0–24) and minutes (5 minute steps), each with − and +. */
@Composable
internal fun DurationPickerSheet(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onDone: (Int) -> Unit,
) {
    var hours by rememberSaveable { mutableIntStateOf(initialMinutes / MINUTES_PER_HOUR) }
    var minutes by rememberSaveable { mutableIntStateOf(initialMinutes % MINUTES_PER_HOUR) }
    PickerSheet(
        title = stringResource(Res.string.add_duration),
        onDismiss = onDismiss,
        onDone = { onDone(hours * MINUTES_PER_HOUR + minutes) },
    ) {
        Column(Modifier.padding(vertical = AppSpace.LG)) {
            Stepper(
                label = stringResource(Res.string.add_hours),
                value = hours,
                fewerLabel = stringResource(Res.string.add_fewer_hours),
                moreLabel = stringResource(Res.string.add_more_hours),
                canFewer = hours > 0,
                canMore = hours < MAX_HOURS,
                onFewer = { hours -= 1 },
                onMore = { hours += 1 },
            )
            Stepper(
                label = stringResource(Res.string.add_minutes),
                value = minutes,
                fewerLabel = stringResource(Res.string.add_fewer_minutes),
                moreLabel = stringResource(Res.string.add_more_minutes),
                canFewer = minutes > 0,
                canMore = minutes < LAST_MINUTE_MARK,
                onFewer = { minutes = (minutes - 1) / MINUTE_STEP * MINUTE_STEP },
                onMore = { minutes = minOf(LAST_MINUTE_MARK, (minutes / MINUTE_STEP + 1) * MINUTE_STEP) },
            )
        }
    }
}

@Composable
private fun Stepper(
    label: String,
    value: Int,
    fewerLabel: String,
    moreLabel: String,
    canFewer: Boolean,
    canMore: Boolean,
    onFewer: () -> Unit,
    onMore: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = AppSpace.SM),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = AppType.Body, color = AppColors.Ink)
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton(Res.drawable.ic_remove, fewerLabel, canFewer, onFewer)
            Text(
                value.toString(),
                style = AppType.Stat,
                color = AppColors.Ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = AppSize.TouchMin),
            )
            StepButton(Res.drawable.ic_add, moreLabel, canMore, onMore)
        }
    }
}

@Composable
private fun StepButton(
    icon: DrawableResource,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        colors =
            IconButtonDefaults.iconButtonColors(
                contentColor = AppColors.Ink,
                disabledContentColor = AppColors.SwitchOffLight,
            ),
        modifier = Modifier.size(AppSize.TouchMin),
    ) {
        Icon(painter = painterResource(icon), contentDescription = description)
    }
}

private fun LocalDate.toUtcMillis(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

private fun Long.toUtcDate(): LocalDate = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date
