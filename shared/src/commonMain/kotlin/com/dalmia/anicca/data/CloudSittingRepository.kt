package com.dalmia.anicca.data

import com.dalmia.anicca.domain.AuthRepository
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingRepository
import com.dalmia.anicca.domain.SittingSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * One person's sittings in the cloud, at `users/{uid}/sittings/{sittingId}`.
 *
 * Writes must not wait for the server: the cloud keeps a copy on the phone, shows the
 * change at once, and sends it when the phone is online again. [removeAll] is the one exception.
 */
interface SittingDocs {
    fun all(uid: String): Flow<List<SittingDoc>>

    fun one(
        uid: String,
        id: String,
    ): Flow<SittingDoc?>

    fun put(
        uid: String,
        doc: SittingDoc,
    )

    fun remove(
        uid: String,
        id: String,
    )

    /**
     * Deletes every sitting and waits for the server to confirm. The account is deleted right
     * after, and once it is gone the cloud refuses its deletes, so a delete still waiting on the
     * phone would leave the sittings behind for good.
     */
    suspend fun removeAll(uid: String)
}

/** A sitting as stored in the cloud. Field names are the document's field names. */
data class SittingDoc(
    val id: String,
    val startedAtMs: Long,
    val timeSatSeconds: Long,
    /** "player" or "manual". */
    val source: String,
    /** Null for a sitting added by hand. */
    val startWithAnapana: Boolean?,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    /** Seconds sat in each part. Null when the part is not in the plan or the parts are not known. */
    val anapanaSeconds: Long? = null,
    val vipassanaSeconds: Long? = null,
    val mettaSeconds: Long? = null,
    /** Null when not known. */
    val noSkips: Boolean? = null,
    /** Null when the person kept the default name or wrote no note. */
    val name: String? = null,
    val note: String? = null,
)

/**
 * Sittings live in the cloud under the signed-in account. The cloud's own copy on the phone
 * keeps the app working offline. Signed out, there are no sittings.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CloudSittingRepository(
    private val auth: AuthRepository,
    private val docs: SittingDocs,
    private val clock: Clock,
) : SittingRepository {
    override fun sittings(): Flow<List<Sitting>> =
        auth.user.flatMapLatest { user ->
            if (user == null) {
                flowOf(emptyList())
            } else {
                docs.all(user.id).map { list -> list.sortedByDescending { it.startedAtMs }.map { it.toDomain() } }
            }
        }

    override fun sitting(id: String): Flow<Sitting?> =
        auth.user.flatMapLatest { user ->
            if (user == null) flowOf(null) else docs.one(user.id, id).map { it?.toDomain() }
        }

    /** Never looks the sitting up first: for one the phone does not have, that waits for the server. */
    override suspend fun add(sitting: Sitting) {
        val now = clock.now().toEpochMilliseconds()
        docs.put(signedInUid(), sitting.toDoc(createdAtMs = now, updatedAtMs = now))
    }

    override suspend fun save(sitting: Sitting) {
        val uid = signedInUid()
        val now = clock.now().toEpochMilliseconds()
        val createdAt = docs.one(uid, sitting.id).first()?.createdAtMs ?: now
        docs.put(uid, sitting.toDoc(createdAtMs = createdAt, updatedAtMs = now))
    }

    override suspend fun delete(id: String) {
        docs.remove(signedInUid(), id)
    }

    override suspend fun deleteAll() {
        docs.removeAll(signedInUid())
    }

    private suspend fun signedInUid(): String =
        checkNotNull(auth.user.first()) { "Sittings can only be saved while signed in" }.id
}

internal fun SittingDoc.toDomain() =
    Sitting(
        id = id,
        startedAt = Instant.fromEpochMilliseconds(startedAtMs),
        timeSatSeconds = timeSatSeconds,
        source = if (source == SOURCE_MANUAL) SittingSource.MANUAL else SittingSource.PLAYER,
        startWithAnapana = startWithAnapana,
        partSeconds =
            listOfNotNull(
                anapanaSeconds?.let { Section.ANAPANA to it },
                vipassanaSeconds?.let { Section.VIPASSANA to it },
                mettaSeconds?.let { Section.METTA to it },
            ).toMap().ifEmpty { null },
        noSkips = noSkips,
        name = name,
        note = note,
    )

internal fun Sitting.toDoc(
    createdAtMs: Long,
    updatedAtMs: Long,
) = SittingDoc(
    id = id,
    startedAtMs = startedAt.toEpochMilliseconds(),
    timeSatSeconds = timeSatSeconds,
    source = if (source == SittingSource.MANUAL) SOURCE_MANUAL else SOURCE_PLAYER,
    startWithAnapana = startWithAnapana,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
    anapanaSeconds = partSeconds?.get(Section.ANAPANA),
    vipassanaSeconds = partSeconds?.get(Section.VIPASSANA),
    mettaSeconds = partSeconds?.get(Section.METTA),
    noSkips = noSkips,
    name = name,
    note = note,
)

internal const val SOURCE_PLAYER = "player"
internal const val SOURCE_MANUAL = "manual"
