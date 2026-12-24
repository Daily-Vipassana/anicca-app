package com.dalmia.anicca.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppElevation
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import org.jetbrains.compose.resources.StringResource

/** A question with Cancel and one coloured button, as on Home, Profile and the forms. While [busy], nothing closes it, so a delete is not cut off. */
@Composable
fun ConfirmDialog(
    tag: String,
    title: StringResource,
    text: StringResource?,
    confirm: StringResource,
    confirmColor: Color,
    cancel: StringResource,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    confirmTextColor: Color = AppColors.OnAccent,
    busy: Boolean = false,
    error: StringResource? = null,
) {
    val dismiss = { if (!busy) onCancel() }
    AlertDialog(
        onDismissRequest = dismiss,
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
                onClick = dismiss,
                shape = AppShape.Base,
                modifier = Modifier.heightIn(min = AppSize.TouchMin),
            ) {
                Text(stringResource(cancel), style = AppType.Title, color = AppColors.Ink)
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
