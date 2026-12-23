package com.dalmia.anicca.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppType

/** Stands in for a screen that is not built yet. Each screen PR replaces its own use of this. */
@Composable
fun Placeholder(
    name: String,
    modifier: Modifier = Modifier,
    bottomBar: @Composable () -> Unit = {},
) {
    Column(modifier.fillMaxSize().background(AppColors.Background).statusBarsPadding()) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(name, style = AppType.Title, color = AppColors.Ink)
        }
        bottomBar()
    }
}
