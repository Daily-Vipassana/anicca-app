package com.dalmia.anicca.ui.share

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.dalmia.anicca.R
import com.dalmia.anicca.ui.sitting.SittingState
import com.dalmia.anicca.ui.sitting.skyImage
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType

/** The two shapes of share image. */
enum class ShareFormat(
    val width: Dp,
    val height: Dp,
    val sky: Dp,
) {
    /** 9:16, for stories. */
    STORY(AppSize.ShareStoryWidth, AppSize.ShareStoryHeight, AppSize.ShareStorySky),

    /** 1:1, for posts. */
    POST(AppSize.SharePost, AppSize.SharePost, AppSize.SharePostSky),
}

/** The share image: sky, title, time, streak and the app name. Drawn on screen and into the shared PNG. */
@Composable
fun ShareCard(
    state: SittingState,
    format: ShareFormat,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .size(format.width, format.height)
            .clip(AppShape.Base)
            .background(AppColors.Surface),
    ) {
        Image(
            painterResource(state.sky.skyImage()),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(format.sky),
        )
        Column(Modifier.weight(1f).fillMaxWidth().padding(AppSpace.LG)) {
            Text(state.title, style = AppType.CardTitle, color = AppColors.Ink)
            Spacer(Modifier.height(AppSpace.MD))
            Text(
                stringResource(R.string.sitting_time),
                style = AppType.Caption.copy(fontWeight = FontWeight.Medium),
                color = AppColors.Ink,
            )
            Text(state.time, style = AppType.StatHero.copy(fontWeight = FontWeight.Bold), color = AppColors.Ink)
            Spacer(Modifier.height(AppSpace.SM))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.ic_flame_small), contentDescription = null)
                Spacer(Modifier.width(AppSpace.SM))
                Text(
                    stringResource(R.string.share_streak, state.streakWeeks),
                    style = AppType.Label.copy(fontWeight = FontWeight.Bold),
                    color = AppColors.Ink,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(R.string.share_brand),
                style = AppType.Caption.copy(fontWeight = FontWeight.Bold),
                color = AppColors.Accent,
            )
        }
    }
}
