package com.dalmia.anicca.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dalmia.anicca.AniccaApp
import com.dalmia.anicca.PhoneClock
import com.dalmia.anicca.domain.ReminderSlot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Reminder alarms, plus re-setting them after a reboot, an app update or a clock change. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val app = context.applicationContext as AniccaApp
        val container = app.container
        // Reads the time zone at each call, so a new time zone is picked up.
        val clock = PhoneClock
        val alarm =
            ReminderAlarm(
                settings = container.reminderSettings,
                sittings = container.sittings,
                auth = container.auth,
                scheduler = ReminderScheduler(app, clock),
                notifier = ReminderNotifier(app, container.analytics),
                clock = clock,
            )
        val slot =
            intent.getStringExtra(ReminderScheduler.EXTRA_SLOT)?.let { name ->
                ReminderSlot.entries.firstOrNull {
                    it.name ==
                        name
                }
            }
        val pending = goAsync()
        scope.launch {
            try {
                if (intent.action == ReminderScheduler.ACTION_REMIND && slot != null) {
                    alarm.fire(slot)
                } else if (intent.action in RESCHEDULE_ACTIONS) {
                    alarm.rescheduleAll()
                }
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val RESCHEDULE_ACTIONS =
            setOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
            )
    }
}
