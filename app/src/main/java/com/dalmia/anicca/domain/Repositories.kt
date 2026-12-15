package com.dalmia.anicca.domain

import kotlinx.coroutines.flow.Flow

/** Saved sittings of the signed-in person. Implemented in `data` (in the cloud, with an offline copy). */
interface SittingRepository {
    /** All sittings, newest first. */
    fun sittings(): Flow<List<Sitting>>

    fun sitting(id: String): Flow<Sitting?>

    suspend fun save(sitting: Sitting)

    suspend fun delete(id: String)

    /** Deletes every sitting, and waits until the cloud has them gone. */
    suspend fun deleteAll()
}

/** The one paused sitting, if any. */
interface PausedSittingRepository {
    fun paused(): Flow<PausedSitting?>

    suspend fun save(paused: PausedSitting)

    suspend fun clear()
}

/** Who is signed in. Google sign-in is the only way in. */
interface AuthRepository {
    /** Null when signed out. */
    val user: Flow<User?>

    /** Returns true if sign-in finished, false if the person backed out. */
    suspend fun signIn(): Boolean

    suspend fun signOut()
}

interface ReminderSettingsRepository {
    fun settings(): Flow<ReminderSettings>

    suspend fun save(settings: ReminderSettings)
}
