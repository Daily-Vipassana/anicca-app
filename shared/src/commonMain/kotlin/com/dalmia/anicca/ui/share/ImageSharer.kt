package com.dalmia.anicca.ui.share

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/** Sends the share image out of the app. Behind an interface so screen tests can use a fake. */
interface ImageSharer {
    /** Opens the phone's share sheet with the image. */
    suspend fun share(image: ImageBitmap)

    /**
     * Saves the image to the phone's pictures and returns true. Where that needs a permission the app does not
     * ask for (Android 8 and 9), opens the share sheet instead (the person can save it from there) and returns false.
     */
    suspend fun save(image: ImageBitmap): Boolean
}

/** The phone's own sharer. */
@Composable
internal expect fun rememberImageSharer(): ImageSharer

/** Shows a short message for a moment, such as "Saved to Photos". */
@Composable
internal expect fun rememberShortMessage(): (String) -> Unit

/** True, after noting it in the log, for a failure the person can just try again (a full disk, no app to share with). */
internal expect fun isShareFailure(e: Exception): Boolean
