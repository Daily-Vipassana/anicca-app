package com.dalmia.anicca

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// Android 12: the version where the chosen language does not reach notifications and the widget by itself.
@RunWith(AndroidJUnit4::class)
@Config(sdk = [32])
class LocalizedContextTest {
    private val app: Context = ApplicationProvider.getApplicationContext()

    @After
    fun followPhone() = AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())

    @Test
    fun `text follows the language chosen in the app`() {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ur"))

        val locale =
            app
                .localized()
                .resources.configuration.locales[0]

        assertThat(locale.language).isEqualTo("ur")
    }

    @Test
    fun `text follows the phone when no language is chosen`() {
        assertThat(app.localized()).isSameInstanceAs(app)
    }
}
