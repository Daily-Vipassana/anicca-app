package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ManualSittingTest {
    private val kolkata = ZoneId.of("Asia/Kolkata")

    private fun at(
        date: String,
        time: String,
    ): ZonedDateTime = ZonedDateTime.of(LocalDate.parse(date), LocalTime.parse(time), kolkata)

    // Defaults

    @Test
    fun `a new form starts today, now rounded down to 5 minutes, for 1 hour`() {
        val now = at("2026-12-14", "19:07:42")

        val draft = ManualSittingDraft.startingAt(now)

        assertThat(draft.date).isEqualTo(LocalDate.parse("2026-12-14"))
        assertThat(draft.startTime).isEqualTo(LocalTime.of(19, 5))
        assertThat(draft.durationMinutes).isEqualTo(60)
    }

    @Test
    fun `a time already on a 5 minute mark is kept`() {
        val now = at("2026-12-14", "19:00")

        val draft = ManualSittingDraft.startingAt(now)

        assertThat(draft.startTime).isEqualTo(LocalTime.of(19, 0))
    }

    @Test
    fun `just after midnight the default is today at midnight`() {
        val now = at("2026-12-15", "00:03:59")

        val draft = ManualSittingDraft.startingAt(now)

        assertThat(draft.date).isEqualTo(LocalDate.parse("2026-12-15"))
        assertThat(draft.startTime).isEqualTo(LocalTime.MIDNIGHT)
    }

    @Test
    fun `the default form can be saved`() {
        val now = at("2026-12-14", "19:07")

        val problem = ManualSittingDraft.startingAt(now).problem(now)

        assertThat(problem).isNull()
    }

    // Duration

    @Test
    fun `zero duration is refused`() {
        val now = at("2026-12-14", "19:00")
        val draft = ManualSittingDraft.startingAt(now).copy(durationMinutes = 0)

        assertThat(draft.problem(now)).isEqualTo(ManualSittingProblem.NO_DURATION)
    }

    @Test
    fun `negative duration is refused`() {
        val now = at("2026-12-14", "19:00")
        val draft = ManualSittingDraft.startingAt(now).copy(durationMinutes = -5)

        assertThat(draft.problem(now)).isEqualTo(ManualSittingProblem.NO_DURATION)
    }

    @Test
    fun `one minute is enough`() {
        val now = at("2026-12-14", "19:00")
        val draft = ManualSittingDraft.startingAt(now).copy(durationMinutes = 1)

        assertThat(draft.problem(now)).isNull()
    }

    @Test
    fun `exactly 24 hours is allowed`() {
        val now = at("2026-12-14", "19:00")
        val draft = ManualSittingDraft.startingAt(now).copy(durationMinutes = 24 * 60)

        assertThat(draft.problem(now)).isNull()
    }

    @Test
    fun `more than 24 hours is refused`() {
        val now = at("2026-12-14", "19:00")
        val draft = ManualSittingDraft.startingAt(now).copy(durationMinutes = 24 * 60 + 1)

        assertThat(draft.problem(now)).isEqualTo(ManualSittingProblem.TOO_LONG)
    }

    // Start time

    @Test
    fun `a start time later today is refused`() {
        val now = at("2026-12-14", "19:07")
        val draft = ManualSittingDraft.startingAt(now).copy(startTime = LocalTime.of(19, 10))

        assertThat(draft.problem(now)).isEqualTo(ManualSittingProblem.IN_THE_FUTURE)
    }

    @Test
    fun `a start time exactly now is allowed`() {
        val now = at("2026-12-14", "19:10")
        val draft = ManualSittingDraft.startingAt(now).copy(startTime = LocalTime.of(19, 10))

        assertThat(draft.problem(now)).isNull()
    }

    @Test
    fun `tomorrow is refused even at an earlier time of day`() {
        val now = at("2026-12-14", "19:00")
        val draft = ManualSittingDraft(LocalDate.parse("2026-12-15"), LocalTime.of(6, 0), 60)

        assertThat(draft.problem(now)).isEqualTo(ManualSittingProblem.IN_THE_FUTURE)
    }

    @Test
    fun `yesterday late evening is allowed just after midnight`() {
        val now = at("2026-12-15", "00:05")
        val draft = ManualSittingDraft(LocalDate.parse("2026-12-14"), LocalTime.of(23, 30), 60)

        assertThat(draft.problem(now)).isNull()
    }

    @Test
    fun `a sitting that started in the past may end after now`() {
        val now = at("2026-12-14", "19:05")
        val draft = ManualSittingDraft(LocalDate.parse("2026-12-14"), LocalTime.of(19, 0), 60)

        assertThat(draft.problem(now)).isNull()
    }

    @Test
    fun `no duration is reported before a future start`() {
        val now = at("2026-12-14", "19:00")
        val draft = ManualSittingDraft(LocalDate.parse("2026-12-15"), LocalTime.of(6, 0), 0)

        assertThat(draft.problem(now)).isEqualTo(ManualSittingProblem.NO_DURATION)
    }

    // Building the sitting

    @Test
    fun `saving builds a hand-added sitting with the chosen start and length`() {
        val now = at("2026-12-14", "21:00")
        val draft = ManualSittingDraft(LocalDate.parse("2026-12-14"), LocalTime.of(19, 0), 75)

        val sitting = draft.toSitting(now, newId = { "id-1" })

        assertThat(sitting)
            .isEqualTo(
                Sitting(
                    id = "id-1",
                    startedAt = Instant.parse("2026-12-14T13:30:00Z"),
                    timeSatSeconds = 75 * 60L,
                    source = SittingSource.MANUAL,
                    startWithAnapana = null,
                ),
            )
    }

    @Test
    fun `each saved sitting gets a new id by default`() {
        val now = at("2026-12-14", "21:00")
        val draft = ManualSittingDraft.startingAt(now)

        val first = draft.toSitting(now)
        val second = draft.toSitting(now)

        assertThat(first.id).isNotEmpty()
        assertThat(first.id).isNotEqualTo(second.id)
    }

    @Test
    fun `the start is read in the phone's time zone`() {
        val now = ZonedDateTime.of(LocalDate.parse("2026-12-14"), LocalTime.of(12, 0), ZoneId.of("Europe/London"))
        val draft = ManualSittingDraft(LocalDate.parse("2026-12-14"), LocalTime.of(6, 0), 60)

        val sitting = draft.toSitting(now, newId = { "x" })

        assertThat(sitting.startedAt).isEqualTo(Instant.parse("2026-12-14T06:00:00Z"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a form with a problem can't be turned into a sitting`() {
        val now = at("2026-12-14", "19:00")
        val draft = ManualSittingDraft.startingAt(now).copy(durationMinutes = 0)

        draft.toSitting(now)
    }

    // What the rows show

    @Test
    fun `the date row says Today, Yesterday, or the weekday and date`() {
        val today = LocalDate.parse("2026-12-14")

        assertThat(formatManualDate(today, today)).isEqualTo("Today")
        assertThat(formatManualDate(LocalDate.parse("2026-12-13"), today)).isEqualTo("Yesterday")
        assertThat(formatManualDate(LocalDate.parse("2026-12-10"), today)).isEqualTo("Thu 10 Dec")
    }

    @Test
    fun `a date in an earlier year shows the year`() {
        val today = LocalDate.parse("2026-01-02")

        assertThat(formatManualDate(LocalDate.parse("2025-12-31"), today)).isEqualTo("Wed 31 Dec 2025")
    }

    @Test
    fun `the start time row uses a 12 hour clock`() {
        assertThat(formatManualTime(LocalTime.of(19, 0))).isEqualTo("7:00 PM")
        assertThat(formatManualTime(LocalTime.MIDNIGHT)).isEqualTo("12:00 AM")
        assertThat(formatManualTime(LocalTime.of(6, 5))).isEqualTo("6:05 AM")
    }

    @Test
    fun `the duration row shows hours and minutes, leaving out zero parts`() {
        assertThat(formatManualDuration(60)).isEqualTo("1h")
        assertThat(formatManualDuration(120)).isEqualTo("2h")
        assertThat(formatManualDuration(95)).isEqualTo("1h 35m")
        assertThat(formatManualDuration(30)).isEqualTo("30m")
        assertThat(formatManualDuration(0)).isEqualTo("0m")
    }
}
