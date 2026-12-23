package com.dalmia.anicca.ui.sitting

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.dalmia.anicca.domain.Achievement
import com.dalmia.anicca.domain.TimeOfDay
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.achievements_title
import com.dalmia.anicca.shared.resources.ic_back
import com.dalmia.anicca.shared.resources.img_sky_dawn
import com.dalmia.anicca.shared.resources.img_sky_dawn_night
import com.dalmia.anicca.shared.resources.img_sky_dusk
import com.dalmia.anicca.shared.resources.img_sky_dusk_night
import com.dalmia.anicca.shared.resources.sitting_back
import com.dalmia.anicca.shared.resources.sitting_done
import com.dalmia.anicca.shared.resources.sitting_share
import com.dalmia.anicca.shared.resources.sitting_time
import com.dalmia.anicca.ui.achievements.Badge
import com.dalmia.anicca.ui.achievements.label
import com.dalmia.anicca.ui.common.PartSplit
import com.dalmia.anicca.ui.common.StatusBarIcons
import com.dalmia.anicca.ui.common.StreakBanner
import com.dalmia.anicca.ui.common.stringResource
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import com.dalmia.anicca.ui.theme.LightPalette
import com.dalmia.anicca.ui.theme.LocalPalette
import com.dalmia.anicca.ui.theme.themedDrawable
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** Test tags, also handy for Maestro. */
object SittingTags {
    const val SKY = "sitting-sky"
    const val ACHIEVEMENTS = "sitting-achievements"
    const val PARTS = "sitting-parts"
    const val PETALS = "sitting-petals"
    const val STATUS_STRIP = "sitting-status-strip"
}

/** The sky picture for a time of day: dawn for morning, dusk for evening. */
@Composable
@ReadOnlyComposable
fun TimeOfDay.skyImage(): DrawableResource =
    when (this) {
        TimeOfDay.MORNING -> themedDrawable(Res.drawable.img_sky_dawn, Res.drawable.img_sky_dawn_night)
        TimeOfDay.EVENING -> themedDrawable(Res.drawable.img_sky_dusk, Res.drawable.img_sky_dusk_night)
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
    val scroll = rememberScrollState()
    val scrolled by remember { derivedStateOf { scroll.value > 0 } }
    // The sky at the top is light in both themes. Once the page scrolls, the text would run under the clock,
    // so the strip behind it takes the page colour and the icons follow the theme.
    StatusBarIcons(dark = !scrolled || LocalPalette.current == LightPalette)
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().background(AppColors.Surface)) {
            // Everything above Share and Done scrolls together, the sky included, so Share and Done stay on screen.
            Column(Modifier.weight(1f).verticalScroll(scroll)) {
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
                        RoundButton(Res.drawable.ic_back, stringResource(Res.string.sitting_back), onBack)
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
                Column(Modifier.padding(start = Side, end = Side, top = AppSpace.LG + AppSpace.XS)) {
                    Text(
                        state.whenLine,
                        style = AppType.Meta.copy(fontWeight = FontWeight.Normal),
                        color = AppColors.Ink,
                    )
                    Spacer(Modifier.height(AppSpace.XS))
                    Text(state.title, style = AppType.ScreenTitle, color = AppColors.Ink)
                    Spacer(Modifier.height(AppSpace.XL))
                    Stat(stringResource(Res.string.sitting_time), state.time)
                    if (state.parts.isNotEmpty()) {
                        Spacer(Modifier.height(AppSpace.XL))
                        PartSplit(state.parts, Modifier.testTag(SittingTags.PARTS))
                    }
                    if (state.achievements.isNotEmpty()) {
                        Spacer(Modifier.height(AppSpace.XL))
                        AchievementList(state.achievements)
                    }
                    Spacer(Modifier.height(AppSpace.LG))
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = Side, end = Side, bottom = AppSpace.XL),
                horizontalArrangement = Arrangement.spacedBy(AppSpace.SM),
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = AppSize.ButtonHeight)
                        .clip(AppShape.Base)
                        .border(AppSize.Hairline, AppColors.Ink, AppShape.Base)
                        .clickable(role = Role.Button, onClick = onShare),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(Res.string.sitting_share), style = ButtonText, color = AppColors.Ink)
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
                    Text(stringResource(Res.string.sitting_done), style = ButtonText, color = AppColors.OnAccent)
                }
            }
        }
        if (scrolled) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(AppColors.Surface)
                    .testTag(SittingTags.STATUS_STRIP),
            )
        }
    }
}

private val Side = AppSpace.LG + AppSpace.XS
private val ButtonText = AppType.Title

@Composable
private fun RoundButton(
    icon: DrawableResource,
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

/** "Achievements", then a row per badge with its name. */
@Composable
private fun AchievementList(
    achievements: List<Achievement>,
    modifier: Modifier = Modifier,
) {
    Column(modifier.testTag(SittingTags.ACHIEVEMENTS)) {
        Text(stringResource(Res.string.achievements_title), style = AppType.Meta, color = AppColors.Ink)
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
