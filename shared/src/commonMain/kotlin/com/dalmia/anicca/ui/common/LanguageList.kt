package com.dalmia.anicca.ui.common

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.dalmia.anicca.domain.Languages
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.ic_check
import com.dalmia.anicca.shared.resources.ic_close
import com.dalmia.anicca.shared.resources.ic_search
import com.dalmia.anicca.shared.resources.language_clear_search
import com.dalmia.anicca.shared.resources.language_none
import com.dalmia.anicca.shared.resources.language_search
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import org.jetbrains.compose.resources.painterResource

/**
 * A search box over every language, each row its own name in bold and its English name below.
 * The [selected] one has an orange tick. The language selected when the list opens stays at the top,
 * so the list does not jump when another is tapped.
 */
@Composable
fun LanguageList(
    selected: String,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ordered = remember { Languages.ordered(first = selected) }
    val query = rememberTextFieldState()
    val shown = Languages.search(ordered, query.text.toString())

    Column(modifier) {
        SearchBox(query)
        Spacer(Modifier.height(AppSpace.SM))
        if (shown.isEmpty()) {
            Text(
                stringResource(Res.string.language_none),
                style = AppType.Body,
                color = AppColors.Ink,
                modifier = Modifier.padding(vertical = AppSpace.LG),
            )
        }
        LazyColumn {
            items(shown, key = { it.code }) { language ->
                val on = language.code == selected
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = AppSize.BigButtonHeight)
                        .selectable(selected = on, role = Role.RadioButton, onClick = { onPick(language.code) })
                        .padding(vertical = AppSpace.SM),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            language.ownName,
                            style = AppType.Title.copy(fontWeight = FontWeight.Bold),
                            color = AppColors.Ink,
                        )
                        if (language.englishName != language.ownName) {
                            Text(language.englishName, style = AppType.Body, color = AppColors.Ink)
                        }
                    }
                    if (on) {
                        Icon(
                            painterResource(Res.drawable.ic_check),
                            contentDescription = null,
                            tint = AppColors.Accent,
                            modifier = Modifier.size(AppSize.Icon),
                        )
                    }
                }
                HorizontalDivider(thickness = AppSize.Hairline, color = AppColors.Hairline)
            }
        }
    }
}

@Composable
private fun SearchBox(query: TextFieldState) {
    BasicTextField(
        state = query,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = AppType.Body.copy(color = AppColors.Ink, fontWeight = FontWeight.SemiBold),
        cursorBrush = SolidColor(AppColors.Accent),
        modifier =
            Modifier
                .fillMaxWidth()
                .height(AppSize.ButtonHeight)
                .border(AppSize.Hairline, AppColors.Ink, AppShape.Base),
        decorator = { field ->
            Row(
                Modifier.padding(horizontal = AppSpace.MD),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(Res.drawable.ic_search),
                    contentDescription = null,
                    tint = AppColors.Ink,
                    modifier = Modifier.size(AppSize.MenuIcon),
                )
                Spacer(Modifier.width(AppSpace.MD))
                Box(Modifier.weight(1f)) {
                    if (query.text.isEmpty()) {
                        Text(stringResource(Res.string.language_search), style = AppType.Body, color = AppColors.Ink)
                    }
                    field()
                }
                if (query.text.isNotEmpty()) {
                    Box(
                        Modifier
                            .size(AppSize.TouchMin)
                            .clickable(role = Role.Button, onClick = { query.clearText() }),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(Res.drawable.ic_close),
                            contentDescription = stringResource(Res.string.language_clear_search),
                            tint = AppColors.Ink,
                            modifier = Modifier.size(AppSize.MenuIcon),
                        )
                    }
                }
            }
        },
    )
}
