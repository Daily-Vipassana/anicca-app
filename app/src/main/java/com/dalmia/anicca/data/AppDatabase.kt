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
 * One row per sitting. Deleted sittings stay as rows with [deleted] = true so the cloud copy
 * can learn about the delete later (last write wins, per sitting id).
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
interface SittingDao {
    @Query("SELECT * FROM sittings WHERE deleted = 0 ORDER BY startedAtMs DESC")
    fun sittings(): Flow<List<SittingEntity>>

    @Query("SELECT * FROM sittings WHERE id = :id AND deleted = 0")
    fun sitting(id: String): Flow<SittingEntity?>

    @Query("SELECT * FROM sittings WHERE id = :id")
    suspend fun find(id: String): SittingEntity?

    @Upsert
    suspend fun upsert(sitting: SittingEntity)

    @Query("UPDATE sittings SET deleted = 1, updatedAtMs = :updatedAtMs WHERE id = :id")
    suspend fun markDeleted(
        id: String,
        updatedAtMs: Long,
    )
}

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
    abstract fun sittingDao(): SittingDao

    abstract fun pausedSittingDao(): PausedSittingDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "anicca.db").build()
    }
}
