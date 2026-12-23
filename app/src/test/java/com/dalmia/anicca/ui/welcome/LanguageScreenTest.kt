package com.dalmia.anicca.ui.welcome

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.language_title
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.testing.appStringsIn
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class LanguageScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val selectableRows = SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)

    private fun showScreen(selected: String = "en") {
        compose.setContent {
            var picked by remember { mutableStateOf(selected) }
            AniccaTheme { LanguageScreen(selected = picked, onPick = { picked = it }, onContinue = {}) }
        }
    }

    @Test
    @Config(qualifiers = "hi")
    fun `the phone's language is ticked and first in the list`() {
        val container = FakeAppContainer()
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme { LanguageRoute(FakeNavigator()) }
            }
        }

        // The phone is in Hindi, so the heading is the Hindi one
        compose
            .onNodeWithText(
                appStringsIn("hi").getString(Res.string.language_title),
            ).assertIsDisplayed()
        compose.onNodeWithText("Choose your language").assertDoesNotExist()
        compose.onAllNodes(selectableRows)[0].assert(hasText("Hindi")).assertIsSelected()
        compose.onAllNodes(selectableRows)[1].assert(hasText("Assamese")).assertIsNotSelected()
    }

    @Test
    fun `each row shows the language's own name and its English name`() {
        showScreen(selected = "hi")

        compose.onNodeWithText("हिन्दी").assertIsDisplayed()
        compose.onNodeWithText("Hindi").assertIsDisplayed()
    }

    @Test
    fun `tapping a language ticks it and keeps the list in place`() {
        showScreen()

        compose.onNodeWithText("Bengali").performClick()

        compose.onNodeWithText("Bengali").assertIsSelected()
        compose.onNodeWithText("English").assertIsNotSelected()
        compose.onAllNodes(selectableRows)[0].assert(hasText("English"))
    }

    @Test
    fun `search narrows the list to names that start with the text`() {
        showScreen()

        compose.onNode(hasSetTextAction()).performTextInput("hin")

        compose.onNodeWithText("Hindi").assertIsDisplayed()
        compose.onNodeWithText("English").assertDoesNotExist()
        compose.onNodeWithText("Bengali").assertDoesNotExist()
    }

    @Test
    fun `search matches the language's own name too`() {
        showScreen()

        compose.onNode(hasSetTextAction()).performTextInput("தமி")

        compose.onNodeWithText("Tamil").assertIsDisplayed()
        compose.onNodeWithText("English").assertDoesNotExist()
    }

    @Test
    fun `a search with no match says so, and clearing it brings the list back`() {
        showScreen()

        compose.onNode(hasSetTextAction()).performTextInput("xyz")
        compose.onNodeWithText("No language found").assertIsDisplayed()

        compose.onNodeWithContentDescription("Clear search").performClick()
        compose.onNodeWithText("No language found").assertDoesNotExist()
        compose.onNodeWithText("English").assertIsDisplayed()
    }

    @Test
    fun `continue saves the ticked language, then opens Home`() {
        val container = FakeAppContainer()
        val navigator = FakeNavigator()
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme { LanguageRoute(navigator) }
            }
        }

        compose.onNodeWithText("Bengali").performClick()
        assertThat(navigator.visited).isEmpty()
        compose.onNodeWithText("Continue").performClick()
        compose.waitForIdle()

        assertThat(container.themeSettings.pickedLanguage.value).isEqualTo("bn")
        assertThat(navigator.visited).containsExactly("home")
    }
}
