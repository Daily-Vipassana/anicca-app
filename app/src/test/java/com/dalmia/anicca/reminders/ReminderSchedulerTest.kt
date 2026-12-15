package com.dalmia.anicca.reminders

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.domain.Reminder
import com.dalmia.anicca.domain.ReminderSettings
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.time.Clock
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class ReminderSchedulerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val zone = ZoneId.of("Asia/Kolkata")
    private val alarms = shadowOf(context.getSystemService(AlarmManager::class.java))

    private fun clockAt(text: String) = Clock.fixed(LocalDateTime.parse(text).atZone(zone).toInstant(), zone)

    private fun millis(text: String) =
        LocalDateTime
            .parse(text)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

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

        scheduler.schedule(ReminderSettings(morning = Reminder(enabled = false, time = LocalTime.of(6, 0))))

        assertThat(alarms.scheduledAlarms.map { it.triggerAtMs }).containsExactly(millis("2026-12-15T19:00"))
    }

    @Test
    fun `changing a time moves the alarm instead of adding another`() {
        val scheduler = ReminderScheduler(context, clockAt("2026-12-15T05:00"))
        scheduler.schedule(ReminderSettings())

        scheduler.schedule(ReminderSettings(morning = Reminder(enabled = true, time = LocalTime.of(5, 30))))

        assertThat(alarms.scheduledAlarms.map { it.triggerAtMs })
            .containsExactly(millis("2026-12-15T05:30"), millis("2026-12-15T19:00"))
    }
}
