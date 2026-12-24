package com.dalmia.anicca.ui.sitting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.ui.common.rememberAppStrings
import com.dalmia.anicca.ui.nav.AppNavigator
import com.dalmia.anicca.ui.theme.AppColors

/**
 * One sitting: right after it is saved (end of a timed sitting, or adding one by hand), or opened from Home.
 * With [petals], petals fall once when it opens. If the sitting no longer exists (deleted), goes home.
 */
@Composable
fun SittingRoute(
    navigator: AppNavigator,
    id: String,
    modifier: Modifier = Modifier,
    petals: Boolean = true,
) {
    val container = LocalAppContainer.current
    val sittings by remember(container) { container.sittings.sittings() }.collectAsStateWithLifecycle(null)
    val loaded: List<Sitting>? = sittings
    val sitting = loaded?.firstOrNull { it.id == id }

    if (loaded != null && sitting == null) {
        LaunchedEffect(id) { navigator.home() }
    }
    if (loaded == null || sitting == null) {
        Box(modifier.fillMaxSize().background(AppColors.Surface))
        return
    }
    // Saved as soon as they start, so coming back from Share or turning the phone does not play them again.
    var petalsStarted by rememberSaveable { mutableStateOf(false) }
    var showPetals by remember { mutableStateOf(petals && !petalsStarted) }
    LaunchedEffect(Unit) { petalsStarted = true }
    val res = rememberAppStrings()
    Box(modifier.fillMaxSize()) {
        SittingScreen(
            state =
                remember(
                    sitting,
                    loaded,
                    res,
                ) { sittingState(sitting, loaded, container.clock.now(), container.clock.zone, res) },
            // The back arrow leaves the sitting the same way Done does, as in the mockups.
            onBack = navigator::home,
            onShare = { navigator.share(id) },
            onDone = navigator::home,
            onEdit = { navigator.edit(id) },
        )
        if (showPetals) Petals(onDone = { showPetals = false }, Modifier.fillMaxSize())
    }
}
