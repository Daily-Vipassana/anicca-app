package com.dalmia.anicca.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.dalmia.anicca.domain.PausedSitting
import com.dalmia.anicca.domain.PausedSittingRepository
import com.dalmia.anicca.domain.Section
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

/** The one paused sitting, kept on this phone only: it is not copied to the cloud. */
class DataStorePausedSittingRepository(
    private val store: DataStore<Preferences>,
) : PausedSittingRepository {
    override fun paused(): Flow<PausedSitting?> =
        store.data.map { prefs ->
            val startedAt = prefs[STARTED_AT_MS] ?: return@map null
            PausedSitting(
                startedAt = Instant.fromEpochMilliseconds(startedAt),
                startWithAnapana = prefs[START_WITH_ANAPANA] ?: true,
                timeSatSeconds = prefs[TIME_SAT_SECONDS] ?: 0,
                sectionIndex = prefs[SECTION_INDEX] ?: 0,
                sectionElapsedSeconds = prefs[SECTION_ELAPSED_SECONDS] ?: 0,
                skippedSections =
                    prefs[SKIPPED]
                        .orEmpty()
                        .mapNotNull { name ->
                            Section.entries.find { it.name == name }
                        }.toSet(),
            )
        }

    override suspend fun save(paused: PausedSitting) {
        store.edit {
            it[STARTED_AT_MS] = paused.startedAt.toEpochMilliseconds()
            it[START_WITH_ANAPANA] = paused.startWithAnapana
            it[TIME_SAT_SECONDS] = paused.timeSatSeconds
            it[SECTION_INDEX] = paused.sectionIndex
            it[SECTION_ELAPSED_SECONDS] = paused.sectionElapsedSeconds
            it[SKIPPED] = paused.skippedSections.map { section -> section.name }.toSet()
        }
    }

    override suspend fun clear() {
        store.edit { prefs -> KEYS.forEach { prefs.remove(it) } }
    }

    private companion object {
        val STARTED_AT_MS = longPreferencesKey("paused_started_at_ms")
        val START_WITH_ANAPANA = booleanPreferencesKey("paused_start_with_anapana")
        val TIME_SAT_SECONDS = longPreferencesKey("paused_time_sat_seconds")
        val SECTION_INDEX = intPreferencesKey("paused_section_index")
        val SECTION_ELAPSED_SECONDS = longPreferencesKey("paused_section_elapsed_seconds")
        val SKIPPED = stringSetPreferencesKey("paused_skipped_sections")
        val KEYS =
            listOf(STARTED_AT_MS, START_WITH_ANAPANA, TIME_SAT_SECONDS, SECTION_INDEX, SECTION_ELAPSED_SECONDS, SKIPPED)
    }
}
