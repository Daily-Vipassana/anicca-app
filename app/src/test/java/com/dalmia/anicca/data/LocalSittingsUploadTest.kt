package com.dalmia.anicca.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.testing.FakeSittingDocs
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalSittingsUploadTest {
    private lateinit var db: AppDatabase
    private val docs = FakeSittingDocs()
    private lateinit var upload: LocalSittingsUpload

    @Before
    fun setUp() {
        db =
            Room
                .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        upload = LocalSittingsUpload(db.sittingDao(), docs)
    }

    @After
    fun tearDown() = db.close()

    private fun row(
        id: String,
        deleted: Boolean = false,
        startWithAnapana: Boolean? = true,
    ) = SittingEntity(
        id = id,
        startedAtMs = 1_000,
        timeSatSeconds = 3_600,
        source = if (startWithAnapana == null) "manual" else "player",
        startWithAnapana = startWithAnapana,
        createdAtMs = 10,
        updatedAtMs = 20,
        deleted = deleted,
    )

    @Test
    fun `sittings on the phone are copied to the account unchanged`() =
        runTest {
            db.sittingDao().upsert(row("a"))
            db.sittingDao().upsert(row("m", startWithAnapana = null))

            val copied = upload.run("u1")

            assertThat(copied).isEqualTo(2)
            val cloud = docs.byUser.value.getValue("u1")
            assertThat(cloud.keys).containsExactly("a", "m")
            assertThat(cloud.getValue("a")).isEqualTo(row("a").toDoc())
            assertThat(cloud.getValue("m").startWithAnapana).isNull()
            assertThat(cloud.getValue("m").source).isEqualTo("manual")
        }

    @Test
    fun `sittings deleted on the phone are not copied`() =
        runTest {
            db.sittingDao().upsert(row("a"))
            db.sittingDao().upsert(row("gone", deleted = true))

            upload.run("u1")

            assertThat(
                docs.byUser.value
                    .getValue("u1")
                    .keys,
            ).containsExactly("a")
        }

    @Test
    fun `after copying, the phone's table is empty so nothing is copied twice`() =
        runTest {
            db.sittingDao().upsert(row("a"))
            upload.run("u1")

            val second = upload.run("u2")

            assertThat(second).isEqualTo(0)
            assertThat(db.sittingDao().saved()).isEmpty()
            assertThat(docs.byUser.value["u2"]).isNull()
        }

    @Test
    fun `with nothing on the phone, nothing is copied`() =
        runTest {
            assertThat(upload.run("u1")).isEqualTo(0)
            assertThat(docs.byUser.value).isEmpty()
        }
}
