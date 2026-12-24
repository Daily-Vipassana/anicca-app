package com.dalmia.anicca.ui.sitting

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.Achievement
import com.dalmia.anicca.domain.AchievementKind
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.domain.TimeOfDay
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.testing.TestClock
import com.dalmia.anicca.ui.achievements.AchievementTags
import com.dalmia.anicca.ui.common.STREAK_BANNER_TAG
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h844dp")
class SittingScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val zone = TimeZoneContext.System.get("Asia/Kolkata")

    /** Friday 18 December 2026, 9:00 AM. */
    private val clock =
        TestClock(LocalDateTime.parse("2026-12-18T09:00").toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE), zone)
    private val container = FakeAppContainer(clock = clock)
    private val navigator = FakeNavigator()

    private fun sitting(
        id: String,
        local: String,
        seconds: Long,
        partSeconds: Map<Section, Long>? = null,
    ) = Sitting(
        id = id,
        startedAt = LocalDateTime.parse(local).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE),
        timeSatSeconds = seconds,
        source = SittingSource.PLAYER,
        partSeconds = partSeconds,
    )

    private fun show(
        id: String,
        sittings: List<Sitting>,
    ) {
        container.sittings.all.value = sittings
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme { SittingRoute(navigator, id) }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `a morning sitting shows its title, when and time, and no Streak number`() {
        show("today", listOf(sitting("today", "2026-12-18T06:02", 30 * 60 + 52)))

        compose.onNodeWithText("Today at 6:02 AM").assertIsDisplayed()
        compose.onNodeWithText("Morning Sitting").assertIsDisplayed()
        compose.onNodeWithText("Time").assertIsDisplayed()
        compose.onNodeWithText("30m 52s").assertIsDisplayed()
        compose.onNodeWithText("Streak").assertDoesNotExist()
        compose.onNodeWithText("1 week").assertDoesNotExist()
    }

    @Test
    fun `a named sitting shows its name, with the note under it and above Time`() {
        val named =
            sitting("today", "2026-12-18T06:02", 1800).copy(name = "Before work", note = "Calmer after the bowl")
        show("today", listOf(named))

        compose.onNodeWithText("Morning Sitting").assertDoesNotExist()
        val title = compose.onNodeWithText("Before work").assertIsDisplayed().getBoundsInRoot()
        val note = compose.onNodeWithText("Calmer after the bowl").assertIsDisplayed().getBoundsInRoot()
        val time = compose.onNodeWithText("Time").getBoundsInRoot()
        assertThat(note.top).isAtLeast(title.bottom)
        assertThat(time.top).isAtLeast(note.bottom)
    }

    @Test
    fun `the Edit button opens the edit form for this sitting`() {
        show("today", listOf(sitting("today", "2026-12-18T06:02", 1800)))

        compose.onNodeWithContentDescription("Edit").performClick()

        assertThat(navigator.visited).containsExactly("edit:today")
    }

    @Test
    fun `an evening sitting is called Evening Sitting`() {
        show("eve", listOf(sitting("eve", "2026-12-17T19:30", 3600)))

        compose.onNodeWithText("Evening Sitting").assertIsDisplayed()
        compose.onNodeWithText("Yesterday at 7:30 PM").assertIsDisplayed()
        compose.onNodeWithText("1h").assertIsDisplayed()
    }

    /** One sitting a week for the [weeks] weeks before this one. */
    private fun weeksBefore(weeks: Long) =
        (1L..weeks).map {
            sitting(
                "w$it",
                LocalDateTime(
                    LocalDate.parse("2026-12-08").minus(it - 1, DateTimeUnit.WEEK),
                    LocalTime(6, 0),
                ).toString(),
                600,
            )
        }

    @Test
    fun `the first sitting of a 10th week in a row shows the streak banner`() {
        show("today", listOf(sitting("today", "2026-12-18T06:02", 1800)) + weeksBefore(9))

        compose.onNodeWithTag(STREAK_BANNER_TAG).assertIsDisplayed()
        compose.onNodeWithText("10 week streak").assertIsDisplayed()
    }

    @Test
    fun `the first sitting of a 52nd week in a row shows 52 week streak, not years`() {
        show("today", listOf(sitting("today", "2026-12-18T06:02", 1800)) + weeksBefore(51))

        compose.onNodeWithText("52 week streak").assertIsDisplayed()
    }

    @Test
    fun `the first sitting of any week shows its streak, not only milestones`() {
        show("today", listOf(sitting("today", "2026-12-18T06:02", 1800)) + weeksBefore(5))

        compose.onNodeWithText("6 week streak").assertIsDisplayed()
    }

    @Test
    fun `the second sitting of a week shows no banner`() {
        val first = sitting("first", "2026-12-15T06:00", 1800)
        show("today", listOf(first, sitting("today", "2026-12-18T06:02", 1800)) + weeksBefore(9))

        compose.onNodeWithTag(STREAK_BANNER_TAG).assertDoesNotExist()
    }

    /** Shows the screen itself with [achievements], so the test does not depend on the achievement rules. */
    private fun showScreen(achievements: List<Achievement>) {
        val parts = listOf(Section.ANAPANA to 600L, Section.VIPASSANA to 2_700L, Section.METTA to 600L)
        compose.setContent {
            AniccaTheme {
                SittingScreen(
                    SittingState(
                        "Today at 6:18 AM",
                        "Morning Sitting",
                        TimeOfDay.MORNING,
                        "1h 5m",
                        null,
                        achievements,
                        parts,
                    ),
                    onBack = {},
                    onEdit = {},
                    onShare = {},
                    onDone = {},
                )
            }
        }
    }

    private val five =
        listOf(
            Achievement(AchievementKind.LONGEST_MONTH),
            Achievement(AchievementKind.LONGEST_YEAR),
            Achievement(AchievementKind.FIRST_HOUR),
            Achievement(AchievementKind.HOURS_100),
            Achievement(AchievementKind.MONTHS_3),
        )

    @Test
    fun `the only sitting shows its achievements`() {
        show("today", listOf(sitting("today", "2026-12-18T06:02", 1800)))

        compose.onNodeWithTag(SittingTags.ACHIEVEMENTS).assertIsDisplayed()
        compose.onNodeWithText("Achievements").assertIsDisplayed()
        compose.onNodeWithText("First sitting").assertIsDisplayed()
    }

    @Test
    fun `a sitting with no achievements shows no Achievements part`() {
        showScreen(emptyList())

        compose.onNodeWithTag(SittingTags.ACHIEVEMENTS).assertDoesNotExist()
        compose.onNodeWithText("Achievements").assertDoesNotExist()
    }

    @Test
    fun `one achievement shows one row with its name`() {
        showScreen(listOf(Achievement(AchievementKind.LONGEST_MONTH)))

        compose.onNodeWithText("Achievements").assertIsDisplayed()
        compose.onNodeWithText("Longest sitting this month").assertIsDisplayed()
        compose.onAllNodesWithTag(AchievementTags.BADGE).assertCountEquals(1)
    }

    @Test
    fun `1st 2nd and 3rd badges show their names and no plain number`() {
        showScreen(
            listOf(
                Achievement(AchievementKind.LONGEST_MONTH),
                Achievement(AchievementKind.SECOND_LONGEST_MONTH),
                Achievement(AchievementKind.THIRD_LONGEST_MONTH),
            ),
        )

        compose.onAllNodesWithTag(AchievementTags.BADGE).assertCountEquals(3)
        listOf("Longest sitting this month", "2nd longest sitting this month", "3rd longest sitting this month")
            .forEach { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
        listOf("1", "2", "3").forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }

    @Test
    fun `five achievements show a row each and Done stays on screen`() {
        showScreen(five)

        compose.onAllNodesWithTag(AchievementTags.BADGE).assertCountEquals(5)
        listOf(
            "Longest sitting this month",
            "Longest sitting this year",
            "First hour",
            "100 hours sat",
            "3 months of practice",
        ).forEach { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
        compose.onNodeWithText("Done").assertIsDisplayed()
        compose.onNodeWithText("Share").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w390dp-h640dp") // a short phone, so the page has to scroll
    fun `the sky scrolls away with the rest, and Share and Done stay on screen`() {
        showScreen(five)
        val skyBottom = { compose.onNodeWithTag(SittingTags.SKY).getBoundsInRoot().bottom }
        val before = skyBottom()
        compose.onNodeWithTag(SittingTags.STATUS_STRIP).assertDoesNotExist()
        compose.onAllNodesWithText("Morning Sitting").assertCountEquals(1)

        // Drag the page up by the sky, the way a thumb would.
        compose.onNodeWithTag(SittingTags.SKY).performTouchInput { swipeUp() }

        assertThat(skyBottom()).isLessThan(before)
        // Once scrolled, a page-coloured bar sits behind the clock so the text never runs under it,
        // with the title in it as well as on the page.
        compose.onNodeWithTag(SittingTags.STATUS_STRIP).assertExists()
        compose.onAllNodesWithText("Morning Sitting").assertCountEquals(2)
        compose.onNodeWithText("Done").assertIsDisplayed()
        compose.onNodeWithText("Share").assertIsDisplayed()
    }

    @Test
    fun `a sitting with part times shows a row for each part with its time`() {
        val parts = mapOf(Section.ANAPANA to 600L, Section.VIPASSANA to 2_700L, Section.METTA to 600L)
        show("today", listOf(sitting("today", "2026-12-18T06:02", 3_900, parts)))

        compose.onNodeWithTag(SittingTags.PARTS).assertIsDisplayed()
        compose.onNodeWithText("Anapana").assertIsDisplayed()
        compose.onNodeWithText("Vipassana").assertIsDisplayed()
        compose.onNodeWithText("Metta").assertIsDisplayed()
        compose.onNodeWithText("45m").assertIsDisplayed()
        compose.onAllNodesWithText("10m").assertCountEquals(2)
    }

    @Test
    fun `a part with no time is left off the sitting screen`() {
        val parts = mapOf(Section.ANAPANA to 600L, Section.VIPASSANA to 2_700L, Section.METTA to 0L)
        show("today", listOf(sitting("today", "2026-12-18T06:02", 3_300, parts)))

        compose.onNodeWithText("Vipassana").assertIsDisplayed()
        compose.onNodeWithText("Metta").assertDoesNotExist()
    }

    @Test
    fun `a sitting without part times shows no split`() {
        show("today", listOf(sitting("today", "2026-12-18T06:02", 1_800)))

        compose.onNodeWithTag(SittingTags.PARTS).assertDoesNotExist()
        compose.onNodeWithText("Anapana").assertDoesNotExist()
    }

    @Test
    fun `Done goes home`() {
        show("today", listOf(sitting("today", "2026-12-18T06:02", 1800)))

        compose.onNodeWithText("Done").performClick()

        assertThat(navigator.visited).containsExactly("home")
    }

    @Test
    fun `the back arrow goes home`() {
        show("today", listOf(sitting("today", "2026-12-18T06:02", 1800)))
        val back = compose.onNodeWithContentDescription("Back").getBoundsInRoot()
        val edit = compose.onNodeWithContentDescription("Edit").getBoundsInRoot()
        // Back on the left and Edit on the right, level with each other.
        assertThat(back.top).isEqualTo(edit.top)
        assertThat(back.right).isLessThan(edit.left)

        compose.onNodeWithContentDescription("Back").performClick()

        assertThat(navigator.visited).containsExactly("home")
    }

    @Test
    fun `the Share button opens share for this sitting`() {
        show("today", listOf(sitting("today", "2026-12-18T06:02", 1800)))

        compose.onNodeWithText("Share").performClick()

        assertThat(navigator.visited).containsExactly("share:today")
    }

    @Test
    fun `the Share button is the only share control`() {
        show("today", listOf(sitting("today", "2026-12-18T06:02", 1800)))

        compose.onAllNodesWithText("Share").assertCountEquals(1)
        compose.onAllNodesWithContentDescription("Share").assertCountEquals(0)
    }

    @Test
    fun `a sitting that no longer exists goes home`() {
        show("deleted", listOf(sitting("other", "2026-12-18T06:02", 1800)))

        assertThat(navigator.visited).containsExactly("home")
    }

    /** True while the sitting screen is on top. False is like having Share open over it. */
    private var onSittingScreen by mutableStateOf(true)

    private fun showSittingScreen(show: Boolean) {
        onSittingScreen = show
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
    }

    /** Holds the clock still, so the petals can be checked while they fall. */
    private fun showWithClockStopped(sittings: List<Sitting>) {
        compose.mainClock.autoAdvance = false
        container.sittings.all.value = sittings
        compose.setContent {
            // Keeps the screen's saved state while it is hidden, the way the app's navigation does.
            val saved = rememberSaveableStateHolder()
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme {
                    if (onSittingScreen) saved.SaveableStateProvider("sitting") { SittingRoute(navigator, "today") }
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
    }

    private val today = listOf(sitting("today", "2026-12-18T06:02", 1800))

    @Test
    fun `petals fall when the sitting screen opens`() {
        showWithClockStopped(today)
        compose.mainClock.advanceTimeBy(500)

        compose.onNodeWithTag(SittingTags.PETALS).assertExists()
    }

    @Test
    fun `petals fall after a sitting added by hand too`() {
        showWithClockStopped(listOf(sitting("today", "2026-12-18T06:02", 1800).copy(source = SittingSource.MANUAL)))
        compose.mainClock.advanceTimeBy(500)

        compose.onNodeWithTag(SittingTags.PETALS).assertExists()
    }

    @Test
    fun `petals are gone after 3 seconds`() {
        showWithClockStopped(today)
        compose.mainClock.advanceTimeBy(3_200)

        compose.onNodeWithTag(SittingTags.PETALS).assertDoesNotExist()
    }

    @Test
    fun `Done still works while the petals fall`() {
        showWithClockStopped(today)
        compose.mainClock.advanceTimeBy(500)

        compose.onNodeWithText("Done").performClick()

        assertThat(navigator.visited).containsExactly("home")
    }

    @Test
    fun `petals do not fall again after coming back from Share`() {
        showWithClockStopped(today)
        compose.mainClock.advanceTimeBy(3_200)

        showSittingScreen(false)
        compose.onNodeWithText("Done").assertDoesNotExist()
        showSittingScreen(true)
        compose.mainClock.advanceTimeBy(500)

        compose.onNodeWithText("Done").assertIsDisplayed()
        compose.onNodeWithTag(SittingTags.PETALS).assertDoesNotExist()
    }

    @Test
    fun `petals do not fall again after leaving while they fall`() {
        showWithClockStopped(today)
        compose.mainClock.advanceTimeBy(1_000)

        showSittingScreen(false)
        showSittingScreen(true)
        compose.mainClock.advanceTimeBy(500)

        compose.onNodeWithText("Done").assertIsDisplayed()
        compose.onNodeWithTag(SittingTags.PETALS).assertDoesNotExist()
    }
}
