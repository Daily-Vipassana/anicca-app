package com.dalmia.anicca.ui.progress

import androidx.compose.runtime.Composable
import com.dalmia.anicca.ui.common.Placeholder
import com.dalmia.anicca.ui.nav.AppNavigator
import com.dalmia.anicca.ui.nav.BottomBar
import com.dalmia.anicca.ui.nav.Tab

/** Placeholder until this screen is built. */
@Composable
fun ProgressRoute(navigator: AppNavigator) {
    Placeholder("Progress") {
        BottomBar(Tab.PROGRESS, onHome = navigator::home, onSit = navigator::sit, onProgress = {})
    }
}
