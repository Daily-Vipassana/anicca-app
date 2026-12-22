package com.dalmia.anicca.ui.achievements

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.domain.Achievement
import com.dalmia.anicca.domain.AchievementKind
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BadgesTest {
    private val resources = ApplicationProvider.getApplicationContext<Context>().resources

    @Test
    fun `every achievement has a name`() {
        AchievementKind.entries.forEach { kind ->
            assertWithMessage(kind.name).that(Achievement(kind, years = 1).label(resources)).isNotEmpty()
        }
    }

    @Test
    fun `years of practice reads as one year or several years`() {
        assertThat(Achievement(AchievementKind.YEARS, years = 1).label(resources)).isEqualTo("1 year of practice")
        assertThat(Achievement(AchievementKind.YEARS, years = 3).label(resources)).isEqualTo("3 years of practice")
    }
}
