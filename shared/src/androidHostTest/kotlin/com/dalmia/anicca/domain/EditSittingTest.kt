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

class EditSittingTest {
    private val kolkata = TimeZoneContext.System.get("Asia/Kolkata")

    private fun at(
        date: String,
        time: String,
    ): Instant =
        LocalDateTime(LocalDate.parse(date), LocalTime.parse(time))
            .toInstant(kolkata, TransitionHandler.USE_OFFSET_BEFORE)

    private val now = at("2026-12-15", "09:00")

    private val timed =
        Sitting(
            id = "timed-1",
            startedAt = at("2026-12-15", "06:02:37"),
            timeSatSeconds = 30 * 60 + 52L,
            source = SittingSource.PLAYER,
            startWithAnapana = true,
        )

    // Filling the form

    @Test
    fun `the edit form starts with the sitting's date and start time in the phone's time zone`() {
        val draft = ManualSittingDraft.editing(timed, kolkata)

        assertThat(draft.date).isEqualTo(LocalDate.parse("2026-12-15"))
        assertThat(draft.startTime).isEqualTo(LocalTime(6, 2))
    }

    @Test
    fun `the edit form rounds the time sat to the nearest minute`() {
        assertThat(ManualSittingDraft.editing(timed, kolkata).durationMinutes).isEqualTo(31)
        assertThat(ManualSittingDraft.editing(timed.copy(timeSatSeconds = 60 * 60 + 29), kolkata).durationMinutes)
            .isEqualTo(60)
    }

    @Test
    fun `a sitting under a minute shows 1 minute so it can still be saved`() {
        val short = timed.copy(timeSatSeconds = 20)

        val draft = ManualSittingDraft.editing(short, kolkata)

        assertThat(draft.durationMinutes).isEqualTo(1)
        assertThat(draft.problem(now, kolkata)).isNull()
    }

    @Test
    fun `a sitting that started just before midnight shows the day before`() {
        val late = timed.copy(startedAt = at("2026-12-14", "23:58:10"))

        val draft = ManualSittingDraft.editing(late, kolkata)

        assertThat(draft.date).isEqualTo(LocalDate.parse("2026-12-14"))
        assertThat(draft.startTime).isEqualTo(LocalTime(23, 58))
    }

    // Saving the edit

    @Test
    fun `saving an edit keeps the sitting's id and source`() {
        val draft = ManualSittingDraft.editing(timed, kolkata).copy(durationMinutes = 45)

        val edited = draft.applyTo(timed, now, kolkata)

        assertThat(edited.id).isEqualTo("timed-1")
        assertThat(edited.source).isEqualTo(SittingSource.PLAYER)
        assertThat(edited.startWithAnapana).isTrue()
    }

    @Test
    fun `a new duration replaces the time sat`() {
        val draft = ManualSittingDraft.editing(timed, kolkata).copy(durationMinutes = 45)

        val edited = draft.applyTo(timed, now, kolkata)

        assertThat(edited.timeSatSeconds).isEqualTo(45 * 60L)
        assertThat(edited.startedAt).isEqualTo(timed.startedAt)
    }

    @Test
    fun `a new date and start time replace when it started`() {
        val draft =
            ManualSittingDraft
                .editing(timed, kolkata)
                .copy(date = LocalDate.parse("2026-12-13"), startTime = LocalTime(19, 30))

        val edited = draft.applyTo(timed, now, kolkata)

        assertThat(edited.startedAt).isEqualTo(at("2026-12-13", "19:30"))
        assertThat(edited.timeSatSeconds).isEqualTo(timed.timeSatSeconds)
    }

    @Test
    fun `saving without changes keeps the exact start and time sat`() {
        val edited = ManualSittingDraft.editing(timed, kolkata).applyTo(timed, now, kolkata)

        assertThat(edited).isEqualTo(timed)
    }

    @Test
    fun `a new duration drops the time sat in each part`() {
        val withParts =
            timed.copy(
                partSeconds =
                    mapOf(
                        Section.ANAPANA to 600L,
                        Section.VIPASSANA to 1252L,
                        Section.METTA to 0L,
                    ),
            )
        val draft = ManualSittingDraft.editing(withParts, kolkata).copy(durationMinutes = 45)

        val edited = draft.applyTo(withParts, now, kolkata)

        assertThat(edited.partSeconds).isNull()
    }

    @Test
    fun `a new start time keeps the time sat in each part`() {
        val parts = mapOf(Section.ANAPANA to 600L, Section.VIPASSANA to 1252L, Section.METTA to 0L)
        val withParts = timed.copy(partSeconds = parts)
        val draft = ManualSittingDraft.editing(withParts, kolkata).copy(startTime = LocalTime(5, 0))

        val edited = draft.applyTo(withParts, now, kolkata)

        assertThat(edited.partSeconds).isEqualTo(parts)
    }

    @Test
    fun `a new duration drops whether every part ran to the end`() {
        val noSkips = timed.copy(noSkips = true)
        val draft = ManualSittingDraft.editing(noSkips, kolkata).copy(durationMinutes = 45)

        val edited = draft.applyTo(noSkips, now, kolkata)

        assertThat(edited.noSkips).isNull()
    }

    @Test
    fun `a new start time keeps whether every part ran to the end`() {
        val noSkips = timed.copy(noSkips = true)
        val draft = ManualSittingDraft.editing(noSkips, kolkata).copy(startTime = LocalTime(5, 0))

        val edited = draft.applyTo(noSkips, now, kolkata)

        assertThat(edited.noSkips).isTrue()
    }

    @Test(expected = IllegalArgumentException::class)
    fun `an edit that starts in the future cannot be saved`() {
        val draft = ManualSittingDraft.editing(timed, kolkata).copy(startTime = LocalTime(9, 5))

        draft.applyTo(timed, now, kolkata)
    }
}
