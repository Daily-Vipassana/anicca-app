package com.dalmia.anicca.ui.nav

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.ui.add.AddRoute
import com.dalmia.anicca.ui.sitting.SittingRoute
import com.dalmia.anicca.ui.theme.AniccaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Home → + → Save, with the real navigation, so the phone's back button is the real one. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h844dp")
class AddThenSittingTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val container = FakeAppContainer()

    private fun openAddFromHomeAndSave() {
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme {
                    val controller = rememberNavController()
                    val navigator = remember(controller) { NavControllerNavigator(controller) }
                    NavHost(controller, startDestination = Routes.HOME) {
                        composable(Routes.HOME) { Text("Home screen") }
                        composable(Routes.ADD) { AddRoute(navigator) }
                        composable(Routes.SITTING) { SittingRoute(navigator, it.arguments?.getString("id").orEmpty()) }
                    }
                    LaunchedEffect(Unit) { navigator.add() }
                }
            }
        }
        compose.onNodeWithText("Add a sitting").assertIsDisplayed()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
    }

    @Test
    fun `Save opens the screen of the new sitting`() {
        openAddFromHomeAndSave()

        compose.onNodeWithText("Done").assertIsDisplayed()
        compose.onNodeWithText("Share").assertIsDisplayed()
    }

    @Test
    fun `Done on the new sitting goes home`() {
        openAddFromHomeAndSave()

        compose.onNodeWithText("Done").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Home screen").assertIsDisplayed()
    }

    @Test
    fun `the phone's back button on the new sitting goes home, not back to the form`() {
        openAddFromHomeAndSave()
        compose.onNodeWithText("Done").assertIsDisplayed()

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()

        compose.onNodeWithText("Home screen").assertIsDisplayed()
    }
}
