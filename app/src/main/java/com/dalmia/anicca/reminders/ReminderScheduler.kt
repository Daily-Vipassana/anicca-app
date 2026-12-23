package com.dalmia.anicca.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.dalmia.anicca.PhoneClock
import com.dalmia.anicca.domain.ReminderSettings
import com.dalmia.anicca.domain.ReminderSlot
import com.dalmia.anicca.domain.Reminders
import com.dalmia.anicca.domain.ZonedClock

/**
 * Sets one alarm per reminder slot. Alarms are inexact but allowed while the phone dozes,
 * so a reminder may come a few minutes late. No exact-alarm permission is needed.
 */
class ReminderScheduler(
    private val context: Context,
    private val clock: ZonedClock = PhoneClock,
) {
    private val alarms: AlarmManager = context.getSystemService(AlarmManager::class.java)

    fun schedule(settings: ReminderSettings) {
        ReminderSlot.entries.forEach { schedule(settings, it) }
    }

    fun schedule(
        settings: ReminderSettings,
        slot: ReminderSlot,
    ) {
        val reminder = Reminders.reminderFor(settings, slot)
        val at = Reminders.nextFireTime(reminder, clock.now(), clock.zone)
        val alarm = pendingIntent(context, slot)
        if (at == null) {
            alarms.cancel(alarm)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toEpochMilliseconds(), alarm)
        }
    }

    companion object {
        const val ACTION_REMIND = "com.dalmia.anicca.action.REMIND"
        const val EXTRA_SLOT = "slot"

        fun intent(
            context: Context,
            slot: ReminderSlot,
        ): Intent =
            Intent(context, ReminderReceiver::class.java)
                .setAction(ACTION_REMIND)
                .putExtra(EXTRA_SLOT, slot.name)

        fun pendingIntent(
            context: Context,
            slot: ReminderSlot,
        ): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                slot.ordinal,
                intent(context, slot),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
    }
}
