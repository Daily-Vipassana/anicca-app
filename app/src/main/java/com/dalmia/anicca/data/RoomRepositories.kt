package com.dalmia.anicca.data

import com.dalmia.anicca.domain.PausedSitting
import com.dalmia.anicca.domain.PausedSittingRepository
import com.dalmia.anicca.domain.Section
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant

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

internal fun PausedSittingEntity.toDomain() =
    PausedSitting(
        startedAt = Instant.ofEpochMilli(startedAtMs),
        startWithAnapana = startWithAnapana,
        timeSatSeconds = timeSatSeconds,
        sectionIndex = sectionIndex,
        sectionElapsedSeconds = sectionElapsedSeconds,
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
        startWithAnapana = startWithAnapana,
        timeSatSeconds = timeSatSeconds,
        sectionIndex = sectionIndex,
        sectionElapsedSeconds = sectionElapsedSeconds,
        skippedSections = skippedSections.sortedBy { it.ordinal }.joinToString(",") { it.name },
    )
