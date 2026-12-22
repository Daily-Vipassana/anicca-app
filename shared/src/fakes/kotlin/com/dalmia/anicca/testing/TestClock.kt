package com.dalmia.anicca.testing

import com.dalmia.anicca.domain.ZonedClock
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/** A clock that shows [at] in [zone]. Tests move it by setting [at]. */
class TestClock(
    var at: Instant,
    override val zone: TimeZone = TimeZone.UTC,
) : ZonedClock {
    override fun now(): Instant = at
}
