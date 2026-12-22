package com.dalmia.anicca.ui.share

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

// ponytail: the iPhone share sheet and Photos come with the iPhone app's wiring; until then Share does nothing.
@Composable
internal actual fun rememberImageSharer(): ImageSharer =
    object : ImageSharer {
        override suspend fun share(image: ImageBitmap) = Unit

        override suspend fun save(image: ImageBitmap): Boolean = false
    }

@Composable
internal actual fun rememberShortMessage(): (String) -> Unit = {}

internal actual fun isShareFailure(e: Exception): Boolean = false
