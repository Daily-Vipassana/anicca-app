package com.dalmia.anicca.reminders

import com.dalmia.anicca.domain.NotificationState
import com.dalmia.anicca.domain.ReminderSlot
import kotlinx.datetime.LocalDate
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusDenied
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IosRemindersTest {
    private val today = LocalDate(2026, 12, 21)

    @Test
    fun `clearing covers both reminders from yesterday to the last day set ahead`() {
        val ids = idsToClear(today)

        assertEquals(18, ids.size)
        assertTrue(reminderId(ReminderSlot.MORNING, LocalDate(2026, 12, 20)) in ids)
        assertTrue(reminderId(ReminderSlot.EVENING, LocalDate(2026, 12, 28)) in ids)
    }

    @Test
    fun `a reminder's id names its slot and day`() {
        assertEquals("reminder-evening-2026-12-21", reminderId(ReminderSlot.EVENING, today))
    }

    @Test
    fun `iOS answers map to ask and blocked and allowed`() {
        assertEquals(NotificationState.ASK, stateOf(UNAuthorizationStatusNotDetermined))
        assertEquals(NotificationState.BLOCKED, stateOf(UNAuthorizationStatusDenied))
        assertEquals(NotificationState.ALLOWED, stateOf(UNAuthorizationStatusAuthorized))
        assertEquals(NotificationState.ALLOWED, stateOf(UNAuthorizationStatusProvisional))
    }
}
