package com.dalmia.anicca.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.ic_home
import com.dalmia.anicca.shared.resources.ic_progress
import com.dalmia.anicca.shared.resources.tab_home
import com.dalmia.anicca.shared.resources.tab_progress
import com.dalmia.anicca.shared.resources.tab_sit
import com.dalmia.anicca.ui.common.stringResource
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

enum class Tab { HOME, PROGRESS }

/** Bottom bar B (chosen 2026-12-14): Home, a round orange Sit button, Progress. */
@Composable
fun BottomBar(
    selected: Tab,
    onHome: () -> Unit,
    onSit: () -> Unit,
    onProgress: () -> Unit,
    modifier: Modifier = Modifier,
    // Where each button sits on screen (0 Home, 1 Sit, 2 Progress), for the tips on Home to point at.
    onButtonPlaced: (index: Int, bounds: Rect) -> Unit = { _, _ -> },
) {
    Column(modifier.fillMaxWidth().background(AppColors.Surface).navigationBarsPadding()) {
        HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
        Row(
            Modifier.fillMaxWidth().padding(vertical = AppSpace.SM),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TabItem(
                icon = Res.drawable.ic_home,
                label = stringResource(Res.string.tab_home),
                selected = selected == Tab.HOME,
                onClick = onHome,
                modifier = Modifier.onGloballyPositioned { onButtonPlaced(0, it.boundsInRoot()) },
            )
            SitButton(onSit, Modifier.onGloballyPositioned { onButtonPlaced(1, it.boundsInRoot()) })
            TabItem(
                icon = Res.drawable.ic_progress,
                label = stringResource(Res.string.tab_progress),
                selected = selected == Tab.PROGRESS,
                onClick = onProgress,
                modifier = Modifier.onGloballyPositioned { onButtonPlaced(2, it.boundsInRoot()) },
            )
        }
    }
}

@Composable
private fun TabItem(
    icon: DrawableResource,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .sizeIn(minWidth = AppSize.TouchMin * 2, minHeight = AppSize.TouchMin)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The open screen's tab is orange, the other stays ink.
        val colour = if (selected) AppColors.AccentText else AppColors.Ink
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = colour,
            modifier = Modifier.size(AppSize.Icon),
        )
        Spacer(Modifier.height(AppSpace.XS))
        Text(
            label,
            style = AppType.Tab.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal),
            color = colour,
        )
    }
}

@Composable
private fun SitButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The word sits inside the orange circle: the one obvious next step.
    Box(
        modifier
            .size(AppSize.SitTab)
            .clip(AppShape.Pill)
            .background(AppColors.Accent)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            stringResource(Res.string.tab_sit),
            style = AppType.Title.copy(fontWeight = FontWeight.Bold),
            color = AppColors.OnAccent,
        )
    }
}
