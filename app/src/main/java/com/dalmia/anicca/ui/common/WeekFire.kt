package com.dalmia.anicca.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dalmia.anicca.R
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppType
import com.dalmia.anicca.ui.theme.LocalPalette

/** The fire with the week count in it and "Weeks" under it. Orange with a streak, grey without. */
@Composable
fun WeekFire(
    weeks: Int,
    modifier: Modifier = Modifier,
) {
    val spoken = stringResource(R.string.home_streak, weeks)
    // Read out as one label, "6 week streak", so "Week" here never clashes with the Week tab on Progress.
    Column(
        modifier.clearAndSetSemantics { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(AppSize.WeekFireWidth, AppSize.WeekFireHeight)) {
            Image(
                painterResource(R.drawable.ic_week_fire),
                contentDescription = null,
                colorFilter =
                    ColorFilter.tint(
                        if (weeks >
                            0
                        ) {
                            AppColors.Accent
                        } else {
                            LocalPalette.current.switchOffLight
                        },
                    ),
                modifier = Modifier.fillMaxSize(),
            )
            Text(
                weeks.toString(),
                style = if (weeks >= 100) AppType.Meta.copy(fontWeight = FontWeight.Bold) else AppType.CardTitle,
                color = Color(0xFF21211F), // same in both themes: dark number on the orange fire
                maxLines = 1,
                modifier = Modifier.align(NumberPosition),
            )
        }
        Text(
            pluralStringResource(R.plurals.home_streak_weeks, weeks),
            style = AppType.Caption.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
            color = if (weeks > 0) AppColors.AccentText else AppColors.Ink,
        )
    }
}

/** The number sits in the round lower body of the fire, below the centre of the drawing. */
private val NumberPosition = BiasAlignment(horizontalBias = 0f, verticalBias = 0.35f)
