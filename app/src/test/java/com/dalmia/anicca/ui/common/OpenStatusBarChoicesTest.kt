package com.dalmia.anicca.ui.common

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class OpenStatusBarChoicesTest {
    private val choices = OpenStatusBarChoices()

    @Test
    fun `the player keeps light icons when Sit closes after it opens`() {
        val sit = StatusBarChoice(dark = false)
        val player = StatusBarChoice(dark = false)
        choices.opened(sit)
        choices.opened(player)

        assertThat(choices.closed(sit, themeDarkIcons = true)).isFalse()
    }

    @Test
    fun `with no screen choosing, the theme decides`() {
        val session = StatusBarChoice(dark = true)
        choices.opened(session)

        assertThat(choices.closed(session, themeDarkIcons = false)).isFalse()
    }

    @Test
    fun `the newest open screen wins`() {
        val sit = StatusBarChoice(dark = false)
        val session = StatusBarChoice(dark = true)
        choices.opened(sit)

        assertThat(choices.opened(session)).isTrue()
    }
}
