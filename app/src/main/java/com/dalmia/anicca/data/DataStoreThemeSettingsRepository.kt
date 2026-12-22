package com.dalmia.anicca.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.dalmia.anicca.domain.ThemeMode
import com.dalmia.anicca.domain.ThemeSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Kept on the phone and copied to the cloud by [CloudSettingsSync]: the theme as "light", "dark" or "device",
 * the language as its code, such as "hi".
 */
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

    override fun language(): Flow<String?> = store.data.map { it[LANGUAGE] }

    override suspend fun saveLanguage(code: String) {
        store.edit { it[LANGUAGE] = code }
    }

    internal companion object {
        val MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
    }
}
