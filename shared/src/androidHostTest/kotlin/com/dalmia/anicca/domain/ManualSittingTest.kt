package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import org.junit.Test
import kotlin.time.Instant

class ManualSittingTest {
    /** English units, as in strings.xml. */
    private val units = DurationUnits({ "${it}h" }, { "${it}m" }, { "${it}s" })

    private val kolkata = TimeZoneContext.System.get("Asia/Kolkata")

    private fun at(
        date: String,
        time: String,
    ): Instant =
        LocalDateTime(LocalDate.parse(date), LocalTime.parse(time))
            .toInstant(kolkata, TransitionHandler.USE_OFFSET_BEFORE)

    // Defaults

    @Test
    fun `a new form starts today, now rounded down to 5 minutes, for 1 hour`() {
        val now = at("2026-12-14", "19:07:42")

        val draft = ManualSittingDraft.startingAt(now, kolkata)

        assertThat(draft.date).isEqualTo(LocalDate.parse("2026-12-14"))
        assertThat(draft.startTime).isEqualTo(LocalTime(19, 5))
        assertThat(draft.durationMinutes).isEqualTo(60)
    }

    @Test
    fun `a time already on a 5 minute mark is kept`() {
        val now = at("2026-12-14", "19:00")

        val draft = ManualSittingDraft.startingAt(now, kolkata)

        assertThat(draft.startTime).isEqualTo(LocalTime(19, 0))
    }

    @Test
    fun `just after midnight the default is today at midnight`() {
        val now = at("2026-12-15", "00:03:59")

        val draft = ManualSittingDraft.startingAt(now, kolkata)

        assertThat(draft.date).isEqualTo(LocalDate.parse("2026-12-15"))
        assertThat(draft.startTime).isEqualTo(LocalTime(0, 0))
    }

    @Test
    fun `the default form can be saved`() {
        val now = at("2026-12-14", "19:07")

        val problem = ManualSittingDraft.startingAt(now, kolkata).problem(now, kolkata)

        assertThat(problem).isNull()
    }

    // Duration

    @Test
    fun `zero duration is refused`() {
        val now = at("2026-12-14", "19:00")
        val draft = ManualSittingDraft.startingAt(now, kolkata).copy(durationMinutes = 0)

        assertThat(draft.problem(now, kolkata)).isEqualTo(ManualSittingProblem.NO_DURATION)
    }

    @Test
    fun `negative duration is refused`() {
        val now = at("2026-12-14", "19:00")
        val draft = ManualSittingDraft.startingAt(now, kolkata).copy(durationMinutes = -5)

        assertThat(draft.problem(now, kolkata)).isEqualTo(ManualSittingProblem.NO_DURATION)
    }

    @Test
    fun `one minute is enough`() {
        val now = at("2026-12-14", "19:00")
        val draft = ManualSittingDraft.startingAt(now, kolkata).copy(durationMinutes = 1)

        assertThat(draft.problem(now, kolkata)).isNull()
    }

    @Test
    fun `exactly 24 hours is allowed`() {
        val now = at("2026-12-14", "19:00")
        val draft = ManualSittingDraft.startingAt(now, kolkata).copy(durationMinutes = 24 * 60)

        assertThat(draft.problem(now, kolkata)).isNull()
    }

    @Test
    fun `more than 24 hours is refused`() {
        val now = at("2026-12-14", "19:00")
        val draft = ManualSittingDraft.startingAt(now, kolkata).copy(durationMinutes = 24 * 60 + 1)

        assertThat(draft.problem(now, kolkata)).isEqualTo(ManualSittingProblem.TOO_LONG)
    }

    // Start time

    @Test
    fun `a start time later today is refused`() {
        val now = at("2026-12-14", "19:07")
        val draft = ManualSittingDraft.startingAt(now, kolkata).copy(startTime = LocalTime(19, 10))

        assertThat(draft.problem(now, kolkata)).isEqualTo(ManualSittingProblem.IN_THE_FUTURE)
    }

    @Test
    fun `a start time exactly now is allowed`() {
        val now = at("2026-12-14", "19:10")
        val draft = ManualSittingDraft.startingAt(now, kolkata).copy(startTime = LocalTime(19, 10))

        assertThat(draft.problem(now, kolkata)).isNull()
    }

    @Test
    fun `tomorrow is refused even at an earlier time of day`() {
        val now = at("2026-12-14", "19:00")
        val draft = ManualSittingDraft(LocalDate.parse("2026-12-15"), LocalTime(6, 0), 60)

        assertThat(draft.problem(now, kolkata)).isEqualTo(ManualSittingProblem.IN_THE_FUTURE)
    }

    @Test
    fun `yesterday late evening is allowed just after midnight`() {
        val now = at("2026-12-15", "00:05")
        val draft = ManualSittingDraft(LocalDate.parse("2026-12-14"), LocalTime(23, 30), 60)

        assertThat(draft.problem(now, kolkata)).isNull()
    }

    @Test
    fun `a sitting that started in the past may end after now`() {
        val now = at("2026-12-14", "19:05")
        val draft = ManualSittingDraft(LocalDate.parse("2026-12-14"), LocalTime(19, 0), 60)

        assertThat(draft.problem(now, kolkata)).isNull()
    }

    @Test
    fun `no duration is reported before a future start`() {
        val now = at("2026-12-14", "19:00")
        val draft = ManualSittingDraft(LocalDate.parse("2026-12-15"), LocalTime(6, 0), 0)

        assertThat(draft.problem(now, kolkata)).isEqualTo(ManualSittingProblem.NO_DURATION)
    }

    // Building the sitting

    @Test
    fun `saving builds a hand-added sitting with the chosen start and length`() {
        val now = at("2026-12-14", "21:00")
        val draft = ManualSittingDraft(LocalDate.parse("2026-12-14"), LocalTime(19, 0), 75)

        val sitting = draft.toSitting(now, kolkata, newId = { "id-1" })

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
        val draft = ManualSittingDraft.startingAt(now, kolkata)

        val first = draft.toSitting(now, kolkata)
        val second = draft.toSitting(now, kolkata)

        assertThat(first.id).isNotEmpty()
        assertThat(first.id).isNotEqualTo(second.id)
    }

    @Test
    fun `the start is read in the phone's time zone`() {
        val london = TimeZoneContext.System.get("Europe/London")
        val now =
            LocalDateTime(LocalDate.parse("2026-12-14"), LocalTime(12, 0))
                .toInstant(london, TransitionHandler.USE_OFFSET_BEFORE)
        val draft = ManualSittingDraft(LocalDate.parse("2026-12-14"), LocalTime(6, 0), 60)

        val sitting = draft.toSitting(now, london, newId = { "x" })

        assertThat(sitting.startedAt).isEqualTo(Instant.parse("2026-12-14T06:00:00Z"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a form with a problem can't be turned into a sitting`() {
        val now = at("2026-12-14", "19:00")
        val draft = ManualSittingDraft.startingAt(now, kolkata).copy(durationMinutes = 0)

        draft.toSitting(now, kolkata)
    }

    // What the rows show

    @Test
    fun `the date row says today, yesterday, or the date`() {
        val today = LocalDate.parse("2026-12-14")

        assertThat(manualDay(today, today)).isEqualTo(SittingDay.Today)
        assertThat(manualDay(LocalDate.parse("2026-12-13"), today)).isEqualTo(SittingDay.Yesterday)
        assertThat(manualDay(LocalDate.parse("2026-12-10"), today))
            .isEqualTo(SittingDay.Date(LocalDate.parse("2026-12-10"), withYear = false))
    }

    @Test
    fun `a date in an earlier year shows the year`() {
        val today = LocalDate.parse("2026-01-02")

        assertThat(manualDay(LocalDate.parse("2025-12-31"), today))
            .isEqualTo(SittingDay.Date(LocalDate.parse("2025-12-31"), withYear = true))
    }

    @Test
    fun `the duration row shows hours and minutes, leaving out zero parts`() {
        assertThat(formatManualDuration(60, units)).isEqualTo("1h")
        assertThat(formatManualDuration(120, units)).isEqualTo("2h")
        assertThat(formatManualDuration(95, units)).isEqualTo("1h 35m")
        assertThat(formatManualDuration(30, units)).isEqualTo("30m")
        assertThat(formatManualDuration(0, units)).isEqualTo("0m")
    }
}
