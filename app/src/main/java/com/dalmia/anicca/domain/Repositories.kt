package com.dalmia.anicca.domain

import kotlinx.coroutines.flow.Flow

/** Saved sittings of the signed-in person. Implemented in `data` (in the cloud, with an offline copy). */
interface SittingRepository {
    /** All sittings, newest first. */
    fun sittings(): Flow<List<Sitting>>

    fun sitting(id: String): Flow<Sitting?>

    /** Saves a new sitting. */
    suspend fun add(sitting: Sitting)

    /** Saves changes to a sitting already stored. */
    suspend fun save(sitting: Sitting)

    suspend fun delete(id: String)

    /** Deletes every sitting, and waits until the cloud has them gone. */
    suspend fun deleteAll()
}

/** How moving the sittings between the cloud and this phone ended. */
enum class MoveResult { Moved, NoConnection, Failed }

/** Where the signed-in person's sittings are saved: in the cloud (everyone starts here) or only on this phone. */
interface SittingStorage {
    /** True when the sittings are saved only on this phone. */
    fun phoneOnly(): Flow<Boolean>

    /** Moves every sitting from the cloud to this phone, then deletes them from the cloud. */
    suspend fun moveToPhone(): MoveResult

    /** Uploads every sitting on this phone to the cloud, then deletes them from the phone. */
    suspend fun moveToCloud(): MoveResult
}

/** The one paused sitting, if any. */
interface PausedSittingRepository {
    fun paused(): Flow<PausedSitting?>

    suspend fun save(paused: PausedSitting)

    suspend fun clear()
}

/** How a sign-in ended. Cancelled = the person closed Google's sheet themselves. */
enum class SignInResult { SignedIn, Cancelled, Failed }

/** Who is signed in. Google sign-in is the only way in. */
interface AuthRepository {
    /** Null when signed out. */
    val user: Flow<User?>

    suspend fun signIn(): SignInResult

    suspend fun signOut()
}

/** Whether the three tips on the bottom bar were already shown to this account. */
interface TipsRepository {
    fun seen(): Flow<Boolean>

    suspend fun markSeen()
}

/** The Sit screen's "Start with Anapana" switch, as last left. */
interface SitSettingsRepository {
    fun startWithAnapana(): Flow<Boolean>

    suspend fun saveStartWithAnapana(on: Boolean)
}

/** Light, dark, or the same as the phone. */
enum class ThemeMode {
    LIGHT,
    DARK,
    DEVICE,
    ;

    fun isDark(phoneDark: Boolean): Boolean =
        when (this) {
            LIGHT -> false
            DARK -> true
            DEVICE -> phoneDark
        }
}

/** The theme and language picked on Profile. A new install starts on [ThemeMode.DEVICE] and no language. */
interface ThemeSettingsRepository {
    fun mode(): Flow<ThemeMode>

    suspend fun save(mode: ThemeMode)

    /** The picked language's code (see [Languages]), or null when none was picked yet. */
    fun language(): Flow<String?>

    suspend fun saveLanguage(code: String)
}

/** Settings that follow the account to every phone it signs in on. */
interface SettingsSync {
    /** Waits a few seconds at most for the signed-in account's settings to reach this phone. */
    suspend fun awaitLoaded()
}

interface ReminderSettingsRepository {
    fun settings(): Flow<ReminderSettings>

    suspend fun save(settings: ReminderSettings)
}
