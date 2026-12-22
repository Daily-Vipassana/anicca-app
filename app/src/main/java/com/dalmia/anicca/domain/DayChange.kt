package com.dalmia.anicca.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** The next local midnight after [now]: when "today", the week bubbles and the streak can change. */
fun nextMidnight(
    now: Instant,
    zone: TimeZone,
): Instant =
    now
        .toLocalDateTime(zone)
        .date
        .plus(1, DateTimeUnit.DAY)
        .atStartOfDayIn(zone)
