package com.dalmia.anicca.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.dalmia.anicca.domain.ThemeMode
import com.dalmia.anicca.domain.ThemeSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Kept on the phone and copied to the cloud by [CloudSettingsSync], as "light", "dark" or "device". */
class DataStoreThemeSettingsRepository(
    private val store: DataStore<Preferences>,
) : ThemeSettingsRepository {
    override fun mode(): Flow<ThemeMode> =
        store.data.map { prefs ->
            ThemeMode.entries.firstOrNull { it.name.lowercase() == prefs[MODE] }
                ?: ThemeMode.DEVICE
        }

    override suspend fun save(mode: ThemeMode) {
        store.edit { it[MODE] = mode.name.lowercase() }
    }

    private companion object {
        val MODE = stringPreferencesKey("theme_mode")
    }
}
