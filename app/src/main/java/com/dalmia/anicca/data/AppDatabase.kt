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
import kotlinx.coroutines.flow.Flow

/**
 * No longer used: sittings now live in the cloud. Kept so the database doesn't need a
 * migration; drop it with the next database change.
 */
@Entity(tableName = "sittings")
data class SittingEntity(
    @PrimaryKey val id: String,
    val startedAtMs: Long,
    val timeSatSeconds: Long,
    /** "player" or "manual". */
    val source: String,
    /** Null for a sitting added by hand. */
    val startWithAnapana: Boolean?,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val deleted: Boolean = false,
)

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

@Database(
    entities = [SittingEntity::class, PausedSittingEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pausedSittingDao(): PausedSittingDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "anicca.db").build()
    }
}
