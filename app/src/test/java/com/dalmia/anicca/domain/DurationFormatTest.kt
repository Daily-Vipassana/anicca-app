package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test

class DurationFormatTest {
    /** English units, as in strings.xml. */
    private val units = DurationUnits({ "${it}h" }, { "${it}m" }, { "${it}s" })

    @Test
    fun `a full hour shows hours only`() {
        assertThat(formatSittingDuration(3_600, units)).isEqualTo("1h")
    }

    @Test
    fun `whole minutes under an hour show minutes only`() {
        assertThat(formatSittingDuration(45 * 60, units)).isEqualTo("45m")
    }

    @Test
    fun `an hour with leftover seconds shows hours only`() {
        assertThat(formatSittingDuration(3_600 + 30, units)).isEqualTo("1h")
    }

    @Test
    fun `zero shows zero seconds`() {
        assertThat(formatSittingDuration(0, units)).isEqualTo("0s")
    }

    @Test
    fun `under an hour shows minutes and seconds`() {
        assertThat(formatSittingDuration(30 * 60 + 52, units)).isEqualTo("30m 52s")
    }

    @Test
    fun `under a minute shows seconds only`() {
        assertThat(formatSittingDuration(45, units)).isEqualTo("45s")
    }

    @Test
    fun `hours drop the seconds`() {
        assertThat(formatSittingDuration(3_600 + 61, units)).isEqualTo("1h 1m")
    }

    @Test
    fun `negative duration is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { formatSittingDuration(-1, units) }
    }

    @Test
    fun `the timer pads minutes and seconds to two digits`() {
        assertThat(formatTimer(3 * 60 + 10)).isEqualTo("03:10")
    }

    @Test
    fun `the timer keeps counting minutes past an hour`() {
        assertThat(formatTimer(61 * 60)).isEqualTo("61:00")
    }

    @Test
    fun `a section clock does not pad the minutes`() {
        assertThat(formatSectionClock(3 * 60 + 10)).isEqualTo("3:10")
        assertThat(formatSectionClock(45 * 60)).isEqualTo("45:00")
    }

    @Test
    fun `negative timer values are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { formatTimer(-1) }
        assertThrows(IllegalArgumentException::class.java) { formatSectionClock(-1) }
    }
}
