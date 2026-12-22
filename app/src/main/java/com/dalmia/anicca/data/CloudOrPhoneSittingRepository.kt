package com.dalmia.anicca.data

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.dalmia.anicca.domain.AuthRepository
import com.dalmia.anicca.domain.MoveResult
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingRepository
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.domain.SittingStorage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Instant
import kotlin.coroutines.cancellation.CancellationException

/**
 * One person's sittings in one place: the cloud, at `users/{uid}/sittings/{sittingId}`, or the
 * phone's own database.
 *
 * In the cloud, writes must not wait for the server: the cloud keeps a copy on the phone, shows
 * the change at once, and sends it when the phone is online again. [fetchAll], [putAll] and
 * [removeAll] are the exceptions.
 */
interface SittingDocs {
    fun all(uid: String): Flow<List<SittingDoc>>

    fun one(
        uid: String,
        id: String,
    ): Flow<SittingDoc?>

    suspend fun put(
        uid: String,
        doc: SittingDoc,
    )

    suspend fun remove(
        uid: String,
        id: String,
    )

    /** Every sitting, complete: in the cloud, it waits for the server, so none is missing. */
    suspend fun fetchAll(uid: String): List<SittingDoc>

    /** Saves all of these and, in the cloud, waits for the server to confirm. */
    suspend fun putAll(
        uid: String,
        docs: List<SittingDoc>,
    )

    /**
     * Deletes every sitting and waits for the server to confirm. The account is deleted right
     * after, and once it is gone the cloud refuses its deletes, so a delete still waiting on the
     * phone would leave the sittings behind for good.
     */
    suspend fun removeAll(uid: String)
}

/** A sitting as stored. Field names are the cloud document's field names. */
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
)

/**
 * Sittings live under the signed-in account, in the cloud or, when the person picks it on
 * Profile, only on this phone. The cloud's own copy on the phone keeps the app working offline.
 * Signed out, there are no sittings.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CloudOrPhoneSittingRepository(
    private val auth: AuthRepository,
    private val cloud: SittingDocs,
    private val phone: SittingDocs,
    private val settings: DataStore<Preferences>,
    private val isOnline: () -> Boolean,
    private val clock: Clock,
) : SittingRepository,
    SittingStorage {
    /** Writes and moves take turns, so a save that arrives during a move goes to the new place. */
    private val lock = Mutex()

    override fun phoneOnly(): Flow<Boolean> = settings.data.map { it[PHONE_ONLY] ?: false }.distinctUntilChanged()

    private fun place(): Flow<SittingDocs> = phoneOnly().map { if (it) phone else cloud }

    override fun sittings(): Flow<List<Sitting>> =
        auth.user.flatMapLatest { user ->
            if (user == null) {
                flowOf(emptyList())
            } else {
                place()
                    .flatMapLatest { it.all(user.id) }
                    .map { list -> list.sortedByDescending { it.startedAtMs }.map { it.toDomain() } }
            }
        }

    override fun sitting(id: String): Flow<Sitting?> =
        auth.user.flatMapLatest { user ->
            if (user == null) flowOf(null) else place().flatMapLatest { it.one(user.id, id) }.map { it?.toDomain() }
        }

    /** Never looks the sitting up first: for one the phone does not have, that waits for the server. */
    override suspend fun add(sitting: Sitting) =
        lock.withLock {
            val uid = signedInUid()
            val now = clock.millis()
            place().first().put(uid, sitting.toDoc(createdAtMs = now, updatedAtMs = now))
        }

    override suspend fun save(sitting: Sitting) =
        lock.withLock {
            val uid = signedInUid()
            val docs = place().first()
            val now = clock.millis()
            val createdAt = docs.one(uid, sitting.id).first()?.createdAtMs ?: now
            docs.put(uid, sitting.toDoc(createdAtMs = createdAt, updatedAtMs = now))
        }

    override suspend fun delete(id: String) =
        lock.withLock {
            val uid = signedInUid()
            place().first().remove(uid, id)
        }

    /** For deleting the account: both places, whichever is in use. */
    override suspend fun deleteAll() =
        lock.withLock {
            val uid = signedInUid()
            cloud.removeAll(uid)
            phone.removeAll(uid)
        }

    override suspend fun moveToPhone() = move(toPhone = true)

    override suspend fun moveToCloud() = move(toPhone = false)

    /**
     * While the sittings are kept on the phone, moves any found in the cloud to the phone. Called once each time
     * the app starts. They are there when the last step of a move to the phone failed, or when a sitting was saved
     * after signing back in, before the account's settings arrived.
     */
    suspend fun moveLeftoverCloudSittings() {
        if (!isOnline()) return
        val uid = auth.user.first()?.id ?: return
        if (!phoneOnly().first()) return
        succeeds("Moving the sittings left in the cloud") {
            // Asked before taking the lock, so saves do not wait on the server. Almost always empty.
            val left = cloud.fetchAll(uid)
            if (left.isEmpty()) return
            lock.withLock {
                // A move back to the cloud may have finished meanwhile.
                if (!phoneOnly().first()) return
                keepNewer(left, phone, uid)
                cloud.removeAll(uid)
            }
        }
    }

    /**
     * Saves [docs] in [to], keeping the newer copy of a sitting that is in both places. Nothing already in [to] is
     * deleted, so a sitting is never lost. The price: a sitting deleted after a failed move can come back.
     */
    private suspend fun keepNewer(
        docs: List<SittingDoc>,
        to: SittingDocs,
        uid: String,
    ) {
        if (docs.isEmpty()) return
        val have = to.fetchAll(uid).associateBy { it.id }
        to.putAll(uid, docs.filter { it.updatedAtMs > (have[it.id]?.updatedAtMs ?: Long.MIN_VALUE) })
    }

    private suspend fun move(toPhone: Boolean): MoveResult {
        if (!isOnline()) return MoveResult.NoConnection
        val uid = auth.user.first()?.id ?: return MoveResult.Failed
        val (from, to) = if (toPhone) cloud to phone else phone to cloud
        val moved =
            succeeds("Moving sittings") {
                lock.withLock {
                    // A second tap: the sittings are already there, and the old place is empty.
                    if (phoneOnly().first() == toPhone) return MoveResult.Moved
                    keepNewer(from.fetchAll(uid), to, uid)
                    settings.edit { it[PHONE_ONLY] = toPhone }
                    // The sittings are safe in their new place, so a failure here still counts as moved.
                    succeeds("Deleting the old copy of the sittings") { from.removeAll(uid) }
                }
            }
        return if (moved) MoveResult.Moved else MoveResult.Failed
    }

    /** Runs [block] and says whether it finished. A failure is written to the phone's log; cancelling still cancels. */
    private inline fun succeeds(
        what: String,
        block: () -> Unit,
    ): Boolean =
        try {
            block()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            Log.w(TAG, "$what failed", e)
            false
        }

    private suspend fun signedInUid(): String =
        checkNotNull(auth.user.first()) { "Sittings can only be saved while signed in" }.id

    internal companion object {
        private const val TAG = "CloudOrPhoneSittings"

        /** A synced setting (see CloudSettings.kt), so the choice follows the account. */
        val PHONE_ONLY = booleanPreferencesKey("sittings_phone_only")
    }
}

internal fun SittingDoc.toDomain() =
    Sitting(
        id = id,
        startedAt = Instant.ofEpochMilli(startedAtMs),
        timeSatSeconds = timeSatSeconds,
        source = if (source == SOURCE_MANUAL) SittingSource.MANUAL else SittingSource.PLAYER,
        startWithAnapana = startWithAnapana,
        partSeconds =
            listOfNotNull(
                anapanaSeconds?.let { Section.ANAPANA to it },
                vipassanaSeconds?.let { Section.VIPASSANA to it },
                mettaSeconds?.let { Section.METTA to it },
            ).toMap().ifEmpty { null },
    )

internal fun Sitting.toDoc(
    createdAtMs: Long,
    updatedAtMs: Long,
) = SittingDoc(
    id = id,
    startedAtMs = startedAt.toEpochMilli(),
    timeSatSeconds = timeSatSeconds,
    source = if (source == SittingSource.MANUAL) SOURCE_MANUAL else SOURCE_PLAYER,
    startWithAnapana = startWithAnapana,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
    anapanaSeconds = partSeconds?.get(Section.ANAPANA),
    vipassanaSeconds = partSeconds?.get(Section.VIPASSANA),
    mettaSeconds = partSeconds?.get(Section.METTA),
)

internal const val SOURCE_PLAYER = "player"
internal const val SOURCE_MANUAL = "manual"
