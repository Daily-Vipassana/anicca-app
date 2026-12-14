package com.dalmia.anicca.ui.profile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.ReminderSettings
import com.dalmia.anicca.domain.ReminderSettingsRepository
import com.dalmia.anicca.domain.Reminders
import com.dalmia.anicca.ui.nav.AppNavigator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Profile: reads the signed-in person and reminder settings, saves changes.
 * Alarms follow the saved settings (MainActivity re-sets them on every change).
 */
@Composable
fun ProfileRoute(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
) {
    val container = LocalAppContainer.current
    val repo = container.reminderSettings
    val user by container.auth.user.collectAsStateWithLifecycle(initialValue = null)
    val settingsFlow = remember(repo) { repo.settings() }
    val settings by settingsFlow.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    // The answer doesn't change the switch: the setting is saved either way.
    val askForNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    val current = settings ?: return
    ProfileScreen(
        state = ProfileState(name = user?.name.orEmpty(), email = user?.email.orEmpty(), settings = current),
        onBack = navigator::back,
        onToggle = { slot, on ->
            if (on &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            scope.launch {
                update(repo) { Reminders.withReminder(it, slot, Reminders.reminderFor(it, slot).copy(enabled = on)) }
            }
        },
        onTimePicked = { slot, time ->
            scope.launch {
                update(repo) { Reminders.withReminder(it, slot, Reminders.reminderFor(it, slot).copy(time = time)) }
            }
        },
        onLogOut = {
            scope.launch {
                container.auth.signOut()
                navigator.welcome()
            }
        },
        modifier = modifier,
    )
}

private suspend fun update(
    repo: ReminderSettingsRepository,
    change: (ReminderSettings) -> ReminderSettings,
) {
    repo.save(change(repo.settings().first()))
}
