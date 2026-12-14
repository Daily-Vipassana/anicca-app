package com.dalmia.anicca.reminders

import android.Manifest
import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class NotificationAskOnceTest {
    private val app: Application = ApplicationProvider.getApplicationContext()

    @Test
    fun `asks the first time when notifications are not allowed yet`() {
        val ask = NotificationAskOnce(app)

        assertThat(ask.shouldAsk()).isTrue()
    }

    @Test
    fun `asks only once, even after the app restarts`() {
        NotificationAskOnce(app).shouldAsk()

        val again = NotificationAskOnce(app).shouldAsk()

        assertThat(again).isFalse()
    }

    @Test
    fun `does not ask when notifications are already allowed`() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        assertThat(NotificationAskOnce(app).shouldAsk()).isFalse()
    }
}
