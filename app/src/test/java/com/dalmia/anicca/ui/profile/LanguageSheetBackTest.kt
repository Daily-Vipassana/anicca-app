package com.dalmia.anicca.ui.profile

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class LanguageSheetBackTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the back button closes the language sheet and stays on Profile`() {
        val navigator = FakeNavigator()
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides FakeAppContainer()) {
                AniccaTheme { ProfileRoute(navigator) }
            }
        }
        compose.onNodeWithContentDescription("Change language").performClick()
        compose.onNodeWithText("Search").assertIsDisplayed()

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()

        compose.onNodeWithText("Search").assertDoesNotExist()
        compose.onNodeWithText("Reminders").assertIsDisplayed()
        assertThat(navigator.visited).isEmpty()
    }
}
