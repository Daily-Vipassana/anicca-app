package com.dalmia.anicca.ui.achievements

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.domain.Achievement
import com.dalmia.anicca.domain.AchievementKind
import com.dalmia.anicca.ui.theme.AniccaTheme
import com.dalmia.anicca.ui.theme.AppSize
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BadgesTest {
    @get:Rule
    val compose = createComposeRule()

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

    @Test
    fun `1st 2nd and 3rd badges in a row draw no plain number`() {
        val medals =
            listOf(
                Achievement(AchievementKind.LONGEST_MONTH),
                Achievement(AchievementKind.SECOND_LONGEST_MONTH),
                Achievement(AchievementKind.THIRD_LONGEST_MONTH),
            )
        compose.setContent { AniccaTheme { BadgeRow(medals, AppSize.MedalIcon) } }

        compose.onAllNodesWithTag(AchievementTags.BADGE).assertCountEquals(3)
        listOf("1", "2", "3").forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }
}
