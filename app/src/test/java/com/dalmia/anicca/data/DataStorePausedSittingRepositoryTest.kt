package com.dalmia.anicca.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.dalmia.anicca.domain.PausedSitting
import com.dalmia.anicca.domain.Section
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
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class DataStorePausedSittingRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scope = TestScope(UnconfinedTestDispatcher())
    private val store =
        PreferenceDataStoreFactory.create(scope = scope.backgroundScope) {
            File(folder.root, "test.preferences_pb")
        }
    private val repo = DataStorePausedSittingRepository(store)

    private val paused =
        PausedSitting(
            startedAt = Instant.parse("2026-12-14T06:00:00Z"),
            startWithAnapana = true,
            timeSatSeconds = 360,
            sectionIndex = 1,
            sectionElapsedSeconds = 120,
            skippedSections = setOf(Section.METTA, Section.ANAPANA),
        )

    @Test
    fun `there is no paused sitting at first`() =
        scope.runTest {
            assertThat(repo.paused().first()).isNull()
        }

    @Test
    fun `a paused sitting comes back with its skipped sections`() =
        scope.runTest {
            repo.save(paused)

            assertThat(DataStorePausedSittingRepository(store).paused().first()).isEqualTo(paused)
        }

    @Test
    fun `saving a new paused sitting replaces the old one`() =
        scope.runTest {
            repo.save(paused)
            val newer =
                paused.copy(
                    startWithAnapana = false,
                    timeSatSeconds = 60,
                    sectionIndex = 0,
                    skippedSections = emptySet(),
                )

            repo.save(newer)

            assertThat(repo.paused().first()).isEqualTo(newer)
        }

    @Test
    fun `clearing removes the paused sitting and keeps the other settings`() =
        scope.runTest {
            val tipsSeen = booleanPreferencesKey("nav_tips_seen")
            store.edit { it[tipsSeen] = true }
            repo.save(paused)

            repo.clear()

            assertThat(repo.paused().first()).isNull()
            assertThat(store.data.first().asMap()).containsExactly(tipsSeen, true)
        }
}
