package com.dalmia.anicca.ui.profile

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.DeleteAccountResult
import com.dalmia.anicca.domain.Languages
import com.dalmia.anicca.domain.MoveResult
import com.dalmia.anicca.domain.NotificationRules
import com.dalmia.anicca.domain.NotificationStep
import com.dalmia.anicca.domain.ReminderSettings
import com.dalmia.anicca.domain.ReminderSettingsRepository
import com.dalmia.anicca.domain.ReminderSlot
import com.dalmia.anicca.domain.Reminders
import com.dalmia.anicca.domain.ThemeMode
import com.dalmia.anicca.domain.deleteAccount
import com.dalmia.anicca.ui.nav.AppNavigator
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A reminder being switched on while Android's question is open, and whether Android would explain before asking. */
private data class Asking(
    val slot: ReminderSlot,
    val explainBefore: Boolean,
)

/**
 * Profile: reads the signed-in person and reminder settings, saves changes.
 * Alarms follow the saved settings (MainActivity re-sets them on every change).
 * Turning a reminder on when Android won't ask any more opens the app's notification settings;
 * coming back with notifications allowed turns that reminder on.
 */
@Composable
fun ProfileRoute(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
) {
    val container = LocalAppContainer.current
    val repo = container.reminderSettings
    val notifications = container.notifications
    val user by container.auth.user.collectAsStateWithLifecycle(initialValue = null)
    val settingsFlow = remember(repo) { repo.settings() }
    val settings by settingsFlow.collectAsStateWithLifecycle(initialValue = null)
    val themeFlow = remember(container) { container.themeSettings.mode() }
    val theme by themeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.DEVICE)
    val languageFlow = remember(container) { container.themeSettings.language() }
    val savedLanguage by languageFlow.collectAsStateWithLifecycle(initialValue = null)
    // None saved: the app shows the phone's language, the first of the phone's languages it has.
    val locales = ConfigurationCompat.getLocales(LocalConfiguration.current)
    val language = savedLanguage ?: Languages.defaultFor((0 until locales.size()).mapNotNull { locales[it]?.language })
    val scope = rememberCoroutineScope()

    fun setEnabled(
        slot: ReminderSlot,
        on: Boolean,
    ) {
        scope.launch {
            update(repo) { Reminders.withReminder(it, slot, Reminders.reminderFor(it, slot).copy(enabled = on)) }
        }
    }

    // The reminder to turn on when the person comes back from Android's notification settings.
    var waitingForSettings by rememberSaveable { mutableStateOf<ReminderSlot?>(null) }

    // True once Profile has actually gone behind Android settings. Profile can resume for a moment
    // between Android's own question closing and settings opening; that resume must not count.
    var leftForSettings by rememberSaveable { mutableStateOf(false) }

    fun openSettingsFor(slot: ReminderSlot) {
        waitingForSettings = slot
        leftForSettings = false
        notifications.openSettings()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        if (waitingForSettings != null) leftForSettings = true
    }

    var asking by remember { mutableStateOf<Asking?>(null) }
    val askForNotifications =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val ask = asking ?: return@rememberLauncherForActivityResult
            asking = null
            val step = NotificationRules.afterAsk(granted, ask.explainBefore, notifications.shouldExplain())
            // A yes keeps the reminder on (it was saved on before asking).
            if (step == NotificationStep.TURN_OFF || step == NotificationStep.OPEN_SETTINGS) setEnabled(ask.slot, false)
            if (step == NotificationStep.OPEN_SETTINGS) openSettingsFor(ask.slot)
        }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val slot = waitingForSettings ?: return@LifecycleEventEffect
        if (!leftForSettings) return@LifecycleEventEffect
        waitingForSettings = null
        leftForSettings = false
        NotificationRules.onReturn(slot, notifications.state())?.let { setEnabled(it, true) }
    }

    var deleteDialog by remember { mutableStateOf<DeleteDialog?>(null) }

    val storage = container.sittingStorage
    val phoneOnlyFlow = remember(storage) { storage.phoneOnly() }
    val phoneOnly by phoneOnlyFlow.collectAsStateWithLifecycle(initialValue = false)
    var storageDialog by remember { mutableStateOf<StorageDialog?>(null) }

    val current = settings ?: return
    ProfileScreen(
        state =
            ProfileState(
                name = user?.name.orEmpty(),
                email = user?.email.orEmpty(),
                settings = current,
                photoUrl = user?.photoUrl,
                deleteDialog = deleteDialog,
                theme = theme,
                language = language,
                // The saved setting turns on before a move to the phone ends: the switch waits for the move.
                phoneOnly = storageDialog?.takeIf { it.busy }?.let { !it.toPhone } ?: phoneOnly,
                storageDialog = storageDialog,
            ),
        onBack = navigator::back,
        onToggle = { slot, on ->
            val step = if (on) NotificationRules.whenSwitchedOn(notifications.state()) else NotificationStep.TURN_OFF
            when (step) {
                NotificationStep.TURN_ON -> {
                    setEnabled(slot, true)
                }

                NotificationStep.TURN_OFF -> {
                    setEnabled(slot, false)
                }

                NotificationStep.OPEN_SETTINGS -> {
                    openSettingsFor(slot)
                }

                NotificationStep.ASK -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        // Save first, so a "no" from the permission dialog is applied after it.
                        setEnabled(slot, true)
                        asking = Asking(slot, notifications.shouldExplain())
                        askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        openSettingsFor(slot)
                    }
                }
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
        onDeleteAccount = { deleteDialog = DeleteDialog() },
        onDeleteCancel = { deleteDialog = null },
        onDeleteConfirm = {
            deleteDialog = DeleteDialog(busy = true)
            scope.launch {
                // Rotating the phone must not stop the delete halfway.
                val result = withContext(NonCancellable) { deleteAccount(container.account) }
                deleteDialog =
                    when (result) {
                        DeleteAccountResult.Deleted -> null.also { navigator.welcome() }
                        DeleteAccountResult.Cancelled -> DeleteDialog()
                        DeleteAccountResult.NoConnection -> DeleteDialog(error = R.string.profile_no_connection)
                        DeleteAccountResult.Failed -> DeleteDialog(error = R.string.profile_failed)
                    }
            }
        },
        onThemePicked = { scope.launch { container.themeSettings.save(it) } },
        onLanguagePicked = { scope.launch { container.themeSettings.saveLanguage(it) } },
        onPhoneOnlyToggle = { storageDialog = StorageDialog(toPhone = it) },
        onStorageCancel = { storageDialog = null },
        onStorageConfirm = {
            storageDialog?.let { open ->
                storageDialog = open.copy(busy = true, error = null)
                scope.launch {
                    // Rotating the phone must not stop the move halfway.
                    val result =
                        withContext(NonCancellable) {
                            if (open.toPhone) storage.moveToPhone() else storage.moveToCloud()
                        }
                    storageDialog =
                        when (result) {
                            MoveResult.Moved -> null
                            MoveResult.NoConnection -> open.copy(error = R.string.profile_no_connection)
                            MoveResult.Failed -> open.copy(error = R.string.profile_failed)
                        }
                }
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
