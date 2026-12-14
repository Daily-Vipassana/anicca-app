package com.dalmia.anicca.ui.home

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.TimeOfDay
import com.dalmia.anicca.ui.common.StreakFlame
import com.dalmia.anicca.ui.nav.BottomBar
import com.dalmia.anicca.ui.nav.Tab
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType

/** Test tags, also handy for Maestro. */
object HomeTags {
    const val STREAK_CARD = "streak-card"
    const val ADD = "add"
    const val AVATAR = "avatar"

    fun day(index: Int) = "day-$index"
}

@Composable
fun HomeScreen(
    state: HomeState,
    onAdd: () -> Unit,
    onProfile: () -> Unit,
    onStreak: () -> Unit,
    onResume: () -> Unit,
    onDeletePaused: () -> Unit,
    onSitting: (String) -> Unit,
    onSit: () -> Unit,
    onProgress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().background(AppColors.Background)) {
        TopBar(initial = state.initial, onAdd = onAdd, onProfile = onProfile)
        if (state.cards.isEmpty() && state.pausedTimeSat == null) {
            Column(Modifier.weight(1f).fillMaxWidth().padding(AppSpace.SM)) {
                StreakCard(state.streak, onClick = onStreak)
                EmptyHome(onStart = onSit, modifier = Modifier.weight(1f))
            }
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(AppSpace.SM),
                verticalArrangement = Arrangement.spacedBy(AppSpace.SM),
            ) {
                item(key = "streak") { StreakCard(state.streak, onClick = onStreak) }
                state.pausedTimeSat?.let { timeSat ->
                    item(key = "paused") { PausedCard(timeSat, onResume = onResume, onDelete = onDeletePaused) }
                }
                items(state.cards, key = { it.id }) { card -> SittingCard(card, onClick = { onSitting(card.id) }) }
            }
        }
        BottomBar(Tab.HOME, onHome = {}, onSit = onSit, onProgress = onProgress)
    }
}

@Composable
private fun TopBar(
    initial: String,
    onAdd: () -> Unit,
    onProfile: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(AppColors.Surface)
            .statusBarsPadding()
            .padding(start = AppSpace.LG, end = AppSpace.SM, top = AppSpace.MD, bottom = AppSpace.SM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painterResource(R.drawable.ic_logo_diya),
            contentDescription = null,
            modifier = Modifier.size(AppSize.TopBarLogoWidth, AppSize.TopBarLogoHeight),
        )
        Spacer(Modifier.width(AppSpace.SM))
        Text(
            stringResource(R.string.home_app_name),
            style = AppType.Title.copy(fontWeight = FontWeight.Bold),
            color = AppColors.Ink,
            modifier = Modifier.weight(1f),
        )
        val addLabel = stringResource(R.string.home_add)
        Box(
            Modifier
                .size(AppSize.TouchMin)
                .testTag(HomeTags.ADD)
                .clickable(role = Role.Button, onClick = onAdd)
                .semantics { contentDescription = addLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null, tint = AppColors.Ink)
        }
        val profileLabel = stringResource(R.string.home_profile)
        Box(
            Modifier
                .size(AppSize.TouchMin)
                .testTag(HomeTags.AVATAR)
                .clickable(role = Role.Button, onClick = onProfile)
                .semantics { contentDescription = profileLabel },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(AppSize.AvatarSmall).clip(AppShape.Pill).background(AppColors.InkSoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(initial, style = AppType.Meta.copy(fontWeight = FontWeight.SemiBold), color = AppColors.Surface)
            }
        }
    }
}

@Composable
private fun StreakCard(
    state: StreakCardState,
    onClick: () -> Unit,
) {
    val openLabel = stringResource(R.string.home_open_calendar)
    val letters = stringArrayResource(R.array.home_day_letters)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(AppShape.Base)
            .background(AppColors.Surface)
            .testTag(HomeTags.STREAK_CARD)
            .clickable(role = Role.Button, onClickLabel = openLabel, onClick = onClick)
            .padding(AppSpace.LG),
        verticalArrangement = Arrangement.spacedBy(AppSpace.LG),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StreakFlame(state.weeks)
            Spacer(Modifier.width(AppSpace.MD))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.home_streak, state.weeks), style = AppType.Title, color = AppColors.Ink)
                Text(
                    pluralStringResource(R.plurals.home_days_this_week, state.daysSat, state.daysSat),
                    style = AppType.Meta.copy(fontWeight = FontWeight.Normal),
                    color = AppColors.Ink,
                )
            }
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = AppColors.Ink,
                modifier = Modifier.size(AppSize.ChevronSmall),
            )
        }
        Row(Modifier.fillMaxWidth()) {
            state.days.forEachIndexed { index, day ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(AppSize.DayBubbleSlot), contentAlignment = Alignment.Center) {
                        Box(Modifier.testTag(HomeTags.day(index)).size(day.size.dp).bubble(day.style))
                    }
                    Spacer(Modifier.height(AppSpace.XS))
                    Text(
                        letters[index],
                        style =
                            AppType.Caption.copy(
                                fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                            ),
                        color = AppColors.Ink,
                    )
                }
            }
        }
    }
}

private fun Modifier.bubble(style: BubbleStyle): Modifier =
    clip(AppShape.Pill).then(
        when (style) {
            BubbleStyle.SAT -> Modifier.background(AppColors.Accent)
            BubbleStyle.TODAY_RING -> Modifier.border(AppSize.TodayRing, AppColors.Accent, AppShape.Pill)
            BubbleStyle.EMPTY -> Modifier.background(AppColors.Hairline)
            BubbleStyle.FUTURE -> Modifier.background(AppColors.FutureDay)
        },
    )

@Composable
private fun PausedCard(
    timeSat: String,
    onResume: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(AppShape.Base)
            .background(AppColors.Surface)
            .padding(AppSpace.LG),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.home_paused),
                style = AppType.Meta.copy(fontWeight = FontWeight.Normal),
                color = AppColors.Ink,
            )
            Text(
                stringResource(R.string.home_paused_time, timeSat),
                style = AppType.CardTitle.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                color = AppColors.Ink,
            )
        }
        Box(
            Modifier
                .heightIn(min = AppSize.TouchMin)
                .clip(AppShape.Base)
                .clickable(role = Role.Button, onClick = onDelete)
                .padding(horizontal = AppSpace.MD),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.home_delete), style = ButtonText, color = AppColors.Destructive)
        }
        Spacer(Modifier.width(AppSpace.XS))
        Box(
            Modifier
                .heightIn(min = AppSize.TouchMin)
                .clip(AppShape.Base)
                .background(AppColors.Accent)
                .clickable(role = Role.Button, onClick = onResume)
                .padding(horizontal = AppSpace.LG),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.home_resume), style = ButtonText, color = AppColors.OnAccent)
        }
    }
}

private val ButtonText = AppType.Label.copy(fontWeight = FontWeight.SemiBold)

/** Before the first sitting: someone sitting at dawn, two short lines and one clear button to Sit. */
@Composable
private fun EmptyHome(
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = AppSpace.SM),
        verticalArrangement = Arrangement.spacedBy(AppSpace.XL, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painterResource(R.drawable.img_sitting_figure),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(EMPTY_ART_RATIO).clip(AppShape.Base),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.home_empty_title), style = AppType.SheetTitle, color = AppColors.Ink)
            Spacer(Modifier.height(AppSpace.XS))
            Text(
                stringResource(R.string.home_empty_hint),
                style = AppType.Body,
                color = AppColors.Ink,
                textAlign = TextAlign.Center,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = AppSize.BigButtonHeight)
                .clip(AppShape.Base)
                .background(AppColors.Accent)
                .clickable(role = Role.Button, onClick = onStart),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(R.string.home_empty_start),
                style = AppType.Title.copy(fontWeight = FontWeight.Bold),
                color = AppColors.OnAccent,
            )
        }
    }
}

/** The illustration's own shape (358 × 260 in the mockup). */
private const val EMPTY_ART_RATIO = 358f / 260f

@Composable
private fun SittingCard(
    card: SittingCardState,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(AppShape.Base)
            .background(AppColors.Surface)
            .clickable(onClick = onClick),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(
                start = AppSpace.LG,
                end = AppSpace.LG,
                top = AppSpace.LG,
                bottom = AppSpace.MD,
            ),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(Modifier.weight(1f)) {
                Text(card.whenLine, style = AppType.Meta, color = AppColors.Ink)
                Text(card.title, style = AppType.CardTitle, color = AppColors.Ink)
            }
            Text(card.time, style = AppType.Stat, color = AppColors.Ink)
        }
        Image(
            painterResource(
                when (card.sky) {
                    TimeOfDay.MORNING -> R.drawable.img_sky_strip_dawn
                    TimeOfDay.EVENING -> R.drawable.img_sky_strip_dusk
                },
            ),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxWidth().height(AppSize.SkyStrip),
        )
        // A medal row goes here once medals land (another slice).
        Spacer(Modifier.height(AppSpace.MD))
    }
}
