package com.dalmia.anicca.reminders

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.edit

/**
 * Asks for notification permission once, right after sign-in (Android 13+), so the reminders,
 * which are on by default, can show. Turning a reminder on asks again if it's still missing.
 */
class NotificationAskOnce(
    context: Context,
) {
    private val context = context.applicationContext
    private val prefs = this.context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** True the first time it's called while the permission is missing; it then remembers it asked. */
    fun shouldAsk(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        val granted =
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        if (granted || prefs.getBoolean(KEY_ASKED, false)) return false
        prefs.edit { putBoolean(KEY_ASKED, true) }
        return true
    }

    internal companion object {
        const val PREFS = "notification_ask"
        private const val KEY_ASKED = "asked_after_sign_in"
    }
}
