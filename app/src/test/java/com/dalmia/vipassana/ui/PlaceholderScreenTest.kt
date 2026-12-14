package com.dalmia.vipassana.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Template for every screen: Compose UI tests that check what the screen shows and does. */
@RunWith(AndroidJUnit4::class)
class PlaceholderScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `shows the tagline`() {
        compose.setContent { PlaceholderScreen() }
        compose.onNodeWithText("Keep your Vipassana practice alive").assertIsDisplayed()
    }
}
