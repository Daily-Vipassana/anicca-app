package com.dalmia.anicca.reminders

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.dalmia.anicca.LocalAppContainer
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/** Once someone is signed in, asks one time for notifications (Android 13+), for the reminders. */
@Composable
fun AskNotificationsAfterSignIn() {
    val auth = LocalAppContainer.current.auth
    val context = LocalContext.current
    // The answer needs no handling: reminders simply don't show without it.
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(auth) {
        auth.user.filterNotNull().first()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && NotificationAskOnce(context).shouldAsk()) {
            ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
