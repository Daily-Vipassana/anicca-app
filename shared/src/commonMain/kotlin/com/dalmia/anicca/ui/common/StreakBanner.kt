package com.dalmia.anicca.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.ic_streak_fire
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import org.jetbrains.compose.resources.painterResource

const val STREAK_BANNER_TAG = "streak-banner"

/** The orange streak banner, e.g. "10 week streak": a white fire, then the text in white bold. */
@Composable
fun StreakBanner(
    text: String,
    textStyle: TextStyle,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.testTag(STREAK_BANNER_TAG).background(AppColors.Accent).padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(Res.drawable.ic_streak_fire),
            contentDescription = null,
            tint = AppColors.OnAccent,
            modifier = Modifier.size(AppSize.MenuIcon),
        )
        Spacer(Modifier.width(AppSpace.SM))
        Text(text, style = textStyle.copy(fontWeight = FontWeight.Bold), color = AppColors.OnAccent)
    }
}
