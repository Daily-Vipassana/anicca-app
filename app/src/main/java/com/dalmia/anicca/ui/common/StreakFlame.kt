package com.dalmia.anicca.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.dalmia.anicca.R
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppType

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
            painterResource(if (weeks > 0) R.drawable.ic_streak_flame else R.drawable.ic_streak_flame_empty),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
        Text(
            weeks.toString(),
            style = style,
            color = AppColors.OnAccent,
            modifier = Modifier.align(NumberPosition),
        )
    }
}

private val NumberPosition = BiasAlignment(horizontalBias = 0f, verticalBias = 0.1f)
