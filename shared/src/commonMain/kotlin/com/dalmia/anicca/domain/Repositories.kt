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

/** How a sign-in ended. Cancelled = the person closed Google's sheet themselves. */
enum class SignInResult { SignedIn, Cancelled, Failed }

/** Who is signed in. Google sign-in is the only way in. */
interface AuthRepository {
    /** Null when signed out. */
    val user: Flow<User?>

    suspend fun signIn(): SignInResult

    /** Whether the welcome screen offers Continue with Apple. iPhone only. */
    val offersApple: Boolean get() = false

    suspend fun signInWithApple(): SignInResult = SignInResult.Failed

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

    /** The minutes chosen for each part; 10, 45 and 10 until changed. */
    fun partMinutes(): Flow<PartMinutes>

    suspend fun savePartMinutes(minutes: PartMinutes)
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
