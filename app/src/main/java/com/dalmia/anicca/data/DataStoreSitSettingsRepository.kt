package com.dalmia.anicca.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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

    internal companion object {
        val ANAPANA = booleanPreferencesKey("sit_start_with_anapana")
    }
}
