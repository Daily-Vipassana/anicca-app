package com.dalmia.anicca.ui.calendar

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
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
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h1000dp")
class CalendarScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val zone = ZoneId.of("Asia/Kolkata")

    /** Friday 18 December 2026, 9:00 AM. */
    private val clock = Clock.fixed(LocalDateTime.parse("2026-12-18T09:00").atZone(zone).toInstant(), zone)
    private val container = FakeAppContainer(clock = clock)
    private val navigator = FakeNavigator()

    private fun sitting(
        local: String,
        minutes: Long,
    ) = Sitting(
        id = local,
        startedAt = LocalDateTime.parse(local).atZone(zone).toInstant(),
        timeSatSeconds = minutes * 60,
        source = SittingSource.PLAYER,
    )

    private fun show(sittings: List<Sitting>) {
        container.sittings.all.value = sittings
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme { CalendarRoute(navigator) }
            }
        }
        compose.waitForIdle()
    }

    /**
     * This week and the two before it sat, then a gap, then one more week.
     * This Thursday has a morning and an evening, last Tuesday only an evening, the other Tuesdays only a morning.
     */
    private val sittings =
        listOf(
            sitting("2026-12-17T06:00", 121),
            sitting("2026-12-17T19:00", 10),
            sitting("2026-12-08T19:00", 60),
            sitting("2026-12-01T06:00", 60),
            sitting("2026-11-17T06:00", 60),
        )

    @Test
    fun `shows the streak and the day letters`() {
        show(sittings)

        // The 3 is in the fire; the words under it are read out with the number.
        compose.onNodeWithContentDescription("3 week streak").assertIsDisplayed()
        compose.onNodeWithText("3 week streak").assertDoesNotExist()
        compose.onNodeWithText("M").assertIsDisplayed()
        compose.onAllNodesWithText("T").assertCountEquals(2)
        compose.onAllNodesWithText("S").assertCountEquals(2)
    }

    @Test
    fun `shows twelve weeks`() {
        show(sittings)

        (0 until 12).forEach { compose.onNodeWithTag(CalendarTags.week(it)).assertExists() }
        compose.onNodeWithTag(CalendarTags.week(12)).assertDoesNotExist()
    }

    @Test
    fun `each day is read out as morning, evening, or morning and evening`() {
        show(sittings)

        compose.onNodeWithContentDescription("Thursday, morning and evening").assertExists()
        compose.onNodeWithContentDescription("Tuesday, evening").assertExists()
        compose.onAllNodesWithContentDescription("Tuesday, morning").assertCountEquals(2)
    }

    @Test
    fun `every day with a session is the same size, whatever the minutes`() {
        show(sittings)

        // This week, Thursday: over two hours, morning and evening.
        compose.onNodeWithTag(CalendarTags.day(0, 3)).assertWidthIsEqualTo(26.dp)
        // Last week, Tuesday: one hour in the evening.
        compose.onNodeWithTag(CalendarTags.day(1, 1)).assertWidthIsEqualTo(26.dp)
        // A day with no session.
        compose.onNodeWithTag(CalendarTags.day(1, 0)).assertWidthIsEqualTo(4.dp)
    }

    @Test
    fun `with no sittings the streak is zero and no day is marked`() {
        show(emptyList())

        compose.onNodeWithContentDescription("0 week streak").assertIsDisplayed()
        compose.onAllNodesWithContentDescription("morning", substring = true).assertCountEquals(0)
        compose.onAllNodesWithContentDescription("evening", substring = true).assertCountEquals(0)
    }

    @Test
    fun `the month is named on the week holding its 1st, with the year for an earlier year`() {
        show(sittings + sitting("2025-11-04T06:00", 30))

        // Tuesday 1 December is in the third row.
        compose.onNodeWithTag(CalendarTags.week(2)).assert(hasAnyDescendant(hasText("Dec")))
        compose.onNodeWithTag(CalendarTags.LIST).performScrollToNode(hasText("Nov 2025"))
        compose.onNodeWithText("Nov 2025").assertIsDisplayed()
    }

    @Test
    fun `scrolling down reaches a session from more than twelve weeks ago`() {
        show(sittings + sitting("2026-03-03T19:00", 30))

        // Tuesday 3 March 2026 is 41 weeks before this week.
        compose.onNodeWithTag(CalendarTags.LIST).performScrollToNode(hasTestTag(CalendarTags.week(41)))
        compose
            .onNodeWithTag(
                CalendarTags.day(41, 1),
            ).assertIsDisplayed()
            .assertContentDescriptionEquals("Tuesday, evening")
    }

    @Test
    fun `back goes back`() {
        show(sittings)

        compose.onNodeWithContentDescription("Back").performClick()

        assertThat(navigator.visited).containsExactly("back")
    }
}
