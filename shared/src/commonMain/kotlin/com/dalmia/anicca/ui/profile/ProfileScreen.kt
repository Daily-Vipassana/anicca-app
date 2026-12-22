package com.dalmia.anicca.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.dalmia.anicca.domain.Languages
import com.dalmia.anicca.domain.Reminder
import com.dalmia.anicca.domain.ReminderSettings
import com.dalmia.anicca.domain.ReminderSlot
import com.dalmia.anicca.domain.Reminders
import com.dalmia.anicca.domain.ThemeMode
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.ic_back
import com.dalmia.anicca.shared.resources.ic_chevron_down
import com.dalmia.anicca.shared.resources.ic_more
import com.dalmia.anicca.shared.resources.ic_theme_dark
import com.dalmia.anicca.shared.resources.ic_theme_device
import com.dalmia.anicca.shared.resources.ic_theme_light
import com.dalmia.anicca.shared.resources.profile_back
import com.dalmia.anicca.shared.resources.profile_cancel
import com.dalmia.anicca.shared.resources.profile_change_language
import com.dalmia.anicca.shared.resources.profile_change_time
import com.dalmia.anicca.shared.resources.profile_confirm
import com.dalmia.anicca.shared.resources.profile_contribute
import com.dalmia.anicca.shared.resources.profile_delete
import com.dalmia.anicca.shared.resources.profile_delete_account
import com.dalmia.anicca.shared.resources.profile_delete_text
import com.dalmia.anicca.shared.resources.profile_delete_title
import com.dalmia.anicca.shared.resources.profile_evening
import com.dalmia.anicca.shared.resources.profile_language
import com.dalmia.anicca.shared.resources.profile_log_out
import com.dalmia.anicca.shared.resources.profile_log_out_title
import com.dalmia.anicca.shared.resources.profile_more
import com.dalmia.anicca.shared.resources.profile_morning
import com.dalmia.anicca.shared.resources.profile_reminders
import com.dalmia.anicca.shared.resources.profile_theme
import com.dalmia.anicca.shared.resources.profile_theme_dark
import com.dalmia.anicca.shared.resources.profile_theme_device
import com.dalmia.anicca.shared.resources.profile_theme_light
import com.dalmia.anicca.shared.resources.website_url
import com.dalmia.anicca.ui.add.TimePickerSheet
import com.dalmia.anicca.ui.common.LanguageList
import com.dalmia.anicca.ui.common.UserAvatar
import com.dalmia.anicca.ui.common.clockTime
import com.dalmia.anicca.ui.common.rememberAppStrings
import com.dalmia.anicca.ui.common.stringResource
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppElevation
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource

/** Everything the profile screen shows. */
data class ProfileState(
    val name: String,
    val email: String,
    val settings: ReminderSettings,
    /** The Google photo, or null to show only the letter. */
    val photoUrl: String? = null,
    /** The "Delete your account?" dialog, or null when it is closed. */
    val deleteDialog: DeleteDialog? = null,
    val theme: ThemeMode = ThemeMode.DEVICE,
    /** The code of the language the app shows, see [Languages]. */
    val language: String = Languages.ENGLISH,
)

/** The delete-account dialog: [busy] while the account is being deleted, [error] a message from the last try. */
data class DeleteDialog(
    val busy: Boolean = false,
    val error: StringResource? = null,
)

object ProfileTags {
    const val DELETE_CONFIRM = "profile_delete_confirm"
    const val LOG_OUT_CONFIRM = "profile_log_out_confirm"
}

/**
 * Profile: photo, name, email, the theme, the language and the two reminders. Contribute, Logout and Delete account sit in the three-dots menu.
 * Contribute opens the website; Logout and Delete account each ask first.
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
    onThemePicked: (ThemeMode) -> Unit,
    onLanguagePicked: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var picking by remember { mutableStateOf<ReminderSlot?>(null) }
    var pickingLanguage by remember { mutableStateOf(false) }
    var confirmLogOut by remember { mutableStateOf(false) }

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
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Box(
                        Modifier
                            .size(AppSize.TouchMin)
                            .clickable(role = Role.Button, onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(Res.drawable.ic_back),
                            contentDescription = stringResource(Res.string.profile_back),
                            tint = AppColors.Ink,
                        )
                    }
                    ProfileMenu(onLogOut = { confirmLogOut = true }, onDeleteAccount = onDeleteAccount)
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
                    stringResource(Res.string.profile_theme),
                    style = AppType.Title.copy(fontWeight = FontWeight.Bold),
                    color = AppColors.Ink,
                    modifier = Modifier.fillMaxWidth().padding(top = AppSpace.LG + AppSpace.XS, bottom = AppSpace.MD),
                )
                ThemeChoice(selected = state.theme, onPick = onThemePicked)
                Text(
                    stringResource(Res.string.profile_language),
                    style = AppType.Title.copy(fontWeight = FontWeight.Bold),
                    color = AppColors.Ink,
                    modifier = Modifier.fillMaxWidth().padding(top = AppSpace.LG + AppSpace.XS, bottom = AppSpace.MD),
                )
                val languageName =
                    Languages.all
                        .firstOrNull { it.code == state.language }
                        ?.ownName
                        .orEmpty()
                ChoiceBox(
                    text = languageName,
                    description = stringResource(Res.string.profile_change_language),
                    onClick = { pickingLanguage = true },
                    modifier = Modifier.align(Alignment.Start),
                )
                Spacer(Modifier.height(AppSpace.LG + AppSpace.XS))
                HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
                Text(
                    stringResource(Res.string.profile_reminders),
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
        }

        picking?.let { slot ->
            TimePickerSheet(
                title = stringResource(slot.label()),
                initial = Reminders.reminderFor(state.settings, slot).time,
                onDismiss = { picking = null },
                onDone = {
                    onTimePicked(slot, it)
                    picking = null
                },
            )
        }

        if (pickingLanguage) {
            Sheet(
                title = stringResource(Res.string.profile_language),
                onDismiss = { pickingLanguage = false },
                modifier = Modifier.fillMaxHeight(LANGUAGE_SHEET_HEIGHT),
            ) {
                // Saving restarts the screen in the new language.
                LanguageList(
                    selected = state.language,
                    onPick = {
                        onLanguagePicked(it)
                        pickingLanguage = false
                    },
                    modifier = Modifier.padding(top = AppSpace.LG).weight(1f),
                )
            }
        }

        if (confirmLogOut) {
            ConfirmDialog(
                tag = ProfileTags.LOG_OUT_CONFIRM,
                title = Res.string.profile_log_out_title,
                text = null,
                confirm = Res.string.profile_confirm,
                confirmColor = AppColors.Ink,
                confirmTextColor = AppColors.Surface,
                onCancel = { confirmLogOut = false },
                onConfirm = {
                    confirmLogOut = false
                    onLogOut()
                },
            )
        }

        state.deleteDialog?.let {
            ConfirmDialog(
                tag = ProfileTags.DELETE_CONFIRM,
                title = Res.string.profile_delete_title,
                text = Res.string.profile_delete_text,
                confirm = Res.string.profile_delete,
                confirmColor = AppColors.Destructive,
                onCancel = onDeleteCancel,
                onConfirm = onDeleteConfirm,
                busy = it.busy,
                error = it.error,
            )
        }
    }
}

/** Light | Dark | Device side by side, each with its icon. The picked one is orange. */
@Composable
private fun ThemeChoice(
    selected: ThemeMode,
    onPick: (ThemeMode) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(AppSize.TouchMin)
            .clip(AppShape.Base)
            .border(AppSize.Hairline, AppColors.Ink, AppShape.Base)
            .selectableGroup(),
    ) {
        ThemeMode.entries.forEachIndexed { index, mode ->
            if (index > 0) Box(Modifier.fillMaxHeight().width(AppSize.Hairline).background(AppColors.Ink))
            val on = mode == selected
            val color = if (on) AppColors.OnAccent else AppColors.Ink
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (on) AppColors.Accent else Color.Transparent)
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onPick(mode) }),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(mode.icon()),
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(AppSize.MenuIcon),
                )
                Spacer(Modifier.width(AppSpace.SM))
                Text(
                    stringResource(mode.label()),
                    style = AppType.Body.copy(fontWeight = FontWeight.SemiBold),
                    color = color,
                )
            }
        }
    }
}

private fun ThemeMode.icon() =
    when (this) {
        ThemeMode.LIGHT -> Res.drawable.ic_theme_light
        ThemeMode.DARK -> Res.drawable.ic_theme_dark
        ThemeMode.DEVICE -> Res.drawable.ic_theme_device
    }

private fun ThemeMode.label() =
    when (this) {
        ThemeMode.LIGHT -> Res.string.profile_theme_light
        ThemeMode.DARK -> Res.string.profile_theme_dark
        ThemeMode.DEVICE -> Res.string.profile_theme_device
    }

/** Copies Home's three-dots menu: Contribute, Logout, then Delete account in red. */
@Composable
private fun ProfileMenu(
    onLogOut: () -> Unit,
    onDeleteAccount: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val website = stringResource(Res.string.website_url)
    val moreLabel = stringResource(Res.string.profile_more)
    Box {
        Box(
            Modifier
                .size(AppSize.TouchMin)
                .clip(AppShape.Base)
                .background(if (open) AppColors.Background else AppColors.Surface)
                .clickable(role = Role.Button, onClick = { open = true })
                .semantics { contentDescription = moreLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(Res.drawable.ic_more),
                contentDescription = null,
                tint = AppColors.Ink,
                modifier = Modifier.size(AppSize.MenuIcon),
            )
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            modifier = Modifier.width(AppSize.MenuWidth),
            shape = AppShape.Base,
            containerColor = AppColors.Surface,
            tonalElevation = AppElevation.None,
            shadowElevation = AppElevation.None,
            border = BorderStroke(AppSize.Hairline, AppColors.Hairline),
        ) {
            MenuRow(stringResource(Res.string.profile_contribute), AppColors.Ink) {
                open = false
                try {
                    uriHandler.openUri(website)
                } catch (_: IllegalArgumentException) {
                    // No browser on the phone: the tap does nothing.
                }
            }
            MenuRow(stringResource(Res.string.profile_log_out), AppColors.Ink) {
                open = false
                onLogOut()
            }
            MenuRow(stringResource(Res.string.profile_delete_account), AppColors.DestructiveText) {
                open = false
                onDeleteAccount()
            }
        }
    }
}

@Composable
private fun MenuRow(
    label: String,
    color: Color,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(label, style = AppType.Body.copy(fontWeight = FontWeight.SemiBold), color = color) },
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = AppSpace.LG, vertical = AppSpace.SM),
    )
}

/** Copies Home's DeleteSittingDialog. While [busy], nothing closes it, so a delete is not cut off. */
@Composable
private fun ConfirmDialog(
    tag: String,
    title: StringResource,
    text: StringResource?,
    confirm: StringResource,
    confirmColor: Color,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    confirmTextColor: Color = AppColors.OnAccent,
    busy: Boolean = false,
    error: StringResource? = null,
) {
    val cancel = { if (!busy) onCancel() }
    AlertDialog(
        onDismissRequest = cancel,
        modifier = Modifier.testTag(tag),
        shape = AppShape.Base,
        containerColor = AppColors.Surface,
        tonalElevation = AppElevation.None,
        title = {
            Text(
                stringResource(title),
                style = AppType.SheetTitle,
                color = AppColors.Ink,
            )
        },
        text = {
            Column {
                text?.let { Text(stringResource(it), style = AppType.Body, color = AppColors.Ink) }
                error?.let {
                    Text(
                        stringResource(it),
                        style = AppType.Body.copy(fontWeight = FontWeight.SemiBold),
                        color = AppColors.DestructiveText,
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
                Text(stringResource(Res.string.profile_cancel), style = AppType.Title, color = AppColors.Ink)
            }
        },
        confirmButton = {
            Button(
                onClick = { if (!busy) onConfirm() },
                shape = AppShape.Base,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = confirmColor,
                        contentColor = confirmTextColor,
                    ),
                modifier = Modifier.heightIn(min = AppSize.TouchMin),
            ) {
                // The word stays, hidden, under the spinner so the button keeps its width.
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(confirm),
                        style = AppType.Title,
                        modifier = Modifier.alpha(if (busy) 0f else 1f),
                    )
                    if (busy) {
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

private fun ReminderSlot.label(): StringResource =
    when (this) {
        ReminderSlot.MORNING -> Res.string.profile_morning
        ReminderSlot.EVENING -> Res.string.profile_evening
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
            ChoiceBox(
                text = clockTime(rememberAppStrings(), reminder.time),
                description = "${stringResource(Res.string.profile_change_time)}, $name",
                onClick = onTimeClick,
                modifier = Modifier.padding(top = AppSpace.SM),
            )
        }
        Spacer(Modifier.height(AppSpace.MD))
    }
}

/** An outlined box with the current value and a down arrow, such as a reminder time. Tapping it opens a sheet to change it. */
@Composable
private fun ChoiceBox(
    text: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .heightIn(min = AppSize.TouchMin)
            .clip(AppShape.Base)
            .border(AppSize.Hairline, AppColors.Ink, AppShape.Base)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = AppSpace.MD),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpace.SM),
    ) {
        Text(text, style = AppType.Label.copy(fontWeight = FontWeight.SemiBold), color = AppColors.Ink)
        Icon(
            painterResource(Res.drawable.ic_chevron_down),
            contentDescription = null,
            tint = AppColors.Ink,
            modifier = Modifier.size(AppSpace.LG),
        )
    }
}

/** How much of the screen the language sheet covers, so the list has room and Profile still shows above it. */
private const val LANGUAGE_SHEET_HEIGHT = 0.85f

/** The bottom sheet over a light screen, for picking the language. */
@Composable
private fun Sheet(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), onBackCompleted = onDismiss)
    Box(
        Modifier
            .fillMaxSize()
            .background(AppColors.ScrimLight)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier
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
            content()
        }
    }
}
