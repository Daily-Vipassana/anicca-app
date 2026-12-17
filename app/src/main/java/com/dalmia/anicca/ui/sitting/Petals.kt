package com.dalmia.anicca.ui.sitting

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppSize
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private const val PETALS_MILLIS = 3000
private val PetalColors = listOf(AppColors.DawnHill, AppColors.MedalBorder, AppColors.MedalShine, AppColors.DuskHill)

private class Petal(
    val x: Float,
    val y: Float,
    val fall: Float,
    val turn: Float,
    val sway: Float,
    val scale: Float,
    val colour: Color,
)

// A fixed seed, so every sitting shows the same calm pattern (design/mockups/session-celebration).
private val AllPetals =
    Random(7).let { r ->
        List(22) {
            Petal(
                x = r.nextFloat(),
                y = -0.1f + r.nextFloat() * 0.35f,
                fall = 0.55f + r.nextFloat() * 0.35f,
                turn = r.nextFloat() * 360f,
                sway = r.nextFloat() * 2f * PI.toFloat(),
                scale = 0.8f + r.nextFloat() * 0.5f,
                colour = PetalColors[r.nextInt(PetalColors.size)],
            )
        }
    }

/**
 * Petals fall once over the screen for 3 seconds and fade out, then [onDone] runs.
 * Draws only: taps go through to the screen below. With animations turned off on the phone, it ends at once.
 */
@Composable
fun Petals(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        time.animateTo(1f, tween(PETALS_MILLIS, easing = LinearEasing))
        onDone()
    }
    val density = LocalDensity.current
    val petal =
        remember(density) {
            with(density) {
                val h = AppSize.PetalLength.toPx() / 2
                val w = AppSize.PetalWidth.toPx() / 2
                Path().apply {
                    moveTo(0f, -h)
                    cubicTo(w, -h / 2, w, h / 2, 0f, h)
                    cubicTo(-w, h / 2, -w, -h / 2, 0f, -h)
                }
            }
        }
    Canvas(modifier.testTag(SittingTags.PETALS)) {
        val t = time.value
        val alpha = if (t < 2f / 3f) 1f else (1f - t) * 3f
        val swayPx = AppSize.PetalSway.toPx()
        AllPetals.forEach { p ->
            val at =
                Offset(
                    p.x * size.width + sin(p.sway + t * 2f * PI.toFloat()) * swayPx,
                    (p.y + p.fall * t) * size.height,
                )
            translate(at.x, at.y) {
                rotate(p.turn + t * 120f, pivot = Offset.Zero) {
                    scale(p.scale, pivot = Offset.Zero) { drawPath(petal, p.colour, alpha = alpha * 0.9f) }
                }
            }
        }
    }
}
