package com.dalmia.anicca.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.home_streak
import com.dalmia.anicca.shared.resources.home_streak_weeks
import com.dalmia.anicca.shared.resources.ic_week_fire
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppType
import com.dalmia.anicca.ui.theme.LocalPalette
import org.jetbrains.compose.resources.painterResource

/**
 * The fire with the week count in it and "Weeks" under it. Orange with a streak, grey without.
 * [large] is the streak calendar's: twice the size, no "Weeks", and silent, since the heading under it says the same.
 */
@Composable
fun WeekFire(
    weeks: Int,
    modifier: Modifier = Modifier,
    large: Boolean = false,
) {
    val spoken = stringResource(Res.string.home_streak, weeks)
    val fireColour = if (weeks > 0) AppColors.Accent else LocalPalette.current.switchOffLight
    // Read out as one label, "6 week streak", so "Week" here never clashes with the Week tab on Progress.
    Column(
        modifier.clearAndSetSemantics { if (!large) contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val scale = if (large) 2 else 1
        val height = AppSize.WeekFireHeight * scale
        Box(Modifier.size(AppSize.WeekFireWidth * scale, height)) {
            Image(
                painterResource(Res.drawable.ic_week_fire),
                contentDescription = null,
                colorFilter = ColorFilter.tint(fireColour),
                modifier = Modifier.fillMaxSize(),
            )
            val style = if (weeks >= 100) AppType.Meta.copy(fontWeight = FontWeight.Bold) else AppType.CardTitle
            Text(
                weeks.toString(),
                style = style.copy(fontSize = style.fontSize * scale),
                color = Color(0xFF21211F), // same in both themes: dark number on the orange fire
                maxLines = 1,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = height * NUMBER_TOP),
            )
        }
        if (!large) {
            Text(
                pluralStringResource(Res.plurals.home_streak_weeks, weeks),
                style = AppType.Caption.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                color = if (weeks > 0) AppColors.AccentText else AppColors.Ink,
            )
        }
    }
}

/** The number starts just under halfway down the fire, in its round lower part: the same as the widget (20 of 41). */
private const val NUMBER_TOP = 0.49f
