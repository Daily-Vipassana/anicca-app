package com.dalmia.anicca

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.datastore.preferences.preferencesDataStore
import com.dalmia.anicca.data.AppDatabase
import com.dalmia.anicca.data.DataStoreReminderSettingsRepository
import com.dalmia.anicca.data.GoogleAuthRepository
import com.dalmia.anicca.data.RoomPausedSittingRepository
import com.dalmia.anicca.data.RoomSittingRepository
import com.dalmia.anicca.domain.AuthRepository
import com.dalmia.anicca.domain.PausedSittingRepository
import com.dalmia.anicca.domain.ReminderSettingsRepository
import com.dalmia.anicca.domain.SittingRepository
import java.time.Clock

/** Everything screens need, built once. Tests build their own with fakes. */
interface AppContainer {
    val clock: Clock
    val sittings: SittingRepository
    val pausedSitting: PausedSittingRepository
    val auth: AuthRepository
    val reminderSettings: ReminderSettingsRepository
}

private val Context.settingsStore by preferencesDataStore(name = "settings")

class DefaultAppContainer(
    context: Context,
    currentActivity: () -> Activity?,
) : AppContainer {
    private val database = AppDatabase.create(context)
    override val clock: Clock = Clock.systemDefaultZone()
    override val sittings: SittingRepository = RoomSittingRepository(database.sittingDao(), clock)
    override val pausedSitting: PausedSittingRepository = RoomPausedSittingRepository(database.pausedSittingDao())
    override val auth: AuthRepository = GoogleAuthRepository(context, currentActivity)
    override val reminderSettings: ReminderSettingsRepository =
        DataStoreReminderSettingsRepository(context.settingsStore)
}

class AniccaApp : Application() {
    val container: AppContainer by lazy { DefaultAppContainer(this) { resumed } }

    /** The screen in front, for the Google sign-in sheet. Cleared when it goes away. */
    private var resumed: Activity? = null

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

                override fun onActivityStarted(activity: Activity) = Unit

                override fun onActivityStopped(activity: Activity) = Unit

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
