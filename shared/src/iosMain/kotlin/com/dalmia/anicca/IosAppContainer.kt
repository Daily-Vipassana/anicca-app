@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.dalmia.anicca

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.dalmia.anicca.data.CloudSettingsSync
import com.dalmia.anicca.data.CloudSittingRepository
import com.dalmia.anicca.data.DataStoreReminderSettingsRepository
import com.dalmia.anicca.data.DataStoreSitSettingsRepository
import com.dalmia.anicca.data.DataStoreThemeSettingsRepository
import com.dalmia.anicca.data.DataStoreTipsRepository
import com.dalmia.anicca.data.FirestoreSettingsDocs
import com.dalmia.anicca.data.FirestoreSittingDocs
import com.dalmia.anicca.data.IosGoogleAuth
import com.dalmia.anicca.data.logWarning
import com.dalmia.anicca.domain.AccountSteps
import com.dalmia.anicca.domain.Analytics
import com.dalmia.anicca.domain.AppEvent
import com.dalmia.anicca.domain.NotificationAccess
import com.dalmia.anicca.domain.NotificationState
import com.dalmia.anicca.domain.SittingRepository
import com.dalmia.anicca.domain.ZonedClock
import com.dalmia.anicca.player.Bowls
import com.dalmia.anicca.player.SittingController
import com.dalmia.anicca.player.SittingHost
import com.dalmia.anicca.player.SittingPlayer
import com.google.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.analytics.analytics
import dev.gitlive.firebase.initialize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import okio.Path.Companion.toPath
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Network.nw_path_get_status
import platform.Network.nw_path_monitor_create
import platform.Network.nw_path_monitor_set_queue
import platform.Network.nw_path_monitor_set_update_handler
import platform.Network.nw_path_monitor_start
import platform.Network.nw_path_status_satisfied
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UIViewController
import platform.darwin.dispatch_get_main_queue
import kotlin.time.Clock
import kotlin.time.Instant

/** Connects Firebase, from GoogleService-Info.plist. Swift calls it once, when the app starts. */
fun startFirebase() {
    Firebase.initialize()
}

/** The app's one container, built on first use. */
private val container by lazy { IosAppContainer() }

/** The iPhone app's screens, in the theme picked on Profile. Swift shows this full screen. */
fun appViewController(): UIViewController {
    // ponytail: one blocking read of a small local file, so the first frame already has the right theme (as on Android).
    val startMode = runBlocking { container.themeSettings.mode().first() }
    return MainViewController(container, startMode)
}

/** The phone's clock, always in the phone's current time zone. */
private object PhoneClock : ZonedClock {
    override val zone: TimeZone get() = TimeZoneContext.System.currentTimeZone()

    override fun now(): Instant = Clock.System.now()
}

/** The same file name and keys as Android's, so the same settings code reads it. */
internal const val SETTINGS_FILE = "settings.preferences_pb"

private fun folder(directory: ULong): String =
    requireNotNull(
        NSFileManager.defaultManager
            .URLForDirectory(directory, NSUserDomainMask, null, true, null)
            ?.path,
    )

class IosAppContainer : AppContainer {
    override val clock: ZonedClock = PhoneClock
    private val googleAuth = IosGoogleAuth()
    override val auth = googleAuth

    private val store: DataStore<Preferences> =
        PreferenceDataStoreFactory.createWithPath { "${folder(NSDocumentDirectory)}/$SETTINGS_FILE".toPath() }

    override val sittings: SittingRepository =
        CloudSittingRepository(auth, FirestoreSittingDocs(FirebaseFirestore.getInstance()), clock)
    override val reminderSettings = DataStoreReminderSettingsRepository(store)
    override val tips = DataStoreTipsRepository(store)
    override val sitSettings = DataStoreSitSettingsRepository(store)
    override val themeSettings = DataStoreThemeSettingsRepository(store)

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val cloudSettings =
        CloudSettingsSync(auth, FirestoreSettingsDocs(FirebaseFirestore.getInstance()), store)
            .also { appScope.launch { it.run() } }
    override val settingsSync = cloudSettings

    // ponytail: reminders are not scheduled on the iPhone yet, so the switch is allowed and only saves the setting.
    override val notifications =
        object : NotificationAccess {
            override fun state() = NotificationState.ALLOWED

            override fun shouldExplain() = false

            override fun openSettings() {
                NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let {
                    UIApplication.sharedApplication.openURL(it, emptyMap<Any?, Any>(), null)
                }
            }
        }

    override val analytics =
        object : Analytics {
            override fun log(
                event: AppEvent,
                minutes: Long?,
                reminder: String?,
            ) {
                val details =
                    listOfNotNull(
                        minutes?.let { "minutes" to it },
                        reminder?.let { "reminder" to it },
                    ).toMap()
                Firebase.analytics.logEvent(event.eventName, details)
            }
        }

    // ponytail: silent bowls and no background keep-alive; the iPhone's sounds and timer in the background come later.
    override val player: SittingPlayer =
        SittingController(
            clock,
            sittings,
            object : Bowls {
                override fun playFull() = Unit

                override fun playSoft() = Unit

                override fun stop() = Unit
            },
            object : SittingHost {
                override fun keepAlive() = Unit

                override fun release() = Unit
            },
            appScope,
            analytics,
        )

    private val network = NetworkWatch()

    override val account: AccountSteps =
        object : AccountSteps {
            override fun isOnline() = network.online

            override suspend fun confirmAccount() = googleAuth.confirmAccount()

            override fun stopSitting() = player.discard()

            override suspend fun deleteSittings() = sittings.deleteAll()

            override suspend fun deleteSettings() = cloudSettings.deleteCloud()

            override suspend fun deleteUser() = googleAuth.deleteUser()

            override suspend fun wipePhone() {
                try {
                    store.edit { it.clear() }
                } catch (
                    @Suppress("TooGenericExceptionCaught") e: Exception,
                ) {
                    logWarning("IosAppContainer", "Wiping the settings failed", e)
                }
                wipeCaches()
            }
        }
}

/** Removes the cached Google photo and share image. The folder itself stays. */
private fun wipeCaches() {
    val files = NSFileManager.defaultManager
    val caches = folder(NSCachesDirectory)
    files.contentsOfDirectoryAtPath(caches, null)?.forEach { files.removeItemAtPath("$caches/$it", null) }
}

/** Whether the phone has a network right now, kept up to date by iOS. */
private class NetworkWatch {
    var online = true
        private set

    init {
        val monitor = nw_path_monitor_create()
        nw_path_monitor_set_update_handler(monitor) { path ->
            online =
                nw_path_get_status(path) == nw_path_status_satisfied
        }
        nw_path_monitor_set_queue(monitor, dispatch_get_main_queue())
        nw_path_monitor_start(monitor)
    }
}
