package com.dalmia.anicca.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.dalmia.anicca.domain.AccountSteps
import com.dalmia.anicca.domain.SittingRepository
import com.dalmia.anicca.player.SittingPlayer
import com.dalmia.anicca.reminders.NotificationAskOnce
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The steps of deleting the account, on a real phone. The order lives in `domain.deleteAccount`. */
class AndroidAccountSteps(
    private val context: Context,
    private val auth: GoogleAuthRepository,
    private val sittings: SittingRepository,
    private val cloudSettings: CloudSettingsSync,
    private val database: AppDatabase,
    private val settings: DataStore<Preferences>,
    private val player: SittingPlayer,
) : AccountSteps {
    override fun isOnline() = hasInternet(context)

    override suspend fun confirmAccount() = auth.confirmAccount()

    override fun stopSitting() = player.discard()

    override suspend fun deleteSittings() = sittings.deleteAll()

    override suspend fun deleteSettings() = cloudSettings.deleteCloud()

    override suspend fun deleteUser() = auth.deleteUser()

    override suspend fun wipePhone() = wipePhone(context, database, settings)
}

internal fun hasInternet(context: Context): Boolean {
    val connectivity = context.getSystemService(ConnectivityManager::class.java)
    return connectivity
        .getNetworkCapabilities(connectivity.activeNetwork)
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}

/** Removes everything this app keeps on the phone: paused sitting, settings, cached pictures, notifications. */
internal suspend fun wipePhone(
    context: Context,
    database: AppDatabase,
    settings: DataStore<Preferences>,
): Unit =
    withContext(Dispatchers.IO) {
        // Each part on its own, so one failure does not leave the others on the phone.

        suspend fun clear(
            what: String,
            block: suspend () -> Unit,
        ) {
            try {
                block()
            } catch (
                @Suppress("TooGenericExceptionCaught") e: Exception,
            ) {
                Log.w("AndroidAccountSteps", "Wiping $what failed", e)
            }
        }
        // Only the paused sitting: this account's sittings are already deleted, and another account's stay.
        clear("the paused sitting") { database.pausedSittingDao().clear() }
        clear("the settings") { settings.edit { it.clear() } }
        clear("the notification answer") {
            context.getSharedPreferences(NotificationAskOnce.PREFS, Context.MODE_PRIVATE).edit { clear() }
        }
        // The Google photo and the share image. The folder itself stays: the photo loader writes into it.
        clear("the cache") { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } }
        clear("the notifications") { NotificationManagerCompat.from(context).cancelAll() }
    }
