package com.dalmia.anicca.reminders

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReminderOpenedTest {
    private val fromReminder = Intent().putExtra(ReminderOpened.EXTRA_REMINDER, "evening")

    @Test
    fun `opening from a reminder gives its name`() {
        assertThat(ReminderOpened.from(fromReminder, restored = false)).isEqualTo("evening")
    }

    @Test
    fun `a normal open is not a reminder tap`() {
        assertThat(ReminderOpened.from(Intent(Intent.ACTION_MAIN), restored = false)).isNull()
    }

    @Test
    fun `the screen coming back after the phone turns is not counted again`() {
        assertThat(ReminderOpened.from(fromReminder, restored = true)).isNull()
    }

    @Test
    fun `reopening from the recent apps list is not counted again`() {
        val fromRecents = Intent(fromReminder).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)

        assertThat(ReminderOpened.from(fromRecents, restored = false)).isNull()
    }
}
