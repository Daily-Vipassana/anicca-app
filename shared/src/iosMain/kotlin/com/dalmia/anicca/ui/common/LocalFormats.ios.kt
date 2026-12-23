package com.dalmia.anicca.ui.common

import androidx.compose.ui.text.intl.Locale
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSLocaleLanguageDirectionRightToLeft
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.NSTimeZone
import platform.Foundation.characterDirectionForLanguage
import platform.Foundation.timeZoneForSecondsFromGMT

private fun Locale.ns(): NSLocale = NSLocale(localeIdentifier = toLanguageTag())

/** Every date is written in UTC, so the day never shifts with the phone's time zone. */
private val utc: NSTimeZone = NSTimeZone.timeZoneForSecondsFromGMT(0)

private val calendar: NSCalendar =
    NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian).apply { timeZone = utc }

private fun dateOf(
    year: Int,
    month: Int,
    day: Int,
    hour: Int = 0,
    minute: Int = 0,
): NSDate {
    val parts =
        NSDateComponents().apply {
            this.year = year.toLong()
            this.month = month.toLong()
            this.day = day.toLong()
            this.hour = hour.toLong()
            this.minute = minute.toLong()
        }
    return calendar.dateFromComponents(parts)!!
}

private fun format(
    locale: Locale,
    date: NSDate,
    skeleton: String,
    english: String,
): String {
    val ns = locale.ns()
    val formatter = NSDateFormatter()
    formatter.locale = ns
    formatter.calendar = calendar
    formatter.timeZone = utc
    formatter.dateFormat =
        if (locale.language == "en") english else NSDateFormatter.dateFormatFromTemplate(skeleton, 0u, ns) ?: english
    return formatter.stringFromDate(date)
}

internal actual fun formatDate(
    locale: Locale,
    date: LocalDate,
    skeleton: String,
    english: String,
): String = format(locale, dateOf(date.year, date.month.ordinal + 1, date.day), skeleton, english)

internal actual fun formatTime(
    locale: Locale,
    time: LocalTime,
    skeleton: String,
    english: String,
): String = format(locale, dateOf(2000, 1, 1, time.hour, time.minute), skeleton, english)

internal actual fun formatMonth(
    locale: Locale,
    month: YearMonth,
    skeleton: String,
    english: String,
): String = format(locale, dateOf(month.year, month.month.ordinal + 1, 1), skeleton, english)

actual fun wholeNumber(
    locale: Locale,
    n: Long,
): String {
    val formatter =
        NSNumberFormatter().apply {
            this.locale = locale.ns()
            numberStyle = NSNumberFormatterDecimalStyle
            maximumFractionDigits = 0u
        }
    return formatter.stringFromNumber(NSNumber(long = n)) ?: n.toString()
}

/** Strong right-to-left letters: Hebrew, Arabic and the scripts around them. */
private val RIGHT_TO_LEFT_LETTER = Regex("[\u0590-\u08FF\uFB1D-\uFDFF\uFE70-\uFEFF]")

// ponytail: a right-to-left phone wraps text with no right-to-left letters, as Android's BidiFormatter
// does for the times shown here; a full bidi check if mixed text ever needs it.
internal actual fun leftToRight(
    locale: Locale,
    text: String,
): String {
    val rightToLeft = NSLocale.characterDirectionForLanguage(locale.language) == NSLocaleLanguageDirectionRightToLeft
    return if (rightToLeft && !RIGHT_TO_LEFT_LETTER.containsMatchIn(text)) "\u202A$text\u202C" else text
}

private fun symbols(locale: Locale): NSDateFormatter = NSDateFormatter().apply { this.locale = locale.ns() }

actual fun dayName(
    day: DayOfWeek,
    locale: Locale,
): String = symbols(locale).weekdaySymbols[day.isoDayNumber % 7] as String

actual fun shortMonthName(
    month: Month,
    locale: Locale,
): String = symbols(locale).shortMonthSymbols[month.ordinal] as String

actual fun monthLetter(
    month: Month,
    locale: Locale,
): String = symbols(locale).veryShortMonthSymbols[month.ordinal] as String
