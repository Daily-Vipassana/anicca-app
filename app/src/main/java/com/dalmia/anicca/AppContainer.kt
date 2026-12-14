package com.dalmia.anicca

import android.app.Application
import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.datastore.preferences.preferencesDataStore
import com.dalmia.anicca.data.AppDatabase
import com.dalmia.anicca.data.DataStoreReminderSettingsRepository
import com.dalmia.anicca.data.RoomPausedSittingRepository
import com.dalmia.anicca.data.RoomSittingRepository
import com.dalmia.anicca.data.StandInAuthRepository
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
) : AppContainer {
    private val database = AppDatabase.create(context)
    override val clock: Clock = Clock.systemDefaultZone()
    override val sittings: SittingRepository = RoomSittingRepository(database.sittingDao(), clock)
    override val pausedSitting: PausedSittingRepository = RoomPausedSittingRepository(database.pausedSittingDao())
    override val auth: AuthRepository = StandInAuthRepository(context.settingsStore)
    override val reminderSettings: ReminderSettingsRepository =
        DataStoreReminderSettingsRepository(context.settingsStore)
}

class AniccaApp : Application() {
    val container: AppContainer by lazy { DefaultAppContainer(this) }
}

/** Screens read the container from here instead of reaching for the Application. */
val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("No AppContainer provided") }
