package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AnalyticsTest {
    @Test
    fun `events show in Firebase in lower case with underscores`() {
        assertThat(AppEvent.values().map { it.eventName }).containsExactly(
            "sitting_started",
            "sitting_finished",
            "sitting_ended_saved",
            "sitting_ended_deleted",
            "sitting_added",
            "sitting_shared",
        )
    }

    @Test
    fun `minutes sat rounds down to whole minutes`() {
        assertThat(minutesSat(0)).isEqualTo(0)
        assertThat(minutesSat(59)).isEqualTo(0)
        assertThat(minutesSat(30 * 60 + 52)).isEqualTo(30)
    }
}
