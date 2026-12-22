package com.dalmia.anicca.ui.share

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import com.dalmia.anicca.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Sends the share image out of the app. Behind an interface so screen tests can use a fake. */
interface ImageSharer {
    /** Opens the Android Sharesheet with the image. */
    suspend fun share(image: Bitmap)

    /**
     * Saves the image to Pictures/Anicca and returns true. On Android 8 and 9, where that needs the
     * storage permission, opens the Sharesheet instead (the person can save it from there) and returns false.
     */
    suspend fun save(image: Bitmap): Boolean
}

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

    override suspend fun share(image: Bitmap) {
        val file = withContext(Dispatchers.IO) { writeShareFile(context, image) }
        val uri = uriFor(file)
        val send =
            Intent(Intent.ACTION_SEND).apply {
                type = PNG
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    context.getString(R.string.share_message, context.getString(R.string.website_url)),
                )
                // ClipData lets the Sharesheet show a preview of the image.
                clipData = ClipData.newRawUri(null, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        val chooser = Intent.createChooser(send, null)
        if (context !is android.app.Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    override suspend fun save(image: Bitmap): Boolean =
        if (canSaveToPictures) {
            withContext(Dispatchers.IO) { saveToPictures(image) }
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
internal fun writeShareFile(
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
