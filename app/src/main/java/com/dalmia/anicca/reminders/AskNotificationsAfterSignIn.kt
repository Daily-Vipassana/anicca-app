package com.dalmia.anicca.reminders

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.dalmia.anicca.LocalAppContainer
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Once someone is signed in, asks one time for notifications (Android 13+), for the reminders. No → both reminders off. */
@Composable
fun AskNotificationsAfterSignIn() {
    val container = LocalAppContainer.current
    val auth = container.auth
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Saying no switches both reminders off, so Profile shows the truth.
    val ask =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                scope.launch {
                    val settings = container.reminderSettings.settings().first()
                    container.reminderSettings.save(
                        settings.copy(
                            morning = settings.morning.copy(enabled = false),
                            evening = settings.evening.copy(enabled = false),
                        ),
                    )
                }
            }
        }
    LaunchedEffect(auth) {
        auth.user.filterNotNull().first()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && NotificationAskOnce(context).shouldAsk()) {
            ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
