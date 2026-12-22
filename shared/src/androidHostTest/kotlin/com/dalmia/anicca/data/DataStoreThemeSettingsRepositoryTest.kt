package com.dalmia.anicca.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.dalmia.anicca.domain.ThemeMode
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
class DataStoreThemeSettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scope = TestScope(UnconfinedTestDispatcher())
    private val store =
        PreferenceDataStoreFactory.create(scope = scope.backgroundScope) {
            File(folder.root, "test.preferences_pb")
        }

    @Test
    fun `a new install follows the phone`() =
        scope.runTest {
            assertThat(DataStoreThemeSettingsRepository(store).mode().first()).isEqualTo(ThemeMode.DEVICE)
        }

    @Test
    fun `the picked theme stays picked`() =
        scope.runTest {
            DataStoreThemeSettingsRepository(store).save(ThemeMode.DARK)

            assertThat(DataStoreThemeSettingsRepository(store).mode().first()).isEqualTo(ThemeMode.DARK)
        }

    @Test
    fun `it is saved under the name the cloud rules allow`() =
        scope.runTest {
            DataStoreThemeSettingsRepository(store).save(ThemeMode.LIGHT)

            assertThat(store.data.first()[stringPreferencesKey("theme_mode")]).isEqualTo("light")
        }

    @Test
    fun `an unknown saved value follows the phone`() =
        scope.runTest {
            store.edit { it[stringPreferencesKey("theme_mode")] = "blue" }

            assertThat(DataStoreThemeSettingsRepository(store).mode().first()).isEqualTo(ThemeMode.DEVICE)
        }

    @Test
    fun `a new install has no language picked`() =
        scope.runTest {
            assertThat(DataStoreThemeSettingsRepository(store).language().first()).isNull()
        }

    @Test
    fun `the picked language is saved as its code under the name the cloud rules allow`() =
        scope.runTest {
            DataStoreThemeSettingsRepository(store).saveLanguage("hi")

            assertThat(DataStoreThemeSettingsRepository(store).language().first()).isEqualTo("hi")
            assertThat(store.data.first()[stringPreferencesKey("language")]).isEqualTo("hi")
        }
}
