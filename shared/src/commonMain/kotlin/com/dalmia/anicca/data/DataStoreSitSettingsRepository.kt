package com.dalmia.anicca.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.dalmia.anicca.domain.PartMinutes
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.SitSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Kept on the phone and copied to the cloud by [CloudSettingsSync]. */
class DataStoreSitSettingsRepository(
    private val store: DataStore<Preferences>,
) : SitSettingsRepository {
    override fun startWithAnapana(): Flow<Boolean> = store.data.map { it[ANAPANA] ?: true }

    override suspend fun saveStartWithAnapana(on: Boolean) {
        store.edit { it[ANAPANA] = on }
    }

    /** A value from the cloud outside the allowed minutes is kept in range. */
    override fun partMinutes(): Flow<PartMinutes> =
        store.data.map { prefs ->
            val default = PartMinutes()
            Section.entries.fold(default) { minutes, section ->
                minutes.with(section, prefs[MINUTES.getValue(section)] ?: default[section])
            }
        }

    override suspend fun savePartMinutes(minutes: PartMinutes) {
        store.edit { prefs -> MINUTES.forEach { (section, key) -> prefs[key] = minutes[section] } }
    }

    private companion object {
        val ANAPANA = booleanPreferencesKey("sit_start_with_anapana")
        val MINUTES =
            mapOf(
                Section.ANAPANA to intPreferencesKey("sit_anapana_minutes"),
                Section.VIPASSANA to intPreferencesKey("sit_vipassana_minutes"),
                Section.METTA to intPreferencesKey("sit_metta_minutes"),
            )
    }
}
