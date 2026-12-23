package com.dalmia.anicca.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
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
}
