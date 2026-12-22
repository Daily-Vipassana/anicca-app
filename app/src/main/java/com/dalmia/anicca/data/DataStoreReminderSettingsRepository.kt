package com.dalmia.anicca.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.dalmia.anicca.domain.Reminder
import com.dalmia.anicca.domain.ReminderSettings
import com.dalmia.anicca.domain.ReminderSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalTime

/** Morning and evening reminder switches and times. Kept on the phone and copied to the cloud by [CloudSettingsSync]. */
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

    internal class Keys(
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
                    LocalTime(minute / MINUTES_PER_HOUR, minute % MINUTES_PER_HOUR)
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

    internal companion object {
        val MORNING = Keys("morning")
        val EVENING = Keys("evening")
        const val MINUTES_PER_HOUR = 60
    }
}
