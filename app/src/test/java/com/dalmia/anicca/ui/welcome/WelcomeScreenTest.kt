package com.dalmia.anicca.ui.welcome

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.SignInResult
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeAuthRepository
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.testing.FakeSettingsSync
import com.dalmia.anicca.testing.FakeThemeSettingsRepository
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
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
        settingsSync: FakeSettingsSync = FakeSettingsSync(),
        themeSettings: FakeThemeSettingsRepository =
            FakeThemeSettingsRepository().apply {
                pickedLanguage.value = "en"
            },
    ) {
        compose.setContent {
            CompositionLocalProvider(
                LocalAppContainer provides
                    FakeAppContainer(auth = auth, settingsSync = settingsSync, themeSettings = themeSettings),
            ) {
                AniccaTheme { WelcomeRoute(navigator) }
            }
        }
    }

    @Test
    fun `shows the name, tagline, button and disclaimer`() {
        compose.setContent { AniccaTheme { WelcomeScreen(signingIn = null, failed = false, onContinue = {}) } }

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
        compose.setContent {
            AniccaTheme {
                WelcomeScreen(
                    signingIn = SignInWay.Google,
                    failed = false,
                    onContinue = {},
                )
            }
        }

        compose.onNodeWithText("Continue with Google").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Signing in").assertIsDisplayed()
    }

    @Test
    fun `continuing with Google signs in and opens Home`() {
        val auth = FakeAuthRepository(SignInResult.SignedIn)
        val navigator = FakeNavigator()
        showRoute(auth, navigator)

        compose.onNodeWithText("Continue with Google").performClick()
        compose.waitForIdle()

        assertThat(auth.signInCalls).isEqualTo(1)
        assertThat(navigator.visited).containsExactly("home")
        compose.onNodeWithContentDescription("Signing in").assertIsDisplayed() // until Home replaces it
    }

    @Test
    fun `signing in with no language saved asks for one before Home`() {
        val navigator = FakeNavigator()
        showRoute(FakeAuthRepository(SignInResult.SignedIn), navigator, themeSettings = FakeThemeSettingsRepository())

        compose.onNodeWithText("Continue with Google").performClick()
        compose.waitForIdle()

        assertThat(navigator.visited).isEmpty()
        compose.onNodeWithText("Choose your language").assertIsDisplayed()
        compose.onNodeWithText("Continue").performClick()
        compose.waitForIdle()
        assertThat(navigator.visited).containsExactly("home")
    }

    @Test
    fun `after signing in, Home waits for the account's settings`() {
        val sync = FakeSettingsSync().apply { hold = CompletableDeferred() }
        val navigator = FakeNavigator()
        showRoute(FakeAuthRepository(SignInResult.SignedIn), navigator, sync)

        compose.onNodeWithText("Continue with Google").performClick()
        compose.waitForIdle()
        assertThat(sync.waits).isEqualTo(1)
        assertThat(navigator.visited).isEmpty()
        compose.onNodeWithContentDescription("Signing in").assertIsDisplayed()

        sync.hold?.complete(Unit)
        compose.waitForIdle()
        assertThat(navigator.visited).containsExactly("home")
    }

    @Test
    fun `when the account's language restarts the screen mid sign-in, Home still opens`() {
        val sync = FakeSettingsSync().apply { hold = CompletableDeferred() }
        val navigator = FakeNavigator()
        val container =
            FakeAppContainer(
                auth = FakeAuthRepository(SignInResult.SignedIn),
                settingsSync = sync,
                themeSettings = FakeThemeSettingsRepository().apply { pickedLanguage.value = "hi" },
            )
        val restarts = StateRestorationTester(compose)
        restarts.setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme { WelcomeRoute(navigator) }
            }
        }
        compose.onNodeWithText("Continue with Google").performClick()
        compose.waitForIdle()

        restarts.emulateSavedInstanceStateRestore()
        sync.hold?.complete(Unit)
        compose.waitForIdle()

        assertThat(navigator.visited).containsExactly("home")
    }

    @Test
    fun `backing out of the Google sheet stays on welcome`() {
        val auth = FakeAuthRepository(SignInResult.Cancelled)
        val navigator = FakeNavigator()
        showRoute(auth, navigator)

        compose.onNodeWithText("Continue with Google").performClick()
        compose.waitForIdle()

        assertThat(navigator.visited).isEmpty()
        compose.onNodeWithText("Continue with Google").assertIsDisplayed()
        compose.onNodeWithText("Could not sign in, try again").assertDoesNotExist()
        compose.onNodeWithContentDescription("Signing in").assertDoesNotExist()
    }

    @Test
    fun `a failed sign-in says so at the top for a few seconds`() {
        val navigator = FakeNavigator()
        showRoute(FakeAuthRepository(SignInResult.Failed), navigator)
        compose.mainClock.autoAdvance = false

        compose.onNodeWithText("Continue with Google").performClick()
        compose.mainClock.advanceTimeBy(FAILED_MESSAGE_MILLIS / 2)

        assertThat(navigator.visited).isEmpty()
        compose.onNodeWithText("Could not sign in, try again").assertIsDisplayed()
        compose.onNodeWithContentDescription("Signing in").assertDoesNotExist()

        compose.mainClock.advanceTimeBy(FAILED_MESSAGE_MILLIS)
        compose.onNodeWithText("Could not sign in, try again").assertDoesNotExist()
    }

    @Test
    fun `trying again hides the message`() {
        val auth = FakeAuthRepository(SignInResult.Failed)
        showRoute(auth, FakeNavigator())
        compose.onNodeWithText("Continue with Google").performClick()
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Could not sign in, try again").assertIsDisplayed()

        auth.signInResult = SignInResult.Cancelled
        compose.onNodeWithText("Continue with Google").performClick()
        compose.mainClock.advanceTimeByFrame()

        compose.onNodeWithText("Could not sign in, try again").assertDoesNotExist()
    }

    @Test
    fun `Android shows no Apple button`() {
        showRoute(FakeAuthRepository(), FakeNavigator())

        compose.onNodeWithText("Continue with Google").assertIsDisplayed()
        compose.onNodeWithText("Continue with Apple").assertDoesNotExist()
    }

    @Test
    fun `continuing with Apple signs in and opens Home`() {
        val auth = FakeAuthRepository(SignInResult.SignedIn, offersApple = true)
        val navigator = FakeNavigator()
        showRoute(auth, navigator)

        compose.onNodeWithText("Continue with Apple").performClick()
        compose.waitForIdle()

        assertThat(auth.appleSignInCalls).isEqualTo(1)
        assertThat(auth.signInCalls).isEqualTo(0)
        assertThat(navigator.visited).containsExactly("home")
    }

    @Test
    fun `while Apple signs in, both buttons wait and only Apple's shows the spinner`() {
        compose.setContent {
            AniccaTheme {
                WelcomeScreen(signingIn = SignInWay.Apple, failed = false, onContinue = {}, onApple = {})
            }
        }

        compose.onNodeWithText("Continue with Apple").assertIsNotEnabled()
        compose.onNodeWithText("Continue with Google").assertIsNotEnabled()
        compose.onAllNodesWithContentDescription("Signing in").assertCountEquals(1)
        compose
            .onNode(hasText("Continue with Apple") and hasAnyDescendant(hasContentDescription("Signing in")))
            .assertExists()
    }

    @Test
    fun `while Google signs in, the Apple button shows no spinner`() {
        compose.setContent {
            AniccaTheme {
                WelcomeScreen(signingIn = SignInWay.Google, failed = false, onContinue = {}, onApple = {})
            }
        }

        compose
            .onNode(hasText("Continue with Google") and hasAnyDescendant(hasContentDescription("Signing in")))
            .assertExists()
        compose.onAllNodesWithContentDescription("Signing in").assertCountEquals(1)
    }

    @Test
    fun `a failed Apple sign-in shows the same message, and closing Apple's sheet shows nothing`() {
        val auth = FakeAuthRepository(SignInResult.Failed, offersApple = true)
        showRoute(auth, FakeNavigator())

        compose.onNodeWithText("Continue with Apple").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Could not sign in, try again").assertIsDisplayed()

        auth.signInResult = SignInResult.Cancelled
        compose.onNodeWithText("Continue with Apple").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Could not sign in, try again").assertDoesNotExist()
        compose.onNodeWithText("Continue with Apple").assertIsEnabled()
    }
}
