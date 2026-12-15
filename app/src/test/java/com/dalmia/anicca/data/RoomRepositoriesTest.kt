package com.dalmia.anicca.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.domain.PausedSitting
import com.dalmia.anicca.domain.Section
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class RoomRepositoriesTest {
    private lateinit var db: AppDatabase
    private lateinit var paused: RoomPausedSittingRepository

    @Before
    fun setUp() {
        db =
            Room
                .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        paused = RoomPausedSittingRepository(db.pausedSittingDao())
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `there is no paused sitting at first`() =
        runTest {
            assertThat(paused.paused().first()).isNull()
        }

    @Test
    fun `a paused sitting comes back with its skipped sections`() =
        runTest {
            val pausedSitting =
                PausedSitting(
                    startedAt = Instant.parse("2026-12-14T06:00:00Z"),
                    startWithAnapana = true,
                    timeSatSeconds = 360,
                    sectionIndex = 1,
                    sectionElapsedSeconds = 120,
                    skippedSections = setOf(Section.METTA, Section.ANAPANA),
                )

            paused.save(pausedSitting)

            assertThat(paused.paused().first()).isEqualTo(pausedSitting)
        }

    @Test
    fun `saving a new paused sitting replaces the old one`() =
        runTest {
            val first =
                PausedSitting(
                    startedAt = Instant.parse("2026-12-14T06:00:00Z"),
                    startWithAnapana = false,
                    timeSatSeconds = 1,
                    sectionIndex = 0,
                    sectionElapsedSeconds = 1,
                )
            paused.save(first)

            paused.save(first.copy(sectionElapsedSeconds = 2))

            assertThat(
                db
                    .pausedSittingDao()
                    .paused()
                    .first()
                    ?.sectionElapsedSeconds,
            ).isEqualTo(2)
        }

    @Test
    fun `clearing removes the paused sitting`() =
        runTest {
            paused.save(
                PausedSitting(
                    startedAt = Instant.parse("2026-12-14T06:00:00Z"),
                    startWithAnapana = false,
                    timeSatSeconds = 0,
                    sectionIndex = 0,
                    sectionElapsedSeconds = 0,
                ),
            )

            paused.clear()

            assertThat(paused.paused().first()).isNull()
        }
}
