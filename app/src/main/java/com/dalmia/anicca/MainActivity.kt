package com.dalmia.anicca

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.dalmia.anicca.domain.AppEvent
import com.dalmia.anicca.domain.Languages
import com.dalmia.anicca.reminders.AskNotificationsAfterSignIn
import com.dalmia.anicca.reminders.ReminderOpened
import com.dalmia.anicca.reminders.ReminderScheduler
import com.dalmia.anicca.ui.nav.AppNavHost
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.dalmia.anicca.widget.StreakWidget
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AniccaApp).container
        countReminderTap(intent, restored = savedInstanceState != null)
        // ponytail: one blocking read of a small local file, so the first frame already has the right theme.
        // It must come before the collectors below: one of them starting the first read of the same file
        // and then waiting for the main thread, while this read blocks it, freezes the app on its splash screen.
        val modes = container.themeSettings.mode()
        val startMode = runBlocking { modes.first() }
        // Keep reminder alarms in step with the settings: on every start and every change.
        lifecycleScope.launch {
            container.reminderSettings.settings().collect { ReminderScheduler(applicationContext).schedule(it) }
        }
        // The one place the picked language is applied. Profile and sign-in only save it. None picked: the phone's.
        lifecycleScope.launch {
            container.themeSettings.language().collect { saved ->
                Languages.toApply(saved, AppCompatDelegate.getApplicationLocales().toLanguageTags())?.let {
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(it))
                    sendBroadcast(StreakWidget.refreshIntent(this@MainActivity))
                }
            }
        }
        setContent {
            val mode by modes.collectAsStateWithLifecycle(startMode)
            val dark = mode.isDark(phoneDark = isSystemInDarkTheme())
            // The status and navigation bar icons follow the app's theme, not the phone's.
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { dark },
                )
                onDispose {}
            }
            CompositionLocalProvider(LocalAppContainer provides container) {
                AniccaTheme(dark = dark) {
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

// The navigation bar scrims enableEdgeToEdge() uses by default (androidx.activity).
private val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
