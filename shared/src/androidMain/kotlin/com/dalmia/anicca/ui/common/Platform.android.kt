package com.dalmia.anicca.ui.common

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.os.ConfigurationCompat
import androidx.core.os.LocaleListCompat

@Composable
actual fun rememberNotificationAsk(onResult: (granted: Boolean) -> Unit): (() -> Unit)? {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onResult)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
    } else {
        null
    }
}

actual fun phoneLanguages(): List<String> {
    val locales = LocaleListCompat.getDefault()
    return (0 until locales.size()).mapNotNull { locales[it]?.language }
}

@Composable
actual fun shownLanguages(): List<String> {
    val locales = ConfigurationCompat.getLocales(LocalConfiguration.current)
    return (0 until locales.size()).mapNotNull { locales[it]?.language }
}
