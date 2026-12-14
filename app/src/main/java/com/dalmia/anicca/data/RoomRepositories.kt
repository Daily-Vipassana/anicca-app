package com.dalmia.anicca.data

import com.dalmia.anicca.domain.PausedSitting
import com.dalmia.anicca.domain.PausedSittingRepository
import com.dalmia.anicca.domain.RecordingChoice
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingRepository
import com.dalmia.anicca.domain.SittingSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant

class RoomSittingRepository(
    private val dao: SittingDao,
    private val clock: Clock,
) : SittingRepository {
    override fun sittings(): Flow<List<Sitting>> = dao.sittings().map { rows -> rows.map { it.toDomain() } }

    override fun sitting(id: String): Flow<Sitting?> = dao.sitting(id).map { it?.toDomain() }

    override suspend fun save(sitting: Sitting) {
        val now = clock.millis()
        val createdAt = dao.find(sitting.id)?.createdAtMs ?: now
        dao.upsert(sitting.toEntity(createdAtMs = createdAt, updatedAtMs = now))
    }

    override suspend fun delete(id: String) {
        dao.markDeleted(id, clock.millis())
    }
}

class RoomPausedSittingRepository(
    private val dao: PausedSittingDao,
) : PausedSittingRepository {
    override fun paused(): Flow<PausedSitting?> = dao.paused().map { it?.toDomain() }

    override suspend fun save(paused: PausedSitting) {
        dao.upsert(paused.toEntity())
    }

    override suspend fun clear() {
        dao.clear()
    }
}

internal fun SittingEntity.toDomain() =
    Sitting(
        id = id,
        startedAt = Instant.ofEpochMilli(startedAtMs),
        timeSatSeconds = timeSatSeconds,
        source = if (source == SOURCE_MANUAL) SittingSource.MANUAL else SittingSource.PLAYER,
        recording =
            if (startWithAnapana != null && briefInstructions != null) {
                RecordingChoice(startWithAnapana, briefInstructions)
            } else {
                null
            },
    )

internal fun Sitting.toEntity(
    createdAtMs: Long,
    updatedAtMs: Long,
) = SittingEntity(
    id = id,
    startedAtMs = startedAt.toEpochMilli(),
    timeSatSeconds = timeSatSeconds,
    source = if (source == SittingSource.MANUAL) SOURCE_MANUAL else SOURCE_PLAYER,
    startWithAnapana = recording?.startWithAnapana,
    briefInstructions = recording?.briefInstructions,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
)

internal fun PausedSittingEntity.toDomain() =
    PausedSitting(
        startedAt = Instant.ofEpochMilli(startedAtMs),
        recording = RecordingChoice(startWithAnapana, briefInstructions),
        positionMs = positionMs,
        timeSatSeconds = timeSatSeconds,
        skippedSections =
            skippedSections
                .split(',')
                .filter { it.isNotBlank() }
                .map { Section.valueOf(it) }
                .toSet(),
    )

internal fun PausedSitting.toEntity() =
    PausedSittingEntity(
        startedAtMs = startedAt.toEpochMilli(),
        startWithAnapana = recording.startWithAnapana,
        briefInstructions = recording.briefInstructions,
        positionMs = positionMs,
        timeSatSeconds = timeSatSeconds,
        skippedSections = skippedSections.sortedBy { it.ordinal }.joinToString(",") { it.name },
    )

private const val SOURCE_PLAYER = "player"
private const val SOURCE_MANUAL = "manual"
