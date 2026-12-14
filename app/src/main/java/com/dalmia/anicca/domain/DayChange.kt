package com.dalmia.anicca.domain

import java.time.Instant
import java.time.ZoneId

/** The next local midnight after [now]: when "today", the week bubbles and the streak can change. */
fun nextMidnight(
    now: Instant,
    zone: ZoneId,
): Instant =
    now
        .atZone(zone)
        .toLocalDate()
        .plusDays(1)
        .atStartOfDay(zone)
        .toInstant()
