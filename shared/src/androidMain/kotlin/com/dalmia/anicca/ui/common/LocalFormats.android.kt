package com.dalmia.anicca.ui.common

import android.text.BidiFormatter
import android.text.format.DateFormat
import androidx.compose.ui.text.intl.Locale
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import kotlinx.datetime.toJavaDayOfWeek
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalTime
import kotlinx.datetime.toJavaMonth
import kotlinx.datetime.toJavaYearMonth
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAccessor

internal actual fun formatDate(
    locale: Locale,
    date: LocalDate,
    skeleton: String,
    english: String,
): String = format(locale, date.toJavaLocalDate(), skeleton, english)

internal actual fun formatTime(
    locale: Locale,
    time: LocalTime,
    skeleton: String,
    english: String,
): String = format(locale, time.toJavaLocalTime(), skeleton, english)

internal actual fun formatMonth(
    locale: Locale,
    month: YearMonth,
    skeleton: String,
    english: String,
): String = format(locale, month.toJavaYearMonth(), skeleton, english)

actual fun wholeNumber(
    locale: Locale,
    n: Long,
): String = NumberFormat.getIntegerInstance(locale.platformLocale).format(n)

internal actual fun leftToRight(
    locale: Locale,
    text: String,
): String = BidiFormatter.getInstance(locale.platformLocale).unicodeWrap(text)

actual fun dayName(
    day: DayOfWeek,
    locale: Locale,
): String = day.toJavaDayOfWeek().getDisplayName(TextStyle.FULL, locale.platformLocale)

actual fun shortMonthName(
    month: Month,
    locale: Locale,
): String = month.toJavaMonth().getDisplayName(TextStyle.SHORT, locale.platformLocale)

actual fun monthLetter(
    month: Month,
    locale: Locale,
): String = month.toJavaMonth().getDisplayName(TextStyle.NARROW, locale.platformLocale)

private fun format(
    locale: Locale,
    value: TemporalAccessor,
    skeleton: String,
    english: String,
): String {
    val platform = locale.platformLocale
    val pattern = if (platform.language == "en") english else DateFormat.getBestDateTimePattern(platform, skeleton)
    return DateTimeFormatter.ofPattern(pattern, platform).format(value)
}
