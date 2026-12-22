package com.dalmia.anicca.ui.home

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.Achievement
import com.dalmia.anicca.domain.AchievementKind
import com.dalmia.anicca.domain.PausedSitting
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.domain.StreakWeek
import com.dalmia.anicca.domain.TimeOfDay
import com.dalmia.anicca.domain.User
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeAuthRepository
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.testing.TestClock
import com.dalmia.anicca.ui.achievements.AchievementTags
import com.dalmia.anicca.ui.common.STREAK_BANNER_TAG
import com.dalmia.anicca.ui.common.StreakCardTags
import com.dalmia.anicca.ui.common.UserAvatarTags
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w390dp-h1400dp")
class HomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val zone = TimeZoneContext.System.get("Asia/Kolkata")

    /** Friday 18 December 2026, 9:00 AM, as in the mockups. */
    private val clock =
        TestClock(LocalDateTime.parse("2026-12-18T09:00").toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE), zone)

    private val container = FakeAppContainer(clock = clock)
    private val navigator = FakeNavigator()

    private fun sitting(
        local: String,
        minutes: Long,
        id: String = local,
        source: SittingSource = SittingSource.PLAYER,
        partSeconds: Map<Section, Long>? = null,
    ) = Sitting(
        id = id,
        startedAt = LocalDateTime.parse(local).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE),
        timeSatSeconds = minutes * 60,
        source = source,
        partSeconds = partSeconds,
    )

    /** The mockup week: Monday to Thursday sat, five weeks before that too, today not yet. */
    private val mockupWeek =
        listOf(
            sitting("2026-12-14T06:00", 62),
            sitting("2026-12-15T06:00", 58),
            sitting("2026-12-16T06:00", 45),
            sitting("2026-12-17T06:05", 61, id = "thu-morning"),
            sitting("2026-12-17T19:30", 60, id = "thu-evening"),
        ) + (1L..5L).map { sitting("${LocalDate.parse("2026-12-09").minus(it - 1, DateTimeUnit.WEEK)}T06:00", 60) }

    private fun show(
        sittings: List<Sitting> = emptyList(),
        paused: PausedSitting? = null,
        user: User = FakeAuthRepository.USER,
    ) {
        container.sittings.all.value = sittings
        container.pausedSitting.current.value = paused
        container.auth.current.value = user
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme { HomeRoute(navigator) }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `first visit walks through the three tips and Done hides them for good`() {
        container.tips.seen.value = false
        show(mockupWeek)

        compose.onNodeWithText("All your meditation sessions").assertIsDisplayed()
        compose.onNodeWithText("Next").performClick()
        compose.onNodeWithText("Start a new session").assertIsDisplayed()
        compose.onNodeWithText("Next").performClick()
        compose.onNodeWithText("See your progress over time").assertIsDisplayed()
        compose.onNodeWithText("Skip").assertDoesNotExist()
        compose.onNodeWithText("Done").performClick()
        compose.waitForIdle()

        assertThat(container.tips.seen.value).isTrue()
        compose.onNodeWithText("See your progress over time").assertDoesNotExist()
    }

    @Test
    fun `Skip hides the tips for good`() {
        container.tips.seen.value = false
        show(mockupWeek)

        compose.onNodeWithText("Skip").performClick()
        compose.waitForIdle()

        assertThat(container.tips.seen.value).isTrue()
        compose.onNodeWithText("All your meditation sessions").assertDoesNotExist()
    }

    @Test
    fun `the bottom bar does nothing while a tip shows`() {
        container.tips.seen.value = false
        show(mockupWeek)

        compose.onNodeWithText("Progress").performClick()
        compose.onNodeWithText("Sit").performClick()

        assertThat(navigator.visited).isEmpty()
        compose.onNodeWithText("All your meditation sessions").assertIsDisplayed()
    }

    @Test
    fun `no tips once they were seen`() {
        show(mockupWeek)

        compose.onNodeWithText("All your meditation sessions").assertDoesNotExist()
    }

    @Test
    fun `shows the streak and no count of days this week`() {
        show(mockupWeek)

        compose.onNodeWithContentDescription("6 week streak").assertIsDisplayed()
        compose.onNodeWithTag(HomeTags.STREAK_CARD).assert(!hasText("this week", substring = true))
    }

    @Test
    fun `one day sat shows no count of days this week`() {
        show(listOf(sitting("2026-12-18T06:00", 30)))

        // The sitting's own card has a "1 week streak" strip too.
        compose
            .onNodeWithTag(HomeTags.STREAK_CARD)
            .assertIsDisplayed()
            .assert(hasContentDescription("1 week streak"))
            .assert(!hasText("this week", substring = true))
    }

    @Test
    fun `the streak card shows the week count in the fire with Weeks under it`() {
        show(mockupWeek)

        compose.onNode(inCard("6"), useUnmergedTree = true).assertIsDisplayed()
        compose.onNode(inCard("Weeks"), useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `the fire is read out as 6 week streak, not as the number and Weeks`() {
        show(mockupWeek)

        compose.onNode(hasTestTag(StreakCardTags.CARD) and hasContentDescription("6 week streak")).assertIsDisplayed()
        compose.onNode(hasTestTag(StreakCardTags.CARD) and hasText("Weeks")).assertDoesNotExist()
    }

    @Test
    fun `a one week streak says Week under the fire`() {
        show(listOf(sitting("2026-12-18T06:00", 30)))

        compose.onNode(inCard("Week"), useUnmergedTree = true).assertIsDisplayed()
        compose.onNode(inCard("Weeks"), useUnmergedTree = true).assertDoesNotExist()
        compose.onNode(hasTestTag(StreakCardTags.CARD) and hasContentDescription("1 week streak")).assertIsDisplayed()
        // The Week tab on Progress stays the only thing read out as "Week".
        compose.onNode(hasTestTag(StreakCardTags.CARD) and hasText("Week")).assertDoesNotExist()
    }

    @Test
    fun `done days show no date, today and the days to come show their date`() {
        show(mockupWeek)

        // Monday 14 and Thursday 17 were sat: a tick, no date.
        compose
            .onNode(
                hasText("14") and hasAnyAncestor(hasTestTag(HomeTags.day(0))),
                useUnmergedTree = true,
            ).assertDoesNotExist()
        compose
            .onNode(
                hasText("17") and hasAnyAncestor(hasTestTag(HomeTags.day(3))),
                useUnmergedTree = true,
            ).assertDoesNotExist()
        // Friday 18 is today, not sat yet; Saturday 19 and Sunday 20 are still to come.
        compose
            .onNode(
                hasText("18") and hasAnyAncestor(hasTestTag(HomeTags.day(4))),
                useUnmergedTree = true,
            ).assertExists()
        compose
            .onNode(
                hasText("19") and hasAnyAncestor(hasTestTag(HomeTags.day(5))),
                useUnmergedTree = true,
            ).assertExists()
        compose
            .onNode(
                hasText("20") and hasAnyAncestor(hasTestTag(HomeTags.day(6))),
                useUnmergedTree = true,
            ).assertExists()
    }

    @Test
    fun `each day says whether it was done`() {
        show(mockupWeek)

        compose.onNodeWithTag(HomeTags.day(0), useUnmergedTree = true).assertContentDescriptionEquals("Monday, done")
        compose
            .onNodeWithTag(
                HomeTags.day(4),
                useUnmergedTree = true,
            ).assertContentDescriptionEquals("Friday, not done")
        compose
            .onNodeWithTag(
                HomeTags.day(6),
                useUnmergedTree = true,
            ).assertContentDescriptionEquals("Sunday, not done")
    }

    @Test
    fun `only today's letter is bold`() {
        show(mockupWeek)

        assertThat(letterWeight("F")).isEqualTo(FontWeight.Bold)
        assertThat(letterWeight("M")).isEqualTo(FontWeight.Normal)
    }

    private fun inCard(text: String) = hasText(text) and hasAnyAncestor(hasTestTag(StreakCardTags.CARD))

    private fun letterWeight(letter: String): FontWeight? {
        val layouts = mutableListOf<TextLayoutResult>()
        val measured =
            compose
                .onNode(inCard(letter), useUnmergedTree = true)
                .fetchSemanticsNode()
                .config[SemanticsActions.GetTextLayoutResult]
                .action
                ?.invoke(layouts)
        assertThat(measured).isTrue()
        return layouts
            .single()
            .layoutInput.style.fontWeight
    }

    @Test
    fun `a sitting card shows the time under a Duration label, below the title`() {
        show(listOf(sitting("2026-12-17T06:05", 75)))

        val title = compose.onNodeWithText("Morning Sitting", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val label =
            compose
                .onNodeWithText(
                    "Duration",
                    useUnmergedTree = true,
                ).assertIsDisplayed()
                .getUnclippedBoundsInRoot()
        val time =
            compose
                .onNodeWithText(
                    "1h 15m",
                    useUnmergedTree = true,
                ).assertIsDisplayed()
                .getUnclippedBoundsInRoot()
        assertThat(label.top).isGreaterThan(title.top)
        assertThat(time.top).isGreaterThan(label.top)
        assertThat(time.left).isEqualTo(title.left)
    }

    @Test
    fun `a sitting card with part times shows Duration then each part side by side`() {
        val parts = mapOf(Section.ANAPANA to 600L, Section.VIPASSANA to 2_700L, Section.METTA to 600L)
        show(listOf(sitting("2026-12-17T06:05", 65, partSeconds = parts)))

        val title = compose.onNodeWithText("Morning Sitting", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val columns =
            listOf("Duration", "Anapana", "Vipassana", "Metta").map {
                compose.onNodeWithText(it, useUnmergedTree = true).assertIsDisplayed().getUnclippedBoundsInRoot()
            }
        compose.onNodeWithText("1h 5m", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("45m", useUnmergedTree = true).assertIsDisplayed()
        assertThat(compose.onAllNodesWithText("10m", useUnmergedTree = true).fetchSemanticsNodes()).hasSize(2)
        assertThat(columns.map { it.top }.distinct()).hasSize(1)
        assertThat(columns.map { it.left }).isInStrictOrder()
        assertThat(columns.first().top).isGreaterThan(title.bottom)
    }

    @Test
    fun `a part with no time sat is left off the sitting card`() {
        val parts = mapOf(Section.ANAPANA to 600L, Section.VIPASSANA to 2_700L, Section.METTA to 0L)
        show(listOf(sitting("2026-12-17T06:05", 55, partSeconds = parts)))

        compose.onNodeWithText("Anapana").assertIsDisplayed()
        compose.onNodeWithText("Vipassana").assertIsDisplayed()
        compose.onNodeWithText("Metta").assertDoesNotExist()
    }

    @Test
    fun `a sitting card without part times shows only Duration`() {
        show(listOf(sitting("2026-12-17T06:05", 75)))

        compose.onNodeWithText("Duration").assertIsDisplayed()
        compose.onNodeWithText("Anapana").assertDoesNotExist()
        compose.onNodeWithText("Vipassana").assertDoesNotExist()
        compose.onNodeWithText("Metta").assertDoesNotExist()
    }

    @Test
    fun `sitting cards show when, title and time, newest first`() {
        show(listOf(sitting("2026-12-17T06:05", 61), sitting("2026-12-17T19:30", 60)))

        compose.onNodeWithText("Yesterday at 7:30 PM · Tracked in-app").assertIsDisplayed()
        compose.onNodeWithText("Evening Sitting").assertIsDisplayed()
        compose.onNodeWithText("1h").assertIsDisplayed()
        compose.onNodeWithText("Yesterday at 6:05 AM · Tracked in-app").assertIsDisplayed()
        compose.onNodeWithText("Morning Sitting").assertIsDisplayed()
        compose.onNodeWithText("1h 1m").assertIsDisplayed()
        val evening = compose.onNodeWithText("Evening Sitting").getUnclippedBoundsInRoot().top
        val morning = compose.onNodeWithText("Morning Sitting").getUnclippedBoundsInRoot().top
        assertThat(evening).isLessThan(morning)
    }

    @Test
    fun `a sitting added manually says so on its date line`() {
        show(listOf(sitting("2026-12-17T19:30", 45, source = SittingSource.MANUAL)))

        compose.onNodeWithText("Yesterday at 7:30 PM · Added manually").assertIsDisplayed()
        compose.onNodeWithText("Tracked in-app", substring = true).assertDoesNotExist()
    }

    @Test
    fun `with no sittings it shows a grey streak, the dawn picture and a clear start button`() {
        show()

        compose.onNodeWithContentDescription("0 week streak").assertIsDisplayed()
        compose.onNodeWithTag(HomeTags.STREAK_CARD).assert(!hasText("this week", substring = true))
        compose.onNodeWithText("Begin your practice").assertIsDisplayed()
        compose.onNodeWithText("One hour for yourself").assertIsDisplayed()
        compose.onNodeWithText("Start your first sitting").assertIsDisplayed()
        compose
            .onNodeWithTag(
                HomeTags.day(4),
                useUnmergedTree = true,
            ).assertContentDescriptionEquals("Friday, not done")
    }

    @Test
    fun `with sittings there is no empty hint`() {
        show(mockupWeek)

        compose.onNodeWithText("Begin your practice").assertDoesNotExist()
    }

    @Test
    fun `a paused sitting shows its time with Resume and Delete`() {
        show(listOf(sitting("2026-12-17T19:30", 60)), paused = paused())

        compose.onNodeWithText("Paused sitting").assertIsDisplayed()
        compose.onNodeWithText("6:40 sat").assertIsDisplayed()
        compose.onNodeWithText("Resume").assertIsDisplayed()
        compose.onNodeWithText("Delete").assertIsDisplayed()
    }

    @Test
    fun `Resume carries on the paused sitting in the player`() {
        show(paused = paused())

        compose.onNodeWithText("Resume").performClick()

        assertThat(container.player.calls).containsExactly("resumeKept")
        assertThat(navigator.visited).containsExactly("player")
    }

    @Test
    fun `Delete throws the paused sitting away`() {
        show(paused = paused())

        compose.onNodeWithText("Delete").performClick()

        assertThat(container.player.calls).containsExactly("discard")
    }

    @Test
    fun `without a paused sitting there is no paused card`() {
        show(mockupWeek)

        compose.onNodeWithText("Paused sitting").assertDoesNotExist()
    }

    @Test
    fun `plus opens the add form`() {
        show()

        compose.onNodeWithContentDescription("Add a sitting by hand").performClick()

        assertThat(navigator.visited).containsExactly("add")
    }

    @Test
    fun `the avatar shows the first letter of the name and opens the profile`() {
        show()

        compose.onNodeWithText("A", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Your profile").performClick()

        assertThat(navigator.visited).containsExactly("profile")
    }

    @Test
    fun `the avatar shows the google photo when there is one`() {
        show(user = FakeAuthRepository.USER.copy(photoUrl = "https://lh3.googleusercontent.com/a/me=s96-c"))

        compose.onNodeWithTag(UserAvatarTags.PHOTO, useUnmergedTree = true).assertExists()
        // The letter stays underneath, for while the photo loads or when offline.
        compose.onNodeWithText("A", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `the avatar shows only the letter when there is no photo`() {
        show(user = FakeAuthRepository.USER.copy(photoUrl = null))

        compose.onNodeWithTag(UserAvatarTags.PHOTO, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `tapping the streak opens the calendar`() {
        show(mockupWeek)

        compose.onNodeWithContentDescription("6 week streak").performClick()

        assertThat(navigator.visited).containsExactly("calendar")
    }

    @Test
    fun `tapping a sitting card opens its session screen without petals`() {
        show(listOf(sitting("2026-12-17T19:30", 60, id = "abc")))

        compose.onNodeWithTag(HomeTags.card("abc")).performClick()

        assertThat(navigator.visited).containsExactly("sitting:abc:no-petals")
    }

    @Test
    fun `Share and the more button on a card do not open the session`() {
        show(listOf(sitting("2026-12-17T19:30", 60, id = "abc")))

        compose.onNodeWithTag(HomeTags.share("abc")).performScrollTo().performClick()
        compose.onNodeWithTag(HomeTags.more("abc")).performScrollTo().performClick()

        assertThat(navigator.visited).containsExactly("share:abc")
    }

    @Test
    fun `a sitting card shows the title first, then when it was`() {
        show(listOf(sitting("2026-12-17T19:30", 60)))

        val title = compose.onNodeWithText("Evening Sitting", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val whenLine =
            compose
                .onNodeWithText("Yesterday at 7:30 PM · Tracked in-app", useUnmergedTree = true)
                .getUnclippedBoundsInRoot()
        assertThat(whenLine.top).isGreaterThan(title.bottom)
    }

    @Test
    fun `the more button on a sitting added by hand opens a menu with Edit and Delete`() {
        show(listOf(sitting("2026-12-17T19:30", 60, id = "abc", source = SittingSource.MANUAL)))

        compose.onNodeWithTag(HomeTags.more("abc")).assertHasClickAction()
        compose.onNodeWithContentDescription("More for this sitting").performClick()

        compose.onNodeWithText("Edit").assertIsDisplayed()
        compose.onNodeWithText("Delete").assertIsDisplayed()
        assertThat(navigator.visited).isEmpty()
    }

    @Test
    fun `the more button on a sitting tracked in the app offers Delete but no Edit`() {
        show(listOf(sitting("2026-12-17T19:30", 60, id = "abc", source = SittingSource.PLAYER)))

        compose.onNodeWithTag(HomeTags.more("abc")).performClick()

        compose.onNodeWithText("Delete").assertIsDisplayed()
        compose.onNodeWithText("Edit").assertDoesNotExist()
    }

    @Test
    fun `Edit in the menu opens the edit form for that sitting`() {
        show(
            listOf(
                sitting("2026-12-17T06:05", 61, id = "thu-morning"),
                sitting("2026-12-17T19:30", 60, id = "thu-evening", source = SittingSource.MANUAL),
            ),
        )

        compose.onNodeWithTag(HomeTags.more("thu-evening")).performClick()
        compose.onNodeWithText("Edit").performClick()

        assertThat(navigator.visited).containsExactly("edit:thu-evening")
        compose.onNodeWithText("Edit").assertDoesNotExist()
    }

    @Test
    fun `Share under a card opens the share screen for that sitting`() {
        show(mockupWeek)

        compose
            .onNodeWithTag(HomeTags.share("thu-evening"))
            .performScrollTo()
            .assertHasClickAction()
            .performClick()

        assertThat(navigator.visited).containsExactly("share:thu-evening")
    }

    @Test
    fun `Share is a button set in from the card edges`() {
        show(mockupWeek)

        // List padding (8) + space around the button (16).
        val bounds = compose.onNodeWithTag(HomeTags.share("thu-evening")).performScrollTo().getUnclippedBoundsInRoot()
        assertThat(bounds.left.value).isAtLeast(24f)
        assertThat((bounds.bottom - bounds.top).value).isAtLeast(44f)
    }

    @Test
    fun `Delete in the menu asks first`() {
        show(listOf(sitting("2026-12-17T19:30", 60, id = "abc")))

        compose.onNodeWithTag(HomeTags.more("abc")).performClick()
        compose.onNodeWithText("Delete").performClick()

        compose.onNodeWithText("Delete this sitting?").assertIsDisplayed()
        compose.onNodeWithText("This can't be undone").assertIsDisplayed()
        compose.onNodeWithText("Cancel").assertIsDisplayed()
        compose.onNodeWithText("Delete").assertIsDisplayed()
        assertThat(container.sittings.all.value).hasSize(1)
    }

    @Test
    fun `Cancel keeps the sitting`() {
        show(listOf(sitting("2026-12-17T19:30", 60, id = "abc")))

        compose.onNodeWithTag(HomeTags.more("abc")).performClick()
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Delete this sitting?").assertDoesNotExist()
        compose.onNodeWithText("Evening Sitting").assertIsDisplayed()
        assertThat(
            container.sittings.all.value
                .map { it.id },
        ).containsExactly("abc")
    }

    @Test
    fun `confirming Delete removes the sitting and updates the streak`() {
        show(mockupWeek)
        compose.onNodeWithTag(HomeTags.day(2), useUnmergedTree = true).assertContentDescriptionEquals("Wednesday, done")

        compose.onNodeWithTag(HomeTags.more("2026-12-16T06:00")).performClick()
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithTag(HomeTags.DELETE_CONFIRM).assertIsDisplayed()
        compose
            .onNode(hasText("Delete") and hasAnyAncestor(hasTestTag(HomeTags.DELETE_CONFIRM)))
            .performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Delete this sitting?").assertDoesNotExist()
        compose
            .onNodeWithTag(
                HomeTags.day(2),
                useUnmergedTree = true,
            ).assertContentDescriptionEquals("Wednesday, not done")
        assertThat(
            container.sittings.all.value
                .map { it.id },
        ).doesNotContain("2026-12-16T06:00")
        assertThat(container.sittings.all.value).hasSize(mockupWeek.size - 1)
    }

    @Test
    fun `the start button on an empty Home opens Sit`() {
        show()

        compose.onNodeWithText("Start your first sitting").performClick()

        assertThat(navigator.visited).containsExactly("sit")
    }

    @Test
    fun `the bottom bar opens Sit and Progress`() {
        show()

        compose.onNodeWithText("Sit").performClick()
        compose.onNodeWithText("Progress").performClick()

        assertThat(navigator.visited).containsExactly("sit", "progress").inOrder()
    }

    /** Shows Home itself with one card, so the test does not depend on the achievement rules. */
    private fun showCard(
        achievements: List<Achievement>,
        parts: List<Pair<Section, String>> = emptyList(),
        streakBanner: String? = null,
    ) {
        val card =
            SittingCardState(
                id = "today",
                whenLine = "Today at 6:18 AM",
                source = SittingSource.PLAYER,
                title = "Morning Sitting",
                time = "1h 5m",
                sky = TimeOfDay.MORNING,
                parts = parts,
                achievements = achievements,
                streakBanner = streakBanner,
            )
        val state = HomeState("A", null, StreakWeek(6, emptyList(), emptyList()), null, listOf(card))
        compose.setContent {
            AniccaTheme {
                HomeScreen(state, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, showTips = false, onTipsDone = {})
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
    fun `the first sitting shows its achievements on the card`() {
        show(listOf(sitting("2026-12-17T06:05", 75)))

        compose.onNodeWithText("Achievements", useUnmergedTree = true).assertIsDisplayed()
        assertThat(
            compose.onAllNodesWithTag(AchievementTags.BADGE, useUnmergedTree = true).fetchSemanticsNodes(),
        ).isNotEmpty()
    }

    @Test
    fun `a card with no achievements shows no Achievements part`() {
        showCard(emptyList())

        compose.onNodeWithText("Achievements").assertDoesNotExist()
        compose.onAllNodesWithTag(AchievementTags.BADGE).assertCountEquals(0)
    }

    @Test
    fun `a card with one achievement shows the badge and its name`() {
        showCard(listOf(Achievement(AchievementKind.LONGEST_MONTH)))

        compose.onNodeWithText("Achievements", useUnmergedTree = true).assertIsDisplayed()
        compose.onAllNodesWithTag(AchievementTags.BADGE, useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithText("Longest sitting this month", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("1 achievement", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `a card with five achievements shows three badges and +2, without names`() {
        showCard(five, parts = listOf(Section.ANAPANA to "10m", Section.VIPASSANA to "45m", Section.METTA to "10m"))

        compose.onAllNodesWithTag(AchievementTags.BADGE, useUnmergedTree = true).assertCountEquals(3)
        compose.onNodeWithText("+2", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("5 achievements", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Longest sitting this month", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `achievements sit between the times and the sky strip`() {
        showCard(listOf(Achievement(AchievementKind.LONGEST_MONTH)))

        val time = compose.onNodeWithText("1h 5m", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val label = compose.onNodeWithText("Achievements", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val share = compose.onNodeWithTag(HomeTags.share("today"), useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertThat(label.top).isGreaterThan(time.bottom)
        assertThat(share.top).isGreaterThan(label.bottom)
    }

    @Test
    fun `the first sitting of a 10th week in a row shows the streak banner on its card`() {
        val earlier =
            (1L..9L).map {
                sitting(
                    "${LocalDate.parse("2026-12-07").minus(it - 1, DateTimeUnit.WEEK)}T06:00",
                    60,
                )
            }
        show(listOf(sitting("2026-12-17T06:05", 30)) + earlier)

        // The streak card at the top says "10 week streak" too.
        compose
            .onNode(
                hasText("10 week streak") and hasAnyAncestor(hasTestTag(STREAK_BANNER_TAG)),
                useUnmergedTree = true,
            ).assertIsDisplayed()
    }

    @Test
    fun `only the first sitting of a week gets the banner`() {
        val earlier =
            (1L..9L).map {
                sitting(
                    "${LocalDate.parse("2026-12-07").minus(it - 1, DateTimeUnit.WEEK)}T06:00",
                    60,
                )
            }
        val sittings =
            earlier + sitting("2026-12-14T06:00", 30, id = "first") + sitting("2026-12-17T06:00", 30, id = "second")

        val res = RuntimeEnvironment.getApplication().resources
        val cards =
            homeState(sittings, null, null, clock.now(), zone, res).cards.associate {
                it.id to
                    it.streakBanner
            }

        assertThat(cards["first"]).isEqualTo("10 week streak")
        assertThat(cards["second"]).isNull()
    }

    @Test
    fun `a card with a streak banner shows it above Achievements`() {
        showCard(listOf(Achievement(AchievementKind.LONGEST_MONTH)), streakBanner = "52 week streak")

        val banner =
            compose
                .onNodeWithTag(
                    STREAK_BANNER_TAG,
                    useUnmergedTree = true,
                ).assertIsDisplayed()
                .getUnclippedBoundsInRoot()
        val label = compose.onNodeWithText("Achievements", useUnmergedTree = true).getUnclippedBoundsInRoot()
        compose.onNodeWithText("52 week streak", useUnmergedTree = true).assertIsDisplayed()
        assertThat(label.top).isAtLeast(banner.bottom)
    }

    @Test
    fun `a card with no streak banner shows none`() {
        showCard(emptyList())

        compose.onNodeWithTag(STREAK_BANNER_TAG).assertDoesNotExist()
    }

    private fun paused() =
        PausedSitting(
            startedAt = LocalDateTime.parse("2026-12-18T06:00").toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE),
            startWithAnapana = true,
            timeSatSeconds = 400,
            sectionIndex = 0,
            sectionElapsedSeconds = 400,
        )
}
