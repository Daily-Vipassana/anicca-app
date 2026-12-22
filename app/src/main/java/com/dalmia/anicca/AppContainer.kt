package com.dalmia.anicca

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.datastore.preferences.preferencesDataStore
import com.dalmia.anicca.data.AndroidAccountSteps
import com.dalmia.anicca.data.AppDatabase
import com.dalmia.anicca.data.CloudOrPhoneSittingRepository
import com.dalmia.anicca.data.CloudSettingsSync
import com.dalmia.anicca.data.DataStoreReminderSettingsRepository
import com.dalmia.anicca.data.DataStoreSitSettingsRepository
import com.dalmia.anicca.data.DataStoreThemeSettingsRepository
import com.dalmia.anicca.data.DataStoreTipsRepository
import com.dalmia.anicca.data.FirebaseEventLog
import com.dalmia.anicca.data.FirestoreSettingsDocs
import com.dalmia.anicca.data.FirestoreSittingDocs
import com.dalmia.anicca.data.GoogleAuthRepository
import com.dalmia.anicca.data.RoomPausedSittingRepository
import com.dalmia.anicca.data.RoomSittingDocs
import com.dalmia.anicca.data.hasInternet
import com.dalmia.anicca.domain.AccountSteps
import com.dalmia.anicca.domain.Analytics
import com.dalmia.anicca.domain.AuthRepository
import com.dalmia.anicca.domain.NotificationAccess
import com.dalmia.anicca.domain.PausedSittingRepository
import com.dalmia.anicca.domain.ReminderSettingsRepository
import com.dalmia.anicca.domain.SettingsSync
import com.dalmia.anicca.domain.SitSettingsRepository
import com.dalmia.anicca.domain.SittingRepository
import com.dalmia.anicca.domain.SittingStorage
import com.dalmia.anicca.domain.ThemeSettingsRepository
import com.dalmia.anicca.domain.TipsRepository
import com.dalmia.anicca.player.ServiceSittingHost
import com.dalmia.anicca.player.SittingController
import com.dalmia.anicca.player.SittingPlayer
import com.dalmia.anicca.player.SoundPoolBowls
import com.dalmia.anicca.reminders.AndroidNotificationAccess
import com.dalmia.anicca.widget.StreakWidget
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/** Everything screens need, built once. Tests build their own with fakes. */
interface AppContainer {
    val clock: Clock
    val sittings: SittingRepository

    /** Whether the sittings are saved in the cloud or only on this phone, and moving them. */
    val sittingStorage: SittingStorage
    val pausedSitting: PausedSittingRepository
    val auth: AuthRepository
    val reminderSettings: ReminderSettingsRepository

    /** Whether Home still has to show the three tips on the bottom bar. */
    val tips: TipsRepository

    /** Whether Sit opens with "Start with Anapana" on. */
    val sitSettings: SitSettingsRepository

    /** Notification permission and settings, for turning reminders on. */
    val notifications: NotificationAccess

    /** Counts what people do, in Google Analytics. */
    val analytics: Analytics

    /** The one timed sitting, shared by the Sit and player screens and the background service. */
    val player: SittingPlayer

    /** Light, dark or the same as the phone. */
    val themeSettings: ThemeSettingsRepository

    /** Settings that follow the account to every phone. */
    val settingsSync: SettingsSync

    /** The steps of deleting the account (see [com.dalmia.anicca.domain.deleteAccount]). */
    val account: AccountSteps
}

private val Context.settingsStore by preferencesDataStore(name = "settings")

/** The phone's clock, always in the phone's current time zone, so a change shows without a restart. */
internal object PhoneClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()

    override fun withZone(zone: ZoneId): Clock = system(zone)

    override fun instant(): Instant = Instant.now()
}

class DefaultAppContainer(
    context: Context,
    currentActivity: () -> Activity?,
    startedActivity: () -> Activity?,
) : AppContainer {
    private val database = AppDatabase.create(context)
    override val clock: Clock = PhoneClock
    private val googleAuth = GoogleAuthRepository(context, currentActivity)
    override val auth: AuthRepository = googleAuth

    /**
     * Sittings live in the cloud, where Firestore's own copy on the phone covers offline use, or
     * only on this phone when the person picks that on Profile.
     */
    private val cloudOrPhoneSittings =
        CloudOrPhoneSittingRepository(
            auth,
            FirestoreSittingDocs(FirebaseFirestore.getInstance()),
            RoomSittingDocs(database.sittingDao()),
            context.settingsStore,
            { hasInternet(context) },
            clock,
        )
    override val sittings: SittingRepository = cloudOrPhoneSittings
    override val sittingStorage: SittingStorage = cloudOrPhoneSittings
    override val pausedSitting: PausedSittingRepository = RoomPausedSittingRepository(database.pausedSittingDao())
    override val reminderSettings: ReminderSettingsRepository =
        DataStoreReminderSettingsRepository(context.settingsStore)
    override val tips: TipsRepository = DataStoreTipsRepository(context.settingsStore)
    override val sitSettings: SitSettingsRepository = DataStoreSitSettingsRepository(context.settingsStore)
    override val themeSettings: ThemeSettingsRepository = DataStoreThemeSettingsRepository(context.settingsStore)

    /** Lives as long as the app, so a sitting keeps going when its screen closes. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    init {
        appScope.launch { cloudOrPhoneSittings.moveLeftoverCloudSittings() }
    }

    private val cloudSettings =
        CloudSettingsSync(auth, FirestoreSettingsDocs(FirebaseFirestore.getInstance()), context.settingsStore)
            .also { appScope.launch { it.run() } }
    override val settingsSync: SettingsSync = cloudSettings

    init {
        // Keeps the home screen widget in step while the app runs: saves, edits, deletes, sign-out,
        // sittings from another phone and theme changes all come through here.
        appScope.launch {
            combine(sittings.sittings(), themeSettings.mode(), ::Pair)
                .collect { (list, mode) -> StreakWidget.show(context, list, mode) }
        }
    }

    // Started, not resumed: permission answers arrive before the screen is resumed again.
    override val notifications: NotificationAccess = AndroidNotificationAccess(context, startedActivity)
    override val analytics: Analytics = FirebaseEventLog(context)
    override val player: SittingPlayer =
        SittingController(clock, sittings, SoundPoolBowls(context), ServiceSittingHost(context), appScope, analytics)

    override val account: AccountSteps =
        AndroidAccountSteps(context, googleAuth, sittings, cloudSettings, database, context.settingsStore, player)
}

open class AniccaApp : Application() {
    /** Open so tests of the main screen can use a fake container. */
    open val container: AppContainer by lazy { DefaultAppContainer(this, { resumed }, { started }) }

    /** The screen in front, for the Google sign-in sheet. Cleared when it goes away. */
    private var resumed: Activity? = null

    /** The screen that is visible, even while a system dialog is on top of it. */
    private var started: Activity? = null

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(
            object : ActivityLifecycleCallbacks {
                override fun onActivityResumed(activity: Activity) {
                    resumed = activity
                }

                override fun onActivityPaused(activity: Activity) {
                    if (resumed === activity) resumed = null
                }

                override fun onActivityCreated(
                    activity: Activity,
                    savedInstanceState: Bundle?,
                ) = Unit

                override fun onActivityStarted(activity: Activity) {
                    started = activity
                }

                override fun onActivityStopped(activity: Activity) {
                    if (started === activity) started = null
                }

                override fun onActivitySaveInstanceState(
                    activity: Activity,
                    outState: Bundle,
                ) = Unit

                override fun onActivityDestroyed(activity: Activity) = Unit
            },
        )
    }
}

/** Screens read the container from here instead of reaching for the Application. */
val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("No AppContainer provided") }
