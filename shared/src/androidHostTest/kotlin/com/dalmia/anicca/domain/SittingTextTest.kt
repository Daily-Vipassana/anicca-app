package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SittingTextTest {
    private val defaultName = "Morning session"

    @Test
    fun `a blank note is stored as no note`() {
        assertThat(storedNote("")).isNull()
        assertThat(storedNote("  \n ")).isNull()
    }

    @Test
    fun `a note is stored without spaces at either end`() {
        assertThat(storedNote("  Calm today \n")).isEqualTo("Calm today")
    }

    @Test
    fun `a blank name is stored as no name`() {
        assertThat(storedName("   ", defaultName)).isNull()
    }

    @Test
    fun `a name equal to the default is stored as no name`() {
        assertThat(storedName(" Morning session ", defaultName)).isNull()
    }

    @Test
    fun `a typed name is kept without spaces at either end`() {
        assertThat(storedName("  By the lake ", defaultName)).isEqualTo("By the lake")
    }
}
