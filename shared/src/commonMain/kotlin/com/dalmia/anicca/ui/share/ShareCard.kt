package com.dalmia.anicca.ui.share

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.dalmia.anicca.domain.ShareImage
import com.dalmia.anicca.domain.ShareTheme
import com.dalmia.anicca.domain.formatShareTime
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.ic_logo_diya
import com.dalmia.anicca.shared.resources.share_brand
import com.dalmia.anicca.ui.achievements.BadgeRow
import com.dalmia.anicca.ui.common.StreakBanner
import com.dalmia.anicca.ui.common.durationUnits
import com.dalmia.anicca.ui.common.headline
import com.dalmia.anicca.ui.common.rememberAppStrings
import com.dalmia.anicca.ui.common.streakBanner
import com.dalmia.anicca.ui.common.stringResource
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import com.dalmia.anicca.ui.theme.LightPalette
import com.dalmia.anicca.ui.theme.LocalPalette
import org.jetbrains.compose.resources.painterResource

/** The colours of one look: gradient top → middle → bottom, and the sun/moon circle. */
private data class ShareColors(
    val top: Color,
    val middle: Color,
    val bottom: Color,
    val circle: Color,
)

private fun ShareTheme.colors(): ShareColors =
    when (this) {
        ShareTheme.DAWN -> {
            ShareColors(
                AppColors.ShareDawnTop,
                AppColors.ShareDawnMiddle,
                AppColors.ShareDawnBottom,
                AppColors.ShareDawnCircle,
            )
        }

        ShareTheme.DAY -> {
            ShareColors(
                AppColors.ShareDayTop,
                AppColors.ShareDayMiddle,
                AppColors.ShareDayBottom,
                AppColors.ShareDayCircle,
            )
        }

        ShareTheme.DUSK -> {
            ShareColors(
                AppColors.ShareDuskTop,
                AppColors.ShareDuskMiddle,
                AppColors.ShareDuskBottom,
                AppColors.ShareDuskCircle,
            )
        }

        ShareTheme.NIGHT -> {
            ShareColors(
                AppColors.ShareNightTop,
                AppColors.ShareNightMiddle,
                AppColors.ShareNightBottom,
                AppColors.ShareNightCircle,
            )
        }

        ShareTheme.DEEP -> {
            ShareColors(
                AppColors.ShareDeepTop,
                AppColors.ShareDeepMiddle,
                AppColors.ShareDeepBottom,
                AppColors.ShareDeepCircle,
            )
        }
    }

/**
 * The share image (4:5): a gradient that darkens toward the bottom, a sun/moon circle top left,
 * the diya and "Anicca" top right, the headline, time and any achievements in white,
 * then the orange streak banner along the bottom edge.
 * Drawn on screen and, scaled up, into the shared PNG.
 */
@Composable
fun ShareCard(
    image: ShareImage,
    modifier: Modifier = Modifier,
) {
    // The share image looks the same in both themes.
    val res = rememberAppStrings()
    CompositionLocalProvider(LocalPalette provides LightPalette) {
        val colors = image.theme.colors()
        Column(
            modifier
                .size(AppSize.ShareImageWidth, AppSize.ShareImageHeight)
                .clip(AppShape.Base)
                .background(Brush.verticalGradient(listOf(colors.top, colors.middle, colors.bottom))),
        ) {
            Column(Modifier.weight(1f).padding(AppSpace.XXL)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(AppSize.ShareCircle).clip(AppShape.Pill).background(colors.circle))
                    Spacer(Modifier.weight(1f))
                    Image(
                        painterResource(Res.drawable.ic_logo_diya),
                        contentDescription = null,
                        modifier = Modifier.size(AppSize.ShareLogoWidth, AppSize.ShareLogoHeight),
                    )
                    Spacer(Modifier.width(AppSpace.XS))
                    Text(stringResource(Res.string.share_brand), style = AppType.ShareBrand, color = AppColors.DarkText)
                }
                Spacer(Modifier.weight(1f))
                Text(image.part.headline(res), style = AppType.ShareHeadline, color = AppColors.DarkText)
                Spacer(Modifier.height(AppSpace.SM))
                Text(
                    formatShareTime(image.timeSatSeconds, durationUnits(res)),
                    style = AppType.ShareTime,
                    color = AppColors.DarkText,
                )
                if (image.achievements.isNotEmpty()) {
                    Spacer(Modifier.height(AppSpace.LG))
                    BadgeRow(image.achievements, AppSize.BadgeShare, onShareImage = true)
                }
            }
            image.streakWeeks?.let {
                StreakBanner(
                    streakBanner(res, it),
                    AppType.Title,
                    PaddingValues(horizontal = AppSpace.XXL, vertical = AppSpace.MD),
                    Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
