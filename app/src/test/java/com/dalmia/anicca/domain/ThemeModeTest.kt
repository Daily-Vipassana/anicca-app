package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ThemeModeTest {
    @Test
    fun `light is never dark, whatever the phone`() {
        assertThat(ThemeMode.LIGHT.isDark(phoneDark = true)).isFalse()
    }

    @Test
    fun `dark is always dark, whatever the phone`() {
        assertThat(ThemeMode.DARK.isDark(phoneDark = false)).isTrue()
    }

    @Test
    fun `device follows the phone`() {
        assertThat(ThemeMode.DEVICE.isDark(phoneDark = true)).isTrue()
        assertThat(ThemeMode.DEVICE.isDark(phoneDark = false)).isFalse()
    }
}
