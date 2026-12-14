package com.dalmia.anicca.reminders

import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.testing.FakeAppContainer
import com.dalmia.anicca.testing.FakeAuthRepository
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AskNotificationsAfterSignInTest {
    @get:Rule
    val compose = createComposeRule()

    private val container = FakeAppContainer()
    private var asks = 0
    private var granted = false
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
                        dispatchResult(requestCode, granted)
                    }
                }
        }

    private fun show() {
        compose.setContent {
            CompositionLocalProvider(
                LocalAppContainer provides container,
                LocalActivityResultRegistryOwner provides registryOwner,
            ) { AskNotificationsAfterSignIn() }
        }
    }

    @Test
    fun `does not ask while signed out`() {
        show()
        compose.waitForIdle()

        assertThat(asks).isEqualTo(0)
    }

    @Test
    fun `asks once right after sign-in`() {
        show()

        container.auth.current.value = FakeAuthRepository.USER
        compose.waitForIdle()

        assertThat(asks).isEqualTo(1)
    }

    @Test
    fun `does not ask again on a later start`() {
        NotificationAskOnce(ApplicationProvider.getApplicationContext()).shouldAsk()
        container.auth.current.value = FakeAuthRepository.USER

        show()
        compose.waitForIdle()

        assertThat(asks).isEqualTo(0)
    }

    @Test
    fun `saying no right after sign-in switches both reminders off`() {
        show()

        container.auth.current.value = FakeAuthRepository.USER
        compose.waitForIdle()

        val settings = container.reminderSettings.current.value
        assertThat(settings.morning.enabled).isFalse()
        assertThat(settings.evening.enabled).isFalse()
    }

    @Test
    fun `saying yes right after sign-in keeps both reminders on`() {
        granted = true
        show()

        container.auth.current.value = FakeAuthRepository.USER
        compose.waitForIdle()

        val settings = container.reminderSettings.current.value
        assertThat(settings.morning.enabled).isTrue()
        assertThat(settings.evening.enabled).isTrue()
    }
}
