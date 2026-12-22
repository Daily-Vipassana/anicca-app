package com.dalmia.anicca.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.domain.TimeOfDay
import com.dalmia.anicca.player.label
import com.dalmia.anicca.ui.achievements.BadgeRow
import com.dalmia.anicca.ui.common.StreakBanner
import com.dalmia.anicca.ui.common.StreakFlame
import com.dalmia.anicca.ui.common.UserAvatar
import com.dalmia.anicca.ui.nav.BottomBar
import com.dalmia.anicca.ui.nav.Tab
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppElevation
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import com.dalmia.anicca.ui.theme.LocalPalette
import com.dalmia.anicca.ui.theme.Palette
import com.dalmia.anicca.ui.theme.themedDrawable

/** Test tags, also handy for Maestro. */
object HomeTags {
    const val STREAK_CARD = "streak-card"
    const val ADD = "add"
    const val AVATAR = "avatar"
    const val DELETE_CONFIRM = "delete-confirm"

    fun more(id: String) = "more-$id"

    fun share(id: String) = "share-$id"

    fun card(id: String) = "card-$id"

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
    onSit: () -> Unit,
    onProgress: () -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
    onShare: (String) -> Unit,
    onOpen: (String) -> Unit,
    showTips: Boolean,
    onTipsDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    val buttons = remember { mutableStateMapOf<Int, Rect>() }
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().background(AppColors.Background)) {
            TopBar(initial = state.initial, photoUrl = state.photoUrl, onAdd = onAdd, onProfile = onProfile)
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
                    items(state.cards, key = { it.id }) { card ->
                        SittingCard(
                            card,
                            onEdit = { onEdit(card.id) },
                            onDelete = { deleting = card.id },
                            onShare = { onShare(card.id) },
                            onOpen = { onOpen(card.id) },
                        )
                    }
                }
            }
            BottomBar(
                Tab.HOME,
                onHome = {},
                onSit = onSit,
                onProgress = onProgress,
                onButtonPlaced = { index, bounds -> buttons[index] = bounds },
            )
        }
        if (showTips) NavTips(buttons, onDone = onTipsDone)
    }
    deleting?.let { id ->
        DeleteSittingDialog(
            onCancel = { deleting = null },
            onDelete = {
                deleting = null
                onDelete(id)
            },
        )
    }
}

@Composable
private fun TopBar(
    initial: String,
    photoUrl: String?,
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
            painterResource(themedDrawable(R.drawable.ic_logo_diya, R.drawable.ic_logo_diya_night)),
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
            UserAvatar(photoUrl = photoUrl, initial = initial, size = AppSize.AvatarSmall)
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
            Text(
                stringResource(R.string.home_streak, state.weeks),
                style = AppType.Title,
                color = AppColors.Ink,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = AppColors.Ink,
                modifier = Modifier.size(AppSize.ChevronSmall),
            )
        }
        val palette = LocalPalette.current
        Row(Modifier.fillMaxWidth()) {
            state.days.forEachIndexed { index, day ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(AppSize.DayBubbleSlot), contentAlignment = Alignment.Center) {
                        Box(Modifier.testTag(HomeTags.day(index)).size(day.size.dp).bubble(day.style, palette))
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

/** [palette] is read in the composable that calls this, since a modifier cannot read the theme itself. */
private fun Modifier.bubble(
    style: BubbleStyle,
    palette: Palette,
): Modifier =
    clip(AppShape.Pill).then(
        when (style) {
            BubbleStyle.SAT -> Modifier.background(AppColors.Accent)
            BubbleStyle.TODAY_RING -> Modifier.border(AppSize.TodayRing, AppColors.Accent, AppShape.Pill)
            BubbleStyle.EMPTY -> Modifier.background(palette.hairline)
            BubbleStyle.FUTURE -> Modifier.background(palette.futureDay)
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
            Text(stringResource(R.string.home_delete), style = ButtonText, color = AppColors.DestructiveText)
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
            painterResource(themedDrawable(R.drawable.img_sitting_figure, R.drawable.img_sitting_figure_night)),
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
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onOpen: () -> Unit,
) {
    val openLabel = stringResource(R.string.home_open_sitting)
    Column(
        Modifier
            .fillMaxWidth()
            .testTag(HomeTags.card(card.id))
            .shadow(AppElevation.Card, AppShape.Base)
            .background(AppColors.Surface)
            .clickable(role = Role.Button, onClickLabel = openLabel, onClick = onOpen),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(
                start = AppSpace.LG,
                end = AppSpace.XS,
                top = AppSpace.SM,
                bottom = AppSpace.LG,
            ),
        ) {
            Column(Modifier.weight(1f).padding(top = AppSpace.SM)) {
                Text(card.title, style = AppType.CardTitle, color = AppColors.Ink)
                Spacer(Modifier.height(AppSpace.XS))
                Text(
                    stringResource(
                        when (card.source) {
                            SittingSource.PLAYER -> R.string.home_when_tracked
                            SittingSource.MANUAL -> R.string.home_when_manual
                        },
                        card.whenLine,
                    ),
                    style = AppType.Caption,
                    color = AppColors.Ink,
                )
                if (card.parts.isEmpty()) {
                    Spacer(Modifier.height(AppSpace.LG))
                    CardStat(stringResource(R.string.home_duration), card.time)
                }
            }
            MoreMenu(
                id = card.id,
                onEdit = onEdit.takeIf { card.source == SittingSource.MANUAL },
                onDelete = onDelete,
            )
        }
        if (card.parts.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(
                        start = AppSpace.LG,
                        end = AppSpace.LG,
                        top = AppSpace.XL,
                        bottom =
                            AppSpace.LG + AppSpace.XS,
                    ),
                horizontalArrangement = Arrangement.spacedBy(AppSpace.SM),
            ) {
                CardStat(stringResource(R.string.home_duration), card.time, Modifier.weight(1f))
                card.parts.forEach { (section, time) ->
                    Row(Modifier.weight(1f)) {
                        VerticalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
                        CardStat(stringResource(section.label()), time, Modifier.padding(start = AppSpace.SM))
                    }
                }
            }
        }
        card.streakBanner?.let {
            StreakBanner(
                it,
                AppType.Label,
                PaddingValues(horizontal = AppSpace.MD, vertical = AppSpace.SM),
                Modifier
                    .fillMaxWidth()
                    .padding(start = AppSpace.LG, end = AppSpace.LG, bottom = AppSpace.MD)
                    .clip(AppShape.Base),
            )
        }
        if (card.achievements.isNotEmpty()) {
            BadgeRow(
                card.achievements,
                AppSize.BadgeSmall,
                Modifier.padding(start = AppSpace.LG, end = AppSpace.LG, bottom = AppSpace.LG),
            )
        }
        Image(
            painterResource(
                when (card.sky) {
                    TimeOfDay.MORNING -> {
                        themedDrawable(
                            R.drawable.img_sky_strip_dawn,
                            R.drawable.img_sky_strip_dawn_night,
                        )
                    }

                    TimeOfDay.EVENING -> {
                        themedDrawable(
                            R.drawable.img_sky_strip_dusk,
                            R.drawable.img_sky_strip_dusk_night,
                        )
                    }
                },
            ),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxWidth().height(AppSize.SkyStrip),
        )
        OutlinedButton(
            onClick = onShare,
            shape = AppShape.Base,
            border = BorderStroke(AppSize.Hairline, AppColors.Ink),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(AppSpace.LG)
                    .heightIn(min = AppSize.TouchMin)
                    .testTag(HomeTags.share(card.id)),
        ) {
            Icon(
                painterResource(R.drawable.ic_share),
                contentDescription = null,
                tint = AppColors.Ink,
                modifier = Modifier.size(AppSize.MenuIcon),
            )
            Spacer(Modifier.width(AppSpace.SM))
            Text(stringResource(R.string.sitting_share), style = ButtonText, color = AppColors.Ink)
        }
    }
}

@Composable
private fun CardStat(
    label: String,
    time: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(label, style = AppType.Meta, color = AppColors.Ink)
        Spacer(Modifier.height(AppSpace.XS))
        // Shrinks a long time such as "33m 52s" to fit a narrow column, instead of breaking it onto two lines.
        Text(
            time,
            style = CardTime,
            color = AppColors.Ink,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = AppType.Meta.fontSize, maxFontSize = CardTime.fontSize),
        )
    }
}

/** The time on a sitting card: the same size as the time on the paused card. */
private val CardTime = AppType.CardTitle.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")

/** The ⋯ on a sitting card and its flat Edit / Delete menu. Edit shows only when [onEdit] is set. */
@Composable
private fun MoreMenu(
    id: String,
    onEdit: (() -> Unit)?,
    onDelete: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val moreLabel = stringResource(R.string.home_more)
    Box {
        Box(
            Modifier
                .size(AppSize.TouchMin)
                .clip(AppShape.Base)
                .background(if (open) AppColors.Background else AppColors.Surface)
                .testTag(HomeTags.more(id))
                .clickable(role = Role.Button, onClick = { open = true })
                .semantics { contentDescription = moreLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_more),
                contentDescription = null,
                tint = AppColors.Ink,
                modifier = Modifier.size(AppSize.MenuIcon),
            )
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            modifier = Modifier.width(AppSize.MenuWidth),
            shape = AppShape.Base,
            containerColor = AppColors.Surface,
            tonalElevation = AppElevation.None,
            shadowElevation = AppElevation.None,
            border = BorderStroke(AppSize.Hairline, AppColors.Hairline),
        ) {
            if (onEdit != null) {
                MenuRow(
                    icon = R.drawable.ic_edit,
                    label = stringResource(R.string.home_edit),
                    color = AppColors.Ink,
                    onClick = {
                        open = false
                        onEdit()
                    },
                )
                HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
            }
            MenuRow(
                icon = R.drawable.ic_delete,
                label = stringResource(R.string.home_delete),
                color = AppColors.DestructiveText,
                onClick = {
                    open = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun MenuRow(
    icon: Int,
    label: String,
    color: Color,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(label, style = AppType.Body, color = color) },
        leadingIcon = {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(AppSize.MenuIcon),
            )
        },
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = AppSpace.LG, vertical = AppSpace.SM),
    )
}

/** "Delete this sitting?" with Cancel and a red Delete. */
@Composable
private fun DeleteSittingDialog(
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        modifier = Modifier.testTag(HomeTags.DELETE_CONFIRM),
        shape = AppShape.Base,
        containerColor = AppColors.Surface,
        tonalElevation = AppElevation.None,
        title = { Text(stringResource(R.string.home_delete_title), style = AppType.SheetTitle, color = AppColors.Ink) },
        text = { Text(stringResource(R.string.home_delete_text), style = AppType.Body, color = AppColors.Ink) },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                shape = AppShape.Base,
                modifier = Modifier.heightIn(min = AppSize.TouchMin),
            ) {
                Text(stringResource(R.string.home_cancel), style = AppType.Title, color = AppColors.Ink)
            }
        },
        confirmButton = {
            Button(
                onClick = onDelete,
                shape = AppShape.Base,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = AppColors.Destructive,
                        contentColor = AppColors.OnAccent,
                    ),
                modifier = Modifier.heightIn(min = AppSize.TouchMin),
            ) {
                Text(stringResource(R.string.home_delete), style = AppType.Title)
            }
        },
    )
}
