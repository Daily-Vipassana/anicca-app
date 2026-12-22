package com.dalmia.anicca

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

class PhoneClockTest {
    private val original = TimeZone.getDefault()

    @After
    fun restoreZone() = TimeZone.setDefault(original)

    @Test
    fun `the phone clock follows a time zone change while the app is open`() {
        PhoneClock.zone // the app has started and read the clock once

        TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"))

        assertEquals("Pacific/Kiritimati", PhoneClock.zone.id)
    }
}
