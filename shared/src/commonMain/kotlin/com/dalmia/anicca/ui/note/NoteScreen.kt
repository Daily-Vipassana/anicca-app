package com.dalmia.anicca.ui.note

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import com.dalmia.anicca.domain.TimeOfDay
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.note_save
import com.dalmia.anicca.ui.common.NameAndNoteFields
import com.dalmia.anicca.ui.common.StatusBarIcons
import com.dalmia.anicca.ui.common.stringResource
import com.dalmia.anicca.ui.sitting.skyImage
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import org.jetbrains.compose.resources.painterResource

/** The sky of the session, the name and note boxes, and Save above the keyboard. */
@Composable
fun NoteScreen(
    sky: TimeOfDay,
    name: TextFieldState,
    note: TextFieldState,
    saving: Boolean,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The sky stays under the clock and is light in both themes.
    StatusBarIcons(dark = true)
    Column(modifier.fillMaxSize().background(AppColors.Surface).imePadding()) {
        Image(
            painterResource(sky.skyImage()),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(AppSize.SkyBanner),
        )
        NameAndNoteFields(
            name,
            note,
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Side, vertical = Side),
        )
        Box(
            Modifier
                .navigationBarsPadding()
                .padding(start = Side, end = Side, bottom = AppSpace.LG)
                .fillMaxWidth()
                .heightIn(min = AppSize.ButtonHeight)
                .clip(AppShape.Base)
                .background(AppColors.Accent)
                .clickable(enabled = !saving, role = Role.Button, onClick = onSave),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(Res.string.note_save), style = AppType.Title, color = AppColors.OnAccent)
        }
    }
}

private val Side = AppSpace.LG + AppSpace.XS
