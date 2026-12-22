package com.dalmia.anicca.domain

import kotlin.coroutines.cancellation.CancellationException

/** The steps of deleting an account and all its data. Implemented in `data`. */
interface AccountSteps {
    fun isOnline(): Boolean

    /** Google confirms who is holding the phone. False if the person closed Google's sheet. */
    suspend fun confirmAccount(): Boolean

    /** Ends a sitting that is playing, without saving it. */
    fun stopSitting()

    /** Deletes every sitting, in the cloud and on this phone, and waits for the server to confirm. */
    suspend fun deleteSittings()

    /** Deletes the settings in the cloud, and waits for the server to confirm. */
    suspend fun deleteSettings()

    /** Deletes the account itself. */
    suspend fun deleteUser()

    /** Removes what this app keeps on the phone, except sittings another account keeps only on the phone. */
    suspend fun wipePhone()
}

enum class DeleteAccountResult { Deleted, Cancelled, NoConnection, Failed }

/**
 * Deletes the account in an order that never leaves sittings or settings behind with no account to delete them:
 * the sittings and settings go first, while the account can still delete them, and only then the account.
 * Google confirms the account before anything is deleted, so the last step is never refused.
 */
suspend fun deleteAccount(steps: AccountSteps): DeleteAccountResult {
    if (!steps.isOnline()) return DeleteAccountResult.NoConnection
    try {
        if (!steps.confirmAccount()) return DeleteAccountResult.Cancelled
        steps.stopSitting()
        steps.deleteSittings()
        steps.deleteSettings()
        steps.deleteUser()
    } catch (e: CancellationException) {
        throw e
    } catch (
        @Suppress("TooGenericExceptionCaught") e: Exception,
    ) {
        return DeleteAccountResult.Failed
    }
    // The account is gone: a failed wipe must not keep the person on a screen for an account that no longer exists.
    try {
        steps.wipePhone()
    } catch (e: CancellationException) {
        throw e
    } catch (
        @Suppress("TooGenericExceptionCaught", "SwallowedException") e: Exception,
    ) {
        // Nothing to show: the next sign-in starts fresh in the cloud either way.
    }
    return DeleteAccountResult.Deleted
}
