package com.dalmia.anicca

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.domain.AppEvent
import com.dalmia.anicca.reminders.ReminderOpened
import com.dalmia.anicca.testing.FakeAppContainer
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = MainActivityTest.TestApp::class)
class MainActivityTest {
    class TestApp : AniccaApp() {
        override val container = FakeAppContainer()
    }

    private val app: TestApp = ApplicationProvider.getApplicationContext()

    private fun fromReminder(name: String) =
        Intent(app, MainActivity::class.java).putExtra(ReminderOpened.EXTRA_REMINDER, name)

    @Test
    fun `opening the app from a reminder counts the tap`() {
        Robolectric.buildActivity(MainActivity::class.java, fromReminder("evening")).setup()

        assertThat(app.container.analytics.logged).containsExactly(AppEvent.REMINDER_OPENED to "evening")
    }

    @Test
    fun `tapping a reminder while the app is open counts the tap`() {
        val screen = Robolectric.buildActivity(MainActivity::class.java).setup()

        screen.newIntent(fromReminder("morning"))

        assertThat(app.container.analytics.logged).containsExactly(AppEvent.REMINDER_OPENED to "morning")
    }

    @Test
    fun `turning the phone after a reminder tap does not count it again`() {
        Robolectric.buildActivity(MainActivity::class.java, fromReminder("evening")).setup().recreate()

        assertThat(app.container.analytics.logged).containsExactly(AppEvent.REMINDER_OPENED to "evening")
    }

    @Test
    fun `a normal open counts nothing`() {
        Robolectric.buildActivity(MainActivity::class.java).setup()

        assertThat(app.container.analytics.logged).isEmpty()
    }
}
