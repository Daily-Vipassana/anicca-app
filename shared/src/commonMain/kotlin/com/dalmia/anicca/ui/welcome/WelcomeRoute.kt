package com.dalmia.anicca.ui.welcome

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.SignInResult
import com.dalmia.anicca.ui.nav.AppNavigator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** How long "Could not sign in, try again" stays at the top. */
const val FAILED_MESSAGE_MILLIS = 4_000L

/**
 * Welcome: Google sign-in, and on iPhone also Apple sign-in. On success, Home, or first the language screen when the
 * account has no language saved. If the person closes Google's or Apple's sheet, stay.
 * If sign-in fails, stay and say so at the top for a few seconds.
 */
@Composable
fun WelcomeRoute(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
) {
    val container = LocalAppContainer.current
    val auth = container.auth
    val scope = rememberCoroutineScope()
    var signingIn by remember { mutableStateOf<SignInWay?>(null) }
    var failed by remember { mutableStateOf(false) }
    var choosingLanguage by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(failed) {
        if (failed) {
            delay(FAILED_MESSAGE_MILLIS)
            failed = false
        }
    }

    // Home, or the language screen when the account has none saved, once the account's settings are in.
    suspend fun openApp() {
        container.settingsSync.awaitLoaded()
        if (container.themeSettings.language().first() != null) {
            navigator.home()
        } else {
            choosingLanguage = true
        }
    }

    // The account's language arriving after sign-in restarts the app in it, back on this screen,
    // and stops the sign-in below before it opens Home. Already signed in here means that happened.
    LaunchedEffect(Unit) {
        if (auth.user.first() != null) {
            signingIn = SignInWay.Google
            openApp()
        }
    }

    if (choosingLanguage) {
        LanguageRoute(navigator, modifier)
        return
    }

    fun signIn(way: SignInWay) {
        signingIn = way
        failed = false
        scope.launch {
            val result = if (way == SignInWay.Apple) auth.signInWithApple() else auth.signIn()
            when (result) {
                // The spinner stays until Home replaces this screen. On a new phone, the
                // account's settings arrive first, so Home opens with the right tips and theme.
                SignInResult.SignedIn -> {
                    openApp()
                }

                SignInResult.Cancelled -> {
                    signingIn = null
                }

                SignInResult.Failed -> {
                    signingIn = null
                    failed = true
                }
            }
        }
    }

    WelcomeScreen(
        signingIn = signingIn,
        failed = failed,
        onContinue = { signIn(SignInWay.Google) },
        onApple = if (auth.offersApple) ({ signIn(SignInWay.Apple) }) else null,
        modifier = modifier,
    )
}
