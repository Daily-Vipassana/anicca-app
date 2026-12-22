package com.dalmia.anicca.ui.common

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class RememberNowTest {
    @get:Rule
    val compose = createComposeRule()

    private val zone = ZoneId.of("Asia/Kolkata")
    private val beforeMidnight = LocalDateTime.parse("2026-12-22T23:59:30").atZone(zone).toInstant()
    private val afterMidnight = LocalDateTime.parse("2026-12-23T00:00:05").atZone(zone).toInstant()
    private var time = beforeMidnight
    private val clock =
        object : Clock() {
            override fun getZone() = this@RememberNowTest.zone

            override fun withZone(zone: ZoneId?) = this

            override fun instant(): Instant = time
        }

    @Test
    fun `now moves to the new day at local midnight while the screen stays open`() {
        compose.mainClock.autoAdvance = false
        compose.setContent { Text(rememberNow(clock).toString()) }
        compose.onNodeWithText(beforeMidnight.toString()).assertExists()

        time = afterMidnight
        compose.mainClock.advanceTimeBy(20_000)
        compose.onNodeWithText(beforeMidnight.toString()).assertExists()

        compose.mainClock.advanceTimeBy(15_000)
        compose.onNodeWithText(afterMidnight.toString()).assertExists()
    }
}
