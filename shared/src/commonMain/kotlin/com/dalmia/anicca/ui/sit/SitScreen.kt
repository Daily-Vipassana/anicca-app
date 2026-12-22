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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.domain.formatSittingDuration
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.ic_close
import com.dalmia.anicca.shared.resources.sit_close
import com.dalmia.anicca.shared.resources.sit_minutes
import com.dalmia.anicca.shared.resources.sit_start
import com.dalmia.anicca.shared.resources.sit_start_with_anapana
import com.dalmia.anicca.shared.resources.sit_title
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
import org.jetbrains.compose.resources.painterResource

/** Sit: one switch, the plan it gives, and START. Black, like the player. */
@Composable
fun SitScreen(
    startWithAnapana: Boolean,
    onToggleAnapana: (Boolean) -> Unit,
    onStart: (SittingPlan) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBarIcons(dark = false)
    val plan = SittingPlan(startWithAnapana)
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
            Text(
                stringResource(Res.string.sit_title),
                style = AppType.Title,
                color = AppColors.DarkText,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.size(AppSize.TouchMin))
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
            PlanRow(
                name = stringResource(part.section.label()),
                value = stringResource(Res.string.sit_minutes, part.durationSeconds / SECONDS_PER_MINUTE),
                bold = false,
            )
            HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.DarkHairline)
        }
        val total = formatSittingDuration(plan.totalSeconds, durationUnits(rememberAppStrings()))
        PlanRow(stringResource(Res.string.sit_total), total, bold = true)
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
private fun PlanRow(
    name: String,
    value: String,
    bold: Boolean,
) {
    val weight = if (bold) FontWeight.Bold else FontWeight.Medium
    Row(
        Modifier.fillMaxWidth().heightIn(min = AppSize.PlanRow),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(name, style = AppType.Title.copy(fontWeight = weight), color = AppColors.DarkText)
        Text(value, style = AppType.Label.copy(fontWeight = weight), color = AppColors.DarkText)
    }
}

private const val SECONDS_PER_MINUTE = 60L
