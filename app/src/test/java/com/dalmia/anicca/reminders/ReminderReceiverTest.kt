package com.dalmia.anicca.reminders

import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.AniccaApp
import com.dalmia.anicca.domain.ReminderSlot
import com.dalmia.anicca.widget.StreakWidget
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReminderReceiverTest {
    private val app: AniccaApp = ApplicationProvider.getApplicationContext()

    private fun receiversFor(action: String) =
        app.packageManager.queryBroadcastReceivers(Intent(action).setPackage(app.packageName), PackageManager.MATCH_ALL)

    @Test
    fun `the receiver listens for restarts, updates and clock changes`() {
        listOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED).forEach { action ->
            assertThat(receiversFor(action).map { it.activityInfo.name })
                .containsExactly(ReminderReceiver::class.java.name)
        }
        // The home screen widget listens for clock changes too.
        listOf(Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED).forEach { action ->
            assertThat(receiversFor(action).map { it.activityInfo.name })
                .containsExactly(ReminderReceiver::class.java.name, StreakWidget::class.java.name)
        }
    }

    @Test
    fun `the alarm intent goes to the receiver with its slot`() {
        val intent = ReminderScheduler.intent(app, ReminderSlot.EVENING)

        assertThat(intent.component?.className).isEqualTo(ReminderReceiver::class.java.name)
        assertThat(intent.action).isEqualTo(ReminderScheduler.ACTION_REMIND)
        assertThat(intent.getStringExtra(ReminderScheduler.EXTRA_SLOT)).isEqualTo("EVENING")
    }
}
