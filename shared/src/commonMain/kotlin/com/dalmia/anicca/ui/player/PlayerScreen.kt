package com.dalmia.anicca.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.dalmia.anicca.domain.TimedSession
import com.dalmia.anicca.domain.formatSectionClock
import com.dalmia.anicca.domain.formatTimer
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.ic_chevron_down
import com.dalmia.anicca.shared.resources.ic_pause
import com.dalmia.anicca.shared.resources.ic_section_current
import com.dalmia.anicca.shared.resources.ic_section_done
import com.dalmia.anicca.shared.resources.ic_section_next
import com.dalmia.anicca.shared.resources.ic_skip_next
import com.dalmia.anicca.shared.resources.player_done
import com.dalmia.anicca.shared.resources.player_end_continue
import com.dalmia.anicca.shared.resources.player_end_delete
import com.dalmia.anicca.shared.resources.player_end_save
import com.dalmia.anicca.shared.resources.player_end_title
import com.dalmia.anicca.shared.resources.player_finish_caps
import com.dalmia.anicca.shared.resources.player_minimise
import com.dalmia.anicca.shared.resources.player_pause
import com.dalmia.anicca.shared.resources.player_paused
import com.dalmia.anicca.shared.resources.player_resume_caps
import com.dalmia.anicca.shared.resources.player_saving
import com.dalmia.anicca.shared.resources.player_section_progress
import com.dalmia.anicca.shared.resources.player_skip_to
import com.dalmia.anicca.shared.resources.sit_minutes
import com.dalmia.anicca.ui.common.StatusBarIcons
import com.dalmia.anicca.ui.common.label
import com.dalmia.anicca.ui.common.stringResource
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import com.dalmia.anicca.ui.theme.LightPalette
import com.dalmia.anicca.ui.theme.LocalPalette
import org.jetbrains.compose.resources.painterResource

/**
 * The player: the timer, the sections, Skip and Pause; when paused, "Paused" at the top and RESUME and FINISH; the end sheet on top.
 * While [saving], only a spinner in the FINISH button.
 */
@Composable
fun PlayerScreen(
    session: TimedSession,
    saving: Boolean,
    showEndSheet: Boolean,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
) {
    StatusBarIcons(dark = false)
    val paused = session.isPaused
    Box(modifier.fillMaxSize().background(AppColors.DarkBackground)) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(start = AppSpace.LG, end = AppSpace.LG, top = AppSpace.MD, bottom = AppSpace.XXL),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (saving) {
                    Spacer(Modifier.minimumInteractiveComponentSize())
                } else {
                    IconButton(onClick = actions.onMinimise) {
                        Icon(
                            painterResource(Res.drawable.ic_chevron_down),
                            stringResource(Res.string.player_minimise),
                            tint = AppColors.DarkText,
                        )
                    }
                }
                Text(
                    if (paused) stringResource(Res.string.player_paused) else "",
                    style = AppType.Title,
                    color = AppColors.DarkText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.size(AppSize.TouchMin))
            }
            Spacer(Modifier.height(AppSpace.XXL))
            Text(
                formatTimer(session.timeSatSeconds),
                style = AppType.TimerHero,
                color = if (paused) AppColors.DarkTextDim else AppColors.DarkText,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(AppSpace.XL))
            HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.DarkHairline)
            session.plan.sections.forEachIndexed { index, part ->
                SectionRow(session, index, stringResource(part.section.label()))
                HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.DarkHairline)
            }
            Spacer(Modifier.weight(1f))
            val next = session.next
            if (!paused && !saving && next != null) {
                OutlinedButton(
                    onClick = actions.onSkip,
                    shape = AppShape.Base,
                    border = BorderStroke(AppSize.Hairline, AppColors.DarkOutline),
                    modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = AppSize.TouchMin),
                ) {
                    Text(
                        stringResource(Res.string.player_skip_to, stringResource(next.section.label())),
                        style = AppType.Body.copy(fontWeight = FontWeight.SemiBold),
                        color = AppColors.DarkText,
                    )
                    Spacer(Modifier.width(AppSpace.SM))
                    Icon(painterResource(Res.drawable.ic_skip_next), null, tint = AppColors.DarkText)
                }
                Spacer(Modifier.height(AppSpace.XL))
            }
            if (saving) {
                val label = stringResource(Res.string.player_saving)
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(AppSize.PlayerButton)
                        .border(BorderStroke(AppSize.Hairline * 2, AppColors.DarkText), AppShape.Pill),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = AppColors.DarkText,
                        strokeWidth = AppSize.ProgressTrack,
                        modifier = Modifier.size(AppSize.Icon).semantics { contentDescription = label },
                    )
                }
            } else if (paused) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpace.XXL, Alignment.CenterHorizontally),
                ) {
                    RoundButton(
                        stringResource(Res.string.player_resume_caps),
                        filled = true,
                        onClick = actions.onResume,
                    )
                    RoundButton(
                        stringResource(Res.string.player_finish_caps),
                        filled = false,
                        onClick = actions.onFinish,
                    )
                }
            } else {
                val pause = stringResource(Res.string.player_pause)
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(AppSize.PlayerButton)
                        .clip(AppShape.Pill)
                        .background(AppColors.Accent)
                        .clickable(role = Role.Button, onClick = actions.onPause)
                        .semantics { contentDescription = pause },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(Res.drawable.ic_pause), null, tint = AppColors.OnAccent)
                }
            }
        }
        // The player looks the same in both themes, so its end sheet stays light.
        if (showEndSheet) CompositionLocalProvider(LocalPalette provides LightPalette) { EndSheet(actions) }
    }
}

/** Everything the player can do. */
data class PlayerActions(
    val onMinimise: () -> Unit = {},
    val onSkip: () -> Unit = {},
    val onPause: () -> Unit = {},
    val onResume: () -> Unit = {},
    val onFinish: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onContinue: () -> Unit = {},
    val onDelete: () -> Unit = {},
)

@Composable
private fun SectionRow(
    session: TimedSession,
    index: Int,
    name: String,
) {
    val done = index < session.sectionIndex || (session.isComplete && index == session.sectionIndex)
    val current = !done && index == session.sectionIndex
    val part = session.plan.sections[index]
    Column(Modifier.fillMaxWidth().padding(vertical = AppSpace.LG)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val icon =
                when {
                    done -> Res.drawable.ic_section_done
                    current -> Res.drawable.ic_section_current
                    else -> Res.drawable.ic_section_next
                }
            Image(
                painterResource(icon),
                contentDescription = if (done) stringResource(Res.string.player_done) else null,
                modifier = Modifier.size(AppSize.SectionIcon),
            )
            Spacer(Modifier.width(AppSpace.MD))
            Text(
                name,
                style = if (current) AppType.SectionNameCurrent else AppType.SectionName,
                color = AppColors.DarkText,
                modifier = Modifier.weight(1f),
            )
            val meta =
                when {
                    done -> {
                        ""
                    }

                    current -> {
                        stringResource(
                            Res.string.player_section_progress,
                            formatSectionClock(session.sectionElapsedSeconds),
                            formatSectionClock(part.durationSeconds),
                        )
                    }

                    else -> {
                        stringResource(Res.string.sit_minutes, part.durationSeconds / SECONDS_PER_MINUTE)
                    }
                }
            Text(meta, style = AppType.Label, color = AppColors.DarkText)
        }
        if (current) {
            val fraction = (session.sectionElapsedSeconds.toFloat() / part.durationSeconds).coerceIn(0f, 1f)
            Box(
                Modifier
                    .padding(start = AppSize.SectionIcon + AppSpace.MD, top = AppSpace.MD)
                    .fillMaxWidth()
                    .height(AppSize.ProgressTrack)
                    .background(AppColors.DarkHairline),
            ) {
                Box(Modifier.fillMaxWidth(fraction).height(AppSize.ProgressTrack).background(AppColors.Accent))
            }
        }
    }
}

@Composable
private fun RoundButton(
    label: String,
    filled: Boolean,
    onClick: () -> Unit,
) {
    val base =
        Modifier
            .size(AppSize.PlayerButton)
            .clip(AppShape.Pill)
    val styled =
        if (filled) {
            base.background(AppColors.Accent)
        } else {
            base.border(BorderStroke(AppSize.Hairline * 2, AppColors.DarkText), AppShape.Pill)
        }
    Box(styled.clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, style = AppType.Meta.copy(fontWeight = FontWeight.Bold), color = AppColors.DarkText)
    }
}

@Composable
private fun EndSheet(actions: PlayerActions) {
    Box(Modifier.fillMaxSize().background(AppColors.ScrimDark), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(AppShape.SheetTop)
                .background(AppColors.Surface)
                .systemBarsPadding()
                .padding(start = AppSpace.LG, end = AppSpace.LG, top = AppSpace.XL, bottom = AppSpace.XXL),
            verticalArrangement = Arrangement.spacedBy(AppSpace.SM),
        ) {
            Text(stringResource(Res.string.player_end_title), style = AppType.SheetTitle, color = AppColors.Ink)
            Spacer(Modifier.height(AppSpace.SM))
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = AppSize.ButtonHeight)
                    .clip(AppShape.Base)
                    .background(AppColors.Accent)
                    .clickable(role = Role.Button, onClick = actions.onSave),
                contentAlignment = Alignment.Center,
            ) { Text(stringResource(Res.string.player_end_save), style = AppType.Title, color = AppColors.OnAccent) }
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = AppSize.ButtonHeight)
                    .border(BorderStroke(AppSize.Hairline, AppColors.Ink), AppShape.Base)
                    .clickable(role = Role.Button, onClick = actions.onContinue),
                contentAlignment = Alignment.Center,
            ) { Text(stringResource(Res.string.player_end_continue), style = AppType.Title, color = AppColors.Ink) }
            TextButton(
                onClick = actions.onDelete,
                modifier = Modifier.fillMaxWidth().heightIn(min = AppSize.ButtonHeight),
            ) {
                Text(
                    stringResource(Res.string.player_end_delete),
                    style = AppType.Body.copy(fontWeight = FontWeight.SemiBold),
                    color = AppColors.DestructiveText,
                )
            }
        }
    }
}

private const val SECONDS_PER_MINUTE = 60L
