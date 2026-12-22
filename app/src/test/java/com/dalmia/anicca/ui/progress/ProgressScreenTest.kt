package com.dalmia.anicca.ui.progress

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.domain.dailyAverageSeconds
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.testing.FakeSittingRepository
import com.dalmia.anicca.ui.common.StreakCardTags
import com.dalmia.anicca.ui.common.durationUnits
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.LightPalette
import com.dalmia.anicca.ui.theme.NightPalette
import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class ProgressScreenTest {
    private val units by lazy { durationUnits(RuntimeEnvironment.getApplication().resources) }

    @get:Rule
    val compose = createComposeRule()

    private val navigator = FakeNavigator()

    /**
     * The fake clock is Monday 14 Dec 2026, 11:30 AM in Bengaluru.
     * This week (Dec 14 - 20): 2h 2m, 2 sessions, 1 day. Last week: 3h, 2 sessions, 2 days.
     * December: 5h 2m over 4 sessions on 3 days. November: one hour. 2025: one 30 minute session in June.
     */
    private val practice =
        listOf(
            session("a", "2026-12-14T06:00", minutes = 60, timed = true),
            session("b", "2026-12-14T10:30", minutes = 62),
            session("c", "2026-12-10T06:00", minutes = 60, timed = true),
            session("d", "2026-12-08T19:00", minutes = 120),
            session("e", "2026-11-20T06:00", minutes = 60),
            session("f", "2025-06-01T06:00", minutes = 30),
        )

    /** A timed session saves its parts: 10 minutes of Anapana, 5 of Metta, the rest Vipassana. */
    private fun session(
        id: String,
        localStart: String,
        minutes: Long,
        timed: Boolean = false,
    ) = Sitting(
        id = id,
        startedAt =
            LocalDateTime
                .parse(
                    localStart,
                ).toInstant(TimeZoneContext.System.get("Asia/Kolkata"), TransitionHandler.USE_OFFSET_BEFORE),
        timeSatSeconds = minutes * 60,
        source = if (timed) SittingSource.PLAYER else SittingSource.MANUAL,
        partSeconds =
            if (timed) {
                mapOf(Section.ANAPANA to 600L, Section.VIPASSANA to minutes * 60 - 900, Section.METTA to 300L)
            } else {
                null
            },
    )

    private fun show(
        sittings: List<Sitting>,
        dark: Boolean = false,
    ) {
        val repo = FakeSittingRepository().apply { all.value = sittings }
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides FakeAppContainer(sittings = repo)) {
                AniccaTheme(dark = dark) { ProgressRoute(navigator) }
            }
        }
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performClick()

    private fun assertChange(
        tag: String,
        percent: String,
        direction: String,
    ) {
        compose.onNodeWithTag(tag).assert(hasText(percent)).assert(hasContentDescription(direction))
    }

    private fun assertNoChanges() {
        compose.onAllNodesWithContentDescription("Up").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Down").assertCountEquals(0)
    }

    // --- All time ---

    @Test
    fun `All time opens first and shows the totals without arrows`() {
        show(practice)

        compose.onNodeWithText("All time").assertIsSelected()
        compose.onNodeWithText("Total time").assertIsDisplayed()
        compose.onNodeWithText("6h 32m").assertIsDisplayed()
        compose.onNodeWithText("6").assertIsDisplayed()
        compose.onNodeWithText("5").assertIsDisplayed()
        compose.onNodeWithText("1h 5m").assertIsDisplayed()
        compose.onNodeWithTag(ProgressTags.CHANGE_TOTAL).assertDoesNotExist()
        compose.onNodeWithTag(ProgressTags.CHANGE_SESSIONS).assertDoesNotExist()
        compose.onNodeWithTag(ProgressTags.CHANGE_DAYS).assertDoesNotExist()
        compose.onNodeWithTag(ProgressTags.CHANGE_AVERAGE).assertDoesNotExist()
    }

    @Test
    fun `All time charts show the change from the first month to the latest`() {
        show(practice)

        // June 2025 had 30m, December 2026 has 5h 2m.
        compose.onNodeWithText("Hours per month").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("907%").performScrollTo().assertIsDisplayed()
        // Sessions averaged 30m in June 2025 and 1h 15m in December 2026.
        compose.onNodeWithText("Average session length").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("150%").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `tapping the streak card opens the streak calendar`() {
        show(practice)

        compose.onNodeWithTag(StreakCardTags.CARD).performScrollTo().performClick()

        assertThat(navigator.visited).containsExactly("calendar")
    }

    // --- Totals against the period before ---

    @Test
    fun `Week compares this week with the whole of last week`() {
        show(practice)

        tap("Week")

        compose.onNodeWithText("Week").assertIsSelected()
        compose.onNodeWithText("Dec 14 - 20").assertIsDisplayed()
        compose.onNodeWithText("2h 2m").assertIsDisplayed()
        assertChange(ProgressTags.CHANGE_TOTAL, "32%", "Down")
        compose.onNodeWithTag(ProgressTags.CHANGE_SESSIONS).assertDoesNotExist()
        assertChange(ProgressTags.CHANGE_DAYS, "50%", "Down")
        assertChange(ProgressTags.CHANGE_AVERAGE, "32%", "Down")
    }

    @Test
    fun `Month compares this month with the whole of last month`() {
        show(practice)

        tap("Month")

        compose.onNodeWithText("December").assertIsDisplayed()
        compose.onNodeWithText("5h 2m").assertIsDisplayed()
        assertChange(ProgressTags.CHANGE_TOTAL, "403%", "Up")
        assertChange(ProgressTags.CHANGE_SESSIONS, "300%", "Up")
        assertChange(ProgressTags.CHANGE_DAYS, "200%", "Up")
        // Averages are compared as written: 1h 15m against 1h.
        assertChange(ProgressTags.CHANGE_AVERAGE, "25%", "Up")
    }

    @Test
    fun `Year compares this year with the whole of last year`() {
        // 2025: 30m in June and 1h on Dec 20. 2026 so far: 1h 30m. The whole of 2025 matches it, so Total time has
        // no arrow; 2025 only up to Dec 14 (30m) would show one.
        show(
            listOf(
                session("june", "2025-06-01T06:00", minutes = 30),
                session("late", "2025-12-20T06:00", minutes = 60),
                session("now", "2026-12-10T06:00", minutes = 90),
            ),
        )

        tap("Year")

        compose.onNodeWithText("2026").assertIsDisplayed()
        // Total time and Average.
        compose.onAllNodesWithText("1h 30m").assertCountEquals(2)
        compose.onNodeWithTag(ProgressTags.CHANGE_TOTAL).assertDoesNotExist()
        assertChange(ProgressTags.CHANGE_SESSIONS, "50%", "Down")
        assertChange(ProgressTags.CHANGE_DAYS, "50%", "Down")
        assertChange(ProgressTags.CHANGE_AVERAGE, "100%", "Up")
        compose.onNodeWithText("Hours per year").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Total time over the year").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `there are no arrows when the period before had no sessions`() {
        show(listOf(session("a", "2026-12-14T06:00", minutes = 60)))

        tap("Week")

        // Total time and Average.
        compose.onAllNodesWithText("1h").assertCountEquals(2)
        assertNoChanges()
    }

    @Test
    fun `an average that reads the same in both weeks has no arrow`() {
        // Last week: 60, 60 and 61 minutes, an average of 1h and 20 seconds. This week: 60 and 60, an average of 1h.
        show(
            listOf(
                session("m", "2026-12-07T06:00", minutes = 60),
                session("t", "2026-12-08T06:00", minutes = 60),
                session("w", "2026-12-09T06:00", minutes = 61),
                session("a", "2026-12-14T06:00", minutes = 60),
                session("b", "2026-12-14T10:30", minutes = 60),
            ),
        )

        tap("Week")

        compose.onNodeWithText("1h").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(ProgressTags.CHANGE_AVERAGE).assertDoesNotExist()
        // Total time really did drop, from 3h 1m to 2h.
        assertChange(ProgressTags.CHANGE_TOTAL, "34%", "Down")
    }

    // --- Swiping between tabs ---

    private fun swipe(left: Boolean) =
        compose.onNodeWithTag(ProgressTags.PAGES).performTouchInput { if (left) swipeLeft() else swipeRight() }

    @Test
    fun `swiping left on All time opens Week`() {
        show(practice)

        swipe(left = true)

        compose.onNodeWithText("Week").assertIsSelected()
        compose.onNodeWithText("Dec 14 - 20").assertIsDisplayed()
    }

    @Test
    fun `swiping right on Week goes back to All time`() {
        show(practice)
        tap("Week")

        swipe(left = false)

        compose.onNodeWithText("All time").assertIsSelected()
        compose.onNodeWithContentDescription("Previous").assertDoesNotExist()
    }

    @Test
    fun `swiping right on All time and left on Year stays put`() {
        show(practice)
        swipe(left = false)
        compose.onNodeWithText("All time").assertIsSelected()

        tap("Year")
        swipe(left = true)

        compose.onNodeWithText("Year").assertIsSelected()
    }

    @Test
    fun `a month swiped away and back opens on the current month`() {
        show(practice)
        tap("Month")
        compose.onNodeWithContentDescription("Previous").performClick()
        compose.onNodeWithText("November").assertIsDisplayed()

        swipe(left = true)
        swipe(left = false)

        compose.onNodeWithText("Month").assertIsSelected()
        compose.onNodeWithText("December").assertIsDisplayed()
    }

    @Test
    fun `a tab swiped away and back opens at the top`() {
        show(practice)
        tap("Week")
        compose.onNodeWithText("Time per practice").performScrollTo()
        compose.onNodeWithText("Dec 14 - 20").assertIsNotDisplayed()

        swipe(left = true)
        swipe(left = false)

        compose.onNodeWithText("Dec 14 - 20").assertIsDisplayed()
    }

    // --- Moving between periods ---

    @Test
    fun `the back arrow shows the week before and brings the next arrow`() {
        show(practice)
        tap("Week")

        compose.onNodeWithContentDescription("Previous").performClick()

        compose.onNodeWithText("Dec 7 - 13").assertIsDisplayed()
        compose.onNodeWithText("3h").assertIsDisplayed()
        compose.onNodeWithContentDescription("Next").performClick()
        compose.onNodeWithText("Dec 14 - 20").assertIsDisplayed()
    }

    @Test
    fun `the next arrow is hidden on the current week, month and year`() {
        show(practice)

        listOf("Week", "Month", "Year").forEach { tab ->
            tap(tab)

            compose.onNodeWithContentDescription("Previous").assertIsDisplayed()
            compose.onNodeWithContentDescription("Next").assertDoesNotExist()
        }
    }

    @Test
    fun `the back arrow is hidden on the week of the first session`() {
        show(listOf(session("c", "2026-12-10T06:00", minutes = 60), session("a", "2026-12-14T06:00", minutes = 60)))
        tap("Week")

        compose.onNodeWithContentDescription("Previous").performClick()

        compose.onNodeWithText("Dec 7 - 13").assertIsDisplayed()
        compose.onNodeWithContentDescription("Previous").assertDoesNotExist()
        compose.onNodeWithContentDescription("Next").assertIsDisplayed()
    }

    @Test
    fun `the back arrow stops at the year of the first session`() {
        show(practice)
        tap("Year")

        compose.onNodeWithContentDescription("Previous").performClick()

        // The period name, and the key of Total time over the year.
        compose.onAllNodesWithText("2025").assertCountEquals(2)
        // Total time and Average.
        compose.onAllNodesWithText("30m").assertCountEquals(2)
        compose.onNodeWithContentDescription("Previous").assertDoesNotExist()
    }

    @Test
    fun `a past year's running total is named by its year, not This year`() {
        show(practice)
        tap("Year")
        compose.onNodeWithText("This year").performScrollTo().assertIsDisplayed()

        compose.onNodeWithContentDescription("Previous").performScrollTo().performClick()

        compose.onNodeWithText("Total time over the year").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("This year").assertDoesNotExist()
        // 2024 had no time, so it has no line and no key.
        compose.onNodeWithText("2024").assertDoesNotExist()
    }

    @Test
    fun `a past year is compared with the year before it, both named by their years`() {
        show(practice + session("g", "2024-03-01T06:00", minutes = 45))
        tap("Year")

        compose.onNodeWithContentDescription("Previous").performClick()

        compose.onNodeWithText("Total time over the year").performScrollTo().assertIsDisplayed()
        // "2025" is the period name and this year's key, "2024" only last year's key. The years under the Hours per
        // year bars are drawn, not text nodes, so they are not counted.
        compose.onAllNodesWithText("2025").assertCountEquals(2)
        compose.onAllNodesWithText("2024").assertCountEquals(1)
        compose.onNodeWithText("This year").assertDoesNotExist()
        compose.onNodeWithText("Last year").assertDoesNotExist()
    }

    @Test
    fun `a week across two months names both months`() {
        show(practice)
        tap("Week")

        compose.onNodeWithContentDescription("Previous").performClick()
        compose.onNodeWithContentDescription("Previous").performClick()

        compose.onNodeWithText("Nov 30 - Dec 6").assertIsDisplayed()
    }

    @Test
    fun `last month is named and can be left with the next arrow`() {
        show(practice)
        tap("Month")

        compose.onNodeWithContentDescription("Previous").performClick()

        compose.onNodeWithText("November").assertIsDisplayed()
        compose.onNodeWithContentDescription("Next").performClick()
        compose.onNodeWithText("December").assertIsDisplayed()
        compose.onNodeWithContentDescription("Next").assertDoesNotExist()
    }

    @Test
    fun `switching tabs goes back to the current period`() {
        show(practice)
        tap("Week")
        compose.onNodeWithContentDescription("Previous").performClick()

        tap("Month")
        compose.onNodeWithText("December").assertIsDisplayed()
        tap("Week")

        compose.onNodeWithText("Dec 14 - 20").assertIsDisplayed()
    }

    // --- Which cards show ---

    @Test
    fun `Hours per week is hidden with one week of sessions`() {
        show(listOf(session("a", "2026-12-14T06:00", minutes = 60), session("b", "2026-12-14T10:30", minutes = 62)))

        tap("Week")

        compose.onNodeWithText("Time each day").assertExists()
        compose.onNodeWithText("Hours per week").assertDoesNotExist()
    }

    @Test
    fun `Hours per week shows with two weeks of sessions`() {
        show(listOf(session("c", "2026-12-10T06:00", minutes = 60), session("a", "2026-12-14T06:00", minutes = 60)))

        tap("Week")

        compose.onNodeWithText("Hours per week").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `Time per practice is hidden when every session was added by hand`() {
        show(listOf(session("b", "2026-12-14T10:30", minutes = 62)))

        tap("Week")

        compose.onNodeWithText("Morning and evening").assertExists()
        compose.onNodeWithText("Time per practice").assertDoesNotExist()
    }

    @Test
    fun `Time per practice shows the parts of timed sessions`() {
        show(listOf(session("a", "2026-12-14T06:00", minutes = 60, timed = true)))

        tap("Week")

        compose.onNodeWithText("Time per practice").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Anapana").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Vipassana").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Metta").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `Session length leaves out lengths with no sessions`() {
        show(practice)

        tap("Month")

        compose.onNodeWithText("Session length").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("1h to 2h").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("2h or more").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Under 30m").assertDoesNotExist()
        compose.onNodeWithText("30m to 45m").assertDoesNotExist()
        compose.onNodeWithText("45m to 1h").assertDoesNotExist()
    }

    @Test
    fun `with no sessions every tab shows only zeros`() {
        show(emptyList())

        // All time is open: the streak card is only ever drawn here.
        compose.onNodeWithTag(StreakCardTags.CARD).assertDoesNotExist()
        listOf("All time", "Week", "Month", "Year").forEach { tab ->
            tap(tab)

            compose.onAllNodesWithText("0m").assertCountEquals(2)
            compose.onAllNodesWithText("0").assertCountEquals(2)
            compose.onNodeWithText("Time each day").assertDoesNotExist()
            compose.onNodeWithContentDescription("Previous").assertDoesNotExist()
            compose.onNodeWithContentDescription("Next").assertDoesNotExist()
            assertNoChanges()
        }
    }

    @Test
    fun `Time per practice writes whole minutes, even for a part cut short`() {
        val cutShort =
            session("cut", "2026-12-14T06:00", minutes = 55, timed = true)
                .copy(partSeconds = mapOf(Section.ANAPANA to 277L, Section.VIPASSANA to 2_700L, Section.METTA to 323L))
        show(listOf(cutShort))

        tap("Week")

        compose.onNodeWithText("4m").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("5m").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("4m 37s").assertDoesNotExist()
        compose.onNodeWithText("5m 23s").assertDoesNotExist()
    }

    @Test
    fun `Time per practice leaves out a part under a minute`() {
        // Anapana skipped after 10 seconds, Metta ended after 40.
        val skipped =
            session("skip", "2026-12-14T06:00", minutes = 11, timed = true)
                .copy(partSeconds = mapOf(Section.ANAPANA to 10L, Section.VIPASSANA to 610L, Section.METTA to 40L))
        show(listOf(skipped))

        tap("Week")

        compose.onNodeWithText("Vipassana").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Anapana").assertDoesNotExist()
        compose.onNodeWithText("Metta").assertDoesNotExist()
        compose.onNodeWithText("0m").assertDoesNotExist()
    }

    @Test
    fun `an empty week shows no arrow on its average`() {
        // Last week had sessions; this week (Dec 14 - 20) has none yet.
        show(listOf(session("c", "2026-12-10T06:00", minutes = 60), session("d", "2026-12-08T19:00", minutes = 120)))

        tap("Week")

        // Total time really did drop, so it keeps its arrow.
        compose.onNodeWithTag(ProgressTags.CHANGE_TOTAL).assertIsDisplayed()
        compose.onNodeWithTag(ProgressTags.CHANGE_AVERAGE).assertDoesNotExist()
    }

    @Test
    fun `All time charts end at the latest month with time, not at an empty month`() {
        // June 2025: one 30m session. November 2026: two 45m sessions. December 2026: none yet.
        show(
            listOf(
                session("f", "2025-06-01T06:00", minutes = 30),
                session("n1", "2026-11-10T06:00", minutes = 45),
                session("n2", "2026-11-12T06:00", minutes = 45),
            ),
        )

        // Hours: 30m to 1h 30m. Average session length: 30m to 45m. Neither ends at December's 0m.
        compose.onNodeWithText("200%").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("50%").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("100%").assertDoesNotExist()
        compose.onAllNodesWithContentDescription("Down").assertCountEquals(0)
    }

    @Test
    fun `every tab shows its cards in the dark theme`() {
        show(practice, dark = true)

        compose.onNodeWithText("Hours per month").performScrollTo().assertIsDisplayed()
        tap("Week")
        compose.onNodeWithText("Time each day").performScrollTo().assertIsDisplayed()
        tap("Month")
        compose.onNodeWithText("Session length").performScrollTo().assertIsDisplayed()
        tap("Year")
        compose.onNodeWithText("Total time over the year").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `day numbers stay readable on every shade in both themes`() {
        listOf(LightPalette, NightPalette).forEach { theme ->
            val none = theme.hairlineFaint
            // No time: the theme's own text colour.
            assertThat(dayNumberColor(none, none, theme.ink)).isEqualTo(theme.ink)
            assertThat(dayNumberColor(null, none, theme.ink)).isEqualTo(theme.ink)
            // Light shades: dark numbers, in the dark theme too.
            listOf(AppColors.Heat1, AppColors.Heat2, AppColors.Heat3).forEach {
                assertThat(dayNumberColor(it, none, theme.ink)).isEqualTo(LightPalette.ink)
            }
            // The darkest shade: white.
            assertThat(dayNumberColor(AppColors.Heat4, none, theme.ink)).isEqualTo(AppColors.OnAccent)
        }
    }

    @Test
    fun `a bar under a minute gets no label, not 0m`() {
        // Also the average tag: 36 seconds a day (30m over 49 days) draws no line and no tag.
        assertThat(barLabel(36, units)).isNull()
        assertThat(barLabel(20, units)).isNull()
        assertThat(barLabel(null, units)).isNull()
        assertThat(barLabel(60, units)).isEqualTo("1m")
        assertThat(barLabel(3 * 3_600 + 11 * 60, units)).isEqualTo("3h 11m")
    }

    /** A label 40 wide and 15 tall at [left], [top]; one row up is 19 (15 of text and a gap of 4). */
    private fun label(
        left: Float,
        top: Float,
    ) = Rect(left, top, left + 40f, top + 15f)

    private fun raised(vararg boxes: Rect?) = raisedLabels(boxes.toList(), lift = 19f, gap = 4f)

    @Test
    fun `crowded labels at one height alternate rows`() {
        val raised = raised(label(20f, 40f), label(54f, 40f), label(88f, 40f), null, label(190f, 40f))

        assertThat(raised).containsExactly(false, true, false, false, false).inOrder()
    }

    @Test
    fun `a shorter neighbour's label that clears the one before it stays down`() {
        // Mon 1h 50m and Tue 1h 20m with a 2h bar the tallest: Tue's label is 20 lower, just under Mon's.
        // One row up, it would sit on Mon's.
        val raised = raised(label(20f, 30f), label(54f, 50f))

        assertThat(raised).containsExactly(false, false).inOrder()
    }

    @Test
    fun `a taller label after two at one height still finds a free row`() {
        // Mon and Tue 1h 30m, Wed 1h 50m: Wed's label is 14 higher, less than a row. With Tue's label up, Wed's
        // would touch it in either row, so Mon's and Wed's go up and Tue's stays down.
        val raised = raised(label(20f, 40f), label(54f, 40f), label(88f, 26f))

        assertThat(raised).containsExactly(true, false, true).inOrder()
    }

    @Test
    fun `labels far apart stay down`() {
        val raised = raised(label(20f, 40f), label(100f, 40f), label(180f, 10f))

        assertThat(raised).containsExactly(false, false, false).inOrder()
    }

    @Test
    fun `the two year totals never sit on each other`() {
        // Close totals: the lower label moves down below the upper one.
        assertThat(stackedTops(10f, 17f, 12f, 17f, bottom = 120f)).isEqualTo(10f to 27f)
        // Last year just ahead: it stays at the top and this year's label moves down, not above the chart.
        assertThat(stackedTops(1.6f, 17f, 0f, 17f, bottom = 120f)).isEqualTo(17f to 0f)
        // Near the bottom: both move up together so neither falls below the chart.
        assertThat(stackedTops(110f, 17f, 112f, 17f, bottom = 120f)).isEqualTo(86f to 103f)
        // Never above the chart.
        assertThat(stackedTops(-5f, 17f, 60f, 17f, bottom = 120f)).isEqualTo(0f to 60f)
    }

    // --- Bottom bar ---

    @Test
    fun `tapping Home goes home`() {
        show(practice)

        tap("Home")

        assertThat(navigator.visited).containsExactly("home")
    }

    @Test
    fun `tapping Sit opens Sit`() {
        show(practice)

        tap("Sit")

        assertThat(navigator.visited).containsExactly("sit")
    }

    @Test
    fun `tapping Progress while on Progress does nothing`() {
        show(practice)

        compose.onAllNodesWithText("Progress")[1].performClick()

        assertThat(navigator.visited).isEmpty()
    }

    // --- Formatting ---

    @Test
    fun `times are written in hours and minutes, with big hours grouped`() {
        val us = Locale.US

        assertThat(progressTime(0, units)).isEqualTo("0m")
        assertThat(progressTime(59, units)).isEqualTo("0m")
        assertThat(progressTime(37 * 60, units)).isEqualTo("37m")
        assertThat(progressTime(2 * 3_600 + 40 * 60, units)).isEqualTo("2h 40m")
        assertThat(progressTime(181 * 3_600, units)).isEqualTo("181h")
        assertThat(progressTime(1_250 * 3_600 + 5 * 60, units)).isEqualTo("1,250h 5m")
        assertThat(count(2_140, us)).isEqualTo("2,140")
    }

    @Test
    fun `a day is shaded by its time, from none to 2 hours or more`() {
        assertThat(heat(0, AppColors.Done)).isEqualTo(AppColors.Done)
        assertThat(heat(1, AppColors.Done)).isEqualTo(AppColors.Heat1)
        assertThat(heat(45 * 60 - 1, AppColors.Done)).isEqualTo(AppColors.Heat1)
        assertThat(heat(45 * 60, AppColors.Done)).isEqualTo(AppColors.Heat2)
        assertThat(heat(75 * 60 - 1, AppColors.Done)).isEqualTo(AppColors.Heat2)
        assertThat(heat(75 * 60, AppColors.Done)).isEqualTo(AppColors.Heat3)
        assertThat(heat(120 * 60 - 1, AppColors.Done)).isEqualTo(AppColors.Heat3)
        assertThat(heat(120 * 60, AppColors.Done)).isEqualTo(AppColors.Heat4)
    }
}
