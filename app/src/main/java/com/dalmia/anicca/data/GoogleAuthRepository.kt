package com.dalmia.anicca.data

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialOption
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.AuthRepository
import com.dalmia.anicca.domain.User
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Google sign-in through Firebase Auth.
 *
 * 1. Android's Credential Manager shows the "Sign in with Google" sheet and returns a Google ID token.
 * 2. Firebase Auth turns that token into a Firebase user (the same user id on every phone).
 *
 * The sheet needs the screen in front, so [currentActivity] gives the activity that is showing.
 */
class GoogleAuthRepository(
    private val context: Context,
    private val currentActivity: () -> Activity?,
    private val firebase: FirebaseAuth = FirebaseAuth.getInstance(),
) : AuthRepository {
    private val credentials = CredentialManager.create(context)

    override val user: Flow<User?> =
        callbackFlow {
            val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.toUser()) }
            firebase.addAuthStateListener(listener)
            awaitClose { firebase.removeAuthStateListener(listener) }
        }

    override suspend fun signIn(): Boolean {
        val activity = currentActivity() ?: return false
        return try {
            val idToken = idToken(activity, signInOption()) ?: return false
            firebase.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
            true
        } catch (_: GetCredentialCancellationException) {
            false // The person closed the sheet: stay on the welcome screen.
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google account on this phone", e)
            false
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Google sign-in failed: ${e.type}", e)
            false
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            // Firebase rejected the token (wrong SHA-1, no network, ...). Stay on welcome.
            Log.w(TAG, "Firebase sign-in failed", e)
            false
        }
    }

    override suspend fun signOut() {
        firebase.signOut()
        credentials.clearCredentialState(ClearCredentialStateRequest())
    }

    /**
     * Google confirms the signed-in person again, so Firebase lets the account be deleted.
     * Quietly with the account already on the phone, else with the account picker.
     * False if the person closed Google's sheet; any other failure throws.
     */
    suspend fun confirmAccount(): Boolean {
        try {
            val user = checkNotNull(firebase.currentUser) { "Not signed in" }
            val activity = checkNotNull(currentActivity()) { "No screen to show Google's sheet on" }
            val quiet =
                GetGoogleIdOption
                    .Builder()
                    .setServerClientId(context.getString(R.string.default_web_client_id))
                    .setFilterByAuthorizedAccounts(true)
                    .setAutoSelectEnabled(true)
                    .build()
            val idToken =
                try {
                    idToken(activity, quiet)
                } catch (_: NoCredentialException) {
                    idToken(activity, signInOption())
                }
            user.reauthenticate(GoogleAuthProvider.getCredential(checkNotNull(idToken), null)).await()
            return true
        } catch (_: GetCredentialCancellationException) {
            return false
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            Log.w(TAG, "Confirming the account failed", e)
            throw e
        }
    }

    /** Deletes the Firebase account, then forgets the Google account choice like [signOut]. */
    suspend fun deleteUser() {
        checkNotNull(firebase.currentUser).delete().await()
        // The account is gone now: failing here must not report the delete as failed.
        try {
            credentials.clearCredentialState(ClearCredentialStateRequest())
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            Log.w(TAG, "Forgetting the Google account failed", e)
        }
    }

    private fun signInOption() =
        GetSignInWithGoogleOption.Builder(context.getString(R.string.default_web_client_id)).build()

    /** Shows Google's sheet for [option] and returns the Google ID token, or null if it isn't one. */
    private suspend fun idToken(
        activity: Activity,
        option: CredentialOption,
    ): String? {
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return googleIdToken(credentials.getCredential(activity, request).credential)
    }

    private companion object {
        const val TAG = "GoogleAuth"
    }
}

/** The Google ID token inside a Credential Manager result, or null if it isn't a Google credential. */
internal fun googleIdToken(credential: Credential): String? =
    if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        GoogleIdTokenCredential.createFrom(credential.data).idToken
    } else {
        null
    }

internal fun FirebaseUser.toUser() =
    User(
        id = uid,
        name = displayName.orEmpty(),
        email = email.orEmpty(),
        photoUrl = photoUrl?.toString(),
    )
