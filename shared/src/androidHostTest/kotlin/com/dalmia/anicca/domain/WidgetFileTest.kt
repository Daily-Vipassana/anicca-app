package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import org.junit.Test
import kotlin.time.Instant

class WidgetFileTest {
    private val zone: TimeZone = TimeZoneContext.System.get("Asia/Kolkata")

    // 2026-12-21 is a Monday.
    private fun at(local: String): Instant =
        LocalDateTime.parse(local).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE)

    private fun sat(local: String) = Sitting(local, at(local), 3_600, SittingSource.MANUAL)

    @Test
    fun `the file has this week's Monday, its done days, the streak and the theme`() {
        val sittings = listOf(sat("2026-12-21T06:00"), sat("2026-12-23T06:00"), sat("2026-12-14T06:00"))

        val json = widgetJson(sittings, at("2026-12-24T20:00"), zone, ThemeMode.DARK, null)

        assertThat(json).isEqualTo(
            """{"weekStart":"2026-12-21","done":[true,false,true,false,false,false,false],"weeks":2,"theme":"DARK"}""",
        )
    }

    @Test
    fun `with no sittings no day is done and the streak is 0`() {
        val json = widgetJson(emptyList(), at("2026-12-27T23:00"), zone, ThemeMode.DEVICE, null)

        assertThat(json).isEqualTo(
            """{"weekStart":"2026-12-21","done":[false,false,false,false,false,false,false],"weeks":0,"theme":"DEVICE"}""",
        )
    }

    @Test
    fun `the week and its days follow the phone's own date, not UTC`() {
        // Monday 00:30 in India is still Sunday in UTC.
        val json = widgetJson(listOf(sat("2026-12-28T00:30")), at("2026-12-28T00:40"), zone, ThemeMode.LIGHT, null)

        assertThat(json).startsWith("""{"weekStart":"2026-12-28","done":[true,false,""")
    }

    @Test
    fun `a saved language goes in the file, so the widget's words follow the app`() {
        val json = widgetJson(emptyList(), at("2026-12-23T08:00"), zone, ThemeMode.DEVICE, "hi")

        assertThat(json).endsWith(""","theme":"DEVICE","language":"hi"}""")
    }
}
