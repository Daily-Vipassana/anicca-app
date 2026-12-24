package com.dalmia.anicca.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.dalmia.anicca.domain.AuthRepository
import com.dalmia.anicca.domain.SettingsSync
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.SetOptions
import com.google.firebase.serialization.setData
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * One person's settings in the cloud, at `users/{uid}`. Field names are the phone's own setting names
 * (the keys in the `settings` DataStore), so the same name is used on the phone and in the cloud.
 */
interface SettingsDocs {
    /** Every change to the document. The first answer may come from the phone's copy, before the server's. */
    fun watch(uid: String): Flow<SettingsSnapshot>

    /** Saves these fields and keeps the others. Does not wait for the server. */
    fun put(
        uid: String,
        fields: Map<String, Any>,
    )

    /** Deletes the document and waits for the server to confirm. */
    suspend fun remove(uid: String)
}

/** [fields] is null when there is no document. [fromServer] is false for an answer from the phone's copy. */
data class SettingsSnapshot(
    val fields: Map<String, Any?>?,
    val fromServer: Boolean,
)

/** The phone settings that follow the account. Each is read and written by its own repository. */
private val BOOLEANS =
    listOf("nav_tips_seen", "morning_enabled", "evening_enabled", "sit_start_with_anapana").map(::booleanPreferencesKey)
private val INTS =
    listOf(
        "morning_minute_of_day",
        "evening_minute_of_day",
        "sit_anapana_minutes",
        "sit_vipassana_minutes",
        "sit_metta_minutes",
    ).map(::intPreferencesKey)
private val STRINGS = listOf("theme_mode", "language").map(::stringPreferencesKey)

/** The synced settings saved on the phone. A setting never changed is left out. */
internal fun Preferences.syncedFields(): Map<String, Any> =
    (BOOLEANS + INTS + STRINGS).mapNotNull { key -> this[key]?.let { key.name to it } }.toMap()

/** The synced settings in a cloud document. A field with the wrong type is left out. */
internal fun cloudFields(raw: Map<String, Any?>): Map<String, Any> =
    BOOLEANS.mapNotNull { k -> (raw[k.name] as? Boolean)?.let { k.name to it } }.toMap() +
        INTS.mapNotNull { k -> (raw[k.name] as? Number)?.let { k.name to it.toInt() } }.toMap() +
        STRINGS.mapNotNull { k -> (raw[k.name] as? String)?.let { k.name to it } }.toMap()

private fun MutablePreferences.putSynced(fields: Map<String, Any>) {
    BOOLEANS.forEach { k -> (fields[k.name] as? Boolean)?.let { this[k] = it } }
    INTS.forEach { k -> (fields[k.name] as? Int)?.let { this[k] = it } }
    STRINGS.forEach { k -> (fields[k.name] as? String)?.let { this[k] = it } }
}

private fun MutablePreferences.removeSynced() = (BOOLEANS + INTS + STRINGS).forEach { remove(it) }

/**
 * Keeps the phone's settings and the account's cloud settings the same.
 *
 * - The phone keeps its own copy: reminders are set again after a restart, with no internet.
 * - The cloud wins when its document arrives, so a new phone takes the account's settings.
 * - A change made on the phone is then sent to the cloud.
 * - With no document yet (people who used the app before settings were in the cloud), the phone's
 *   settings are sent up, but only once the server itself says there is none. The phone's copy also
 *   says "none" before it has heard from the server, and trusting that would wipe the cloud settings.
 * - Logging out clears the synced settings from the phone.
 */
class CloudSettingsSync(
    private val auth: AuthRepository,
    private val docs: SettingsDocs,
    private val store: DataStore<Preferences>,
) : SettingsSync {
    /** The account whose cloud settings are on the phone now. */
    private val loadedFor = MutableStateFlow<String?>(null)

    /** Runs for as long as the app does. */
    suspend fun run() {
        var signedIn = false
        auth.user.collectLatest { user ->
            loadedFor.value = null
            val wasSignedIn = signedIn
            signedIn = user != null
            if (user == null) {
                if (wasSignedIn) store.edit { it.removeSynced() }
            } else {
                follow(user.id)
            }
        }
    }

    override suspend fun awaitLoaded() {
        val uid = auth.user.first()?.id ?: return
        withTimeoutOrNull(LOAD_TIMEOUT_MS) { loadedFor.first { it == uid } }
    }

    /** Deletes the account's cloud settings, for deleting the account. */
    suspend fun deleteCloud() {
        // Deleting needs a connection, so the server has answered by now and the settings are not sent up again.
        val uid = auth.user.first()?.id ?: return
        docs.remove(uid)
    }

    private suspend fun follow(uid: String) =
        coroutineScope {
            // What the cloud holds, as far as this phone knows. Null until the cloud has answered.
            var cloud: Map<String, Any>? = null
            launch {
                docs.watch(uid).collect { snapshot ->
                    val raw = snapshot.fields
                    if (raw != null) {
                        val fields = cloudFields(raw)
                        cloud = fields
                        store.edit { it.putSynced(fields) }
                        loadedFor.value = uid
                    } else if (snapshot.fromServer && cloud == null) {
                        val local = store.data.first().syncedFields()
                        if (local.isNotEmpty()) docs.put(uid, local)
                        cloud = local
                        loadedFor.value = uid
                    }
                }
            }
            // The first value is what was on the phone before following the cloud, not a change.
            store.data
                .map { it.syncedFields() }
                .distinctUntilChanged()
                .drop(1)
                .collect { local ->
                    val known = cloud ?: return@collect
                    val changed = local.filter { (name, value) -> known[name] != value }
                    if (changed.isNotEmpty()) {
                        docs.put(uid, changed)
                        cloud = known + changed
                    }
                }
        }

    private companion object {
        /** Signing in waits at most this long for the settings, then opens Home with what the phone has. */
        const val LOAD_TIMEOUT_MS = 3_000L
    }
}

/** [SettingsDocs] on Firestore. Who may read and write is set by `firestore.rules`. */
class FirestoreSettingsDocs(
    private val db: FirebaseFirestore,
) : SettingsDocs {
    override fun watch(uid: String): Flow<SettingsSnapshot> =
        callbackFlow {
            // Metadata changes too: otherwise "no document" from the server is never heard after
            // the same answer from the phone's copy.
            val listener =
                doc(uid).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                    if (error != null) {
                        logWarning("FirestoreSettingsDocs", "Listening to settings failed", error)
                    } else if (snapshot != null) {
                        val fields = if (snapshot.exists()) snapshot.data.orEmpty() else null
                        trySend(SettingsSnapshot(fields, fromServer = !snapshot.metadata.isFromCache))
                    }
                }
            awaitClose { listener.remove() }
        }

    override fun put(
        uid: String,
        fields: Map<String, Any>,
    ) {
        doc(uid).setData(fields, SetOptions.merge())
    }

    override suspend fun remove(uid: String) {
        withTimeoutOrNull(REMOVE_TIMEOUT_MS) { doc(uid).delete().await().let { true } }
            ?: error("Deleting settings timed out")
    }

    private fun doc(uid: String): DocumentReference = db.collection("users").document(uid)

    private companion object {
        const val REMOVE_TIMEOUT_MS = 20_000L
    }
}
