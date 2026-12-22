package com.dalmia.anicca.reminders

import com.dalmia.anicca.domain.AuthRepository
import com.dalmia.anicca.domain.ReminderSettingsRepository
import com.dalmia.anicca.domain.ReminderSlot
import com.dalmia.anicca.domain.Reminders
import com.dalmia.anicca.domain.SittingRepository
import com.dalmia.anicca.domain.ZonedClock
import kotlinx.coroutines.flow.first

/** What happens when a reminder alarm goes off, and after a reboot or a clock change. */
class ReminderAlarm(
    private val settings: ReminderSettingsRepository,
    private val sittings: SittingRepository,
    private val auth: AuthRepository,
    private val scheduler: ReminderScheduler,
    private val notifier: ReminderNotifier,
    private val clock: ZonedClock,
) {
    /** Posts the reminder unless it should stay quiet, then sets the next one. */
    suspend fun fire(slot: ReminderSlot) {
        val current = settings.settings().first()
        val signedIn = auth.user.first() != null
        val message = Reminders.messageAt(current, slot, clock.now(), clock.zone, sittings.sittings().first())
        if (signedIn && message != null) notifier.post(slot, message)
        scheduler.schedule(current, slot)
    }

    suspend fun rescheduleAll() {
        scheduler.schedule(settings.settings().first())
    }
}
