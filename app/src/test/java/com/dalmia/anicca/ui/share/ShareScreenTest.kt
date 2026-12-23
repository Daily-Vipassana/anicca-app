package com.dalmia.anicca.ui.share

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.Achievement
import com.dalmia.anicca.domain.AchievementKind
import com.dalmia.anicca.domain.AppEvent
import com.dalmia.anicca.domain.PartOfDay
import com.dalmia.anicca.domain.ShareImage
import com.dalmia.anicca.domain.ShareTheme
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.testing.TestClock
import com.dalmia.anicca.ui.achievements.AchievementTags
import com.dalmia.anicca.ui.common.STREAK_BANNER_TAG
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowToast

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h844dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val zone = TimeZoneContext.System.get("Asia/Kolkata")
    private val clock =
        TestClock(LocalDateTime.parse("2026-12-18T09:00").toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE), zone)
    private val container = FakeAppContainer(clock = clock)
    private val navigator = FakeNavigator()
    private val sharer = FakeImageSharer()

    private fun show(
        id: String = "today",
        local: String = "2026-12-18T06:02",
    ) {
        container.sittings.all.value =
            listOf(
                Sitting(
                    id = "today",
                    startedAt = LocalDateTime.parse(local).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE),
                    timeSatSeconds = 30 * 60 + 52,
                    source = SittingSource.PLAYER,
                ),
            )
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme { ShareRoute(navigator, id, sharer = sharer) }
            }
        }
        compose.waitForIdle()
        // Robolectric only draws when asked; drawing records the card for the image.
        if (id == "today") compose.onNodeWithTag(ShareTags.CARD).captureToImage()
    }

    @Test
    fun `the image shows the headline, time, achievements, streak banner and app name`() {
        show()

        compose.onNodeWithText("Morning Vipassana").assertIsDisplayed()
        compose.onNodeWithText("30m").assertIsDisplayed()
        compose.onNodeWithText("1 week streak").assertIsDisplayed()
        compose.onNodeWithText("Achievements").assertIsDisplayed()
        compose.onNodeWithText("First sitting").assertIsDisplayed()
        compose.onNodeWithText("Anicca").assertIsDisplayed()
    }

    /** Shows the card itself with [achievements], so the test does not depend on the achievement rules. */
    private fun showCard(
        achievements: List<Achievement>,
        streakWeeks: Int? = 6,
    ) {
        val image = ShareImage(ShareTheme.DAWN, PartOfDay.MORNING, 65 * 60L, achievements, streakWeeks)
        compose.setContent { AniccaTheme { ShareCard(image, Modifier.testTag(ShareTags.CARD)) } }
    }

    /** True when [node] is drawn fully inside the card, not cut off at its bottom edge. */
    private fun insideCard(node: SemanticsNodeInteraction) {
        val card = compose.onNodeWithTag(ShareTags.CARD).getUnclippedBoundsInRoot()
        val bounds = node.assertIsDisplayed().getUnclippedBoundsInRoot()
        assertThat(bounds.bottom).isAtMost(card.bottom)
        assertThat(bounds.right).isAtMost(card.right)
    }

    @Test
    fun `five achievements fit on the image as three badges and +2`() {
        showCard(
            listOf(
                Achievement(AchievementKind.LONGEST_MONTH),
                Achievement(AchievementKind.LONGEST_YEAR),
                Achievement(AchievementKind.FIRST_HOUR),
                Achievement(AchievementKind.HOURS_100),
                Achievement(AchievementKind.MONTHS_3),
            ),
        )

        compose.onAllNodesWithTag(AchievementTags.BADGE).assertCountEquals(3)
        insideCard(compose.onNodeWithText("+2"))
        insideCard(compose.onNodeWithContentDescription("5 achievements"))
        compose.onNodeWithText("6 week streak").assertIsDisplayed()
        compose.onNodeWithText("1h 5m").assertIsDisplayed()
    }

    @Test
    fun `one achievement with a long name fits on the image`() {
        showCard(listOf(Achievement(AchievementKind.LONGEST_VIPASSANA_MONTH)))

        insideCard(compose.onNodeWithText("Longest Vipassana this month"))
        compose.onNodeWithText("Morning Vipassana").assertIsDisplayed()
    }

    @Test
    fun `an image with no achievements has no Achievements part`() {
        showCard(emptyList())

        compose.onNodeWithText("Achievements").assertDoesNotExist()
        compose.onAllNodesWithTag(AchievementTags.BADGE).assertCountEquals(0)
    }

    @Test
    fun `the streak banner runs along the bottom edge of the image`() {
        showCard(listOf(Achievement(AchievementKind.LONGEST_MONTH)), streakWeeks = 10)

        val card = compose.onNodeWithTag(ShareTags.CARD).getUnclippedBoundsInRoot()
        val banner = compose.onNodeWithTag(STREAK_BANNER_TAG).assertIsDisplayed().getUnclippedBoundsInRoot()
        compose.onNodeWithText("10 week streak").assertIsDisplayed()
        insideCard(compose.onNodeWithText("Longest sitting this month"))
        assertThat(banner.bottom).isEqualTo(card.bottom)
        assertThat(banner.left).isEqualTo(card.left)
        assertThat(banner.right).isEqualTo(card.right)
    }

    @Test
    fun `an image with no streak has no banner`() {
        showCard(emptyList(), streakWeeks = null)

        compose.onNodeWithTag(STREAK_BANNER_TAG).assertDoesNotExist()
    }

    @Test
    fun `an evening sitting shares as Evening Vipassana`() {
        show(local = "2026-12-17T19:30")

        compose.onNodeWithText("Evening Vipassana").assertIsDisplayed()
    }

    @Test
    fun `there is one image and no Story or Post choice`() {
        show()

        compose.onNodeWithText("Story").assertDoesNotExist()
        compose.onNodeWithText("Post").assertDoesNotExist()
        compose.onNodeWithTag(ShareTags.CARD).assertWidthIsEqualTo(320.dp).assertHeightIsEqualTo(400.dp)
    }

    @Test
    fun `Share sends the card image`() {
        show()

        compose.onNode(hasText("Share") and hasClickAction()).performClick()
        compose.waitForIdle()

        assertThat(sharer.shared).hasSize(1)
        assertThat(sharer.saved).isEmpty()
        assertThat(container.analytics.logged).containsExactly(AppEvent.SITTING_SHARED to null)
    }

    @Test
    fun `Save image saves the card image`() {
        show()

        compose.onNodeWithText("Save image").performClick()
        compose.waitForIdle()

        assertThat(sharer.saved).hasSize(1)
        assertThat(sharer.shared).isEmpty()
        assertThat(ShadowToast.getTextOfLatestToast()).isEqualTo("Saved to Gallery")
    }

    @Test
    fun `the shared image is 1080 by 1350`() {
        show()

        compose.onNode(hasText("Share") and hasClickAction()).performClick()
        compose.waitForIdle()

        val image = sharer.shared.single()
        assertThat(image.width).isEqualTo(1080)
        assertThat(image.height).isEqualTo(1350)
    }

    @Test
    fun `Close goes back to the sitting`() {
        show()

        compose.onNodeWithContentDescription("Close").performClick()

        assertThat(navigator.visited).containsExactly("back")
    }

    @Test
    fun `a sitting that no longer exists goes home`() {
        show(id = "deleted")

        assertThat(navigator.visited).containsExactly("home")
    }
}

private class FakeImageSharer : ImageSharer {
    val shared = mutableListOf<ImageBitmap>()
    val saved = mutableListOf<ImageBitmap>()

    override suspend fun share(image: ImageBitmap) {
        shared += image
    }

    override suspend fun save(image: ImageBitmap): Boolean {
        saved += image
        return true
    }
}
