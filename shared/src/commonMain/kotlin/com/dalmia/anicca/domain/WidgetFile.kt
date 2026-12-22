package com.dalmia.anicca.domain

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * What the iPhone app writes for its home screen widget, `widget.json` (format in iosApp/README.md):
 * this week's Monday, which of its 7 days are done, the weekly streak, Profile → Theme and the account's language
 * (left out when none is saved, so the widget follows the phone).
 * The numbers come from [streakWeek], so they match the Android widget.
 */
fun widgetJson(
    sittings: List<Sitting>,
    now: Instant,
    zone: TimeZone,
    theme: ThemeMode,
    language: String?,
): String {
    val week = streakWeek(sittings, now, zone)
    val monday = weekStartOf(now.toLocalDateTime(zone).date)
    val done = week.days.joinToString(",") { it.isDone.toString() }
    val lang = language?.let { ""","language":"$it"""" }.orEmpty()
    return """{"weekStart":"$monday","done":[$done],"weeks":${week.weeks},"theme":"${theme.name}"$lang}"""
}
