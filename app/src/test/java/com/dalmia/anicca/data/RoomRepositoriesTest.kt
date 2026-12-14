package com.dalmia.anicca.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.domain.PausedSitting
import com.dalmia.anicca.domain.RecordingChoice
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class RoomRepositoriesTest {
    private lateinit var db: AppDatabase
    private var now = Instant.parse("2026-12-14T06:00:00Z")
    private val clock =
        object : Clock() {
            override fun getZone() = ZoneOffset.UTC

            override fun withZone(zone: java.time.ZoneId?) = this

            override fun instant() = now
        }
    private lateinit var sittings: RoomSittingRepository
    private lateinit var paused: RoomPausedSittingRepository

    @Before
    fun setUp() {
        db =
            Room
                .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        sittings = RoomSittingRepository(db.sittingDao(), clock)
        paused = RoomPausedSittingRepository(db.pausedSittingDao())
    }

    @After
    fun tearDown() = db.close()

    private fun sitting(
        id: String,
        startedAt: String,
        recording: RecordingChoice? = RecordingChoice(startWithAnapana = true, briefInstructions = false),
    ) = Sitting(
        id = id,
        startedAt = Instant.parse(startedAt),
        timeSatSeconds = 3_600,
        source = if (recording == null) SittingSource.MANUAL else SittingSource.PLAYER,
        recording = recording,
    )

    @Test
    fun `sittings come back newest first`() =
        runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            sittings.save(sitting("b", "2026-12-14T06:00:00Z"))

            val ids = sittings.sittings().first().map { it.id }

            assertThat(ids).containsExactly("b", "a").inOrder()
        }

    @Test
    fun `a saved sitting comes back unchanged`() =
        runTest {
            val original = sitting("a", "2026-12-13T06:02:00Z")

            sittings.save(original)

            assertThat(sittings.sitting("a").first()).isEqualTo(original)
        }

    @Test
    fun `a sitting added by hand keeps no recording`() =
        runTest {
            val manual = sitting("m", "2026-12-13T06:02:00Z", recording = null)

            sittings.save(manual)

            assertThat(sittings.sitting("m").first()).isEqualTo(manual)
        }

    @Test
    fun `a deleted sitting disappears from the list and the detail`() =
        runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))

            sittings.delete("a")

            assertThat(sittings.sittings().first()).isEmpty()
            assertThat(sittings.sitting("a").first()).isNull()
        }

    @Test
    fun `a deleted sitting stays as a marked row so the cloud copy can learn about it`() =
        runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            now = now.plusSeconds(60)

            sittings.delete("a")

            val row = db.sittingDao().find("a")
            assertThat(row?.deleted).isTrue()
            assertThat(row?.updatedAtMs).isEqualTo(now.toEpochMilli())
        }

    @Test
    fun `editing a sitting keeps when it was first created`() =
        runTest {
            val created = now.toEpochMilli()
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            now = now.plusSeconds(600)

            sittings.save(sitting("a", "2026-12-13T07:00:00Z"))

            val row = db.sittingDao().find("a")
            assertThat(row?.createdAtMs).isEqualTo(created)
            assertThat(row?.updatedAtMs).isEqualTo(now.toEpochMilli())
        }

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
                    recording = RecordingChoice(startWithAnapana = true, briefInstructions = false),
                    positionMs = 1_234_000,
                    timeSatSeconds = 360,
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
                    recording = RecordingChoice(startWithAnapana = false, briefInstructions = true),
                    positionMs = 1_000,
                    timeSatSeconds = 1,
                )
            paused.save(first)

            paused.save(first.copy(positionMs = 2_000))

            assertThat(
                db
                    .pausedSittingDao()
                    .paused()
                    .first()
                    ?.positionMs,
            ).isEqualTo(2_000)
        }

    @Test
    fun `clearing removes the paused sitting`() =
        runTest {
            paused.save(
                PausedSitting(
                    startedAt = Instant.parse("2026-12-14T06:00:00Z"),
                    recording = RecordingChoice(startWithAnapana = false, briefInstructions = false),
                    positionMs = 0,
                    timeSatSeconds = 0,
                ),
            )

            paused.clear()

            assertThat(paused.paused().first()).isNull()
        }
}
