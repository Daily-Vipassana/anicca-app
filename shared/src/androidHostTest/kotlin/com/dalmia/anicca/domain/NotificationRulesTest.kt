package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NotificationRulesTest {
    // What Android lets the app do

    @Test
    fun `a missing permission means Android can still be asked`() {
        val state = NotificationRules.stateOf(notificationsOn = false, permissionMissing = true)

        assertThat(state).isEqualTo(NotificationState.ASK)
    }

    @Test
    fun `notifications on with the permission means allowed`() {
        val state = NotificationRules.stateOf(notificationsOn = true, permissionMissing = false)

        assertThat(state).isEqualTo(NotificationState.ALLOWED)
    }

    @Test
    fun `notifications turned off in Android settings means blocked`() {
        val state = NotificationRules.stateOf(notificationsOn = false, permissionMissing = false)

        assertThat(state).isEqualTo(NotificationState.BLOCKED)
    }

    // Turning a reminder on

    @Test
    fun `turning a reminder on the first time asks`() {
        val step = NotificationRules.whenSwitchedOn(NotificationState.ASK)

        assertThat(step).isEqualTo(NotificationStep.ASK)
    }

    @Test
    fun `turning a reminder on when notifications are blocked opens settings`() {
        val step = NotificationRules.whenSwitchedOn(NotificationState.BLOCKED)

        assertThat(step).isEqualTo(NotificationStep.OPEN_SETTINGS)
    }

    @Test
    fun `turning a reminder on when notifications are allowed turns it on`() {
        val step = NotificationRules.whenSwitchedOn(NotificationState.ALLOWED)

        assertThat(step).isEqualTo(NotificationStep.TURN_ON)
    }

    // After asking

    @Test
    fun `saying yes keeps the reminder on`() {
        val step = NotificationRules.afterAsk(granted = true, explainBefore = false, explainAfter = false)

        assertThat(step).isEqualTo(NotificationStep.TURN_ON)
    }

    @Test
    fun `saying no the first time turns the reminder off`() {
        val step = NotificationRules.afterAsk(granted = false, explainBefore = false, explainAfter = true)

        assertThat(step).isEqualTo(NotificationStep.TURN_OFF)
    }

    @Test
    fun `saying no a second time turns the reminder off without opening settings`() {
        val step = NotificationRules.afterAsk(granted = false, explainBefore = true, explainAfter = false)

        assertThat(step).isEqualTo(NotificationStep.TURN_OFF)
    }

    @Test
    fun `when Android no longer shows the question, settings open`() {
        val step = NotificationRules.afterAsk(granted = false, explainBefore = false, explainAfter = false)

        assertThat(step).isEqualTo(NotificationStep.OPEN_SETTINGS)
    }

    // Coming back from settings

    @Test
    fun `coming back with notifications allowed turns the pending reminder on`() {
        val slot = NotificationRules.onReturn(ReminderSlot.MORNING, NotificationState.ALLOWED)

        assertThat(slot).isEqualTo(ReminderSlot.MORNING)
    }

    @Test
    fun `coming back still blocked leaves the reminder off`() {
        val slot = NotificationRules.onReturn(ReminderSlot.EVENING, NotificationState.BLOCKED)

        assertThat(slot).isNull()
    }

    @Test
    fun `coming back with the permission still missing leaves the reminder off`() {
        val slot = NotificationRules.onReturn(ReminderSlot.MORNING, NotificationState.ASK)

        assertThat(slot).isNull()
    }

    @Test
    fun `coming back with nothing pending turns nothing on`() {
        val slot = NotificationRules.onReturn(null, NotificationState.ALLOWED)

        assertThat(slot).isNull()
    }
}
