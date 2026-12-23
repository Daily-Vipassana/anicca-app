package com.dalmia.anicca.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.AppEvent
import com.dalmia.anicca.domain.ReminderSlot
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.testing.FakeAnalytics
import com.dalmia.anicca.testing.FakeAuthRepository
import com.dalmia.anicca.testing.FakeReminderSettingsRepository
import com.dalmia.anicca.testing.FakeSittingRepository
import com.dalmia.anicca.testing.TestClock
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class ReminderAlarmTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val zone = TimeZoneContext.System.get("Asia/Kolkata")
    private val notifications = shadowOf(app.getSystemService(NotificationManager::class.java))
    private val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
    private val settings = FakeReminderSettingsRepository()
    private val sittings = FakeSittingRepository()
    private val auth = FakeAuthRepository().apply { current.value = FakeAuthRepository.USER }
    private val analytics = FakeAnalytics()

    @Before
    fun grantNotifications() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun alarmAt(text: String): ReminderAlarm {
        val clock = TestClock(LocalDateTime.parse(text).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE), zone)
        return ReminderAlarm(
            settings,
            sittings,
            auth,
            ReminderScheduler(app, clock),
            ReminderNotifier(app, analytics),
            clock,
        )
    }

    private fun sitting(text: String) =
        Sitting(
            text,
            LocalDateTime.parse(text).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE),
            3600,
            SittingSource.PLAYER,
        )

    private fun millis(text: String) =
        LocalDateTime
            .parse(text)
            .toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE)
            .toEpochMilliseconds()

    @Test
    fun `the morning alarm posts the morning reminder and sets tomorrow's`() =
        runTest {
            alarmAt("2026-12-15T06:02").fire(ReminderSlot.MORNING)

            val posted = notifications.allNotifications.single()
            assertThat(shadowOf(posted).contentTitle.toString()).isEqualTo("Your morning sitting")
            assertThat(
                shadowOf(posted).contentText.toString(),
            ).isEqualTo("One hour for yourself, before the day begins")
            assertThat(posted.channelId).isEqualTo("reminders")
            assertThat(posted.contentIntent).isNotNull()
            assertThat(alarms.scheduledAlarms.map { it.triggerAtMs }).containsExactly(millis("2026-12-16T06:00"))
        }

    @Test
    fun `the evening alarm posts the evening reminder`() =
        runTest {
            alarmAt("2026-12-15T19:00").fire(ReminderSlot.EVENING)

            val posted = notifications.allNotifications.single()
            assertThat(shadowOf(posted).contentTitle.toString()).isEqualTo("Your evening sitting")
            assertThat(shadowOf(posted).contentText.toString()).isEqualTo("Close the day with an hour of stillness")
        }

    @Test
    fun `the reminder shows the diya icon`() =
        runTest {
            alarmAt("2026-12-15T19:00").fire(ReminderSlot.EVENING)

            assertThat(
                notifications.allNotifications
                    .single()
                    .smallIcon.resId,
            ).isEqualTo(R.drawable.ic_notification_diya)
        }

    @Test
    fun `the reminders channel is created`() =
        runTest {
            alarmAt("2026-12-15T06:00").fire(ReminderSlot.MORNING)

            assertThat(
                app.getSystemService(NotificationManager::class.java).getNotificationChannel("reminders"),
            ).isNotNull()
        }

    @Test
    fun `no reminder if you already sat this morning, but tomorrow's is still set`() =
        runTest {
            sittings.save(sitting("2026-12-15T05:15"))

            alarmAt("2026-12-15T06:00").fire(ReminderSlot.MORNING)

            assertThat(notifications.allNotifications).isEmpty()
            assertThat(alarms.scheduledAlarms.map { it.triggerAtMs }).containsExactly(millis("2026-12-16T06:00"))
        }

    @Test
    fun `on Sunday evening with no sitting this week, asks to keep the streak`() =
        runTest {
            sittings.save(sitting("2026-12-09T06:00"))
            sittings.save(sitting("2026-12-02T06:00"))

            alarmAt("2026-12-20T19:00").fire(ReminderSlot.EVENING)

            val posted = notifications.allNotifications.single()
            assertThat(shadowOf(posted).contentTitle.toString()).isEqualTo("Keep your 2 week streak")
            assertThat(shadowOf(posted).contentText.toString()).isEqualTo("One sitting today keeps it going")
        }

    @Test
    fun `no reminder after logging out`() =
        runTest {
            auth.signOut()

            alarmAt("2026-12-15T06:00").fire(ReminderSlot.MORNING)

            assertThat(notifications.allNotifications).isEmpty()
        }

    @Test
    fun `no reminder without notification permission`() =
        runTest {
            shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

            alarmAt("2026-12-15T06:00").fire(ReminderSlot.MORNING)

            assertThat(notifications.allNotifications).isEmpty()
        }

    @Test
    fun `a posted reminder is counted as shown, with which reminder it was`() =
        runTest {
            alarmAt("2026-12-15T06:02").fire(ReminderSlot.MORNING)
            alarmAt("2026-12-15T19:00").fire(ReminderSlot.EVENING)

            assertThat(analytics.logged)
                .containsExactly(AppEvent.REMINDER_SHOWN to "morning", AppEvent.REMINDER_SHOWN to "evening")
                .inOrder()
        }

    @Test
    fun `the keep-your-streak reminder is counted as streak`() =
        runTest {
            sittings.save(sitting("2026-12-09T06:00"))

            alarmAt("2026-12-20T19:00").fire(ReminderSlot.EVENING)

            assertThat(analytics.logged).containsExactly(AppEvent.REMINDER_SHOWN to "streak")
        }

    @Test
    fun `a reminder that is not posted is not counted`() =
        runTest {
            shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

            alarmAt("2026-12-15T06:00").fire(ReminderSlot.MORNING)

            assertThat(analytics.logged).isEmpty()
        }

    @Test
    fun `tapping each reminder opens the app and says which reminder it was`() =
        runTest {
            alarmAt("2026-12-15T06:02").fire(ReminderSlot.MORNING)
            alarmAt("2026-12-15T19:00").fire(ReminderSlot.EVENING)

            val opened =
                notifications.allNotifications.map { shadowOf(it.contentIntent).savedIntent }
            assertThat(opened.map { it.component?.className }).containsExactly(
                "com.dalmia.anicca.MainActivity",
                "com.dalmia.anicca.MainActivity",
            )
            assertThat(opened.map { it.getStringExtra(ReminderOpened.EXTRA_REMINDER) })
                .containsExactly("morning", "evening")
        }

    @Test
    fun `after a restart both alarms are set again`() =
        runTest {
            alarmAt("2026-12-15T08:00").rescheduleAll()

            assertThat(alarms.scheduledAlarms.map { it.triggerAtMs })
                .containsExactly(millis("2026-12-16T06:00"), millis("2026-12-15T19:00"))
        }
}
