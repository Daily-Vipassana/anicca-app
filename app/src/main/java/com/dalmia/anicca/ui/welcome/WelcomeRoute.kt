package com.dalmia.anicca.ui.welcome

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.ui.nav.AppNavigator
import kotlinx.coroutines.launch

/** Welcome: Google sign-in is the only way in. On success, Home. If the person backs out, stay. */
@Composable
fun WelcomeRoute(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
) {
    val auth = LocalAppContainer.current.auth
    val scope = rememberCoroutineScope()
    var signingIn by remember { mutableStateOf(false) }

    WelcomeScreen(
        signingIn = signingIn,
        onContinue = {
            signingIn = true
            scope.launch {
                val done = auth.signIn()
                signingIn = false
                if (done) navigator.home()
            }
        },
        modifier = modifier,
    )
}
