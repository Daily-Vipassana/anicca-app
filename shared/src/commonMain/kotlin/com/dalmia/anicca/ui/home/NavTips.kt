package com.dalmia.anicca.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.home_tip_done
import com.dalmia.anicca.shared.resources.home_tip_home
import com.dalmia.anicca.shared.resources.home_tip_next
import com.dalmia.anicca.shared.resources.home_tip_progress
import com.dalmia.anicca.shared.resources.home_tip_sit
import com.dalmia.anicca.shared.resources.home_tip_skip
import com.dalmia.anicca.ui.common.stringResource
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType

private val TIPS = listOf(Res.string.home_tip_home, Res.string.home_tip_sit, Res.string.home_tip_progress)

/**
 * The three tips on the bottom bar, one at a time, over a darkened Home. The button the tip is
 * about stays lit and the panel points at it. Taps anywhere but Skip, Next and Done do nothing.
 * [buttons] are the bottom bar buttons on screen: 0 Home, 1 Sit, 2 Progress.
 */
@Composable
internal fun NavTips(
    buttons: Map<Int, Rect>,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var height by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val button = buttons[step]?.translate(-origin)

    Box(
        modifier
            .fillMaxSize()
            .onGloballyPositioned {
                origin = it.positionInRoot()
                height = it.size.height
            }.pointerInput(Unit) { detectTapGestures {} },
    ) {
        if (button == null || height == 0) return@Box
        Canvas(Modifier.fillMaxSize().graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
            drawRect(AppColors.ScrimDark)
            val pad = AppSpace.XS.toPx()
            drawRoundRect(
                Color.Black, // same in both themes: a cut-out mask, never seen
                topLeft = button.topLeft - Offset(pad, pad),
                size = button.inflate(pad).size,
                cornerRadius = CornerRadius(pad),
                blendMode = BlendMode.Clear,
            )
        }
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = with(density) { (height - button.top).toDp() } + AppSpace.XS),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(AppShape.Base)
                    .background(AppColors.Background)
                    .padding(start = AppSpace.XL, end = AppSpace.XL, top = AppSpace.XL, bottom = AppSpace.LG),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.XS)) {
                    TIPS.indices.forEach {
                        Box(
                            Modifier
                                .size(AppSpace.SM)
                                .clip(AppShape.Pill)
                                .background(if (it == step) AppColors.Ink else AppColors.SwitchOffLight),
                        )
                    }
                }
                Spacer(Modifier.height(AppSpace.MD))
                Text(stringResource(TIPS[step]), style = AppType.Tip, color = AppColors.Ink)
                Spacer(Modifier.height(AppSpace.LG))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val last = step == TIPS.lastIndex
                    if (last) {
                        Spacer(Modifier)
                    } else {
                        TipButton(stringResource(Res.string.home_tip_skip), filled = false, onClick = onDone)
                    }
                    TipButton(
                        stringResource(if (last) Res.string.home_tip_done else Res.string.home_tip_next),
                        filled = true,
                        onClick = { if (last) onDone() else step++ },
                    )
                }
            }
            // The point under the panel, right above the button.
            val point = AppColors.Background
            Canvas(Modifier.fillMaxWidth().height(AppSpace.MD)) {
                val x = button.center.x
                val half = AppSpace.MD.toPx()
                drawPath(
                    Path().apply {
                        moveTo(x - half, 0f)
                        lineTo(x + half, 0f)
                        lineTo(x, size.height)
                        close()
                    },
                    point,
                )
            }
        }
    }
}

@Composable
private fun TipButton(
    label: String,
    filled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .width(AppSize.TipButton)
            .heightIn(min = AppSize.ButtonHeight)
            .clip(AppShape.Base)
            .then(
                if (filled) {
                    Modifier.background(AppColors.Ink)
                } else {
                    Modifier.border(AppSize.Hairline, AppColors.Ink, AppShape.Base)
                },
            ).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = AppType.Title.copy(fontWeight = FontWeight.SemiBold),
            color = if (filled) AppColors.Surface else AppColors.Ink,
        )
    }
}
