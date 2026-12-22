package com.dalmia.anicca.ui.share

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.AppEvent
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.shareImage
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.share_saved
import com.dalmia.anicca.ui.common.stringResource
import com.dalmia.anicca.ui.nav.AppNavigator
import com.dalmia.anicca.ui.theme.AppColors
import kotlinx.coroutines.launch

/** Share a sitting as an image. Closing goes back to the sitting. */
@Composable
fun ShareRoute(
    navigator: AppNavigator,
    id: String,
    modifier: Modifier = Modifier,
    sharer: ImageSharer? = null,
) {
    val container = LocalAppContainer.current
    val images = sharer ?: rememberImageSharer()
    val showMessage = rememberShortMessage()
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    val savedText = stringResource(Res.string.share_saved)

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
        image = shareImage(sitting, loaded, container.clock.zone),
        imageLayer = layer,
        onClose = navigator::back,
        onShare = {
            scope.launch {
                if (layer.size == IntSize.Zero) return@launch
                val shared = quietly { images.share(layer.toImageBitmap()) }
                if (shared != null) container.analytics.log(AppEvent.SITTING_SHARED, null)
            }
        },
        onSave = {
            scope.launch {
                if (layer.size == IntSize.Zero) return@launch
                val saved = quietly { images.save(layer.toImageBitmap()) }
                if (saved == true) showMessage(savedText)
            }
        },
        modifier = modifier,
    )
}

/** A full disk or a missing app shouldn't crash the screen; the person can just try again. */
private inline fun <T> quietly(block: () -> T): T? =
    try {
        block()
    } catch (e: Exception) {
        if (!isShareFailure(e)) throw e
        null
    }
