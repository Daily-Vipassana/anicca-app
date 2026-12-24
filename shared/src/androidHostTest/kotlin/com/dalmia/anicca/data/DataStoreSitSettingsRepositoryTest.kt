package com.dalmia.anicca.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.dalmia.anicca.domain.PartMinutes
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class DataStoreSitSettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scope = TestScope(UnconfinedTestDispatcher())
    private val store =
        PreferenceDataStoreFactory.create(scope = scope.backgroundScope) {
            File(folder.root, "test.preferences_pb")
        }

    @Test
    fun `Anapana is on the first time`() =
        scope.runTest {
            assertThat(DataStoreSitSettingsRepository(store).startWithAnapana().first()).isTrue()
        }

    @Test
    fun `Anapana stays off once turned off`() =
        scope.runTest {
            DataStoreSitSettingsRepository(store).saveStartWithAnapana(false)

            assertThat(DataStoreSitSettingsRepository(store).startWithAnapana().first()).isFalse()
        }

    @Test
    fun `the minutes are 10, 45 and 10 the first time`() =
        scope.runTest {
            assertThat(DataStoreSitSettingsRepository(store).partMinutes().first()).isEqualTo(PartMinutes(10, 45, 10))
        }

    @Test
    fun `chosen minutes are kept`() =
        scope.runTest {
            DataStoreSitSettingsRepository(store).savePartMinutes(PartMinutes(5, 120, 180))

            assertThat(DataStoreSitSettingsRepository(store).partMinutes().first()).isEqualTo(PartMinutes(5, 120, 180))
        }

    @Test
    fun `minutes from the cloud outside 5 to 180 are kept in range`() =
        scope.runTest {
            store.edit {
                it[intPreferencesKey("sit_anapana_minutes")] = 0
                it[intPreferencesKey("sit_vipassana_minutes")] = 500
            }

            assertThat(DataStoreSitSettingsRepository(store).partMinutes().first()).isEqualTo(PartMinutes(5, 180, 10))
        }
}
