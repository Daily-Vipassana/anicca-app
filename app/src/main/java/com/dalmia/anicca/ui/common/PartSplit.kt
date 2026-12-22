package com.dalmia.anicca.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.formatSittingDuration
import com.dalmia.anicca.player.label
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType

/** The colour of each part in the split. */
@Composable
@ReadOnlyComposable
private fun Section.color(): Color =
    when (this) {
        Section.ANAPANA -> AppColors.BarPast
        Section.VIPASSANA -> AppColors.Accent
        Section.METTA -> AppColors.InkSoft
    }

/** One bar split by the time in each part, then a row per part with its time. */
@Composable
fun PartSplit(
    parts: List<Pair<Section, Long>>,
    modifier: Modifier = Modifier,
    // Progress writes whole minutes only; the session screen keeps the seconds.
    time: ((Long) -> String)? = null,
) {
    val units = durationUnits(LocalResources.current)
    val timeText = time ?: { formatSittingDuration(it, units) }
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().height(AppSpace.MD).clip(AppShape.Base),
            horizontalArrangement = Arrangement.spacedBy(AppSpace.XS / 2),
        ) {
            parts.forEach { (section, seconds) ->
                Box(Modifier.weight(seconds.toFloat()).fillMaxHeight().background(section.color()))
            }
        }
        Spacer(Modifier.height(AppSpace.SM))
        parts.forEachIndexed { index, (section, seconds) ->
            if (index > 0) HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
            Row(
                Modifier.fillMaxWidth().heightIn(min = AppSize.TouchMin),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(AppSpace.MD).clip(AppShape.Base).background(section.color()))
                Spacer(Modifier.width(AppSpace.MD))
                Text(
                    stringResource(section.label()),
                    style = AppType.Title,
                    color = AppColors.Ink,
                    modifier = Modifier.weight(1f),
                )
                Text(timeText(seconds), style = PartTime, color = AppColors.Ink)
            }
        }
    }
}

private val PartTime = AppType.Title.copy(fontFeatureSettings = "tnum")
