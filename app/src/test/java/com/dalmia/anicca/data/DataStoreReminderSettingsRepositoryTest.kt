package com.dalmia.anicca.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.dalmia.anicca.domain.Reminder
import com.dalmia.anicca.domain.ReminderSettings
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
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class DataStoreReminderSettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scope = TestScope(UnconfinedTestDispatcher())
    private val store =
        PreferenceDataStoreFactory.create(scope = scope.backgroundScope) {
            File(folder.root, "test.preferences_pb")
        }

    @Test
    fun `reminders start on at 6 AM and 7 PM`() =
        scope.runTest {
            val reminders = DataStoreReminderSettingsRepository(store)

            val settings = reminders.settings().first()

            assertThat(settings.morning).isEqualTo(Reminder(enabled = true, time = LocalTime.of(6, 0)))
            assertThat(settings.evening).isEqualTo(Reminder(enabled = true, time = LocalTime.of(19, 0)))
        }

    @Test
    fun `saved reminder settings come back unchanged`() =
        scope.runTest {
            val reminders = DataStoreReminderSettingsRepository(store)
            val changed =
                ReminderSettings(
                    morning = Reminder(enabled = false, time = LocalTime.of(5, 30)),
                    evening = Reminder(enabled = true, time = LocalTime.of(21, 15)),
                )

            reminders.save(changed)

            assertThat(reminders.settings().first()).isEqualTo(changed)
        }
}
