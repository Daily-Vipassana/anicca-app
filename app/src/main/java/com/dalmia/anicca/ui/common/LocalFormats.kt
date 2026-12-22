package com.dalmia.anicca.ui.common

import android.content.res.Resources
import android.text.BidiFormatter
import android.text.format.DateFormat
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.DurationUnits
import com.dalmia.anicca.domain.PartOfDay
import com.dalmia.anicca.domain.Period
import com.dalmia.anicca.domain.SittingDay
import com.dalmia.anicca.domain.sittingDay
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.toJavaDayOfWeek
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalTime
import kotlinx.datetime.toJavaMonth
import kotlinx.datetime.toJavaYearMonth
import kotlinx.datetime.toLocalDateTime
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAccessor
import java.util.Locale
import kotlin.time.Instant

/** The language the app shows, from [res]. */
fun Resources.locale(): Locale = configuration.locales[0]

/** "1h", "15m", "30s" in the app's language, with big hours grouped ("1,250h"). */
fun durationUnits(res: Resources): DurationUnits {
    val hours = NumberFormat.getIntegerInstance(res.locale())
    return DurationUnits(
        hours = { res.getString(R.string.duration_hours, hours.format(it)) },
        minutes = { res.getString(R.string.duration_minutes, it) },
        seconds = { res.getString(R.string.duration_seconds, it) },
    )
}

/**
 * "6:02 AM", in the language's own order. In a right-to-left language a time in Latin letters is marked
 * as left to right, so Urdu shows "6:02 AM" and not "AM 6:02".
 */
fun clockTime(
    res: Resources,
    time: LocalTime,
): String =
    BidiFormatter
        .getInstance(
            res.locale(),
        ).unicodeWrap(format(res.locale(), time.toJavaLocalTime(), skeleton = "jmm", english = "h:mm a"))

/** "Today", "Yesterday", "Thursday", "December 3", "December 3, 2025": a sitting card's day. */
fun cardDay(
    res: Resources,
    day: SittingDay,
): String =
    dayText(res, day) { date, withYear ->
        if (withYear) {
            format(res.locale(), date.toJavaLocalDate(), "yMMMMd", "MMMM d, yyyy")
        } else {
            format(res.locale(), date.toJavaLocalDate(), "MMMMd", "MMMM d")
        }
    }

/** "Today", "Yesterday", "Thu 10 Dec", "Thu 10 Dec 2025": the Date row when adding a sitting. */
fun manualDay(
    res: Resources,
    day: SittingDay,
): String =
    dayText(res, day) { date, withYear ->
        if (withYear) {
            format(res.locale(), date.toJavaLocalDate(), "yEEEdMMM", "EEE d MMM yyyy")
        } else {
            format(res.locale(), date.toJavaLocalDate(), "EEEdMMM", "EEE d MMM")
        }
    }

/** "Today at 6:02 AM": a sitting card's when-line. */
fun sittingWhen(
    res: Resources,
    startedAt: Instant,
    now: Instant,
    zone: TimeZone,
): String =
    res.getString(
        R.string.day_at_time,
        cardDay(res, sittingDay(startedAt, now, zone)),
        clockTime(res, startedAt.toLocalDateTime(zone).time),
    )

/** "Morning Sitting" and the like. */
fun PartOfDay.title(res: Resources): String =
    res.getString(
        when (this) {
            PartOfDay.MORNING -> R.string.sitting_title_morning
            PartOfDay.AFTERNOON -> R.string.sitting_title_afternoon
            PartOfDay.EVENING -> R.string.sitting_title_evening
            PartOfDay.NIGHT -> R.string.sitting_title_night
        },
    )

/** "Morning Vipassana" and the like, on the share image. */
fun PartOfDay.headline(res: Resources): String =
    res.getString(
        when (this) {
            PartOfDay.MORNING -> R.string.share_headline_morning
            PartOfDay.AFTERNOON -> R.string.share_headline_afternoon
            PartOfDay.EVENING -> R.string.share_headline_evening
            PartOfDay.NIGHT -> R.string.share_headline_night
        },
    )

/** "6 week streak". */
fun streakBanner(
    res: Resources,
    weeks: Int,
): String = res.getQuantityString(R.plurals.streak_banner, weeks, weeks)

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
            "${format(
                locale,
                start.toJavaLocalDate(),
                "MMMd",
                "MMM d",
            )} - ${format(locale, end.toJavaLocalDate(), "MMMd", endEnglish)}"
        }

        Period.MONTH -> {
            if (start.year == today.year) {
                format(locale, start.toJavaLocalDate(), "LLLL", "LLLL")
            } else {
                format(locale, start.toJavaLocalDate(), "yMMMM", "LLLL yyyy")
            }
        }

        Period.YEAR -> {
            start.year.toString()
        }
    }

private fun dayText(
    res: Resources,
    day: SittingDay,
    date: (LocalDate, Boolean) -> String,
): String =
    when (day) {
        SittingDay.Today -> res.getString(R.string.day_today)
        SittingDay.Yesterday -> res.getString(R.string.day_yesterday)
        is SittingDay.Weekday -> dayName(day.day, res.locale())
        is SittingDay.Date -> date(day.date, day.withYear)
    }

/** "Thursday" in [locale]. */
fun dayName(
    day: DayOfWeek,
    locale: Locale,
): String = day.toJavaDayOfWeek().getDisplayName(TextStyle.FULL, locale)

/** "Dec" in [locale]. */
fun shortMonthName(
    month: Month,
    locale: Locale,
): String = month.toJavaMonth().getDisplayName(TextStyle.SHORT, locale)

/** "D" for December, in [locale]. */
fun monthLetter(
    month: Month,
    locale: Locale,
): String = month.toJavaMonth().getDisplayName(TextStyle.NARROW, locale)

/** "Dec", or "Dec 2025" when not in [thisYear]: a month on the streak calendar. */
fun calendarMonth(
    locale: Locale,
    month: YearMonth,
    thisYear: Int,
): String =
    if (month.year == thisYear) {
        format(locale, month.toJavaYearMonth(), "MMM", "MMM")
    } else {
        format(locale, month.toJavaYearMonth(), "yMMM", "MMM yyyy")
    }

/**
 * English keeps the order the mockups use; other languages get their own order for [skeleton].
 * The letters are Unicode date pattern letters, e.g. "MMMMd" for a month name and day.
 */
fun format(
    locale: Locale,
    value: TemporalAccessor,
    skeleton: String,
    english: String,
): String {
    val pattern = if (locale.language == "en") english else DateFormat.getBestDateTimePattern(locale, skeleton)
    return DateTimeFormatter.ofPattern(pattern, locale).format(value)
}
