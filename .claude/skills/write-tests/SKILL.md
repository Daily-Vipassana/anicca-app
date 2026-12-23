---
name: write-tests
description: Write unit, Robolectric or Compose UI tests in this repo the house way. Use when adding behaviour, fixing a bug, or when coverage or the tests-changed rule fails.
---

# Writing tests

## Pick the right layer
| Testing… | Layer | Location |
|---|---|---|
| A rule (time sat, streak, under-10-min, reminders, progress, medals) | Unit (JUnit + Truth) | `shared/src/androidHostTest/kotlin/com/dalmia/anicca/domain/` |
| Repository, sync mapping, player section logic | JUnit + Truth (Robolectric for Android-only code) | `shared/src/androidHostTest/kotlin/…/data/`, `…/player/`; Android-only code in `app/src/test/java/…/data/`, `…/player/` |
| A screen reacting to taps | Compose UI test on Robolectric | `app/src/test/java/…/ui/<screen>/<Screen>Test.kt` |
| A whole user journey | Maestro (see `e2e-flow` skill) | `maestro/flows/` |

Test a rule in the lowest layer that can catch it.

## House style
- Name tests as sentences with backticks: `` fun `skipped section does not count toward time sat`() ``.
- Structure each test as Arrange / Act / Assert, separated by blank lines. Use Truth's `assertThat`.
- Pass a fake `Clock` or plain timestamps. Never call `System.currentTimeMillis()` or `Thread.sleep`.
- For time-based rules, cover the edges:
  - Week boundaries (Monday 00:00). Streak weeks start Monday, local time.
  - Exactly 10:00, plus 9:59 and 10:01, for the under-10-minute rule.
  - Pause/skip combinations.
  - Midnight and time zone changes.
- Every bug fix gets a test that fails before the fix.

## Unit example
```kotlin
class TimeSatTest {
    @Test
    fun `skipped section does not count toward time sat`() {
        val events = listOf(Played(0, 300), Skipped(300, 1800), Played(1800, 2100))

        val timeSat = timeSat(events)

        assertThat(timeSat).isEqualTo(600.seconds)
    }
}
```

## Robolectric / Compose UI example
```kotlin
@RunWith(AndroidJUnit4::class)
class SitScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `turning off Anapana starts with Vipassana`() {
        var started: Recording? = null
        compose.setContent { SitScreen(state = SitState(), onStart = { started = it }) }

        compose.onNodeWithText("Start with Anapana").performClick()
        compose.onNodeWithContentDescription("Start").performClick()

        assertThat(started?.sections).isEqualTo(Sections.VipassanaMetta)
    }
}
```

## Coverage
- Gate: `./gradlew :app:koverVerifyLogic`, ≥80% lines on `domain` + `data`.
- If it fails, add real assertions for the uncovered branches. Look in `app/build/reports/kover/htmlLogic/`.
- Don't exclude code just to pass.
