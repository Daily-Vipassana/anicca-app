package com.dalmia.anicca.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.dalmia.anicca.domain.AuthRepository
import com.dalmia.anicca.domain.Reminder
import com.dalmia.anicca.domain.ReminderSettings
import com.dalmia.anicca.domain.ReminderSettingsRepository
import com.dalmia.anicca.domain.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalTime

/**
 * Stand-in for Google sign-in until the Firebase project exists.
 * Signing in always succeeds as a fixed test person. Replaced by the Firebase version later.
 */
class StandInAuthRepository(
    private val store: DataStore<Preferences>,
) : AuthRepository {
    override val user: Flow<User?> = store.data.map { if (it[SIGNED_IN] == true) STAND_IN_USER else null }

    override suspend fun signIn(): Boolean {
        store.edit { it[SIGNED_IN] = true }
        return true
    }

    override suspend fun signOut() {
        store.edit { it[SIGNED_IN] = false }
    }

    companion object {
        val STAND_IN_USER = User(id = "stand-in", name = "Aman Dalmia", email = "aman@example.com")
        private val SIGNED_IN = booleanPreferencesKey("stand_in_signed_in")
    }
}

/** Morning and evening reminder switches and times, kept on the phone. */
class DataStoreReminderSettingsRepository(
    private val store: DataStore<Preferences>,
) : ReminderSettingsRepository {
    override fun settings(): Flow<ReminderSettings> =
        store.data.map { prefs ->
            val defaults = ReminderSettings()
            ReminderSettings(
                morning = prefs.reminder(MORNING, defaults.morning),
                evening = prefs.reminder(EVENING, defaults.evening),
            )
        }

    override suspend fun save(settings: ReminderSettings) {
        store.edit { prefs ->
            prefs.put(MORNING, settings.morning)
            prefs.put(EVENING, settings.evening)
        }
    }

    private class Keys(
        prefix: String,
    ) {
        val enabled = booleanPreferencesKey("${prefix}_enabled")
        val minuteOfDay = intPreferencesKey("${prefix}_minute_of_day")
    }

    private fun Preferences.reminder(
        keys: Keys,
        default: Reminder,
    ): Reminder {
        val minute = this[keys.minuteOfDay]
        return Reminder(
            enabled = this[keys.enabled] ?: default.enabled,
            time =
                if (minute ==
                    null
                ) {
                    default.time
                } else {
                    LocalTime.of(minute / MINUTES_PER_HOUR, minute % MINUTES_PER_HOUR)
                },
        )
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.put(
        keys: Keys,
        reminder: Reminder,
    ) {
        this[keys.enabled] = reminder.enabled
        this[keys.minuteOfDay] = reminder.time.hour * MINUTES_PER_HOUR + reminder.time.minute
    }

    private companion object {
        val MORNING = Keys("morning")
        val EVENING = Keys("evening")
        const val MINUTES_PER_HOUR = 60
    }
}
