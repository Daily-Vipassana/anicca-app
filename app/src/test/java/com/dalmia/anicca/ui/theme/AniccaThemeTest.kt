package com.dalmia.anicca.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.ic_logo_diya
import com.dalmia.anicca.shared.resources.ic_logo_diya_night
import com.google.common.truth.Truth.assertThat
import org.jetbrains.compose.resources.DrawableResource
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AniccaThemeTest {
    @get:Rule
    val compose = createComposeRule()

    private class Seen {
        var ink = Color.Unspecified
        var background = Color.Unspecified
        var materialBackground = Color.Unspecified
        var logo: DrawableResource? = null
    }

    private fun seenIn(dark: Boolean): Seen {
        val seen = Seen()
        compose.setContent {
            AniccaTheme(dark = dark) {
                seen.ink = AppColors.Ink
                seen.background = AppColors.Background
                seen.materialBackground = MaterialTheme.colorScheme.background
                seen.logo = themedDrawable(Res.drawable.ic_logo_diya, Res.drawable.ic_logo_diya_night)
            }
        }
        compose.waitForIdle()
        return seen
    }

    @Test
    fun `dark theme gives the dark grey colours and the night pictures`() {
        val seen = seenIn(dark = true)

        assertThat(seen.ink).isEqualTo(Color(0xFFFFFFFF))
        assertThat(seen.background).isEqualTo(Color(0xFF1C1C1A))
        assertThat(seen.materialBackground).isEqualTo(Color(0xFF1C1C1A))
        assertThat(seen.logo).isEqualTo(Res.drawable.ic_logo_diya_night)
    }

    @Test
    fun `light theme gives the light colours and the normal pictures`() {
        val seen = seenIn(dark = false)

        assertThat(seen.ink).isEqualTo(Color(0xFF21211F))
        assertThat(seen.background).isEqualTo(Color(0xFFF2F1EE))
        assertThat(seen.materialBackground).isEqualTo(Color(0xFFF2F1EE))
        assertThat(seen.logo).isEqualTo(Res.drawable.ic_logo_diya)
    }
}
