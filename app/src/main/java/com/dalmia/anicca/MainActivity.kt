package com.dalmia.anicca

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.lifecycleScope
import com.dalmia.anicca.reminders.AskNotificationsAfterSignIn
import com.dalmia.anicca.reminders.ReminderScheduler
import com.dalmia.anicca.ui.nav.AppNavHost
import com.dalmia.anicca.ui.theme.AniccaTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AniccaApp).container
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
}
