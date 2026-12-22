package com.dalmia.anicca.reminders

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.domain.Reminder
import com.dalmia.anicca.domain.ReminderSettings
import com.dalmia.anicca.testing.TestClock
import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class ReminderSchedulerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val zone = TimeZoneContext.System.get("Asia/Kolkata")
    private val alarms = shadowOf(context.getSystemService(AlarmManager::class.java))

    private fun clockAt(text: String) =
        TestClock(LocalDateTime.parse(text).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE), zone)

    private fun millis(text: String) =
        LocalDateTime
            .parse(text)
            .toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE)
            .toEpochMilliseconds()

    @Test
    fun `both reminders on sets two alarms at the next morning and evening times`() {
        val scheduler = ReminderScheduler(context, clockAt("2026-12-15T06:30"))

        scheduler.schedule(ReminderSettings())

        val times = alarms.scheduledAlarms.map { it.triggerAtMs }
        assertThat(times).containsExactly(millis("2026-12-16T06:00"), millis("2026-12-15T19:00"))
        assertThat(alarms.scheduledAlarms.all { it.getType() == AlarmManager.RTC_WAKEUP }).isTrue()
    }

    @Test
    fun `switching a reminder off cancels its alarm`() {
        val scheduler = ReminderScheduler(context, clockAt("2026-12-15T05:00"))
        scheduler.schedule(ReminderSettings())

        scheduler.schedule(ReminderSettings(morning = Reminder(enabled = false, time = LocalTime(6, 0))))

        assertThat(alarms.scheduledAlarms.map { it.triggerAtMs }).containsExactly(millis("2026-12-15T19:00"))
    }

    @Test
    fun `changing a time moves the alarm instead of adding another`() {
        val scheduler = ReminderScheduler(context, clockAt("2026-12-15T05:00"))
        scheduler.schedule(ReminderSettings())

        scheduler.schedule(ReminderSettings(morning = Reminder(enabled = true, time = LocalTime(5, 30))))

        assertThat(alarms.scheduledAlarms.map { it.triggerAtMs })
            .containsExactly(millis("2026-12-15T05:30"), millis("2026-12-15T19:00"))
    }
}
