package com.dalmia.anicca.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/** A sitting saved only on this phone, for people who keep their sittings off the cloud. Same fields as [SittingDoc]. */
@Entity(tableName = "sittings")
data class SittingEntity(
    @PrimaryKey val id: String,
    /** The account it belongs to. */
    val uid: String,
    val startedAtMs: Long,
    val timeSatSeconds: Long,
    /** "player" or "manual". */
    val source: String,
    /** Null for a sitting added by hand. */
    val startWithAnapana: Boolean?,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val anapanaSeconds: Long?,
    val vipassanaSeconds: Long?,
    val mettaSeconds: Long?,
)

@Dao
interface SittingDao {
    @Query("SELECT * FROM sittings WHERE uid = :uid")
    fun all(uid: String): Flow<List<SittingEntity>>

    @Query("SELECT * FROM sittings WHERE uid = :uid AND id = :id")
    fun one(
        uid: String,
        id: String,
    ): Flow<SittingEntity?>

    @Upsert
    suspend fun upsert(sittings: List<SittingEntity>)

    @Query("DELETE FROM sittings WHERE uid = :uid AND id = :id")
    suspend fun delete(
        uid: String,
        id: String,
    )

    @Query("DELETE FROM sittings WHERE uid = :uid")
    suspend fun deleteAll(uid: String)
}

/** At most one row, with id 0. */
@Entity(tableName = "paused_sitting")
data class PausedSittingEntity(
    @PrimaryKey val id: Int = 0,
    val startedAtMs: Long,
    val startWithAnapana: Boolean,
    val timeSatSeconds: Long,
    /** Index of the section it was in, and how far into it. */
    val sectionIndex: Int,
    val sectionElapsedSeconds: Long,
    /** Section names, comma separated. */
    val skippedSections: String,
)

@Dao
interface PausedSittingDao {
    @Query("SELECT * FROM paused_sitting WHERE id = 0")
    fun paused(): Flow<PausedSittingEntity?>

    @Upsert
    suspend fun upsert(paused: PausedSittingEntity)

    @Query("DELETE FROM paused_sitting")
    suspend fun clear()
}

/**
 * Version 1 had a `sittings` table left unused since sittings moved to the cloud.
 * Version 2 replaces it with the sittings kept only on this phone.
 */
internal val MIGRATION_1_2 =
    object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("DROP TABLE IF EXISTS `sittings`")
            // The same SQL Room wrote for this table in app/schemas/.../2.json.
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `sittings` (`id` TEXT NOT NULL, `uid` TEXT NOT NULL, " +
                    "`startedAtMs` INTEGER NOT NULL, `timeSatSeconds` INTEGER NOT NULL, `source` TEXT NOT NULL, " +
                    "`startWithAnapana` INTEGER, `createdAtMs` INTEGER NOT NULL, `updatedAtMs` INTEGER NOT NULL, " +
                    "`anapanaSeconds` INTEGER, `vipassanaSeconds` INTEGER, `mettaSeconds` INTEGER, PRIMARY KEY(`id`))",
            )
        }
    }

@Database(
    entities = [SittingEntity::class, PausedSittingEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sittingDao(): SittingDao

    abstract fun pausedSittingDao(): PausedSittingDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "anicca.db").addMigrations(MIGRATION_1_2).build()
    }
}
