package com.dalmia.anicca.player

import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.MainActivityTest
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
    @Test
    fun `the phone stays awake during a sitting so bell sounds ring with the screen locked`() {
        val service = Robolectric.buildService(SittingService::class.java).create()
        shadowOf(Looper.getMainLooper()).idle()

        assertThat(ShadowPowerManager.getLatestWakeLock()?.isHeld).isTrue()

        service.destroy()

        assertThat(ShadowPowerManager.getLatestWakeLock()?.isHeld).isFalse()
    }
}
