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
internal const val FAILED_MESSAGE_MILLIS = 4_000L

/**
 * Welcome: Google sign-in is the only way in. On success, Home, or first the language screen when the
 * account has no language saved. If the person closes Google's sheet, stay.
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
    var signingIn by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var choosingLanguage by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(failed) {
        if (failed) {
            delay(FAILED_MESSAGE_MILLIS)
            failed = false
        }
    }

    if (choosingLanguage) {
        LanguageRoute(navigator, modifier)
        return
    }

    WelcomeScreen(
        signingIn = signingIn,
        failed = failed,
        onContinue = {
            signingIn = true
            failed = false
            scope.launch {
                when (auth.signIn()) {
                    // The spinner stays until Home replaces this screen. On a new phone, the
                    // account's settings arrive first, so Home opens with the right tips and theme.
                    SignInResult.SignedIn -> {
                        container.settingsSync.awaitLoaded()
                        if (container.themeSettings.language().first() != null) {
                            navigator.home()
                        } else {
                            choosingLanguage = true
                        }
                    }

                    SignInResult.Cancelled -> {
                        signingIn = false
                    }

                    SignInResult.Failed -> {
                        signingIn = false
                        failed = true
                    }
                }
            }
        },
        modifier = modifier,
    )
}
