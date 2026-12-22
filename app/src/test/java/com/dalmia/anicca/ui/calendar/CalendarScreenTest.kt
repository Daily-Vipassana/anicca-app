package com.dalmia.anicca.ui.calendar

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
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
import com.dalmia.anicca.testing.TestClock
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

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h1000dp")
class CalendarScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val zone = TimeZoneContext.System.get("Asia/Kolkata")

    /** Friday 18 December 2026, 9:00 AM. */
    private val clock =
        TestClock(LocalDateTime.parse("2026-12-18T09:00").toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE), zone)
    private val container = FakeAppContainer(clock = clock)
    private val navigator = FakeNavigator()

    private fun sitting(
        local: String,
        minutes: Long,
    ) = Sitting(
        id = local,
        startedAt = LocalDateTime.parse(local).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE),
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
    fun `shows twelve weeks, with one more row for each month that starts mid-week`() {
        show(sittings)

        // 21 September to 20 December: 1 October, 1 November and 1 December start mid-week, so 15 rows.
        (0 until 15).forEach { compose.onNodeWithTag(CalendarTags.week(it)).assertExists() }
        compose.onNodeWithTag(CalendarTags.week(15)).assertDoesNotExist()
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
        // Wednesday 4 March 2026 is 41 weeks before this week, and the only Wednesday evening.
        show(sittings + sitting("2026-03-04T19:00", 30))

        compose.onNodeWithTag(CalendarTags.LIST).performScrollToNode(hasContentDescription("Wednesday, evening"))
        compose.onNodeWithContentDescription("Wednesday, evening").assertIsDisplayed()
    }

    @Test
    fun `the week holding the 1st shows December from Tuesday and November on Monday only`() {
        show(sittings)

        // Row 2 is December from Tuesday 1, row 3 is November with Monday 30 only.
        compose.onNodeWithTag(CalendarTags.day(2, 0)).assertDoesNotExist()
        compose.onNodeWithTag(CalendarTags.day(2, 1)).assertExists()
        compose.onNodeWithTag(CalendarTags.day(3, 0)).assertExists()
        compose.onNodeWithTag(CalendarTags.day(3, 1)).assertDoesNotExist()
    }

    @Test
    fun `back goes back`() {
        show(sittings)

        compose.onNodeWithContentDescription("Back").performClick()

        assertThat(navigator.visited).containsExactly("back")
    }
}
