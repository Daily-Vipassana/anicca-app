package com.dalmia.anicca.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.dalmia.anicca.R
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppType
import com.dalmia.anicca.ui.theme.themedDrawable

/** The streak flame with the week count on it. Orange with a streak, grey without. */
@Composable
fun StreakFlame(
    weeks: Int,
    modifier: Modifier = Modifier,
    large: Boolean = false,
) {
    val width: Dp = if (large) AppSize.CalendarFlameWidth else AppSize.StreakFlameWidth
    val height: Dp = if (large) AppSize.CalendarFlameHeight else AppSize.StreakFlameHeight
    val style: TextStyle = if (large) AppType.FlameNumberLarge else AppType.FlameNumber
    // The number sits in the middle of the drop, a little below the centre of the whole drawing.
    Box(modifier.size(width, height).clearAndSetSemantics {}) {
        Image(
            painterResource(
                if (weeks > 0) {
                    themedDrawable(R.drawable.ic_streak_flame, R.drawable.ic_streak_flame_night)
                } else {
                    themedDrawable(R.drawable.ic_streak_flame_empty, R.drawable.ic_streak_flame_empty_night)
                },
            ),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
        FlameNumber(weeks, width, style, Modifier.align(NumberPosition))
    }
}

/** The week count, drawn smaller when it is too wide for the drop (three digits, or a big phone font). */
@Composable
internal fun FlameNumber(
    weeks: Int,
    flameWidth: Dp,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    Text(
        weeks.toString(),
        style = style,
        color = AppColors.OnAccent,
        textAlign = TextAlign.Center,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = AppType.FlameNumberMin, maxFontSize = style.fontSize),
        modifier = modifier.width(flameWidth / 2),
    )
}

private val NumberPosition = BiasAlignment(horizontalBias = 0f, verticalBias = 0.1f)
