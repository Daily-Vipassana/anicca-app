package com.dalmia.anicca.ui.common

import android.content.res.Configuration
import android.content.res.Resources
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.domain.Languages
import com.dalmia.anicca.domain.PartOfDay
import com.dalmia.anicca.domain.Period
import com.dalmia.anicca.domain.SittingDay
import com.dalmia.anicca.domain.formatSittingDuration
import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.YearMonth
import kotlinx.datetime.toInstant
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import java.util.Locale
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
class LocalFormatsTest {
    private val en: Resources get() = RuntimeEnvironment.getApplication().resources

    private fun resourcesIn(tag: String): Resources {
        val app = RuntimeEnvironment.getApplication()
        val config = Configuration(app.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
        return app.createConfigurationContext(config).resources
    }

    @Test
    fun `in Urdu a time in Latin letters is marked to read left to right`() {
        val time = clockTime(resourcesIn("ur"), LocalTime(6, 0))

        // Without the marks, the right-to-left line shows "AM 6:00".
        assertThat(time).contains("\u202A6:00 AM\u202C")
    }

    @Test
    fun `in English a time has no direction marks`() {
        assertThat(clockTime(en, LocalTime(6, 0))).isEqualTo("6:00 AM")
    }

    @Test
    fun `every language can write every date and time the app shows`() {
        val today = LocalDate(2026, 12, 18)
        Languages.all.forEach { language ->
            val res = resourcesIn(language.code)
            listOf(LocalTime(6, 2), LocalTime(19, 30)).forEach { clockTime(res, it) }
            cardDay(res, SittingDay.Date(LocalDate(2026, 3, 4), withYear = false))
            cardDay(res, SittingDay.Date(LocalDate(2025, 3, 4), withYear = true))
            manualDay(res, SittingDay.Date(LocalDate(2026, 3, 4), withYear = false))
            manualDay(res, SittingDay.Date(LocalDate(2025, 3, 4), withYear = true))
            Period.entries.forEach { periodLabel(it, LocalDate(2025, 11, 30), today, res.locale()) }
        }
    }

    @Test
    fun `a card's when-line reads today, yesterday, the weekday or the date, with the time`() {
        val zone = TimeZoneContext.System.get("Asia/Kolkata")
        // Friday 18 December 2026, 9:00 PM.
        val now = at("2026-12-18T21:00", zone)

        fun whenLine(local: String) = sittingWhen(en, at(local, zone), now, zone)

        assertThat(whenLine("2026-12-18T06:02")).isEqualTo("Today at 6:02 AM")
        assertThat(whenLine("2026-12-17T19:30")).isEqualTo("Yesterday at 7:30 PM")
        assertThat(whenLine("2026-12-16T06:05")).isEqualTo("Wednesday at 6:05 AM")
        assertThat(whenLine("2026-12-11T06:02")).isEqualTo("December 11 at 6:02 AM")
        assertThat(whenLine("2025-12-30T06:02")).isEqualTo("December 30, 2025 at 6:02 AM")
    }

    private fun at(
        local: String,
        zone: TimeZone,
    ): Instant = LocalDateTime.parse(local).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE)

    @Test
    fun `times use a 12 hour clock in English, noon and midnight as 12 PM and 12 AM`() {
        assertThat(clockTime(en, LocalTime(19, 0))).isEqualTo("7:00 PM")
        assertThat(clockTime(en, LocalTime(6, 5))).isEqualTo("6:05 AM")
        assertThat(clockTime(en, LocalTime(12, 0))).isEqualTo("12:00 PM")
        assertThat(clockTime(en, LocalTime(0, 0))).isEqualTo("12:00 AM")
    }

    @Test
    fun `the add date row reads today, yesterday or the weekday and date`() {
        assertThat(manualDay(en, SittingDay.Today)).isEqualTo("Today")
        assertThat(manualDay(en, SittingDay.Yesterday)).isEqualTo("Yesterday")
        assertThat(manualDay(en, SittingDay.Date(LocalDate.parse("2026-12-10"), false))).isEqualTo("Thu 10 Dec")
        assertThat(manualDay(en, SittingDay.Date(LocalDate.parse("2025-12-31"), true))).isEqualTo("Wed 31 Dec 2025")
    }

    @Test
    fun `titles, headlines and streak banners come from the strings`() {
        assertThat(PartOfDay.entries.map { it.title(en) })
            .containsExactly("Morning Sitting", "Afternoon Sitting", "Evening Sitting", "Night Sitting")
            .inOrder()
        assertThat(PartOfDay.entries.map { it.headline(en) })
            .containsExactly("Morning Vipassana", "Afternoon Vipassana", "Evening Vipassana", "Night Vipassana")
            .inOrder()
        assertThat(listOf(1, 4, 52, 104).map { streakBanner(en, it) })
            .containsExactly("1 week streak", "4 week streak", "52 week streak", "104 week streak")
            .inOrder()
    }

    @Test
    fun `durations use h m s and group big hours`() {
        val units = durationUnits(en)

        assertThat(formatSittingDuration(3_600 + 15 * 60, units)).isEqualTo("1h 15m")
        assertThat(formatSittingDuration(30 * 60 + 52, units)).isEqualTo("30m 52s")
        assertThat(units.hours(1_250)).isEqualTo("1,250h")
    }

    @Test
    fun `in Hindi, dates follow the Hindi order and names, with no English words`() {
        val hi = resourcesIn("hi")

        val date = cardDay(hi, SittingDay.Date(LocalDate.parse("2026-12-03"), withYear = false))
        val weekday = cardDay(hi, SittingDay.Weekday(DayOfWeek.THURSDAY))
        val month = calendarMonth(hi.locale(), YearMonth(2025, 12), thisYear = 2026)

        assertThat(date).contains("दिसंबर")
        listOf(date, weekday, month).forEach { assertThat(it).doesNotContainMatch("[A-Za-z]") }
        assertThat(date).startsWith("3")
    }

    // Names of periods on Progress

    private val today = LocalDate(2026, 12, 22)

    private fun label(
        period: Period,
        start: String,
        locale: Locale = Locale.ENGLISH,
    ) = periodLabel(period, LocalDate.parse(start), today, locale)

    @Test
    fun `a week inside one month names the month once`() {
        assertThat(label(Period.WEEK, "2026-12-21")).isEqualTo("Dec 21 - 27")
    }

    @Test
    fun `a week across two months or two years names both months`() {
        assertThat(label(Period.WEEK, "2026-11-30")).isEqualTo("Nov 30 - Dec 6")
        assertThat(label(Period.WEEK, "2026-12-28")).isEqualTo("Dec 28 - Jan 3")
    }

    @Test
    fun `a month in this year has no year and an earlier one does`() {
        assertThat(label(Period.MONTH, "2026-12-01")).isEqualTo("December")
        assertThat(label(Period.MONTH, "2026-01-01")).isEqualTo("January")
        assertThat(label(Period.MONTH, "2025-12-01")).isEqualTo("December 2025")
    }

    @Test
    fun `a year is named by its number`() {
        assertThat(label(Period.YEAR, "2026-01-01")).isEqualTo("2026")
    }

    @Test
    fun `in Hindi, a week and a month follow the Hindi order, with no English letters`() {
        val hi = Locale.forLanguageTag("hi")

        val week = label(Period.WEEK, "2026-12-21", hi)
        val month = label(Period.MONTH, "2025-12-01", hi)

        listOf(week, month).forEach { assertThat(it).doesNotContainMatch("[A-Za-z]") }
        assertThat(week).startsWith("21")
        assertThat(month).contains("दिसंबर")
    }
}
