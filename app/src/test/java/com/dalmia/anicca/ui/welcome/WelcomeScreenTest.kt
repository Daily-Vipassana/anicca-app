package com.dalmia.anicca.ui.welcome

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeAuthRepository
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WelcomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private fun showRoute(
        auth: FakeAuthRepository,
        navigator: FakeNavigator,
    ) {
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides FakeAppContainer(auth = auth)) {
                AniccaTheme { WelcomeRoute(navigator) }
            }
        }
    }

    @Test
    fun `shows the name, tagline, button and disclaimer`() {
        compose.setContent { AniccaTheme { WelcomeScreen(signingIn = false, onContinue = {}) } }

        compose.onNodeWithText("Anicca").assertIsDisplayed()
        compose.onNodeWithText("Keep your Vipassana practice alive").assertIsDisplayed()
        compose.onNodeWithText("Continue with Google").assertIsDisplayed()
        compose
            .onNodeWithText(
                "This is an unofficial app, not affiliated with Dhamma.org or the Vipassana Research Institute",
            ).assertIsDisplayed()
    }

    @Test
    fun `the button can't be tapped twice while signing in`() {
        compose.setContent { AniccaTheme { WelcomeScreen(signingIn = true, onContinue = {}) } }

        compose.onNodeWithText("Continue with Google").assertIsNotEnabled()
    }

    @Test
    fun `continuing with Google signs in and opens Home`() {
        val auth = FakeAuthRepository(signInSucceeds = true)
        val navigator = FakeNavigator()
        showRoute(auth, navigator)

        compose.onNodeWithText("Continue with Google").performClick()
        compose.waitForIdle()

        assertThat(auth.signInCalls).isEqualTo(1)
        assertThat(navigator.visited).containsExactly("home")
    }

    @Test
    fun `backing out of the Google sheet stays on welcome`() {
        val auth = FakeAuthRepository(signInSucceeds = false)
        val navigator = FakeNavigator()
        showRoute(auth, navigator)

        compose.onNodeWithText("Continue with Google").performClick()
        compose.waitForIdle()

        assertThat(navigator.visited).isEmpty()
        compose.onNodeWithText("Continue with Google").assertIsDisplayed()
    }
}
