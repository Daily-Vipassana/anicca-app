package com.dalmia.vipassana.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Template for every screen: one behaviour test plus screenshots on each device configuration.
 * Replace with real screens from slice 1 onwards.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlaceholderScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `shows the tagline`() {
        compose.setContent { PlaceholderScreen() }
        compose.onNodeWithText("Keep your Vipassana practice alive").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = ScreenshotDevices.SMALL_PHONE)
    fun `screenshot small phone`() {
        compose.setContent { PlaceholderScreen() }
        compose.onRoot().captureRoboImage("src/test/screenshots/placeholder_small.png")
    }

    @Test
    @Config(qualifiers = ScreenshotDevices.LARGE_PHONE)
    fun `screenshot large phone`() {
        compose.setContent { PlaceholderScreen() }
        compose.onRoot().captureRoboImage("src/test/screenshots/placeholder_large.png")
    }

    @Test
    @Config(qualifiers = ScreenshotDevices.DEFAULT_PHONE)
    fun `screenshot large font`() {
        RuntimeEnvironment.setFontScale(ScreenshotDevices.LARGE_FONT_SCALE)
        compose.setContent { PlaceholderScreen() }
        compose.onRoot().captureRoboImage("src/test/screenshots/placeholder_font130.png")
    }
}
