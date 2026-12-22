package com.dalmia.anicca.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.PickerTime
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import kotlinx.datetime.LocalTime

/**
 * Hour : minute and AM/PM wheels, then Save. Each wheel shows the value above, the chosen one
 * between hairlines, and the value below. Tap a neighbour or drag up/down to move.
 */
@Composable
internal fun TimePicker(
    initial: LocalTime,
    onSave: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    var time by remember(initial) { mutableStateOf(PickerTime.from(initial)) }
    val am = stringResource(R.string.profile_am)
    val pm = stringResource(R.string.profile_pm)

    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = AppSpace.XL),
            horizontalArrangement = Arrangement.spacedBy(AppSpace.MD, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Wheel(
                above = time.stepHour(-1).hour.toString(),
                current = time.hour.toString(),
                below = time.stepHour(1).hour.toString(),
                onStep = { time = time.stepHour(it) },
            )
            Text(":", style = AppType.Wordmark, color = AppColors.Ink)
            Wheel(
                above = minute(time.stepMinute(-1).minute),
                current = minute(time.minute),
                below = minute(time.stepMinute(1).minute),
                onStep = { time = time.stepMinute(it) },
            )
            Wheel(
                above = if (time.pm) am else "",
                current = if (time.pm) pm else am,
                below = if (time.pm) "" else pm,
                onStep = { step -> if ((step > 0) != time.pm) time = time.copy(pm = step > 0) },
                modifier = Modifier.padding(start = AppSpace.SM),
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = AppSize.ButtonHeight)
                .clip(AppShape.Base)
                .background(AppColors.Accent)
                .clickable(role = Role.Button) { onSave(time.toLocalTime()) },
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.profile_save), style = AppType.Title, color = AppColors.OnAccent)
        }
    }
}

private fun minute(value: Int) = "%02d".format(value)

@Composable
private fun Wheel(
    above: String,
    current: String,
    below: String,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stepPx = with(LocalDensity.current) { AppSpace.XXL.toPx() }
    var dragged by remember { mutableFloatStateOf(0f) }
    val dragState =
        rememberDraggableState { delta ->
            dragged += delta
            // Dragging down shows earlier values, like a wheel.
            while (dragged >= stepPx) {
                dragged -= stepPx
                onStep(-1)
            }
            while (dragged <= -stepPx) {
                dragged += stepPx
                onStep(1)
            }
        }
    val option = AppType.CardTitle.copy(fontWeight = FontWeight.Normal)
    Column(
        modifier
            .width(AppSize.AvatarLarge)
            .draggable(dragState, Orientation.Vertical, onDragStopped = { dragged = 0f }),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Neighbour(above, option) { onStep(-1) }
        HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
        Text(
            current,
            style = AppType.Wordmark.copy(fontFeatureSettings = "tnum"),
            color = AppColors.Ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = AppSpace.XS),
        )
        HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
        Neighbour(below, option) { onStep(1) }
    }
}

@Composable
private fun Neighbour(
    text: String,
    style: TextStyle,
    onClick: () -> Unit,
) {
    val tappable = text.isNotEmpty()
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = AppSize.TouchMin)
            .then(if (tappable) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = style, color = AppColors.Ink)
    }
}
