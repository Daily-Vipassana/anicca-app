package com.dalmia.anicca.ui.progress

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.testing.FakeSittingRepository
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class ProgressScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val navigator = FakeNavigator()

    // The fake clock is Monday 14 Dec 2026, 11:30 AM in Bengaluru.
    private val withSittings =
        listOf(
            // Monday 6:00 AM, 1 hour
            Sitting("a", Instant.parse("2026-12-14T00:30:00Z"), 3_600, SittingSource.PLAYER),
            // Monday 10:30 AM, 1 hour 2 minutes, added by hand
            Sitting("b", Instant.parse("2026-12-14T05:00:00Z"), 3_720, SittingSource.MANUAL),
            // Last Thursday, 1 hour
            Sitting("c", Instant.parse("2026-12-10T00:30:00Z"), 3_600, SittingSource.PLAYER),
        )

    // Robolectric's default screen is small, so cards lower down are scrolled into view first.
    private fun show(sittings: List<Sitting>) {
        val repo = FakeSittingRepository().apply { all.value = sittings }
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides FakeAppContainer(sittings = repo)) {
                AniccaTheme { ProgressRoute(navigator) }
            }
        }
    }

    @Test
    fun `shows the three cards with their labels`() {
        show(withSittings)

        compose.onNodeWithText("This week").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Last 12 weeks").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Hours a week").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("All time").performScrollTo().assertIsDisplayed()
        compose.onAllNodesWithText("Time").assertCountEquals(2)
        compose.onAllNodesWithText("Sittings").assertCountEquals(2)
        compose.onNodeWithText("Days").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Average").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `shows this week's time, sittings and days`() {
        show(withSittings)

        compose.onNodeWithText("2h 2m").assertIsDisplayed()
        compose.onNodeWithText("2").assertIsDisplayed()
        compose.onNodeWithText("1").assertIsDisplayed()
    }

    @Test
    fun `shows all time total, sittings and average`() {
        show(withSittings)

        compose.onNodeWithText("3h 2m").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("3").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("1h 0m").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `draws eleven past weeks and this week as bars`() {
        show(withSittings)

        compose.onAllNodesWithTag(TAG_BAR_PAST).assertCountEquals(11)
        compose.onAllNodesWithTag(TAG_BAR_CURRENT).assertCountEquals(1)
    }

    @Test
    fun `labels the chart with its months`() {
        show(withSittings)

        compose.onNodeWithText("Sep").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Oct").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Nov").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Dec").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `with no sittings shows zeros and an empty chart`() {
        show(emptyList())

        compose.onAllNodesWithText("0s").assertCountEquals(3)
        compose.onAllNodesWithText("0").assertCountEquals(3)
        compose.onAllNodesWithTag(TAG_BAR_PAST).assertCountEquals(11)
        compose.onAllNodesWithTag(TAG_BAR_CURRENT).assertCountEquals(1)
    }

    @Test
    fun `tapping Home goes home`() {
        show(withSittings)

        compose.onNodeWithText("Home").performClick()

        assertThat(navigator.visited).containsExactly("home")
    }

    @Test
    fun `tapping Sit opens Sit`() {
        show(withSittings)

        compose.onNodeWithText("Sit").performClick()

        assertThat(navigator.visited).containsExactly("sit")
    }

    @Test
    fun `tapping Progress while on Progress does nothing`() {
        show(withSittings)

        compose.onAllNodesWithText("Progress")[1].performClick()

        assertThat(navigator.visited).isEmpty()
    }
}
