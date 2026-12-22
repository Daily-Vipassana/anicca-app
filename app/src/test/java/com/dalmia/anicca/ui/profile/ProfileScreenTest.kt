package com.dalmia.anicca.ui.profile

import android.Manifest
import android.app.Application
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.domain.MoveResult
import com.dalmia.anicca.domain.NotificationState
import com.dalmia.anicca.domain.Reminder
import com.dalmia.anicca.domain.ReminderSettings
import com.dalmia.anicca.domain.ThemeMode
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeAuthRepository
import com.dalmia.anicca.testing.FakeNavigator
import com.dalmia.anicca.ui.common.UserAvatarTags
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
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

    /**
     * Stands in for the system permission dialog: records each ask and answers with [answer].
     * Like Android, a yes allows notifications and a no sets whether Android would now explain ([explainAfterNo]).
     */
    private var answer = false
    private var explainAfterNo = true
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
                        if (answer) {
                            container.notifications.current = NotificationState.ALLOWED
                        } else {
                            container.notifications.explain = explainAfterNo
                        }
                        dispatchResult(requestCode, answer)
                    }
                }
        }

    /** The screen's lifecycle, so a test can leave for Android settings and come back. */
    private val lifecycleOwner =
        object : LifecycleOwner {
            val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
            override val lifecycle: Lifecycle = registry
        }

    private fun leaveAndComeBack(whileAway: () -> Unit) {
        compose.runOnIdle { lifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE) }
        whileAway()
        compose.runOnIdle { lifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME) }
        compose.waitForIdle()
    }

    // The links Profile asked the phone to open; set [noBrowser] to make opening fail like a phone without a browser.
    private val opened = mutableListOf<String>()
    private var noBrowser = false
    private val uriHandler =
        object : UriHandler {
            override fun openUri(uri: String) {
                if (noBrowser) throw IllegalArgumentException("Can't open $uri.")
                opened += uri
            }
        }

    private fun showRoute() {
        compose.setContent {
            CompositionLocalProvider(
                LocalAppContainer provides container,
                LocalUriHandler provides uriHandler,
                LocalActivityResultRegistryOwner provides registryOwner,
                LocalLifecycleOwner provides lifecycleOwner,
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
        // Logout and Delete account wait behind the three dots.
        compose.onNodeWithContentDescription("More options").assertIsDisplayed()
        compose.onNodeWithText("Logout").assertDoesNotExist()
        compose.onNodeWithText("Delete account").assertDoesNotExist()
    }

    @Test
    fun `the theme shows Light, Dark and Device, with Device picked on a new install`() {
        showRoute()

        compose.onNodeWithText("Theme").assertIsDisplayed()
        compose.onNodeWithText("Light").assertIsNotSelected()
        compose.onNodeWithText("Dark").assertIsNotSelected()
        compose.onNodeWithText("Device").assertIsSelected()
    }

    @Test
    fun `tapping Dark saves it and shows it picked`() {
        showRoute()

        compose.onNodeWithText("Dark").performClick()

        assertThat(container.themeSettings.current.value).isEqualTo(ThemeMode.DARK)
        compose.onNodeWithText("Dark").assertIsSelected()
        compose.onNodeWithText("Device").assertIsNotSelected()
    }

    @Test
    fun `theme and language come before the reminders`() {
        showRoute()

        val theme = compose.onNodeWithText("Theme").getUnclippedBoundsInRoot().top
        val language = compose.onNodeWithText("Language").getUnclippedBoundsInRoot().top
        val reminders = compose.onNodeWithText("Reminders").getUnclippedBoundsInRoot().top
        assertThat(theme).isLessThan(language)
        assertThat(language).isLessThan(reminders)
    }

    @Test
    fun `the language box shows the saved language in its own name`() {
        container.themeSettings.pickedLanguage.value = "hi"
        showRoute()

        compose.onNodeWithContentDescription("Change language").assertTextEquals("हिन्दी")
    }

    @Test
    fun `with no language saved, the language box shows the one the app is in`() {
        showRoute()

        compose.onNodeWithContentDescription("Change language").assertTextEquals("English")
    }

    @Test
    fun `tapping the language box opens the language sheet`() {
        showRoute()

        compose.onNodeWithContentDescription("Change language").performClick()

        compose.onNodeWithText("Search").assertIsDisplayed()
        compose.onNodeWithText("Assamese", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `picking a language saves it and closes the sheet`() {
        showRoute()
        compose.onNodeWithContentDescription("Change language").performClick()

        compose.onNode(hasSetTextAction()).performTextInput("hin")
        compose.onNodeWithText("हिन्दी").performClick()
        compose.waitForIdle()

        assertThat(container.themeSettings.pickedLanguage.value).isEqualTo("hi")
        compose.onNodeWithText("Search").assertDoesNotExist()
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
        container.notifications.current = NotificationState.ASK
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
        container.notifications.current = NotificationState.ASK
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
        assertThat(container.notifications.settingsOpened).isEqualTo(0)
    }

    @Test
    fun `switching a reminder on when notifications are off for the app opens settings instead of asking`() {
        container.notifications.current = NotificationState.BLOCKED
        container.reminderSettings.current.value =
            ReminderSettings(morning = Reminder(enabled = false, time = LocalTime.of(6, 0)))
        showRoute()

        compose.onNodeWithText("Morning sitting").performClick()
        compose.waitForIdle()

        assertThat(container.notifications.settingsOpened).isEqualTo(1)
        assertThat(asks).isEqualTo(0)
        compose.onNodeWithText("Morning sitting").assertIsOff()
        assertThat(container.reminderSettings.current.value.morning.enabled).isFalse()
    }

    @Test
    fun `when Android no longer shows the question, switching a reminder on opens settings`() {
        container.notifications.current = NotificationState.ASK
        container.notifications.explain = false
        explainAfterNo = false
        answer = false
        container.reminderSettings.current.value =
            ReminderSettings(morning = Reminder(enabled = false, time = LocalTime.of(6, 0)))
        showRoute()

        compose.onNodeWithText("Morning sitting").performClick()
        compose.waitForIdle()

        assertThat(asks).isEqualTo(1)
        assertThat(container.notifications.settingsOpened).isEqualTo(1)
        compose.onNodeWithText("Morning sitting").assertIsOff()
        assertThat(container.reminderSettings.current.value.morning.enabled).isFalse()
    }

    @Test
    fun `when Android answers by itself, coming back from settings allowed still turns the reminder on`() {
        container.notifications.current = NotificationState.ASK
        container.notifications.explain = false
        explainAfterNo = false
        answer = false
        container.reminderSettings.current.value =
            ReminderSettings(morning = Reminder(enabled = false, time = LocalTime.of(6, 0)))
        showRoute()

        // Android's question is a screen of its own: Profile pauses while it is up...
        compose.runOnIdle { lifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE) }
        compose.onNodeWithText("Morning sitting").performClick()
        compose.waitForIdle()
        // ...and resumes for a moment when it closes, before Android settings open.
        compose.runOnIdle { lifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME) }
        compose.waitForIdle()

        leaveAndComeBack { container.notifications.current = NotificationState.ALLOWED }

        assertThat(container.notifications.settingsOpened).isEqualTo(1)
        compose.onNodeWithText("Morning sitting").assertIsOn()
        assertThat(container.reminderSettings.current.value.morning.enabled).isTrue()
    }

    @Test
    fun `refusing a second time switches the reminder off without opening settings`() {
        container.notifications.current = NotificationState.ASK
        container.notifications.explain = true
        explainAfterNo = false
        answer = false
        container.reminderSettings.current.value =
            ReminderSettings(morning = Reminder(enabled = false, time = LocalTime.of(6, 0)))
        showRoute()

        compose.onNodeWithText("Morning sitting").performClick()
        compose.waitForIdle()

        assertThat(container.notifications.settingsOpened).isEqualTo(0)
        compose.onNodeWithText("Morning sitting").assertIsOff()
    }

    @Test
    fun `coming back from settings with notifications allowed turns the morning reminder on`() {
        container.notifications.current = NotificationState.BLOCKED
        container.reminderSettings.current.value =
            ReminderSettings(
                morning = Reminder(enabled = false, time = LocalTime.of(6, 0)),
                evening = Reminder(enabled = false, time = LocalTime.of(19, 0)),
            )
        showRoute()
        compose.onNodeWithText("Morning sitting").performClick()
        compose.waitForIdle()

        leaveAndComeBack { container.notifications.current = NotificationState.ALLOWED }

        compose.onNodeWithText("Morning sitting").assertIsOn()
        compose.onNodeWithText("6:00 AM").assertIsDisplayed()
        assertThat(container.reminderSettings.current.value.morning.enabled).isTrue()
        assertThat(container.reminderSettings.current.value.evening.enabled).isFalse()
    }

    @Test
    fun `coming back from settings still blocked leaves the reminder off`() {
        container.notifications.current = NotificationState.BLOCKED
        container.reminderSettings.current.value =
            ReminderSettings(morning = Reminder(enabled = false, time = LocalTime.of(6, 0)))
        showRoute()
        compose.onNodeWithText("Morning sitting").performClick()
        compose.waitForIdle()

        leaveAndComeBack {}

        compose.onNodeWithText("Morning sitting").assertIsOff()
        assertThat(container.reminderSettings.current.value.morning.enabled).isFalse()
    }

    @Test
    fun `coming back to profile later does not turn a reminder on by itself`() {
        container.notifications.current = NotificationState.BLOCKED
        container.reminderSettings.current.value =
            ReminderSettings(morning = Reminder(enabled = false, time = LocalTime.of(6, 0)))
        showRoute()
        compose.onNodeWithText("Morning sitting").performClick()
        compose.waitForIdle()
        leaveAndComeBack {}

        leaveAndComeBack { container.notifications.current = NotificationState.ALLOWED }

        assertThat(container.reminderSettings.current.value.morning.enabled).isFalse()
    }

    @Test
    fun `switching a reminder off does not ask for notifications`() {
        showRoute()

        compose.onNodeWithText("Evening sitting").performClick()
        compose.waitForIdle()

        assertThat(asks).isEqualTo(0)
    }

    @Test
    fun `tapping a time opens the clock picker at that time`() {
        showRoute()

        compose.onNodeWithText("6:00 AM").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Done").assertExists()
        compose.onNodeWithText("06").assertExists()
        compose.onNodeWithText("00").assertExists()
        compose.onNodeWithText("AM").assertIsSelected()
    }

    @Test
    fun `picking an hour then any minute saves it and shows it on the button`() {
        showRoute()

        compose.onNodeWithText("6:00 AM").performClick()
        compose.onNodeWithContentDescription("7 o'clock").performClick()
        compose.onNodeWithContentDescription("Select minutes", substring = true).performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("5 minutes").performClick()
        compose.onNodeWithText("Done").performScrollTo().performClick()
        compose.waitForIdle()

        assertThat(container.reminderSettings.current.value.morning.time).isEqualTo(LocalTime.of(7, 5))
        compose.onNodeWithText("7:05 AM").assertIsDisplayed()
        compose.onNodeWithText("Done").assertDoesNotExist()
    }

    @Test
    fun `picking PM moves the evening reminder past noon`() {
        container.reminderSettings.current.value =
            ReminderSettings(evening = Reminder(enabled = true, time = LocalTime.of(7, 0)))
        showRoute()

        compose.onNodeWithText("7:00 AM").performClick()
        compose.onNodeWithText("PM").performClick()
        compose.onNodeWithText("Done").performScrollTo().performClick()
        compose.waitForIdle()

        assertThat(container.reminderSettings.current.value.evening.time).isEqualTo(LocalTime.of(19, 0))
    }

    @Test
    fun `closing the picker without Done keeps the old time`() {
        showRoute()

        compose.onNodeWithText("6:00 AM").performClick()
        compose.onNodeWithContentDescription("7 o'clock").performClick()
        compose.onNodeWithContentDescription("Close sheet").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()

        compose.onNodeWithText("Done").assertDoesNotExist()
        assertThat(container.reminderSettings.current.value.morning.time).isEqualTo(LocalTime.of(6, 0))
    }

    @Test
    fun `tapping back goes back`() {
        showRoute()

        compose.onNodeWithContentDescription("Back").performClick()

        assertThat(navigator.visited).containsExactly("back")
    }

    private fun openMenu() {
        showRoute()
        compose.onNodeWithContentDescription("More options").performClick()
    }

    private fun openLogOutDialog() {
        openMenu()
        compose.onNodeWithText("Logout").performClick()
    }

    @Test
    fun `the three dots show contribute, logout and delete account`() {
        openMenu()

        compose.onNodeWithText("Contribute").assertIsDisplayed()
        compose.onNodeWithText("Logout").assertIsDisplayed()
        compose.onNodeWithText("Delete account").assertIsDisplayed()
    }

    @Test
    fun `tapping contribute opens the website and closes the menu`() {
        openMenu()
        compose.onNodeWithText("Contribute").performClick()

        assertThat(opened).containsExactly("https://dailyvipassana.org")
        compose.onNodeWithText("Logout").assertDoesNotExist()
    }

    @Test
    fun `tapping contribute on a phone with no browser stays on profile`() {
        noBrowser = true
        openMenu()
        compose.onNodeWithText("Contribute").performClick()

        compose.onNodeWithText("Reminders").assertIsDisplayed()
    }

    @Test
    fun `tapping logout asks to confirm and does not log you out yet`() {
        openLogOutDialog()
        compose.waitForIdle()

        compose.onNodeWithText("Do you want to logout?").assertIsDisplayed()
        assertThat(container.auth.current.value).isNotNull()
        assertThat(navigator.visited).isEmpty()
    }

    @Test
    fun `cancel on logout keeps you signed in`() {
        openLogOutDialog()

        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()

        compose.onNodeWithTag(ProfileTags.LOG_OUT_CONFIRM).assertDoesNotExist()
        assertThat(container.auth.current.value).isNotNull()
        assertThat(navigator.visited).isEmpty()
    }

    @Test
    fun `confirming logout signs out and opens the welcome screen`() {
        openLogOutDialog()

        compose.onNodeWithText("Confirm").performClick()
        compose.waitForIdle()

        assertThat(container.auth.current.value).isNull()
        assertThat(navigator.visited).containsExactly("welcome")
    }

    private fun openDeleteDialog() {
        openMenu()
        compose.onNodeWithText("Delete account").performClick()
    }

    private fun tapDelete() {
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()
    }

    @Test
    fun `tapping delete account asks to confirm and deletes nothing yet`() {
        openDeleteDialog()
        compose.waitForIdle()

        compose.onNodeWithText("Delete your account?").assertIsDisplayed()
        compose.onNodeWithText("Your account and all your data will be permanently deleted").assertIsDisplayed()
        assertThat(container.account.ran).isEmpty()
    }

    @Test
    fun `cancel closes the dialog and deletes nothing`() {
        openDeleteDialog()

        compose.onNodeWithText("Cancel").performClick()

        compose.onNodeWithTag(ProfileTags.DELETE_CONFIRM).assertDoesNotExist()
        assertThat(container.account.ran).isEmpty()
    }

    @Test
    fun `delete removes the account and opens the welcome screen`() {
        openDeleteDialog()

        tapDelete()

        assertThat(container.account.ran)
            .containsExactly(
                "isOnline",
                "confirmAccount",
                "stopSitting",
                "deleteSittings",
                "deleteSettings",
                "deleteUser",
                "wipePhone",
            ).inOrder()
        assertThat(navigator.visited).containsExactly("welcome")
    }

    @Test
    fun `deleting with no connection says so and stays on profile`() {
        container.account.online = false
        openDeleteDialog()

        tapDelete()

        compose.onNodeWithText("No connection, try again").assertIsDisplayed()
        compose.onNodeWithTag(ProfileTags.DELETE_CONFIRM).assertExists()
        assertThat(navigator.visited).isEmpty()
    }

    @Test
    fun `a failed step says something went wrong`() {
        container.account.failAt = "deleteSittings"
        openDeleteDialog()

        tapDelete()

        compose.onNodeWithText("Something went wrong, try again").assertIsDisplayed()
        assertThat(container.account.ran).doesNotContain("deleteUser")
        assertThat(navigator.visited).isEmpty()
    }

    @Test
    fun `tapping delete again clears the message and tries again`() {
        container.account.online = false
        openDeleteDialog()
        tapDelete()
        container.account.online = true

        tapDelete()

        compose.onNodeWithText("No connection, try again").assertDoesNotExist()
        assertThat(navigator.visited).containsExactly("welcome")
    }

    @Test
    fun `closing google's sheet keeps the dialog with no message`() {
        container.account.confirms = false
        openDeleteDialog()

        tapDelete()

        compose.onNodeWithText("Delete your account?").assertIsDisplayed()
        compose.onNodeWithText("No connection, try again").assertDoesNotExist()
        compose.onNodeWithText("Something went wrong, try again").assertDoesNotExist()
        assertThat(container.account.ran).doesNotContain("stopSitting")
        assertThat(navigator.visited).isEmpty()
    }

    @Test
    fun `while deleting, cancel does not close the dialog`() {
        val hold = CompletableDeferred<Unit>()
        container.account.holdDeleteSittings = hold
        openDeleteDialog()
        tapDelete()

        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()

        compose.onNodeWithTag(ProfileTags.DELETE_CONFIRM).assertExists()
        // The spinner shows while deleting.
        compose
            .onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .assertExists()
        hold.complete(Unit)
        compose.waitForIdle()
        assertThat(navigator.visited).containsExactly("welcome")
    }

    private fun tap(text: String) {
        compose.onNodeWithText(text).performClick()
        compose.waitForIdle()
    }

    /** The switch sits at the bottom of Profile, below the fold. */
    private fun tapPhoneOnly() {
        compose.onNodeWithText(PHONE_ONLY).performScrollTo().performClick()
        compose.waitForIdle()
    }

    @Test
    fun `data storage shows its switch, off on a new install`() {
        showRoute()

        compose
            .onNodeWithText(PHONE_ONLY)
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsOff()
        compose.onNodeWithText("Data storage").assertIsDisplayed()
    }

    @Test
    fun `the switch is on when the sessions are stored only on the phone`() {
        container.sittingStorage.phoneOnly.value = true

        showRoute()

        compose.onNodeWithText(PHONE_ONLY).assertIsOn()
    }

    @Test
    fun `turning the switch on asks to move the sessions and moves nothing yet`() {
        showRoute()

        tapPhoneOnly()

        compose.onNodeWithText("Move sessions to this phone?").assertIsDisplayed()
        compose
            .onNodeWithText(
                "Sessions are not backed up to your account, so they are lost if you log in to a new device or uninstall the app",
            ).assertIsDisplayed()
        compose.onNodeWithText("Move").assertIsDisplayed()
        assertThat(container.sittingStorage.moves).isEmpty()
    }

    @Test
    fun `cancel on the move dialog closes it and leaves the switch off`() {
        showRoute()
        tapPhoneOnly()

        tap("Cancel")

        compose.onNodeWithTag(ProfileTags.STORAGE_CONFIRM).assertDoesNotExist()
        compose.onNodeWithText(PHONE_ONLY).assertIsOff()
        assertThat(container.sittingStorage.moves).isEmpty()
    }

    @Test
    fun `move sends the sessions to the phone, closes the dialog and turns the switch on`() {
        showRoute()
        tapPhoneOnly()

        tap("Move")

        assertThat(container.sittingStorage.moves).containsExactly("toPhone")
        compose.onNodeWithTag(ProfileTags.STORAGE_CONFIRM).assertDoesNotExist()
        compose.onNodeWithText(PHONE_ONLY).assertIsOn()
    }

    @Test
    fun `turning the switch off asks to upload the sessions and moves nothing yet`() {
        container.sittingStorage.phoneOnly.value = true
        showRoute()

        tapPhoneOnly()

        compose.onNodeWithText("Upload sessions to your account?").assertIsDisplayed()
        compose
            .onNodeWithText(
                "Sessions are backed up to your account, so they are kept even if you log in to a new device or uninstall the app",
            ).assertIsDisplayed()
        compose.onNodeWithText("Upload").assertIsDisplayed()
        assertThat(container.sittingStorage.moves).isEmpty()
    }

    @Test
    fun `upload sends the sessions to the account, closes the dialog and turns the switch off`() {
        container.sittingStorage.phoneOnly.value = true
        showRoute()
        tapPhoneOnly()

        tap("Upload")

        assertThat(container.sittingStorage.moves).containsExactly("toCloud")
        compose.onNodeWithTag(ProfileTags.STORAGE_CONFIRM).assertDoesNotExist()
        compose.onNodeWithText(PHONE_ONLY).assertIsOff()
    }

    @Test
    fun `moving with no connection says so and leaves the switch as it was`() {
        container.sittingStorage.result = MoveResult.NoConnection
        showRoute()
        tapPhoneOnly()

        tap("Move")

        compose.onNodeWithText("No connection, try again").assertIsDisplayed()
        compose.onNodeWithTag(ProfileTags.STORAGE_CONFIRM).assertExists()
        compose.onNodeWithText(PHONE_ONLY).assertIsOff()
    }

    @Test
    fun `a failed move says something went wrong`() {
        container.sittingStorage.result = MoveResult.Failed
        container.sittingStorage.phoneOnly.value = true
        showRoute()
        tapPhoneOnly()

        tap("Upload")

        compose.onNodeWithText("Something went wrong, try again").assertIsDisplayed()
        compose.onNodeWithTag(ProfileTags.STORAGE_CONFIRM).assertExists()
        compose.onNodeWithText(PHONE_ONLY).assertIsOn()
    }

    @Test
    fun `tapping move again clears the message and tries again`() {
        container.sittingStorage.result = MoveResult.NoConnection
        showRoute()
        tapPhoneOnly()
        tap("Move")
        container.sittingStorage.result = MoveResult.Moved
        val again = CompletableDeferred<Unit>()
        container.sittingStorage.hold = again

        tap("Move")

        // The message goes as soon as Move is tapped, not when the move ends.
        compose.onNodeWithText("No connection, try again").assertDoesNotExist()
        again.complete(Unit)
        compose.waitForIdle()
        assertThat(container.sittingStorage.moves).containsExactly("toPhone", "toPhone")
        compose.onNodeWithText(PHONE_ONLY).assertIsOn()
    }

    @Test
    fun `while moving, cancel does not close the dialog`() {
        val moving = CompletableDeferred<Unit>()
        container.sittingStorage.hold = moving
        showRoute()
        tapPhoneOnly()
        tap("Move")

        tap("Cancel")

        compose.onNodeWithTag(ProfileTags.STORAGE_CONFIRM).assertExists()
        // The spinner shows while moving.
        compose
            .onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .assertExists()
        moving.complete(Unit)
        compose.waitForIdle()
        compose.onNodeWithTag(ProfileTags.STORAGE_CONFIRM).assertDoesNotExist()
        compose.onNodeWithText(PHONE_ONLY).assertIsOn()
    }

    @Test
    fun `while moving, the switch keeps its old position`() {
        val moving = CompletableDeferred<Unit>()
        container.sittingStorage.hold = moving
        showRoute()
        tapPhoneOnly()
        tap("Move")

        compose.onNodeWithText(PHONE_ONLY).assertIsOff()
        moving.complete(Unit)
        compose.waitForIdle()
        compose.onNodeWithText(PHONE_ONLY).assertIsOn()
    }

    private companion object {
        const val PHONE_ONLY = "Store all meditation sessions only on the phone"
    }
}
