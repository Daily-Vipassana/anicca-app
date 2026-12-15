package com.dalmia.anicca

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.lifecycleScope
import com.dalmia.anicca.domain.AppEvent
import com.dalmia.anicca.reminders.AskNotificationsAfterSignIn
import com.dalmia.anicca.reminders.ReminderOpened
import com.dalmia.anicca.reminders.ReminderScheduler
import com.dalmia.anicca.ui.nav.AppNavHost
import com.dalmia.anicca.ui.theme.AniccaTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AniccaApp).container
        countReminderTap(intent, restored = savedInstanceState != null)
        // Keep reminder alarms in step with the settings: on every start and every change.
        lifecycleScope.launch {
            container.reminderSettings.settings().collect { ReminderScheduler(applicationContext).schedule(it) }
        }
        setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme {
                    AppNavHost()
                    AskNotificationsAfterSignIn()
                }
            }
        }
    }

    /** The app was already open and a reminder was tapped. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        countReminderTap(intent, restored = false)
    }

    private fun countReminderTap(
        intent: Intent,
        restored: Boolean,
    ) {
        val reminder = ReminderOpened.from(intent, restored) ?: return
        (application as AniccaApp).container.analytics.log(AppEvent.REMINDER_OPENED, reminder = reminder)
    }
}
