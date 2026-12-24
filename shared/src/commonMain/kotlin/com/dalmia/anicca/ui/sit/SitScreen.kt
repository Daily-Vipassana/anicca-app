package com.dalmia.anicca.ui.sit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.dalmia.anicca.domain.PartMinutes
import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.domain.formatSittingDuration
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.add_fewer_minutes
import com.dalmia.anicca.shared.resources.add_more_minutes
import com.dalmia.anicca.shared.resources.ic_add
import com.dalmia.anicca.shared.resources.ic_close
import com.dalmia.anicca.shared.resources.ic_remove
import com.dalmia.anicca.shared.resources.sit_close
import com.dalmia.anicca.shared.resources.sit_minutes
import com.dalmia.anicca.shared.resources.sit_start
import com.dalmia.anicca.shared.resources.sit_start_with_anapana
import com.dalmia.anicca.shared.resources.sit_total
import com.dalmia.anicca.ui.common.StatusBarIcons
import com.dalmia.anicca.ui.common.durationUnits
import com.dalmia.anicca.ui.common.label
import com.dalmia.anicca.ui.common.rememberAppStrings
import com.dalmia.anicca.ui.common.stringResource
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** Sit: one switch, the minutes of each part, and START. Black, like the player. */
@Composable
fun SitScreen(
    startWithAnapana: Boolean,
    onToggleAnapana: (Boolean) -> Unit,
    minutes: PartMinutes,
    onChangeMinutes: (PartMinutes) -> Unit,
    onStart: (SittingPlan) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBarIcons(dark = false)
    val plan = SittingPlan(startWithAnapana, minutes)
    Column(
        modifier
            .fillMaxSize()
            .background(AppColors.DarkBackground)
            .systemBarsPadding()
            .padding(start = AppSpace.LG, end = AppSpace.LG, top = AppSpace.MD, bottom = AppSpace.XXL),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(
                    painterResource(Res.drawable.ic_close),
                    stringResource(Res.string.sit_close),
                    tint = AppColors.DarkText,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.DarkHairline)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = AppSize.SwitchRow)
                .toggleable(value = startWithAnapana, role = Role.Switch, onValueChange = onToggleAnapana),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                stringResource(Res.string.sit_start_with_anapana),
                style = AppType.SectionName.copy(fontWeight = FontWeight.SemiBold),
                color = AppColors.DarkText,
            )
            Switch(
                checked = startWithAnapana,
                onCheckedChange = null,
                colors =
                    SwitchDefaults.colors(
                        checkedThumbColor = AppColors.DarkText,
                        checkedTrackColor = AppColors.Accent,
                        checkedBorderColor = AppColors.Accent,
                        uncheckedThumbColor = AppColors.DarkText,
                        uncheckedTrackColor = AppColors.DarkSwitchOff,
                        uncheckedBorderColor = AppColors.DarkSwitchOff,
                    ),
            )
        }
        HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.DarkHairline)
        plan.sections.forEach { part ->
            val section = part.section
            val value = minutes[section]
            Row(
                Modifier.fillMaxWidth().heightIn(min = AppSize.PlanRow),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    stringResource(section.label()),
                    style = AppType.Title.copy(fontWeight = FontWeight.Medium),
                    color = AppColors.DarkText,
                )
                // Nudged right so the plus lines up with the total, as in the mockup.
                Row(Modifier.offset(x = AppSpace.SM), verticalAlignment = Alignment.CenterVertically) {
                    StepButton(
                        Res.drawable.ic_remove,
                        stringResource(Res.string.add_fewer_minutes),
                        value > PartMinutes.MIN,
                    ) {
                        onChangeMinutes(minutes.with(section, value - PartMinutes.STEP))
                    }
                    Text(
                        stringResource(Res.string.sit_minutes, value),
                        style = AppType.Label.copy(fontWeight = FontWeight.Medium),
                        color = AppColors.DarkText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(min = AppSize.StepValue),
                    )
                    StepButton(
                        Res.drawable.ic_add,
                        stringResource(Res.string.add_more_minutes),
                        value < PartMinutes.MAX,
                    ) {
                        onChangeMinutes(minutes.with(section, value + PartMinutes.STEP))
                    }
                }
            }
            HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.DarkHairline)
        }
        val total = formatSittingDuration(plan.totalSeconds, durationUnits(rememberAppStrings()))
        TotalRow(stringResource(Res.string.sit_total), total)
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .size(AppSize.StartButton)
                .clip(AppShape.Pill)
                .background(AppColors.Accent)
                .clickable(role = Role.Button) { onStart(plan) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(Res.string.sit_start),
                style = AppType.Title.copy(fontWeight = FontWeight.Bold),
                color = AppColors.OnAccent,
            )
        }
    }
}

@Composable
private fun TotalRow(
    name: String,
    value: String,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = AppSize.PlanRow),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(name, style = AppType.Title.copy(fontWeight = FontWeight.Bold), color = AppColors.DarkText)
        Text(value, style = AppType.Label.copy(fontWeight = FontWeight.Bold), color = AppColors.DarkText)
    }
}

@Composable
private fun StepButton(
    icon: DrawableResource,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        colors =
            IconButtonDefaults.iconButtonColors(
                contentColor = AppColors.DarkText,
                disabledContentColor = AppColors.DarkSwitchOff,
            ),
        modifier = Modifier.size(AppSize.TouchMin),
    ) {
        Icon(painter = painterResource(icon), contentDescription = description)
    }
}
