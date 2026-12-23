package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class EndingRuleTest {
    @Test
    fun `ending at 9 minutes 59 seconds asks first`() {
        assertThat(shouldAskBeforeEnding(9 * 60 + 59)).isTrue()
    }

    @Test
    fun `ending at exactly 10 minutes does not ask`() {
        assertThat(shouldAskBeforeEnding(10 * 60)).isFalse()
    }

    @Test
    fun `ending at 10 minutes 1 second does not ask`() {
        assertThat(shouldAskBeforeEnding(10 * 60 + 1)).isFalse()
    }

    @Test
    fun `ending right after starting asks first`() {
        assertThat(shouldAskBeforeEnding(0)).isTrue()
    }
}
