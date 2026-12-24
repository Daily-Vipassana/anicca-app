package com.dalmia.anicca.ui.common

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.dalmia.anicca.domain.NAME_MAX_LENGTH
import com.dalmia.anicca.domain.NOTE_MAX_LENGTH
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.discard_cancel
import com.dalmia.anicca.shared.resources.discard_confirm
import com.dalmia.anicca.shared.resources.discard_title
import com.dalmia.anicca.shared.resources.note_how
import com.dalmia.anicca.shared.resources.note_name
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppElevation
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType

object NameAndNoteTags {
    const val NAME = "name_field"
    const val NOTE = "note_field"
    const val DISCARD = "discard_confirm"
}

/** The lines the note box shows before it grows. */
private const val NOTE_MIN_LINES = 5

/**
 * "Name" over its box, then "How did it go?" over the note box. Typing stops at the length limits.
 * Make the states with `rememberTextFieldState(...)`, which keeps them when the phone turns.
 */
@Composable
fun NameAndNoteFields(
    name: TextFieldState,
    note: TextFieldState,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Heading(stringResource(Res.string.note_name))
        TextBox(
            state = name,
            maxLength = NAME_MAX_LENGTH,
            lines = TextFieldLineLimits.SingleLine,
            modifier = Modifier.testTag(NameAndNoteTags.NAME),
        )
        Spacer(Modifier.height(AppSpace.LG + AppSpace.XS))
        Heading(stringResource(Res.string.note_how))
        TextBox(
            state = note,
            maxLength = NOTE_MAX_LENGTH,
            lines = TextFieldLineLimits.MultiLine(minHeightInLines = NOTE_MIN_LINES),
            modifier = Modifier.testTag(NameAndNoteTags.NOTE),
        )
    }
}

@Composable
private fun Heading(text: String) {
    Text(
        text,
        style = AppType.Title.copy(fontWeight = FontWeight.Bold),
        color = AppColors.Ink,
        modifier = Modifier.padding(bottom = AppSpace.SM),
    )
}

@Composable
private fun TextBox(
    state: TextFieldState,
    maxLength: Int,
    lines: TextFieldLineLimits,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    BasicTextField(
        state = state,
        inputTransformation = InputTransformation.maxLengthTrim(maxLength),
        lineLimits = lines,
        textStyle = AppType.Body.copy(color = AppColors.Ink),
        cursorBrush = SolidColor(AppColors.Accent),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        interactionSource = interaction,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = AppSize.TouchMin)
                .border(
                    width = if (focused) AppSize.Hairline * 2 else AppSize.Hairline,
                    color = if (focused) AppColors.Accent else AppColors.Hairline,
                    shape = AppShape.Base,
                ).padding(horizontal = AppSpace.LG, vertical = AppSpace.MD + AppSpace.XS / 2),
    )
}

/**
 * What ✕ or Save-less leaving should call on a form. With [changed], it first asks
 * "Discard your changes?"; the phone's Back button asks too. Unchanged, it leaves at once.
 */
@Composable
fun rememberLeaveGuard(
    changed: Boolean,
    onLeave: () -> Unit,
): () -> Unit {
    var asking by rememberSaveable { mutableStateOf(false) }
    NavigationBackHandler(
        rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = changed,
        onBackCompleted = { asking = true },
    )
    if (asking) {
        DiscardChangesDialog(
            onCancel = { asking = false },
            onDiscard = {
                asking = false
                onLeave()
            },
        )
    }
    return { if (changed) asking = true else onLeave() }
}

/** "Discard your changes?" with Cancel and Discard. Looks like the Delete confirmation on Home. */
@Composable
fun DiscardChangesDialog(
    onCancel: () -> Unit,
    onDiscard: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        modifier = Modifier.testTag(NameAndNoteTags.DISCARD),
        shape = AppShape.Base,
        containerColor = AppColors.Surface,
        tonalElevation = AppElevation.None,
        title = {
            Text(stringResource(Res.string.discard_title), style = AppType.SheetTitle, color = AppColors.Ink)
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                shape = AppShape.Base,
                modifier = Modifier.heightIn(min = AppSize.TouchMin),
            ) {
                Text(stringResource(Res.string.discard_cancel), style = AppType.Title, color = AppColors.Ink)
            }
        },
        confirmButton = {
            Button(
                onClick = onDiscard,
                shape = AppShape.Base,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = AppColors.Destructive,
                        contentColor = AppColors.OnAccent,
                    ),
                modifier = Modifier.heightIn(min = AppSize.TouchMin),
            ) {
                Text(stringResource(Res.string.discard_confirm), style = AppType.Title)
            }
        },
    )
}
