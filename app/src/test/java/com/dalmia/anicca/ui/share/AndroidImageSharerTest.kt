package com.dalmia.anicca.ui.share

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.io.File

@RunWith(AndroidJUnit4::class)
class AndroidImageSharerTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val image: ImageBitmap = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888).asImageBitmap()

    @Test
    fun `the share image is written to the shared cache folder`() {
        val file = writeShareFile(app, image.asAndroidBitmap())

        assertThat(file.parentFile).isEqualTo(File(app.cacheDir, "shared"))
        assertThat(file.length()).isGreaterThan(0L)
    }

    @Test
    fun `share opens the Sharesheet with the image`() =
        runTest {
            AndroidImageSharer(app).share(image)

            val chooser = shadowOf(app).nextStartedActivity
            assertThat(chooser.action).isEqualTo(Intent.ACTION_CHOOSER)
            val send = chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
            assertThat(send.action).isEqualTo(Intent.ACTION_SEND)
            assertThat(send.type).isEqualTo("image/png")
            val uri = send.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)!!
            assertThat(uri.authority).isEqualTo("${app.packageName}.fileprovider")
            assertThat(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION).isNotEqualTo(0)
            assertThat(send.getStringExtra(Intent.EXTRA_TEXT))
                .isEqualTo(
                    "Keeping up my daily Vipassana practice with Anicca, a free app for old students\nhttps://dailyvipassana.org",
                )
        }

    @Test
    fun `save puts the image in Pictures`() =
        runTest {
            val saved = AndroidImageSharer(app).save(image)

            assertThat(saved).isTrue()
            assertThat(shadowOf(app).nextStartedActivity).isNull()
        }

    @Test
    fun `on Android 9 save opens the Sharesheet instead`() =
        runTest {
            // FileProvider caches its folders per process, and each Robolectric test has its own cache folder,
            // so only the test above goes through the real FileProvider.
            val sharer = AndroidImageSharer(app, sdkInt = Build.VERSION_CODES.P, uriFor = { Uri.fromFile(it) })

            val saved = sharer.save(image)

            assertThat(saved).isFalse()
            assertThat(shadowOf(app).nextStartedActivity.action).isEqualTo(Intent.ACTION_CHOOSER)
        }
}
