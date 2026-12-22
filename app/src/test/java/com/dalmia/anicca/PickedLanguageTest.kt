package com.dalmia.anicca

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.core.os.LocaleListCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.welcome_tagline
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.appStringsIn
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Picking a language in the app (Profile, or right after sign-in) switches the screens' text at once. */
@RunWith(AndroidJUnit4::class)
// Android 12, where the app sets the language itself. On Android 13 and later the phone does it, which
// Robolectric does not copy: the screen never restarts there, with the old Android text as well.
@Config(application = PickedLanguageTest.TestApp::class, sdk = [32])
class PickedLanguageTest {
    class TestApp : AniccaApp() {
        override val container = FakeAppContainer()
    }

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @After
    fun followPhone() = AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())

    @Test
    fun `the screen shows the language picked in the app`() {
        compose.onNodeWithText("Keep your Vipassana practice alive").assertIsDisplayed()

        runBlocking {
            ApplicationProvider
                .getApplicationContext<TestApp>()
                .container.themeSettings
                .saveLanguage("hi")
        }
        compose.waitForIdle()

        compose.onNodeWithText(appStringsIn("hi").getString(Res.string.welcome_tagline)).assertIsDisplayed()
        compose.onNodeWithText("Keep your Vipassana practice alive").assertDoesNotExist()
    }
}
