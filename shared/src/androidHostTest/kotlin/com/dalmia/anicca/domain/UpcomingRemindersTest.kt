package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import org.junit.Test
import kotlin.time.Instant

class UpcomingRemindersTest {
    private val india = TimeZoneContext.System.get("Asia/Kolkata")

    private fun at(text: String): Instant =
        LocalDateTime.parse(text).toInstant(india, TransitionHandler.USE_OFFSET_BEFORE)

    private fun sitting(startedAt: String) =
        Sitting(id = startedAt, startedAt = at(startedAt), timeSatSeconds = 3600, source = SittingSource.PLAYER)

    // Both reminders on, morning 06:00 and evening 19:00.
    private val settings = ReminderSettings()

    private fun upcoming(
        now: String,
        sittings: List<Sitting> = emptyList(),
        reminders: ReminderSettings = settings,
    ) = Reminders.upcoming(reminders, at(now), india, sittings)

    @Test
    fun `before the morning reminder, both reminders are set for each of the next 30 days`() {
        val list = upcoming("2026-12-21T05:00")

        assertThat(list).hasSize(60)
        assertThat(list.first().at).isEqualTo(at("2026-12-21T06:00"))
        assertThat(list.last().at).isEqualTo(at("2027-01-19T19:00"))
        assertThat(list.map { it.date }.distinct()).hasSize(30)
    }

    @Test
    fun `a reminder whose time has passed today is not set for today`() {
        val list = upcoming("2026-12-21T06:00")

        assertThat(list).hasSize(59)
        assertThat(list.first().slot).isEqualTo(ReminderSlot.EVENING)
        assertThat(list.first().date).isEqualTo(LocalDate(2026, 12, 21))
    }

    @Test
    fun `a sitting this morning skips only today's morning reminder`() {
        val list = upcoming("2026-12-21T05:30", sittings = listOf(sitting("2026-12-21T05:00")))

        val mornings = list.filter { it.slot == ReminderSlot.MORNING }.map { it.date }
        assertThat(mornings).doesNotContain(LocalDate(2026, 12, 21))
        assertThat(mornings).contains(LocalDate(2026, 12, 22))
        assertThat(list.filter { it.slot == ReminderSlot.EVENING }).hasSize(30)
    }

    @Test
    fun `a switched off reminder is never set`() {
        val off = settings.copy(evening = settings.evening.copy(enabled = false))

        val list = upcoming("2026-12-21T05:00", reminders = off)

        assertThat(list.map { it.slot }.distinct()).containsExactly(ReminderSlot.MORNING)
    }

    @Test
    fun `with a streak and nothing yet this week, Sunday evening asks to keep the streak`() {
        val list = upcoming("2026-12-21T05:00", sittings = listOf(sitting("2026-12-16T06:00")))

        val sunday = list.filter { it.date == LocalDate(2026, 12, 27) }
        assertThat(sunday.map { it.message })
            .containsExactly(ReminderMessage.Sit(ReminderSlot.MORNING), ReminderMessage.KeepStreak(1))
            .inOrder()
    }

    @Test
    fun `with a sitting already this week, Sunday evening is the usual reminder`() {
        val list =
            upcoming("2026-12-22T05:00", sittings = listOf(sitting("2026-12-16T06:00"), sitting("2026-12-21T06:00")))

        assertThat(list.last().message).isEqualTo(ReminderMessage.Sit(ReminderSlot.EVENING))
    }
}
