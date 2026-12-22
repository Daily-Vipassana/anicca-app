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

    private fun doc(id: String) =
        SittingDoc(
            id = id,
            startedAtMs = 1_000,
            timeSatSeconds = 3_600,
            source = SOURCE_PLAYER,
            startWithAnapana = true,
            createdAtMs = 2_000,
            updatedAtMs = 3_000,
            anapanaSeconds = 600,
            vipassanaSeconds = 2_700,
            mettaSeconds = 300,
        )

    @Test
    fun `a sitting saved on the phone comes back unchanged`() =
        runTest {
            val phone = RoomSittingDocs(db.sittingDao())
            val manual = doc("m").copy(source = SOURCE_MANUAL, startWithAnapana = null, anapanaSeconds = null)

            phone.put("u1", doc("a"))
            phone.putAll("u1", listOf(manual))

            assertThat(phone.one("u1", "a").first()).isEqualTo(doc("a"))
            assertThat(phone.fetchAll("u1")).containsExactly(doc("a"), manual)
        }

    @Test
    fun `the phone shows and deletes only the signed-in account's sittings`() =
        runTest {
            val phone = RoomSittingDocs(db.sittingDao())
            phone.putAll("u1", listOf(doc("a"), doc("b")))
            phone.put("u2", doc("c"))

            phone.remove("u1", "c")
            phone.remove("u1", "a")

            assertThat(phone.all("u1").first()).containsExactly(doc("b"))
            assertThat(phone.one("u1", "c").first()).isNull()
            assertThat(phone.all("u2").first()).containsExactly(doc("c"))

            phone.removeAll("u1")

            assertThat(phone.all("u1").first()).isEmpty()
            assertThat(phone.all("u2").first()).containsExactly(doc("c"))
        }
}
