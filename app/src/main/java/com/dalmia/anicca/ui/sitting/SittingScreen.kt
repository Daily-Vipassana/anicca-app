package com.dalmia.anicca.ui.sitting

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.Achievement
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.TimeOfDay
import com.dalmia.anicca.domain.formatSittingDuration
import com.dalmia.anicca.player.label
import com.dalmia.anicca.ui.achievements.Badge
import com.dalmia.anicca.ui.achievements.label
import com.dalmia.anicca.ui.common.StatusBarIcons
import com.dalmia.anicca.ui.common.StreakBanner
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import com.dalmia.anicca.ui.theme.themedDrawable

/** Test tags, also handy for Maestro. */
object SittingTags {
    const val SKY = "sitting-sky"
    const val ACHIEVEMENTS = "sitting-achievements"
    const val PARTS = "sitting-parts"
    const val PETALS = "sitting-petals"
}

/** The sky picture for a time of day: dawn for morning, dusk for evening. */
@DrawableRes
@Composable
@ReadOnlyComposable
fun TimeOfDay.skyImage(): Int =
    when (this) {
        TimeOfDay.MORNING -> themedDrawable(R.drawable.img_sky_dawn, R.drawable.img_sky_dawn_night)
        TimeOfDay.EVENING -> themedDrawable(R.drawable.img_sky_dusk, R.drawable.img_sky_dusk_night)
    }

/** One sitting: the sky, any streak banner, its title and time, the achievements it earned, then Share and Done. */
@Composable
fun SittingScreen(
    state: SittingState,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The sky at the top is light in both themes.
    StatusBarIcons(dark = true)
    Column(modifier.fillMaxSize().background(AppColors.Surface)) {
        Box(Modifier.fillMaxWidth().height(AppSize.SkyHero)) {
            Image(
                painterResource(state.sky.skyImage()),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().testTag(SittingTags.SKY),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = AppSpace.SM, vertical = AppSpace.MD),
            ) {
                RoundButton(R.drawable.ic_back, stringResource(R.string.sitting_back), onBack)
            }
        }
        state.streakBanner?.let {
            StreakBanner(
                it,
                AppType.Body,
                PaddingValues(horizontal = AppSpace.LG, vertical = AppSpace.SM),
                Modifier.fillMaxWidth(),
            )
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = Side, end = Side, top = AppSpace.LG + AppSpace.XS, bottom = AppSpace.XL),
        ) {
            // Scrolls on a short phone, so Share and Done stay on screen.
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Text(state.whenLine, style = AppType.Meta.copy(fontWeight = FontWeight.Normal), color = AppColors.Ink)
                Spacer(Modifier.height(AppSpace.XS))
                Text(state.title, style = AppType.ScreenTitle, color = AppColors.Ink)
                Spacer(Modifier.height(AppSpace.XL))
                Stat(stringResource(R.string.sitting_time), state.time)
                if (state.parts.isNotEmpty()) {
                    Spacer(Modifier.height(AppSpace.XL))
                    PartSplit(state.parts)
                }
                if (state.achievements.isNotEmpty()) {
                    Spacer(Modifier.height(AppSpace.XL))
                    AchievementList(state.achievements)
                }
                Spacer(Modifier.height(AppSpace.LG))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.SM)) {
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = AppSize.ButtonHeight)
                        .clip(AppShape.Base)
                        .border(AppSize.Hairline, AppColors.Ink, AppShape.Base)
                        .clickable(role = Role.Button, onClick = onShare),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.sitting_share), style = ButtonText, color = AppColors.Ink)
                }
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = AppSize.ButtonHeight)
                        .clip(AppShape.Base)
                        .background(AppColors.Accent)
                        .clickable(role = Role.Button, onClick = onDone),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.sitting_done), style = ButtonText, color = AppColors.OnAccent)
                }
            }
        }
    }
}

private val Side = AppSpace.LG + AppSpace.XS
private val ButtonText = AppType.Title

@Composable
private fun RoundButton(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(AppSize.TouchMin)
            .clip(AppShape.Pill)
            .background(AppColors.Surface)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = AppColors.Ink)
    }
}

@Composable
private fun Stat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(label, style = AppType.Meta, color = AppColors.Ink)
        // One line always: a long value ("105 weeks") is drawn a little smaller to fit its half.
        Text(
            value,
            style = AppType.StatHero,
            color = AppColors.Ink,
            maxLines = 1,
            autoSize =
                TextAutoSize.StepBased(
                    minFontSize = AppType.Title.fontSize,
                    maxFontSize = AppType.StatHero.fontSize,
                ),
        )
    }
}

/** The colour of each part in the split. */
@Composable
@ReadOnlyComposable
private fun Section.color(): Color =
    when (this) {
        Section.ANAPANA -> AppColors.BarPast
        Section.VIPASSANA -> AppColors.Accent
        Section.METTA -> AppColors.InkSoft
    }

/** One bar split by the time in each part, then a row per part with its time. */
@Composable
private fun PartSplit(
    parts: List<Pair<Section, Long>>,
    modifier: Modifier = Modifier,
) {
    Column(modifier.testTag(SittingTags.PARTS)) {
        Row(
            Modifier.fillMaxWidth().height(AppSpace.MD).clip(AppShape.Base),
            horizontalArrangement = Arrangement.spacedBy(AppSpace.XS / 2),
        ) {
            parts.forEach { (section, seconds) ->
                Box(Modifier.weight(seconds.toFloat()).fillMaxHeight().background(section.color()))
            }
        }
        Spacer(Modifier.height(AppSpace.SM))
        parts.forEachIndexed { index, (section, seconds) ->
            if (index > 0) HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
            Row(
                Modifier.fillMaxWidth().heightIn(min = AppSize.TouchMin),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(AppSpace.MD).clip(AppShape.Base).background(section.color()))
                Spacer(Modifier.width(AppSpace.MD))
                Text(
                    stringResource(section.label()),
                    style = AppType.Title,
                    color = AppColors.Ink,
                    modifier = Modifier.weight(1f),
                )
                Text(formatSittingDuration(seconds), style = PartTime, color = AppColors.Ink)
            }
        }
    }
}

private val PartTime = AppType.Title.copy(fontFeatureSettings = "tnum")

/** "Achievements", then a row per badge with its name. */
@Composable
private fun AchievementList(
    achievements: List<Achievement>,
    modifier: Modifier = Modifier,
) {
    Column(modifier.testTag(SittingTags.ACHIEVEMENTS)) {
        Text(stringResource(R.string.achievements_title), style = AppType.Meta, color = AppColors.Ink)
        Spacer(Modifier.height(AppSpace.XS))
        achievements.forEachIndexed { index, achievement ->
            if (index > 0) HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
            Row(
                Modifier.fillMaxWidth().heightIn(min = AppSize.TouchMin).padding(vertical = AppSpace.SM),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Badge(achievement, AppSize.MedalIcon, whole = true)
                Spacer(Modifier.width(AppSpace.MD))
                Text(achievement.label(), style = AppType.Title, color = AppColors.Ink)
            }
        }
    }
}
