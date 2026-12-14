package com.dalmia.anicca.ui.share

import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.ui.nav.AppNavigator
import com.dalmia.anicca.ui.sitting.sittingState
import com.dalmia.anicca.ui.theme.AppColors
import kotlinx.coroutines.launch
import java.io.IOException

/** Share a sitting as an image. Closing goes back to the sitting. */
@Composable
fun ShareRoute(
    navigator: AppNavigator,
    id: String,
    modifier: Modifier = Modifier,
    sharer: ImageSharer? = null,
) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val images = sharer ?: remember(context) { AndroidImageSharer(context) }
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var format by rememberSaveable { mutableStateOf(ShareFormat.STORY) }
    val savedText = stringResource(R.string.share_saved)

    val sittings by remember(container) { container.sittings.sittings() }.collectAsStateWithLifecycle(null)
    val loaded: List<Sitting>? = sittings
    val sitting = loaded?.firstOrNull { it.id == id }
    if (loaded != null && sitting == null) {
        LaunchedEffect(id) { navigator.home() }
    }
    if (loaded == null || sitting == null) {
        Box(modifier.fillMaxSize().background(AppColors.Background))
        return
    }

    ShareScreen(
        state = sittingState(sitting, loaded, container.clock.instant(), container.clock.zone),
        format = format,
        imageLayer = layer,
        onFormat = { format = it },
        onClose = navigator::back,
        onShare = { scope.launch { if (layer.size != IntSize.Zero) quietly { images.share(layer.image()) } } },
        onSave = {
            scope.launch {
                if (layer.size == IntSize.Zero) return@launch
                val saved = quietly { images.save(layer.image()) }
                if (saved == true) Toast.makeText(context, savedText, Toast.LENGTH_SHORT).show()
            }
        },
        modifier = modifier,
    )
}

/** The recorded card as an Android bitmap. */
private suspend fun GraphicsLayer.image(): Bitmap = toImageBitmap().asAndroidBitmap()

/** A full disk or a missing app shouldn't crash the screen; the person can just try again. */
private inline fun <T> quietly(block: () -> T): T? =
    try {
        block()
    } catch (e: IOException) {
        Log.w(TAG, "Could not share the image", e)
        null
    } catch (e: ActivityNotFoundException) {
        Log.w(TAG, "No app to share the image with", e)
        null
    }

private const val TAG = "Share"
