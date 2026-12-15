package com.dalmia.anicca.reminders

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.domain.NotificationState
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class AndroidNotificationAccessTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val access = AndroidNotificationAccess(app) { null }

    @Test
    fun `without the permission Android can still be asked`() {
        assertThat(access.state()).isEqualTo(NotificationState.ASK)
    }

    @Test
    fun `with the permission and notifications on, reminders are allowed`() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        assertThat(access.state()).isEqualTo(NotificationState.ALLOWED)
    }

    @Test
    fun `with notifications turned off for the app, reminders are blocked`() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val manager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        shadowOf(manager).setNotificationsEnabled(false)

        assertThat(access.state()).isEqualTo(NotificationState.BLOCKED)
    }

    @Test
    fun `with no screen open there is nothing to explain`() {
        assertThat(access.shouldExplain()).isFalse()
    }

    @Test
    fun `opening settings opens this app's notification settings`() {
        access.openSettings()

        val opened = shadowOf(app).nextStartedActivity
        assertThat(opened.action).isEqualTo(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        assertThat(opened.getStringExtra(Settings.EXTRA_APP_PACKAGE)).isEqualTo(app.packageName)
    }
}
