package com.dalmia.anicca.ui.common

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.testing.TestClock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RememberNowTest {
    @get:Rule
    val compose = createComposeRule()

    private val zone = TimeZoneContext.System.get("Asia/Kolkata")
    private val beforeMidnight =
        LocalDateTime
            .parse(
                "2026-12-22T23:59:30",
            ).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE)
    private val afterMidnight =
        LocalDateTime
            .parse(
                "2026-12-23T00:00:05",
            ).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE)
    private val clock = TestClock(beforeMidnight, zone)

    @Test
    fun `now moves to the new day at local midnight while the screen stays open`() {
        compose.mainClock.autoAdvance = false
        compose.setContent { Text(rememberNow(clock).toString()) }
        compose.onNodeWithText(beforeMidnight.toString()).assertExists()

        clock.at = afterMidnight
        compose.mainClock.advanceTimeBy(20_000)
        compose.onNodeWithText(beforeMidnight.toString()).assertExists()

        compose.mainClock.advanceTimeBy(15_000)
        compose.onNodeWithText(afterMidnight.toString()).assertExists()
    }
}
