package com.dalmia.anicca.player

import android.app.AlarmManager
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.MainActivityTest
import com.dalmia.anicca.domain.SittingPlan
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowPowerManager

@RunWith(AndroidJUnit4::class)
@Config(application = MainActivityTest.TestApp::class)
class SittingServiceTest {
    private val app: MainActivityTest.TestApp = ApplicationProvider.getApplicationContext()
    private val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))

    @Test
    fun `the phone stays awake during a sitting so bell sounds ring with the screen locked`() {
        val service = Robolectric.buildService(SittingService::class.java).create()
        shadowOf(Looper.getMainLooper()).idle()

        assertThat(ShadowPowerManager.getLatestWakeLock()?.isHeld).isTrue()

        service.destroy()

        assertThat(ShadowPowerManager.getLatestWakeLock()?.isHeld).isFalse()
    }

    @Test
    fun `an alarm wakes the app when the section ends so its bell sound rings on time`() {
        app.container.player.start(SittingPlan(startWithAnapana = true))
        val service = Robolectric.buildService(SittingService::class.java).create()
        shadowOf(Looper.getMainLooper()).idle()

        // The fake player starts the sitting at 0 ms; Anapana runs 10 minutes.
        assertThat(alarms.scheduledAlarms.map { it.triggerAtMs }).containsExactly(10 * 60_000L)

        service.destroy()

        assertThat(alarms.scheduledAlarms).isEmpty()
    }
}
