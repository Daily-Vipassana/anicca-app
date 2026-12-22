package com.dalmia.anicca.widget

import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class WidgetStateTest {
    private val zone: ZoneId = ZoneId.of("Asia/Kolkata")

    // 2026-12-21 is a Monday.
    private fun at(
        local: String,
        zone: ZoneId = this.zone,
    ): Instant = LocalDateTime.parse(local).atZone(zone).toInstant()

    private fun sat(local: String) = Sitting(local, at(local), 3_600, SittingSource.MANUAL)

    @Test
    fun `each day shows done, missed, today or still to come`() {
        val sittings = listOf(sat("2026-12-21T06:00"), sat("2026-12-23T06:00"))

        val state = widgetState(sittings, at("2026-12-24T20:00"), zone)

        assertThat(state.days)
            .containsExactly(
                WidgetDay.DONE,
                WidgetDay.MISSED,
                WidgetDay.DONE,
                WidgetDay.TODAY,
                WidgetDay.FUTURE,
                WidgetDay.FUTURE,
                WidgetDay.FUTURE,
            ).inOrder()
    }

    @Test
    fun `each day carries its day of the month, Monday first`() {
        val state = widgetState(emptyList(), at("2026-12-31T10:00"), zone)

        assertThat(state.dates).containsExactly(28, 29, 30, 31, 1, 2, 3).inOrder()
    }

    @Test
    fun `today turns done once there is a sitting today`() {
        val state = widgetState(listOf(sat("2026-12-22T06:00")), at("2026-12-22T20:00"), zone)

        assertThat(state.days[1]).isEqualTo(WidgetDay.DONE_TODAY)
    }

    @Test
    fun `on a new Monday with nothing yet, last week still keeps the streak`() {
        val sittings = listOf(sat("2026-12-14T06:00"), sat("2026-12-07T06:00"))

        val state = widgetState(sittings, at("2026-12-21T05:00"), zone)

        assertThat(state.weeks).isEqualTo(2)
        assertThat(state.days.first()).isEqualTo(WidgetDay.TODAY)
        assertThat(state.days.drop(1)).containsExactlyElementsIn(List(6) { WidgetDay.FUTURE })
    }

    @Test
    fun `no sittings shows a zero streak and an empty week`() {
        val state = widgetState(emptyList(), at("2026-12-23T10:00"), zone)

        assertThat(state.weeks).isEqualTo(0)
        assertThat(state.days)
            .containsExactly(
                WidgetDay.MISSED,
                WidgetDay.MISSED,
                WidgetDay.TODAY,
                WidgetDay.FUTURE,
                WidgetDay.FUTURE,
                WidgetDay.FUTURE,
                WidgetDay.FUTURE,
            ).inOrder()
    }

    @Test
    fun `the days follow the time zone the widget is drawn in`() {
        // 01:00 Tuesday in India is still Monday evening in London.
        val sittings = listOf(sat("2026-12-22T01:00"))
        val london = ZoneId.of("Europe/London")

        val state = widgetState(sittings, at("2026-12-22T12:00", london), london)

        assertThat(state.days[0]).isEqualTo(WidgetDay.DONE)
        assertThat(state.days[1]).isEqualTo(WidgetDay.TODAY)
    }
}
