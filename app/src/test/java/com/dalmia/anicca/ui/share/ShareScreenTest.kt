package com.dalmia.anicca.ui.share

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h844dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val zone = ZoneId.of("Asia/Kolkata")
    private val clock = Clock.fixed(LocalDateTime.parse("2026-12-18T09:00").atZone(zone).toInstant(), zone)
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
                    startedAt = LocalDateTime.parse(local).atZone(zone).toInstant(),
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
    fun `the card shows the title, time, streak and app name`() {
        show()

        compose.onNodeWithText("Morning Sitting").assertIsDisplayed()
        compose.onNodeWithText("Time").assertIsDisplayed()
        compose.onNodeWithText("30m 52s").assertIsDisplayed()
        compose.onNodeWithText("1 week streak").assertIsDisplayed()
        compose.onNodeWithText("Anicca").assertIsDisplayed()
    }

    @Test
    fun `an evening sitting shares as Evening Sitting`() {
        show(local = "2026-12-17T19:30")

        compose.onNodeWithText("Evening Sitting").assertIsDisplayed()
    }

    @Test
    fun `Story is picked first and the card is tall`() {
        show()

        compose.onNodeWithText("Story").assertIsSelected()
        compose.onNodeWithTag(ShareTags.CARD).assertWidthIsEqualTo(252.dp).assertHeightIsEqualTo(448.dp)
    }

    @Test
    fun `Post makes the card square`() {
        show()

        compose.onNodeWithText("Post").performClick()

        compose.onNodeWithText("Post").assertIsSelected()
        compose.onNodeWithTag(ShareTags.CARD).assertWidthIsEqualTo(320.dp).assertHeightIsEqualTo(320.dp)
    }

    @Test
    fun `Share sends the card image`() {
        show()

        compose.onNode(hasText("Share") and hasClickAction()).performClick()
        compose.waitForIdle()

        assertThat(sharer.shared).hasSize(1)
        assertThat(sharer.saved).isEmpty()
    }

    @Test
    fun `Save image saves the card image`() {
        show()

        compose.onNodeWithText("Save image").performClick()
        compose.waitForIdle()

        assertThat(sharer.saved).hasSize(1)
        assertThat(sharer.shared).isEmpty()
    }

    @Test
    fun `the shared image is 1080 wide and keeps the card's shape`() {
        show()

        compose.onNodeWithText("Post").performClick()
        compose.onNodeWithTag(ShareTags.CARD).captureToImage()
        compose.onNode(hasText("Share") and hasClickAction()).performClick()
        compose.waitForIdle()

        val image = sharer.shared.single()
        assertThat(image.width).isEqualTo(1080)
        assertThat(image.height).isEqualTo(1080)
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
    val shared = mutableListOf<Bitmap>()
    val saved = mutableListOf<Bitmap>()

    override suspend fun share(image: Bitmap) {
        shared += image
    }

    override suspend fun save(image: Bitmap): Boolean {
        saved += image
        return true
    }
}
