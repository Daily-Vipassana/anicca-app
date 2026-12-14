package com.dalmia.anicca.ui.home

import androidx.compose.runtime.Composable
import com.dalmia.anicca.ui.common.Placeholder
import com.dalmia.anicca.ui.nav.AppNavigator
import com.dalmia.anicca.ui.nav.BottomBar
import com.dalmia.anicca.ui.nav.Tab

/** Placeholder until this screen is built. */
@Composable
fun HomeRoute(navigator: AppNavigator) {
    Placeholder("Home") {
        BottomBar(Tab.HOME, onHome = {}, onSit = navigator::sit, onProgress = navigator::progress)
    }
}
