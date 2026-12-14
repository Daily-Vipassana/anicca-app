package com.dalmia.anicca.ui.welcome

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.ui.nav.AppNavigator
import kotlinx.coroutines.launch

/** Placeholder until the welcome screen is built: one button that signs in. */
@Composable
fun WelcomeRoute(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
) {
    val auth = LocalAppContainer.current.auth
    val scope = rememberCoroutineScope()
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Button(onClick = { scope.launch { if (auth.signIn()) navigator.home() } }) {
            Text("Continue with Google")
        }
    }
}
