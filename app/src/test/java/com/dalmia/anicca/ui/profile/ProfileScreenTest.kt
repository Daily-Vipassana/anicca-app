package com.dalmia.anicca.ui.profile

import android.Manifest
import android.app.Application
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.Reminder
import com.dalmia.anicca.domain.ReminderSettings
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeAuthRepository
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.ui.common.UserAvatarTags
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class ProfileScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val container = FakeAppContainer().apply { auth.current.value = FakeAuthRepository.USER }
    private val navigator = FakeNavigator()

    /** Stands in for the system permission dialog: records each ask and answers with [answer]. */
    private var answer = false
    private var asks = 0
    private val registryOwner =
        object : ActivityResultRegistryOwner {
            override val activityResultRegistry =
                object : ActivityResultRegistry() {
                    override fun <I, O> onLaunch(
                        requestCode: Int,
                        contract: ActivityResultContract<I, O>,
                        input: I,
                        options: ActivityOptionsCompat?,
                    ) {
                        asks++
                        dispatchResult(requestCode, answer)
                    }
                }
        }

    private fun showRoute() {
        compose.setContent {
            CompositionLocalProvider(
                LocalAppContainer provides container,
                LocalActivityResultRegistryOwner provides registryOwner,
            ) {
                AniccaTheme { ProfileRoute(navigator) }
            }
        }
    }

    @Test
    fun `shows the photo initial, name and email`() {
        showRoute()

        compose.onNodeWithText("A").assertIsDisplayed()
        compose.onNodeWithText("Aman Dalmia").assertIsDisplayed()
        compose.onNodeWithText("aman@example.com").assertIsDisplayed()
        compose.onNodeWithText("Reminders").assertIsDisplayed()
        compose.onNodeWithText("Log out").assertIsDisplayed()
    }

    @Test
    fun `the avatar shows the google photo when there is one, like on Home`() {
        val photo = "https://lh3.googleusercontent.com/a/me=s96-c"
        container.auth.current.value = FakeAuthRepository.USER.copy(photoUrl = photo)
        showRoute()

        compose.onNodeWithTag(UserAvatarTags.PHOTO, useUnmergedTree = true).assertExists()
        // The letter stays underneath, for while the photo loads or when offline.
        compose.onNodeWithText("A", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `the avatar shows only the letter when there is no photo`() {
        container.auth.current.value = FakeAuthRepository.USER.copy(photoUrl = null)
        showRoute()

        compose.onNodeWithTag(UserAvatarTags.PHOTO, useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("A").assertIsDisplayed()
    }

    @Test
    fun `with both reminders on, shows both switches on and both times`() {
        showRoute()

        compose.onNodeWithText("Morning sitting").assertIsOn()
        compose.onNodeWithText("Evening sitting").assertIsOn()
        compose.onNodeWithText("6:00 AM").assertIsDisplayed()
        compose.onNodeWithText("7:00 PM").assertIsDisplayed()
    }

    @Test
    fun `switching the morning reminder off hides its time and saves it`() {
        showRoute()

        compose.onNodeWithText("Morning sitting").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Morning sitting").assertIsOff()
        compose.onNodeWithText("6:00 AM").assertDoesNotExist()
        compose.onNodeWithText("7:00 PM").assertIsDisplayed()
        assertThat(container.reminderSettings.current.value.morning.enabled).isFalse()
        assertThat(container.reminderSettings.current.value.evening.enabled).isTrue()
    }

    @Test
    fun `switching a reminder back on shows its time again`() {
        shadowOf(ApplicationProvider.getApplicationContext<Application>())
            .grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        container.reminderSettings.current.value =
            ReminderSettings(morning = Reminder(enabled = false, time = LocalTime.of(5, 30)))
        showRoute()
        compose.onNodeWithText("5:30 AM").assertDoesNotExist()

        compose.onNodeWithText("Morning sitting").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Morning sitting").assertIsOn()
        compose.onNodeWithText("5:30 AM").assertIsDisplayed()
        assertThat(container.reminderSettings.current.value.morning).isEqualTo(Reminder(true, LocalTime.of(5, 30)))
        assertThat(asks).isEqualTo(0)
    }

    @Test
    fun `switching a reminder on asks for notifications and stays on when allowed`() {
        container.reminderSettings.current.value =
            ReminderSettings(morning = Reminder(enabled = false, time = LocalTime.of(6, 0)))
        answer = true
        showRoute()

        compose.onNodeWithText("Morning sitting").performClick()
        compose.waitForIdle()

        assertThat(asks).isEqualTo(1)
        compose.onNodeWithText("Morning sitting").assertIsOn()
        assertThat(container.reminderSettings.current.value.morning.enabled).isTrue()
    }

    @Test
    fun `refusing notifications switches the reminder back off`() {
        container.reminderSettings.current.value =
            ReminderSettings(morning = Reminder(enabled = false, time = LocalTime.of(6, 0)))
        answer = false
        showRoute()

        compose.onNodeWithText("Morning sitting").performClick()
        compose.waitForIdle()

        assertThat(asks).isEqualTo(1)
        compose.onNodeWithText("Morning sitting").assertIsOff()
        compose.onNodeWithText("6:00 AM").assertDoesNotExist()
        assertThat(container.reminderSettings.current.value.morning.enabled).isFalse()
        assertThat(container.reminderSettings.current.value.evening.enabled).isTrue()
    }

    @Test
    fun `switching a reminder off does not ask for notifications`() {
        showRoute()

        compose.onNodeWithText("Evening sitting").performClick()
        compose.waitForIdle()

        assertThat(asks).isEqualTo(0)
    }

    @Test
    fun `tapping a time opens the picker at that time`() {
        showRoute()

        compose.onNodeWithText("6:00 AM").performClick()

        compose.onNodeWithText("Save").assertIsDisplayed()
        compose.onNodeWithText("5").assertIsDisplayed()
        compose.onNodeWithText("6").assertIsDisplayed()
        compose.onNodeWithText("7").assertIsDisplayed()
        compose.onNodeWithText("45").assertIsDisplayed()
        compose.onNodeWithText("00").assertIsDisplayed()
        compose.onNodeWithText("15").assertIsDisplayed()
        compose.onNodeWithText("AM").assertIsDisplayed()
        compose.onNodeWithText("PM").assertIsDisplayed()
    }

    @Test
    fun `picking a time saves it and shows it on the button`() {
        showRoute()

        compose.onNodeWithText("6:00 AM").performClick()
        compose.onNodeWithText("7").performClick()
        compose.onNodeWithText("15").performClick()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()

        assertThat(container.reminderSettings.current.value.morning.time).isEqualTo(LocalTime.of(7, 15))
        compose.onNodeWithText("7:15 AM").assertIsDisplayed()
        compose.onNodeWithText("Save").assertDoesNotExist()
    }

    @Test
    fun `picking PM moves the evening reminder past noon`() {
        container.reminderSettings.current.value =
            ReminderSettings(evening = Reminder(enabled = true, time = LocalTime.of(7, 0)))
        showRoute()

        compose.onNodeWithText("7:00 AM").performClick()
        compose.onNodeWithText("PM").performClick()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()

        assertThat(container.reminderSettings.current.value.evening.time).isEqualTo(LocalTime.of(19, 0))
    }

    @Test
    fun `tapping outside the picker closes it without saving`() {
        showRoute()

        compose.onNodeWithText("6:00 AM").performClick()
        compose.onNodeWithText("7").performClick()
        compose.onNodeWithText("Aman Dalmia").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Save").assertDoesNotExist()
        assertThat(container.reminderSettings.current.value.morning.time).isEqualTo(LocalTime.of(6, 0))
    }

    @Test
    fun `tapping back goes back`() {
        showRoute()

        compose.onNodeWithContentDescription("Back").performClick()

        assertThat(navigator.visited).containsExactly("back")
    }

    @Test
    fun `logging out signs out and opens the welcome screen`() {
        showRoute()

        compose.onNodeWithText("Log out").performClick()
        compose.waitForIdle()

        assertThat(container.auth.current.value).isNull()
        assertThat(navigator.visited).containsExactly("welcome")
    }
}
