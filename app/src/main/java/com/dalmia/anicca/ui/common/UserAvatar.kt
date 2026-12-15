package com.dalmia.anicca.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.dalmia.anicca.domain.sizedProfilePhoto
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppType

object UserAvatarTags {
    const val PHOTO = "avatar_photo"
}

/**
 * The person's Google photo in a circle. The first letter of their name sits underneath,
 * so it shows while the photo loads, when offline, or when there is no photo.
 */
@Composable
fun UserAvatar(
    photoUrl: String?,
    initial: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val pixels = with(LocalDensity.current) { size.roundToPx() }
    val url = sizedProfilePhoto(photoUrl, pixels)
    Box(
        modifier.size(size).clip(AppShape.Pill).background(AppColors.InkSoft),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initial,
            style = letterStyle(size),
            color = AppColors.Surface,
        )
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().testTag(UserAvatarTags.PHOTO),
            )
        }
    }
}

// The letter scales with the circle: 14sp in the 32dp top-bar avatar, larger on Profile.
private fun letterStyle(size: Dp): TextStyle =
    AppType.Meta.copy(fontWeight = FontWeight.SemiBold, fontSize = (size.value * LETTER_RATIO).sp)

private const val LETTER_RATIO = 14f / 32f
