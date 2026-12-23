@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.dalmia.anicca.data

import com.dalmia.anicca.domain.AuthRepository
import com.dalmia.anicca.domain.SignInResult
import com.dalmia.anicca.domain.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.app
import dev.gitlive.firebase.crashlytics.crashlytics
import dev.gitlive.firebase.ios
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import platform.Foundation.NSError
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import swiftPMImport.anicca.shared.GIDConfiguration
import swiftPMImport.anicca.shared.GIDGoogleUser
import swiftPMImport.anicca.shared.GIDSignIn
import swiftPMImport.anicca.shared.GIDSignInResult
import swiftPMImport.anicca.shared.kGIDSignInErrorCodeCanceled
import swiftPMImport.anicca.shared.kGIDSignInErrorDomain
import swiftPMImport.dev.gitlive.firebase.auth.FIRAuth
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Google and Apple sign-in through Firebase Auth, on the iPhone. Apple's sheet is in IosAppleSignIn.kt.
 *
 * 1. Google's sign-in page (GIDSignIn) opens over the app and returns a Google ID token and access token.
 * 2. Firebase Auth turns them into a Firebase user, the same user id as on Android.
 *
 * Google sends the person back to the app through the URL scheme in Info.plist; Swift passes that URL to
 * [handleSignInUrl].
 */
class IosGoogleAuth(
    private val firebase: FirebaseAuth = FirebaseAuth.getInstance(),
) : AuthRepository {
    override val user: Flow<User?> =
        callbackFlow {
            val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.toUser()) }
            firebase.addAuthStateListener(listener)
            awaitClose { firebase.removeAuthStateListener(listener) }
        }

    override suspend fun signIn(): SignInResult =
        signInWith {
            firebase.signInWithCredential(googleCredential(showPicker())).await()
        }

    override val offersApple = true

    override suspend fun signInWithApple(): SignInResult =
        signInWith {
            val apple = askApple()
            val user = checkNotNull(firebase.signInWithCredential(apple.credential).await().user)
            // Apple gives the name only once, and Firebase does not keep it on its own.
            if (user.displayName.isNullOrBlank() && apple.name != null) {
                user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(apple.name).build()).await()
                user.reload().await()
            }
        }

    private suspend fun signInWith(signIn: suspend () -> Unit): SignInResult =
        try {
            signIn()
            SignInResult.SignedIn
        } catch (_: SignInCancelled) {
            SignInResult.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            logWarning(TAG, "Sign-in failed", e)
            Firebase.crashlytics.recordException(e)
            SignInResult.Failed
        }

    override suspend fun signOut() {
        firebase.signOut()
        GIDSignIn.sharedInstance.signOut()
    }

    /** Set by [confirmAccount] for an Apple account, used by [deleteUser]. */
    private var appleCode: String? = null

    /**
     * Google or Apple confirms the signed-in person again, so Firebase lets the account be deleted.
     * Google quietly with the Google account already on the phone, else with Google's sign-in page.
     * Apple always with its sheet, which also gives the code to revoke the app's access.
     * False if the person closed the page; any other failure throws.
     */
    suspend fun confirmAccount(): Boolean {
        val user = checkNotNull(firebase.currentUser) { "Not signed in" }
        if (user.providerData.any { it.providerId == APPLE }) {
            val apple =
                try {
                    askApple()
                } catch (_: SignInCancelled) {
                    return false
                }
            user.reauthenticate(apple.credential).await()
            appleCode = apple.authorizationCode
            return true
        }
        val google =
            try {
                quietOrAsk(::quietUser, ::showPicker)
            } catch (_: SignInCancelled) {
                return false
            }
        user.reauthenticate(googleCredential(google)).await()
        return true
    }

    /**
     * For an Apple account, first stops Apple's sign-in for this app, as Apple asks of apps that delete
     * accounts. Then deletes the Firebase account, and forgets the Google account like [signOut].
     */
    suspend fun deleteUser() {
        appleCode?.let { revokeApple(it) }
        appleCode = null
        checkNotNull(firebase.currentUser).delete().await()
        GIDSignIn.sharedInstance.signOut()
    }

    /** A failure here does not stop the deletion: the person's data goes either way. */
    private suspend fun revokeApple(code: String) {
        val error =
            suspendCancellableCoroutine { cont ->
                FIRAuth.auth().revokeTokenWithAuthorizationCode(code) { error: NSError? -> cont.resume(error) }
            }
        if (error !=
            null
        ) {
            logWarning(TAG, "Revoking Apple sign-in failed", IllegalStateException(error.localizedDescription))
        }
    }

    private suspend fun showPicker(): GIDGoogleUser {
        configure()
        val screen = checkNotNull(topScreen()) { "No screen to show Google's page on" }
        return suspendCancellableCoroutine { cont ->
            GIDSignIn.sharedInstance.signInWithPresentingViewController(
                screen,
            ) { result: GIDSignInResult?, error: NSError? ->
                cont.finish(result?.user, error)
            }
        }
    }

    /** The Google account already signed in on this phone, with fresh tokens, or null if there is none. */
    private suspend fun quietUser(): GIDGoogleUser? {
        configure()
        if (!GIDSignIn.sharedInstance.hasPreviousSignIn()) return null
        val restored =
            suspendCancellableCoroutine { cont ->
                GIDSignIn.sharedInstance.restorePreviousSignInWithCompletion { user: GIDGoogleUser?, error: NSError? ->
                    cont.finish(user, error)
                }
            }
        return suspendCancellableCoroutine { cont ->
            restored.refreshTokensIfNeededWithCompletion { user: GIDGoogleUser?, error: NSError? ->
                cont.finish(user, error)
            }
        }
    }

    private companion object {
        const val TAG = "IosGoogleAuth"
        const val APPLE = "apple.com"
    }
}

/** Passes Google's answer from the URL the app was opened with. True if it was Google's. */
fun handleSignInUrl(url: NSURL): Boolean = GIDSignIn.sharedInstance.handleURL(url)

/** The person closed Google's page themselves. */
internal class SignInCancelled : Exception()

/**
 * The account already signed in on this phone, or Google's page when there is none, or when it cannot be
 * used (access removed, password changed, sign-in expired). As on Android, the person can then pick again.
 * Closing Google's page is passed on as [SignInCancelled].
 */
internal suspend fun <T : Any> quietOrAsk(
    quiet: suspend () -> T?,
    ask: suspend () -> T,
): T {
    val found =
        try {
            quiet()
        } catch (e: SignInCancelled) {
            throw e
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            logWarning("IosGoogleAuth", "The saved Google sign-in could not be used", e)
            null
        }
    return found ?: ask()
}

/** Google's error for "the person closed the page". */
internal fun isCancelled(error: NSError): Boolean =
    error.domain == kGIDSignInErrorDomain && error.code == kGIDSignInErrorCodeCanceled

/** Ends a Google callback: the value, a [SignInCancelled], or the error itself. */
private fun <T : Any> CancellableContinuation<T>.finish(
    value: T?,
    error: NSError?,
) = when {
    value != null -> resume(value)
    error != null && isCancelled(error) -> resumeWithException(SignInCancelled())
    else -> resumeWithException(IllegalStateException(error?.localizedDescription ?: "No Google account"))
}

/** GIDSignIn takes the client id from the Firebase file (GoogleService-Info.plist). */
private fun configure() {
    if (GIDSignIn.sharedInstance.configuration != null) return
    val clientId = checkNotNull(Firebase.app.ios.options.clientID) { "No CLIENT_ID in the Firebase file" }
    GIDSignIn.sharedInstance.configuration = GIDConfiguration(clientID = clientId)
}

private fun googleCredential(user: GIDGoogleUser) =
    GoogleAuthProvider.getCredential(
        checkNotNull(user.idToken?.tokenString) { "No Google ID token" },
        user.accessToken.tokenString,
    )

/** The screen in front: the key window's top view controller. */
private fun topScreen(): UIViewController? {
    val window =
        UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .flatMap { it.windows.filterIsInstance<UIWindow>() }
            .firstOrNull { it.isKeyWindow() }
    var screen = window?.rootViewController
    while (screen?.presentedViewController != null) screen = screen.presentedViewController
    return screen
}

internal fun FirebaseUser.toUser() =
    User(
        id = uid,
        name = displayName.orEmpty(),
        email = email.orEmpty(),
        photoUrl = photoUrl?.toString(),
    )
