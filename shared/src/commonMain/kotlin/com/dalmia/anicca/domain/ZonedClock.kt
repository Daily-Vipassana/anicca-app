package com.dalmia.anicca.domain

import kotlinx.datetime.TimeZone
import kotlin.time.Clock

/** The time now, and the time zone to read it in: the phone's, or a fixed one in tests. */
interface ZonedClock : Clock {
    val zone: TimeZone
}
