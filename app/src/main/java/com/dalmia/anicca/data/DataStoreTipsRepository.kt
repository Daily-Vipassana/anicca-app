package com.dalmia.anicca.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.dalmia.anicca.domain.TipsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Kept on the phone and copied to the cloud by [CloudSettingsSync]. */
class DataStoreTipsRepository(
    private val store: DataStore<Preferences>,
) : TipsRepository {
    override fun seen(): Flow<Boolean> = store.data.map { it[SEEN] ?: false }

    override suspend fun markSeen() {
        store.edit { it[SEEN] = true }
    }

    internal companion object {
        val SEEN = booleanPreferencesKey("nav_tips_seen")
    }
}
