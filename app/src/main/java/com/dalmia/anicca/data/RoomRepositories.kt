package com.dalmia.anicca.data

import com.dalmia.anicca.domain.PausedSitting
import com.dalmia.anicca.domain.PausedSittingRepository
import com.dalmia.anicca.domain.Section
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant

/** [SittingDocs] in the phone's own database, for sittings kept only on this phone. */
class RoomSittingDocs(
    private val dao: SittingDao,
) : SittingDocs {
    override fun all(uid: String): Flow<List<SittingDoc>> = dao.all(uid).map { list -> list.map { it.toDoc() } }

    override fun one(
        uid: String,
        id: String,
    ): Flow<SittingDoc?> = dao.one(uid, id).map { it?.toDoc() }

    override suspend fun put(
        uid: String,
        doc: SittingDoc,
    ) = dao.upsert(listOf(doc.toEntity(uid)))

    override suspend fun remove(
        uid: String,
        id: String,
    ) = dao.delete(uid, id)

    override suspend fun fetchAll(uid: String): List<SittingDoc> = all(uid).first()

    override suspend fun putAll(
        uid: String,
        docs: List<SittingDoc>,
    ) = dao.upsert(docs.map { it.toEntity(uid) })

    override suspend fun removeAll(uid: String) = dao.deleteAll(uid)
}

private fun SittingEntity.toDoc() =
    SittingDoc(
        id = id,
        startedAtMs = startedAtMs,
        timeSatSeconds = timeSatSeconds,
        source = source,
        startWithAnapana = startWithAnapana,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs,
        anapanaSeconds = anapanaSeconds,
        vipassanaSeconds = vipassanaSeconds,
        mettaSeconds = mettaSeconds,
    )

private fun SittingDoc.toEntity(uid: String) =
    SittingEntity(
        id = id,
        uid = uid,
        startedAtMs = startedAtMs,
        timeSatSeconds = timeSatSeconds,
        source = source,
        startWithAnapana = startWithAnapana,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs,
        anapanaSeconds = anapanaSeconds,
        vipassanaSeconds = vipassanaSeconds,
        mettaSeconds = mettaSeconds,
    )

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
