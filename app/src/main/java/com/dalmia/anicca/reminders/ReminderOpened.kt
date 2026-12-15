package com.dalmia.anicca.reminders

import android.content.Intent

/** Reads which reminder opened the app, if one did. */
object ReminderOpened {
    const val EXTRA_REMINDER = "com.dalmia.anicca.REMINDER"

    /**
     * The reminder's name, or null when this opening should not count: a normal open, the screen
     * coming back after the phone turned or Android restarted the app ([restored]), or a reopen
     * from the recent apps list, which repeats the old tap.
     */
    fun from(
        intent: Intent,
        restored: Boolean,
    ): String? {
        if (restored) return null
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
        return intent.getStringExtra(EXTRA_REMINDER)
    }
}
