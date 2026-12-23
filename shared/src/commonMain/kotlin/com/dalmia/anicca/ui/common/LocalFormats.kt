package com.dalmia.anicca.ui.common

import androidx.compose.ui.text.intl.Locale
import com.dalmia.anicca.domain.DurationUnits
import com.dalmia.anicca.domain.PartOfDay
import com.dalmia.anicca.domain.Period
import com.dalmia.anicca.domain.SittingDay
import com.dalmia.anicca.domain.sittingDay
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.day_at_time
import com.dalmia.anicca.shared.resources.day_today
import com.dalmia.anicca.shared.resources.day_yesterday
import com.dalmia.anicca.shared.resources.duration_hours
import com.dalmia.anicca.shared.resources.duration_minutes
import com.dalmia.anicca.shared.resources.duration_seconds
import com.dalmia.anicca.shared.resources.share_headline_afternoon
import com.dalmia.anicca.shared.resources.share_headline_evening
import com.dalmia.anicca.shared.resources.share_headline_morning
import com.dalmia.anicca.shared.resources.share_headline_night
import com.dalmia.anicca.shared.resources.sitting_title_afternoon
import com.dalmia.anicca.shared.resources.sitting_title_evening
import com.dalmia.anicca.shared.resources.sitting_title_morning
import com.dalmia.anicca.shared.resources.sitting_title_night
import com.dalmia.anicca.shared.resources.streak_banner
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** "1h", "15m", "30s" in the app's language, with big hours grouped ("1,250h"). */
fun durationUnits(res: AppStrings): DurationUnits =
    DurationUnits(
        hours = { res.getString(Res.string.duration_hours, wholeNumber(res.locale, it)) },
        minutes = { res.getString(Res.string.duration_minutes, it) },
        seconds = { res.getString(Res.string.duration_seconds, it) },
    )

/**
 * "6:02 AM", in the language's own order. In a right-to-left language a time in Latin letters is marked
 * as left to right, so Urdu shows "6:02 AM" and not "AM 6:02".
 */
fun clockTime(
    res: AppStrings,
    time: LocalTime,
): String = leftToRight(res.locale, formatTime(res.locale, time, skeleton = "jmm", english = "h:mm a"))

/** "Today", "Yesterday", "Thursday", "December 3", "December 3, 2025": a sitting card's day. */
fun cardDay(
    res: AppStrings,
    day: SittingDay,
): String =
    dayText(res, day) { date, withYear ->
        if (withYear) {
            formatDate(res.locale, date, "yMMMMd", "MMMM d, yyyy")
        } else {
            formatDate(res.locale, date, "MMMMd", "MMMM d")
        }
    }

/** "Today", "Yesterday", "Thu 10 Dec", "Thu 10 Dec 2025": the Date row when adding a sitting. */
fun manualDay(
    res: AppStrings,
    day: SittingDay,
): String =
    dayText(res, day) { date, withYear ->
        if (withYear) {
            formatDate(res.locale, date, "yEEEdMMM", "EEE d MMM yyyy")
        } else {
            formatDate(res.locale, date, "EEEdMMM", "EEE d MMM")
        }
    }

/** "Today at 6:02 AM": a sitting card's when-line. */
fun sittingWhen(
    res: AppStrings,
    startedAt: Instant,
    now: Instant,
    zone: TimeZone,
): String =
    res.getString(
        Res.string.day_at_time,
        cardDay(res, sittingDay(startedAt, now, zone)),
        clockTime(res, startedAt.toLocalDateTime(zone).time),
    )

/** "Morning Sitting" and the like. */
fun PartOfDay.title(res: AppStrings): String =
    res.getString(
        when (this) {
            PartOfDay.MORNING -> Res.string.sitting_title_morning
            PartOfDay.AFTERNOON -> Res.string.sitting_title_afternoon
            PartOfDay.EVENING -> Res.string.sitting_title_evening
            PartOfDay.NIGHT -> Res.string.sitting_title_night
        },
    )

/** "Morning Vipassana" and the like, on the share image. */
fun PartOfDay.headline(res: AppStrings): String =
    res.getString(
        when (this) {
            PartOfDay.MORNING -> Res.string.share_headline_morning
            PartOfDay.AFTERNOON -> Res.string.share_headline_afternoon
            PartOfDay.EVENING -> Res.string.share_headline_evening
            PartOfDay.NIGHT -> Res.string.share_headline_night
        },
    )

/** "6 week streak". */
fun streakBanner(
    res: AppStrings,
    weeks: Int,
): String = res.getQuantityString(Res.plurals.streak_banner, weeks, weeks)

/**
 * The name of the period starting on [start]. In English: "Dec 21 - 27", "Nov 30 - Dec 6" or "Dec 28 - Jan 3" for a week;
 * "December" for a month, "December 2025" when not in [today]'s year; "2026" for a year.
 * Other languages name the month on both days of a week, in their own order.
 */
fun periodLabel(
    period: Period,
    start: LocalDate,
    today: LocalDate,
    locale: Locale,
): String =
    when (period) {
        Period.WEEK -> {
            val end = period.endOf(start)
            val endEnglish = if (end.month == start.month) "d" else "MMM d"
            "${formatDate(locale, start, "MMMd", "MMM d")} - ${formatDate(locale, end, "MMMd", endEnglish)}"
        }

        Period.MONTH -> {
            if (start.year == today.year) {
                formatDate(locale, start, "LLLL", "LLLL")
            } else {
                formatDate(locale, start, "yMMMM", "LLLL yyyy")
            }
        }

        Period.YEAR -> {
            start.year.toString()
        }
    }

private fun dayText(
    res: AppStrings,
    day: SittingDay,
    date: (LocalDate, Boolean) -> String,
): String =
    when (day) {
        SittingDay.Today -> res.getString(Res.string.day_today)
        SittingDay.Yesterday -> res.getString(Res.string.day_yesterday)
        is SittingDay.Weekday -> dayName(day.day, res.locale)
        is SittingDay.Date -> date(day.date, day.withYear)
    }

/** "Dec", or "Dec 2025" when not in [thisYear]: a month on the streak calendar. */
fun calendarMonth(
    locale: Locale,
    month: YearMonth,
    thisYear: Int,
): String =
    if (month.year == thisYear) {
        formatMonth(locale, month, "MMM", "MMM")
    } else {
        formatMonth(locale, month, "yMMM", "MMM yyyy")
    }

// What each phone does in its own way. The letters are Unicode date pattern letters, e.g. "MMMMd" for a
// month name and day: English keeps the order the mockups use ([english]); other languages get their own
// order for [skeleton].

/** [date] written with [skeleton] in [locale], or with the [english] pattern in English. */
internal expect fun formatDate(
    locale: Locale,
    date: LocalDate,
    skeleton: String,
    english: String,
): String

/** [time] written with [skeleton] in [locale], or with the [english] pattern in English. */
internal expect fun formatTime(
    locale: Locale,
    time: LocalTime,
    skeleton: String,
    english: String,
): String

/** [month] written with [skeleton] in [locale], or with the [english] pattern in English. */
internal expect fun formatMonth(
    locale: Locale,
    month: YearMonth,
    skeleton: String,
    english: String,
): String

/** "1,250" in [locale]'s digits and grouping. */
expect fun wholeNumber(
    locale: Locale,
    n: Long,
): String

/** [text] marked to read left to right when [locale] reads right to left and [text] does not. */
internal expect fun leftToRight(
    locale: Locale,
    text: String,
): String

/** "Thursday" in [locale]. */
expect fun dayName(
    day: DayOfWeek,
    locale: Locale,
): String

/** "Dec" in [locale]. */
expect fun shortMonthName(
    month: Month,
    locale: Locale,
): String

/** "D" for December, in [locale]. */
expect fun monthLetter(
    month: Month,
    locale: Locale,
): String
