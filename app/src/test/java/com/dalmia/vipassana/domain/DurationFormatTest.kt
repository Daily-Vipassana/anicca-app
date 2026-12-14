package com.dalmia.vipassana.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test

class DurationFormatTest {
    @Test
    fun `a full hour shows hours and minutes`() {
        assertThat(formatSittingDuration(3_600)).isEqualTo("1h 0m")
    }

    @Test
    fun `under an hour shows minutes and seconds`() {
        assertThat(formatSittingDuration(30 * 60 + 52)).isEqualTo("30m 52s")
    }

    @Test
    fun `under a minute shows seconds only`() {
        assertThat(formatSittingDuration(45)).isEqualTo("45s")
    }

    @Test
    fun `hours drop the seconds`() {
        assertThat(formatSittingDuration(3_600 + 61)).isEqualTo("1h 1m")
    }

    @Test
    fun `negative duration is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { formatSittingDuration(-1) }
    }
}
