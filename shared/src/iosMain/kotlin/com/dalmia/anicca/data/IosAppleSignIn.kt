@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.dalmia.anicca.data

import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.OAuthProvider
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.AuthenticationServices.ASAuthorization
import platform.AuthenticationServices.ASAuthorizationAppleIDCredential
import platform.AuthenticationServices.ASAuthorizationAppleIDProvider
import platform.AuthenticationServices.ASAuthorizationController
import platform.AuthenticationServices.ASAuthorizationControllerDelegateProtocol
import platform.AuthenticationServices.ASAuthorizationControllerPresentationContextProvidingProtocol
import platform.AuthenticationServices.ASAuthorizationErrorCanceled
import platform.AuthenticationServices.ASAuthorizationErrorDomain
import platform.AuthenticationServices.ASAuthorizationScopeEmail
import platform.AuthenticationServices.ASAuthorizationScopeFullName
import platform.AuthenticationServices.ASPresentationAnchor
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSPersonNameComponentsFormatter
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault
import platform.UIKit.UIApplication
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.darwin.NSObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** What Apple's sheet gives back, ready for Firebase. */
internal class AppleAnswer(
    val credential: AuthCredential,
    /** Lets Firebase revoke the app's access when the account is deleted, as Apple asks. */
    val authorizationCode: String?,
    /** Apple gives the name only the first time the person signs in to this app. */
    val name: String?,
)

/**
 * Opens Apple's sign-in sheet. Closing it is passed on as [SignInCancelled].
 *
 * A random nonce goes to Apple as its SHA-256 and to Firebase as is, so Firebase can tell the token was
 * made for this request.
 */
internal suspend fun askApple(): AppleAnswer {
    val nonce = randomNonce()
    val request =
        ASAuthorizationAppleIDProvider().createRequest().apply {
            setRequestedScopes(listOf(ASAuthorizationScopeFullName, ASAuthorizationScopeEmail))
            setNonce(sha256(nonce))
        }
    val apple =
        try {
            suspendCancellableCoroutine { cont ->
                val delegate = AppleSheet(cont).also { showing = it }
                ASAuthorizationController(listOf(request)).apply {
                    setDelegate(delegate)
                    setPresentationContextProvider(delegate)
                    performRequests()
                }
            }
        } finally {
            showing = null
        }
    val token = checkNotNull(apple.identityToken?.utf8()) { "No Apple ID token" }
    return AppleAnswer(
        credential = OAuthProvider.newCredentialBuilder("apple.com").setIdTokenWithRawNonce(token, nonce).build(),
        authorizationCode = apple.authorizationCode?.utf8(),
        name =
            apple.fullName
                ?.let { NSPersonNameComponentsFormatter.localizedStringFromPersonNameComponents(it, 0, 0u) }
                ?.takeIf { it.isNotBlank() },
    )
}

/** Apple's controller holds its delegate weakly, so the open sheet's delegate is kept here. */
private var showing: AppleSheet? = null

private class AppleSheet(
    private val cont: CancellableContinuation<ASAuthorizationAppleIDCredential>,
) : NSObject(),
    ASAuthorizationControllerDelegateProtocol,
    ASAuthorizationControllerPresentationContextProvidingProtocol {
    @ObjCSignatureOverride
    override fun authorizationController(
        controller: ASAuthorizationController,
        didCompleteWithAuthorization: ASAuthorization,
    ) {
        val apple = didCompleteWithAuthorization.credential as? ASAuthorizationAppleIDCredential
        if (apple != null) {
            cont.resume(apple)
        } else {
            cont.resumeWithException(IllegalStateException("Apple gave no Apple ID"))
        }
    }

    @ObjCSignatureOverride
    override fun authorizationController(
        controller: ASAuthorizationController,
        didCompleteWithError: NSError,
    ) {
        val closed =
            didCompleteWithError.domain == ASAuthorizationErrorDomain &&
                didCompleteWithError.code == ASAuthorizationErrorCanceled
        val error = if (closed) SignInCancelled() else IllegalStateException(didCompleteWithError.localizedDescription)
        cont.resumeWithException(error)
    }

    override fun presentationAnchorForAuthorizationController(
        controller: ASAuthorizationController,
    ): ASPresentationAnchor =
        UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .flatMap { it.windows.filterIsInstance<UIWindow>() }
            .firstOrNull { it.isKeyWindow() } ?: UIWindow()
}

private const val NONCE_BYTES = 32

/** 32 random bytes from the phone's secure source, as hex. */
internal fun randomNonce(): String {
    val bytes = UByteArray(NONCE_BYTES)
    val status = bytes.usePinned { SecRandomCopyBytes(kSecRandomDefault, NONCE_BYTES.toULong(), it.addressOf(0)) }
    check(status == errSecSuccess) { "No random bytes: $status" }
    return bytes.toHex()
}

/** The SHA-256 of [text], as lowercase hex, the way Apple expects the nonce. */
internal fun sha256(text: String): String {
    val bytes = text.encodeToByteArray()
    val digest = UByteArray(CC_SHA256_DIGEST_LENGTH)
    bytes.usePinned { input ->
        digest.usePinned { output ->
            CC_SHA256(input.addressOf(0), bytes.size.toUInt(), output.addressOf(0))
        }
    }
    return digest.toHex()
}

private fun UByteArray.toHex() = joinToString("") { it.toString(16).padStart(2, '0') }

private fun NSData.utf8(): String? = NSString.create(data = this, encoding = NSUTF8StringEncoding)?.toString()
