package com.dalmia.anicca.data

import android.util.Log
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * [SittingDocs] on Firestore. Firestore keeps its own copy on the phone, so reads work offline
 * and writes show up at once and are sent when the phone is online. That's why [put] and
 * [remove] don't wait for the server. [fetchAll], [putAll] and [removeAll] do.
 *
 * Who may read and write what is set by `firestore.rules` at the repo root.
 */
class FirestoreSittingDocs(
    private val db: FirebaseFirestore,
) : SittingDocs {
    override fun all(uid: String): Flow<List<SittingDoc>> =
        callbackFlow {
            val listener =
                sittings(uid).addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        logError(error)
                    } else if (snapshot != null) {
                        trySend(snapshot.documents.mapNotNull { it.toSittingDoc() })
                    }
                }
            awaitClose { listener.remove() }
        }

    override fun one(
        uid: String,
        id: String,
    ): Flow<SittingDoc?> =
        callbackFlow {
            val listener =
                sittings(uid).document(id).addSnapshotListener { snapshot, error ->
                    if (error != null) logError(error) else trySend(snapshot?.toSittingDoc())
                }
            awaitClose { listener.remove() }
        }

    override suspend fun put(
        uid: String,
        doc: SittingDoc,
    ) {
        sittings(uid).document(doc.id).set(doc.toMap())
    }

    override suspend fun remove(
        uid: String,
        id: String,
    ) {
        sittings(uid).document(id).delete()
    }

    override suspend fun fetchAll(uid: String): List<SittingDoc> =
        withServer("Reading sittings") {
            // A sitting saved offline and not yet sent is not on the server yet.
            db.waitForPendingWrites().await()
            sittings(uid)
                .get(Source.SERVER)
                .await()
                .documents
                .mapNotNull { it.toSittingDoc() }
        }

    override suspend fun putAll(
        uid: String,
        docs: List<SittingDoc>,
    ) = withServer("Saving sittings") {
        docs.chunked(MAX_BATCH).forEach { chunk ->
            db
                .batch()
                .apply { chunk.forEach { set(sittings(uid).document(it.id), it.toMap()) } }
                .commit()
                .await()
        }
    }

    override suspend fun removeAll(uid: String) =
        withServer("Deleting sittings") {
            // Otherwise a sitting saved offline and not yet sent would reach the cloud after the delete.
            db.waitForPendingWrites().await()
            sittings(uid).get(Source.SERVER).await().documents.chunked(MAX_BATCH).forEach { chunk ->
                db
                    .batch()
                    .apply { chunk.forEach { delete(it.reference) } }
                    .commit()
                    .await()
            }
        }

    private fun sittings(uid: String): CollectionReference = db.collection("users").document(uid).collection("sittings")
}

/** Firestore takes at most 500 writes in one batch. */
private const val MAX_BATCH = 500

/** A dropped connection fails the call instead of leaving the person waiting forever. */
private const val SERVER_TIMEOUT_MS = 20_000L

private suspend fun <T : Any> withServer(
    what: String,
    block: suspend () -> T,
): T = withTimeoutOrNull(SERVER_TIMEOUT_MS) { block() } ?: error("$what timed out")

/**
 * A failed listen (for example just after signing out) keeps the last list on screen instead
 * of crashing the app. Firestore retries network problems by itself.
 */
private fun logError(error: Exception) {
    Log.w("FirestoreSittingDocs", "Listening to sittings failed", error)
}

/** A part's seconds are written only when known, so old and hand-added sittings have no part fields. */
internal fun SittingDoc.toMap(): Map<String, Any?> =
    mapOf<String, Any?>(
        "startedAtMs" to startedAtMs,
        "timeSatSeconds" to timeSatSeconds,
        "source" to source,
        "startWithAnapana" to startWithAnapana,
        "createdAtMs" to createdAtMs,
        "updatedAtMs" to updatedAtMs,
    ) +
        listOf(
            "anapanaSeconds" to anapanaSeconds,
            "vipassanaSeconds" to vipassanaSeconds,
            "mettaSeconds" to mettaSeconds,
        ).filter { it.second != null }

/** Null for a missing or malformed document, so one bad document can't break the list. */
private fun DocumentSnapshot.toSittingDoc(): SittingDoc? {
    if (!exists()) return null
    return SittingDoc(
        id = id,
        startedAtMs = getLong("startedAtMs") ?: return null,
        timeSatSeconds = getLong("timeSatSeconds") ?: return null,
        source = getString("source") ?: return null,
        startWithAnapana = getBoolean("startWithAnapana"),
        createdAtMs = getLong("createdAtMs") ?: return null,
        updatedAtMs = getLong("updatedAtMs") ?: return null,
        anapanaSeconds = getLong("anapanaSeconds"),
        vipassanaSeconds = getLong("vipassanaSeconds"),
        mettaSeconds = getLong("mettaSeconds"),
    )
}
