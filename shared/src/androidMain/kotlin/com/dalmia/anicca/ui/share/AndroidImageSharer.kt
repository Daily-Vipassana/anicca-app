package com.dalmia.anicca.ui.share

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.share_message
import com.dalmia.anicca.shared.resources.website_url
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import java.io.File
import java.io.IOException

@Composable
internal actual fun rememberImageSharer(): ImageSharer {
    val context = LocalContext.current
    return remember(context) { AndroidImageSharer(context) }
}

@Composable
internal actual fun rememberShortMessage(): (String) -> Unit {
    val context = LocalContext.current
    return remember(context) { { text -> Toast.makeText(context, text, Toast.LENGTH_SHORT).show() } }
}

internal actual fun isShareFailure(e: Exception): Boolean =
    when (e) {
        is IOException -> true.also { Log.w(TAG, "Could not share the image", e) }
        is ActivityNotFoundException -> true.also { Log.w(TAG, "No app to share the image with", e) }
        else -> false
    }

private const val TAG = "Share"

/** The real one: a PNG in cacheDir/shared/ through the FileProvider, and MediaStore for saving. */
class AndroidImageSharer(
    private val context: Context,
    /** The phone's Android version; tests pass an older one. */
    private val sdkInt: Int = Build.VERSION.SDK_INT,
    /** A content:// link other apps can read, through the FileProvider in the manifest. */
    private val uriFor: (
        File,
    ) -> Uri = { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it) },
) : ImageSharer {
    /** Android 10 and later save to Pictures without the storage permission. */
    @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.Q)
    private val canSaveToPictures: Boolean get() = sdkInt >= Build.VERSION_CODES.Q

    override suspend fun share(image: ImageBitmap) {
        val file = withContext(Dispatchers.IO) { writeShareFile(context, image.asAndroidBitmap()) }
        val uri = uriFor(file)
        val send =
            Intent(Intent.ACTION_SEND).apply {
                type = PNG
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    getString(Res.string.share_message, getString(Res.string.website_url)),
                )
                // ClipData lets the Sharesheet show a preview of the image.
                clipData = ClipData.newRawUri(null, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        val chooser = Intent.createChooser(send, null)
        if (context !is android.app.Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    override suspend fun save(image: ImageBitmap): Boolean =
        if (canSaveToPictures) {
            withContext(Dispatchers.IO) { saveToPictures(image.asAndroidBitmap()) }
            true
        } else {
            share(image)
            false
        }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveToPictures(image: Bitmap) {
        val resolver = context.contentResolver
        val values =
            ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "Anicca ${System.currentTimeMillis()}.png")
                put(MediaStore.Images.Media.MIME_TYPE, PNG)
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Anicca")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, values) ?: throw IOException("Could not create the image")
        try {
            resolver.openOutputStream(uri)?.use { image.softwareCopy().compress(Bitmap.CompressFormat.PNG, FULL, it) }
                ?: throw IOException("Could not open the image")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (e: IOException) {
            resolver.delete(uri, null, null)
            throw e
        }
    }
}

/** Writes the image to cacheDir/shared/sitting.png (the folder the FileProvider shares) and returns the file. */
fun writeShareFile(
    context: Context,
    image: Bitmap,
): File {
    val folder = File(context.cacheDir, "shared").apply { mkdirs() }
    val file = File(folder, "sitting.png")
    file.outputStream().use { image.softwareCopy().compress(Bitmap.CompressFormat.PNG, FULL, it) }
    return file
}

/** Images drawn by Compose can live on the GPU; PNG needs a normal copy. */
private fun Bitmap.softwareCopy(): Bitmap =
    if (config ==
        Bitmap.Config.HARDWARE
    ) {
        copy(Bitmap.Config.ARGB_8888, false)
    } else {
        this
    }

private const val PNG = "image/png"
private const val FULL = 100
