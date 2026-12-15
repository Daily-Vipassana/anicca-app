package com.dalmia.anicca.ui.profile

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.Reminder
import com.dalmia.anicca.domain.ReminderSettings
import com.dalmia.anicca.domain.ReminderSlot
import com.dalmia.anicca.domain.Reminders
import com.dalmia.anicca.ui.common.UserAvatar
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppElevation
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import java.time.LocalTime

/** Everything the profile screen shows. */
data class ProfileState(
    val name: String,
    val email: String,
    val settings: ReminderSettings,
    /** The Google photo, or null to show only the letter. */
    val photoUrl: String? = null,
    /** The "Delete your account?" dialog, or null when it is closed. */
    val deleteDialog: DeleteDialog? = null,
)

/** The delete-account dialog: [busy] while the account is being deleted, [error] a message from the last try. */
data class DeleteDialog(
    val busy: Boolean = false,
    @param:StringRes val error: Int? = null,
)

object ProfileTags {
    const val DELETE_CONFIRM = "profile_delete_confirm"
}

/**
 * Profile: photo, name, email, the two reminders, Log out, and Delete account under Advanced options.
 * The photo is the same Google photo as the Home avatar, with the first letter underneath.
 */
@Composable
fun ProfileScreen(
    state: ProfileState,
    onBack: () -> Unit,
    onToggle: (ReminderSlot, Boolean) -> Unit,
    onTimePicked: (ReminderSlot, LocalTime) -> Unit,
    onLogOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onDeleteCancel: () -> Unit,
    onDeleteConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var picking by remember { mutableStateOf<ReminderSlot?>(null) }
    var advanced by rememberSaveable { mutableStateOf(false) }

    Box(modifier.fillMaxSize().background(AppColors.Surface)) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = AppSpace.LG)
                .padding(top = AppSpace.MD, bottom = AppSpace.XL),
        ) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .align(Alignment.Start)
                        .size(AppSize.TouchMin)
                        .clickable(role = Role.Button, onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_back),
                        contentDescription = stringResource(R.string.profile_back),
                        tint = AppColors.Ink,
                    )
                }
                Spacer(Modifier.height(AppSpace.XXL))
                UserAvatar(
                    photoUrl = state.photoUrl,
                    initial = state.name.take(1).uppercase(),
                    size = AppSize.AvatarLarge,
                )
                Spacer(Modifier.height(AppSpace.LG))
                Text(state.name, style = AppType.Stat.copy(fontWeight = FontWeight.Bold), color = AppColors.Ink)
                Spacer(Modifier.height(AppSpace.XS))
                Text(state.email, style = AppType.Body, color = AppColors.Ink)
                Spacer(Modifier.height(AppSpace.XXL + AppSpace.SM))
                HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
                Text(
                    stringResource(R.string.profile_reminders),
                    style = AppType.Title.copy(fontWeight = FontWeight.Bold),
                    color = AppColors.Ink,
                    modifier = Modifier.fillMaxWidth().padding(top = AppSpace.LG + AppSpace.XS, bottom = AppSpace.XS),
                )
                ReminderSlot.entries.forEach { slot ->
                    ReminderRow(
                        name = stringResource(slot.label()),
                        reminder = Reminders.reminderFor(state.settings, slot),
                        onToggle = { onToggle(slot, it) },
                        onTimeClick = { picking = slot },
                    )
                }
            }
            Spacer(Modifier.height(AppSpace.LG))
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = AppSize.ButtonHeight)
                    .clip(AppShape.Base)
                    .border(AppSize.Hairline, AppColors.Ink, AppShape.Base)
                    .clickable(role = Role.Button, onClick = onLogOut),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.profile_log_out), style = AppType.Title, color = AppColors.Ink)
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = AppSpace.SM)
                    .heightIn(min = AppSize.BigButtonHeight)
                    .clickable(role = Role.Button) { advanced = !advanced },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    stringResource(R.string.profile_advanced),
                    style = AppType.Body.copy(fontWeight = FontWeight.SemiBold),
                    color = AppColors.Ink,
                )
                Icon(
                    painterResource(R.drawable.ic_chevron_down),
                    contentDescription = null,
                    tint = AppColors.Ink,
                    modifier = Modifier.size(AppSpace.LG + AppSpace.XS).rotate(if (advanced) 180f else 0f),
                )
            }
            if (advanced) {
                HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = AppSize.TouchMin + AppSpace.XS)
                        .clickable(role = Role.Button, onClick = onDeleteAccount),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        stringResource(R.string.profile_delete_account),
                        style = AppType.Title,
                        color = AppColors.Destructive,
                    )
                }
            }
        }

        picking?.let { slot ->
            TimePickerSheet(
                title = stringResource(slot.label()),
                initial = Reminders.reminderFor(state.settings, slot).time,
                onSave = {
                    onTimePicked(slot, it)
                    picking = null
                },
                onDismiss = { picking = null },
            )
        }

        state.deleteDialog?.let {
            DeleteAccountDialog(it, onCancel = onDeleteCancel, onDelete = onDeleteConfirm)
        }
    }
}

/** Copies Home's DeleteSittingDialog. While [DeleteDialog.busy], nothing closes it, so the delete is not cut off. */
@Composable
private fun DeleteAccountDialog(
    dialog: DeleteDialog,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    val cancel = { if (!dialog.busy) onCancel() }
    AlertDialog(
        onDismissRequest = cancel,
        modifier = Modifier.testTag(ProfileTags.DELETE_CONFIRM),
        shape = AppShape.Base,
        containerColor = AppColors.Surface,
        tonalElevation = AppElevation.None,
        title = {
            Text(
                stringResource(R.string.profile_delete_title),
                style = AppType.SheetTitle,
                color = AppColors.Ink,
            )
        },
        text = {
            Column {
                Text(stringResource(R.string.profile_delete_text), style = AppType.Body, color = AppColors.Ink)
                dialog.error?.let {
                    Text(
                        stringResource(it),
                        style = AppType.Body.copy(fontWeight = FontWeight.SemiBold),
                        color = AppColors.Destructive,
                        modifier = Modifier.padding(top = AppSpace.MD),
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = cancel,
                shape = AppShape.Base,
                modifier = Modifier.heightIn(min = AppSize.TouchMin),
            ) {
                Text(stringResource(R.string.profile_cancel), style = AppType.Title, color = AppColors.Ink)
            }
        },
        confirmButton = {
            Button(
                onClick = { if (!dialog.busy) onDelete() },
                shape = AppShape.Base,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = AppColors.Destructive,
                        contentColor = AppColors.OnAccent,
                    ),
                modifier = Modifier.heightIn(min = AppSize.TouchMin),
            ) {
                // The word stays, hidden, under the spinner so the button keeps its width.
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(R.string.profile_delete),
                        style = AppType.Title,
                        modifier = Modifier.alpha(if (dialog.busy) 0f else 1f),
                    )
                    if (dialog.busy) {
                        CircularProgressIndicator(
                            color = AppColors.OnAccent,
                            strokeWidth = AppSize.ProgressTrack,
                            modifier = Modifier.size(AppSize.Icon),
                        )
                    }
                }
            }
        },
    )
}

private fun ReminderSlot.label(): Int =
    when (this) {
        ReminderSlot.MORNING -> R.string.profile_morning
        ReminderSlot.EVENING -> R.string.profile_evening
    }

@Composable
private fun ReminderRow(
    name: String,
    reminder: Reminder,
    onToggle: (Boolean) -> Unit,
    onTimeClick: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = AppSpace.MD)
                .heightIn(min = AppSize.TouchMin)
                .toggleable(value = reminder.enabled, role = Role.Switch, onValueChange = onToggle),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(name, style = AppType.Body.copy(fontWeight = FontWeight.SemiBold), color = AppColors.Ink)
            Switch(
                checked = reminder.enabled,
                onCheckedChange = null,
                colors =
                    SwitchDefaults.colors(
                        checkedThumbColor = AppColors.Surface,
                        checkedTrackColor = AppColors.Accent,
                        checkedBorderColor = AppColors.Accent,
                        uncheckedThumbColor = AppColors.Surface,
                        uncheckedTrackColor = AppColors.SwitchOffLight,
                        uncheckedBorderColor = AppColors.SwitchOffLight,
                    ),
            )
        }
        if (reminder.enabled) {
            val time = Reminders.formatTime(reminder.time)
            val changeTime = stringResource(R.string.profile_change_time)
            Row(
                Modifier
                    .padding(top = AppSpace.SM)
                    .heightIn(min = AppSize.TouchMin)
                    .clip(AppShape.Base)
                    .border(AppSize.Hairline, AppColors.Ink, AppShape.Base)
                    .clickable(role = Role.Button, onClick = onTimeClick)
                    .semantics { contentDescription = "$changeTime, $name" }
                    .padding(horizontal = AppSpace.MD),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpace.SM),
            ) {
                Text(time, style = AppType.Label.copy(fontWeight = FontWeight.SemiBold), color = AppColors.Ink)
                Icon(
                    painterResource(R.drawable.ic_chevron_down),
                    contentDescription = null,
                    tint = AppColors.Ink,
                    modifier = Modifier.size(AppSpace.LG),
                )
            }
        }
        Spacer(Modifier.height(AppSpace.MD))
        HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
    }
}

/** The bottom sheet over a light screen, for picking a reminder time. */
@Composable
private fun TimePickerSheet(
    title: String,
    initial: LocalTime,
    onSave: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    Box(
        Modifier
            .fillMaxSize()
            .background(AppColors.ScrimLight)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(AppShape.SheetTop)
                .background(AppColors.Surface)
                // Taps inside the sheet must not close it.
                .clickable(remember { MutableInteractionSource() }, indication = null) {}
                .padding(horizontal = AppSpace.LG)
                .navigationBarsPadding()
                .padding(top = AppSpace.XL, bottom = AppSpace.XXL),
        ) {
            Text(title, style = AppType.SheetTitle, color = AppColors.Ink)
            TimePicker(
                initial = initial,
                onSave = onSave,
            )
        }
    }
}
