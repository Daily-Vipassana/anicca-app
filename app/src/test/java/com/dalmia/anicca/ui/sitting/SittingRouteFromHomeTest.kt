package com.dalmia.anicca.ui.sitting

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.ui.nav.AppNavigator
import com.dalmia.anicca.ui.nav.NavControllerNavigator
import com.dalmia.anicca.ui.nav.Routes
import com.dalmia.anicca.ui.nav.sittingScreen
import com.dalmia.anicca.ui.theme.AniccaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.time.Instant

/** The sitting screen opened through the real navigation: from a card on Home, or right after saving. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h844dp")
class SittingRouteFromHomeTest {
    @get:Rule
    val compose = createComposeRule()

    private val container = FakeAppContainer()

    private fun open(go: AppNavigator.() -> Unit) {
        container.sittings.all.value =
            listOf(Sitting("abc", Instant.parse("2026-12-14T00:30:00Z"), 3600, SittingSource.PLAYER))
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme {
                    val controller = rememberNavController()
                    val navigator = remember(controller) { NavControllerNavigator(controller) }
                    NavHost(controller, startDestination = Routes.HOME) {
                        composable(Routes.HOME) { Text("Home screen") }
                        sittingScreen(navigator)
                    }
                    LaunchedEffect(Unit) { navigator.go() }
                }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Done").assertIsDisplayed()
    }

    @Test
    fun `opened from Home, the sitting screen shows without petals`() {
        open { sitting("abc", petals = false) }

        compose.onNodeWithTag(SittingTags.PETALS).assertDoesNotExist()
    }

    @Test
    fun `opened right after saving, petals fall`() {
        open { sitting("abc") }

        compose.onNodeWithTag(SittingTags.PETALS).assertExists()
    }
}
