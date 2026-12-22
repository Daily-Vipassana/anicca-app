@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.dalmia.anicca.ui.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.uikit.LocalUIViewController
import com.dalmia.anicca.data.logWarning
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.share_message
import com.dalmia.anicca.shared.resources.share_photos_not_now
import com.dalmia.anicca.shared.resources.share_photos_off_message
import com.dalmia.anicca.shared.resources.share_photos_off_title
import com.dalmia.anicca.shared.resources.share_photos_open_settings
import com.dalmia.anicca.shared.resources.website_url
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Photos.PHAccessLevelAddOnly
import platform.Photos.PHAssetChangeRequest
import platform.Photos.PHAuthorizationStatus
import platform.Photos.PHAuthorizationStatusAuthorized
import platform.Photos.PHAuthorizationStatusLimited
import platform.Photos.PHAuthorizationStatusNotDetermined
import platform.Photos.PHPhotoLibrary
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIAlertAction
import platform.UIKit.UIAlertActionStyleCancel
import platform.UIKit.UIAlertActionStyleDefault
import platform.UIKit.UIAlertController
import platform.UIKit.UIAlertControllerStyleAlert
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UIImage
import platform.UIKit.UIViewController
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal actual fun rememberImageSharer(): ImageSharer {
    val screen = LocalUIViewController.current
    return remember(screen) { IosImageSharer(screen) }
}

/** iOS has no toast: a title-only alert that goes away by itself. */
@Composable
internal actual fun rememberShortMessage(): (String) -> Unit {
    val screen = LocalUIViewController.current
    val scope = rememberCoroutineScope()
    return remember(screen, scope) {
        { text ->
            val alert = UIAlertController.alertControllerWithTitle(text, null, UIAlertControllerStyleAlert)
            screen.presentViewController(alert, animated = true, completion = null)
            scope.launch {
                delay(MESSAGE_TIME)
                alert.dismissViewControllerAnimated(true, completion = null)
            }
        }
    }
}

internal actual fun isShareFailure(e: Exception): Boolean =
    (e is ShareFailure).also { if (it) logWarning("Share", "Could not save the image", e) }

private val MESSAGE_TIME = 1500.milliseconds

/** Photos could not add the image. The person can try again. */
private class ShareFailure(
    message: String?,
) : Exception(message)

/** The iOS share sheet with the image and the same text as Android, and Photos (add only) for saving. */
private class IosImageSharer(
    private val screen: UIViewController,
) : ImageSharer {
    override suspend fun share(image: ImageBitmap) {
        val text = getString(Res.string.share_message, getString(Res.string.website_url))
        val sheet = UIActivityViewController(listOf(image.toUIImage(), text), null)
        screen.presentViewController(sheet, animated = true, completion = null)
    }

    /**
     * Asks for Photos the first time. False, and nothing saved, when the person says no. When they said no
     * before, iOS does not ask again, so a message offers Anicca's page in iPhone Settings instead.
     */
    override suspend fun save(image: ImageBitmap): Boolean {
        val allowed =
            when (photosStep(PHPhotoLibrary.authorizationStatusForAccessLevel(PHAccessLevelAddOnly))) {
                PhotosStep.SAVE -> {
                    true
                }

                PhotosStep.ASK -> {
                    photosStep(askForPhotos()) == PhotosStep.SAVE
                }

                PhotosStep.OFFER_SETTINGS -> {
                    offerSettings()
                    false
                }
            }
        if (!allowed) return false
        val photo = image.toUIImage()
        suspendCoroutine { done ->
            PHPhotoLibrary.sharedPhotoLibrary().performChanges(
                { PHAssetChangeRequest.creationRequestForAssetFromImage(photo) },
            ) { ok, error ->
                if (ok) done.resume(Unit) else done.resumeWithException(ShareFailure(error?.localizedDescription))
            }
        }
        return true
    }

    private suspend fun offerSettings() {
        val alert =
            UIAlertController.alertControllerWithTitle(
                getString(Res.string.share_photos_off_title),
                getString(Res.string.share_photos_off_message),
                UIAlertControllerStyleAlert,
            )
        alert.addAction(
            UIAlertAction.actionWithTitle(getString(Res.string.share_photos_not_now), UIAlertActionStyleCancel, null),
        )
        val open =
            UIAlertAction.actionWithTitle(getString(Res.string.share_photos_open_settings), UIAlertActionStyleDefault) {
                NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let {
                    UIApplication.sharedApplication.openURL(it, emptyMap<Any?, Any>(), null)
                }
            }
        alert.addAction(open)
        alert.preferredAction = open
        screen.presentViewController(alert, animated = true, completion = null)
    }
}

/** What saving does next, for the Photos (add only) permission it finds. */
internal enum class PhotosStep { SAVE, ASK, OFFER_SETTINGS }

internal fun photosStep(status: PHAuthorizationStatus): PhotosStep =
    when (status) {
        PHAuthorizationStatusAuthorized, PHAuthorizationStatusLimited -> PhotosStep.SAVE
        PHAuthorizationStatusNotDetermined -> PhotosStep.ASK
        else -> PhotosStep.OFFER_SETTINGS // refused earlier, or blocked on this iPhone (Screen Time)
    }

/** The iOS question "Allow Anicca to add to Photos?". Its answer, or the earlier one when already answered. */
private suspend fun askForPhotos(): PHAuthorizationStatus =
    suspendCoroutine { done ->
        PHPhotoLibrary.requestAuthorizationForAccessLevel(PHAccessLevelAddOnly) { done.resume(it) }
    }

private fun ImageBitmap.toUIImage(): UIImage {
    val png =
        requireNotNull(Image.makeFromBitmap(asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)) {
            "Could not make the PNG"
        }.bytes
    val data = png.usePinned { NSData.create(bytes = it.addressOf(0), length = png.size.toULong()) }
    return requireNotNull(UIImage.imageWithData(data)) { "Could not read the PNG" }
}
