package com.dalmia.anicca.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import com.dalmia.anicca.domain.Reminder
import com.dalmia.anicca.domain.ReminderSettings
import com.dalmia.anicca.domain.ThemeMode
import com.dalmia.anicca.testing.FakeAuthRepository
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class CloudSettingsSyncTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scope = TestScope(UnconfinedTestDispatcher())
    private val store =
        PreferenceDataStoreFactory.create(scope = scope.backgroundScope) {
            File(folder.root, "test.preferences_pb")
        }
    private val auth = FakeAuthRepository()
    private val docs = FakeSettingsDocs()
    private val sync = CloudSettingsSync(auth, docs, store)
    private val tips = DataStoreTipsRepository(store)
    private val sit = DataStoreSitSettingsRepository(store)
    private val reminders = DataStoreReminderSettingsRepository(store)

    private fun TestScope.signIn() {
        backgroundScope.launch { sync.run() }
        auth.current.value = FakeAuthRepository.USER
    }

    @Test
    fun `a new phone takes the account's settings from the cloud`() =
        scope.runTest {
            signIn()

            docs.send(
                mapOf("nav_tips_seen" to true, "sit_start_with_anapana" to false, "morning_minute_of_day" to 390L),
            )
            sync.awaitLoaded()

            assertThat(tips.seen().first()).isTrue()
            assertThat(sit.startWithAnapana().first()).isFalse()
            assertThat(
                reminders
                    .settings()
                    .first()
                    .morning.time,
            ).isEqualTo(LocalTime.of(6, 30))
        }

    @Test
    fun `the cloud wins over what the phone had`() =
        scope.runTest {
            sit.saveStartWithAnapana(true)
            signIn()

            docs.send(mapOf("sit_start_with_anapana" to false))

            assertThat(sit.startWithAnapana().first()).isFalse()
            assertThat(docs.puts).isEmpty()
        }

    @Test
    fun `a change on the phone is sent to the cloud, by the same name`() =
        scope.runTest {
            signIn()
            docs.send(emptyMap())

            tips.markSeen()
            sit.saveStartWithAnapana(false)
            reminders.save(ReminderSettings(morning = Reminder(enabled = true, time = LocalTime.of(5, 45))))
            DataStoreThemeSettingsRepository(store).save(ThemeMode.DARK)
            store.edit { it[CloudOrPhoneSittingRepository.PHONE_ONLY] = true }
            DataStoreThemeSettingsRepository(store).saveLanguage("hi")

            assertThat(docs.puts.reduce { all, next -> all + next })
                .containsAtLeast(
                    "nav_tips_seen",
                    true,
                    "sit_start_with_anapana",
                    false,
                    "morning_enabled",
                    true,
                    "morning_minute_of_day",
                    345,
                    "theme_mode",
                    "dark",
                    "sittings_phone_only",
                    true,
                    "language",
                    "hi",
                )
        }

    @Test
    fun `a setting the cloud already has is not sent again`() =
        scope.runTest {
            signIn()
            docs.send(mapOf("nav_tips_seen" to true))

            tips.markSeen()

            assertThat(docs.puts).isEmpty()
        }

    @Test
    fun `with no document on the server, the phone's settings are sent up once`() =
        scope.runTest {
            tips.markSeen()
            signIn()

            docs.send(null, fromServer = true)
            sync.awaitLoaded()

            assertThat(docs.puts).containsExactly(mapOf("nav_tips_seen" to true))
        }

    @Test
    fun `no document in the phone's own copy is not trusted, so nothing is sent`() =
        scope.runTest {
            tips.markSeen()
            signIn()

            docs.send(null, fromServer = false)
            sit.saveStartWithAnapana(false)

            assertThat(docs.puts).isEmpty()
        }

    @Test
    fun `signing in gives up waiting for the settings after 3 seconds`() =
        scope.runTest {
            signIn()

            val waiting = launch { sync.awaitLoaded() }
            advanceTimeBy(2_999)
            assertThat(waiting.isActive).isTrue()
            advanceTimeBy(2)
            assertThat(waiting.isActive).isFalse()
        }

    @Test
    fun `logging out clears the account's settings from the phone`() =
        scope.runTest {
            signIn()
            docs.send(mapOf("nav_tips_seen" to true, "sit_start_with_anapana" to false))

            auth.current.value = null

            assertThat(tips.seen().first()).isFalse()
            assertThat(sit.startWithAnapana().first()).isTrue()
        }

    @Test
    fun `starting the app signed out leaves the phone's settings alone`() =
        scope.runTest {
            tips.markSeen()
            backgroundScope.launch { sync.run() }

            assertThat(tips.seen().first()).isTrue()
        }

    @Test
    fun `deleting the account deletes its settings in the cloud`() =
        scope.runTest {
            signIn()

            sync.deleteCloud()

            assertThat(docs.removed).containsExactly(FakeAuthRepository.USER.id)
        }

    @Test
    fun `a cloud field with the wrong type is left out`() {
        assertThat(cloudFields(mapOf("nav_tips_seen" to "yes", "morning_minute_of_day" to 360L, "other" to 1)))
            .containsExactly("morning_minute_of_day", 360)
    }
}

/** The cloud document in memory: a test sends each answer the cloud gives. */
private class FakeSettingsDocs : SettingsDocs {
    private val answers = MutableSharedFlow<SettingsSnapshot>()
    val puts = mutableListOf<Map<String, Any>>()
    val removed = mutableListOf<String>()

    suspend fun send(
        fields: Map<String, Any?>?,
        fromServer: Boolean = true,
    ) = answers.emit(SettingsSnapshot(fields, fromServer))

    override fun watch(uid: String): Flow<SettingsSnapshot> = answers

    override fun put(
        uid: String,
        fields: Map<String, Any>,
    ) {
        puts += fields
    }

    override suspend fun remove(uid: String) {
        removed += uid
    }
}
