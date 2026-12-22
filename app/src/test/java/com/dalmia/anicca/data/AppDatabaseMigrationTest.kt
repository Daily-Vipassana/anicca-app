package com.dalmia.anicca.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDatabaseMigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    /** A phone's database as version 1 left it, built from app/schemas/.../1.json. */
    private fun writeVersion1() {
        val file = context.getDatabasePath("anicca.db").apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `sittings` (`id` TEXT NOT NULL, `startedAtMs` INTEGER NOT NULL, " +
                    "`timeSatSeconds` INTEGER NOT NULL, `source` TEXT NOT NULL, `startWithAnapana` INTEGER, " +
                    "`createdAtMs` INTEGER NOT NULL, `updatedAtMs` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`))",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `paused_sitting` (`id` INTEGER NOT NULL, `startedAtMs` INTEGER NOT NULL, " +
                    "`startWithAnapana` INTEGER NOT NULL, `timeSatSeconds` INTEGER NOT NULL, " +
                    "`sectionIndex` INTEGER NOT NULL, `sectionElapsedSeconds` INTEGER NOT NULL, " +
                    "`skippedSections` TEXT NOT NULL, PRIMARY KEY(`id`))",
            )
            db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            db.execSQL(
                "INSERT OR REPLACE INTO room_master_table (id,identity_hash) " +
                    "VALUES(42, '8e241b8f738a89954cb93792176b4408')",
            )
            db.execSQL("INSERT INTO paused_sitting VALUES (0, 1000, 1, 360, 1, 120, 'METTA')")
            db.version = 1
        }
    }

    @Test
    fun `updating the app keeps the paused sitting and makes room for sittings on the phone`() =
        runTest {
            writeVersion1()

            // Opening checks every table against version 2, so a wrong migration fails here.
            val db = AppDatabase.create(context)

            try {
                assertThat(
                    db
                        .pausedSittingDao()
                        .paused()
                        .first()
                        ?.timeSatSeconds,
                ).isEqualTo(360)
            } finally {
                db.close()
            }
        }
}
