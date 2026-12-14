package com.dalmia.anicca.ui.share

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import com.dalmia.anicca.R
import com.dalmia.anicca.ui.sitting.SittingState
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import kotlin.math.roundToInt

/** Test tags, also handy for Maestro. */
object ShareTags {
    const val CARD = "share-card"
}

/** Width of the shared PNG in pixels (1080 × 1920 for a story, 1080 × 1080 for a post). */
const val SHARE_IMAGE_WIDTH_PX = 1080

/**
 * Pick Story or Post, see the card, then Share or Save image.
 * The card is also recorded, at [SHARE_IMAGE_WIDTH_PX] wide, into [imageLayer] for the PNG.
 */
@Composable
fun ShareScreen(
    state: SittingState,
    format: ShareFormat,
    imageLayer: GraphicsLayer?,
    onFormat: (ShareFormat) -> Unit,
    onClose: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = AppSpace.LG, end = AppSpace.LG, top = AppSpace.MD, bottom = AppSpace.XL),
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val closeLabel = stringResource(R.string.share_close)
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = -AppSpace.SM)
                    .size(AppSize.TouchMin)
                    .clickable(role = Role.Button, onClick = onClose)
                    .semantics { contentDescription = closeLabel },
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = null, tint = AppColors.Ink)
            }
            Text(
                stringResource(R.string.share_title),
                style = AppType.Title.copy(fontWeight = FontWeight.Bold),
                color = AppColors.Ink,
            )
        }
        Row(
            Modifier
                .padding(top = AppSpace.MD)
                .fillMaxWidth()
                .clip(AppShape.Base)
                .background(AppColors.SegmentTrack)
                .padding(AppSpace.XS / 2)
                .selectableGroup(),
        ) {
            Segment(stringResource(R.string.share_story), format == ShareFormat.STORY, { onFormat(ShareFormat.STORY) })
            Segment(stringResource(R.string.share_post), format == ShareFormat.POST, { onFormat(ShareFormat.POST) })
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            ShareCard(
                state,
                format,
                Modifier.testTag(ShareTags.CARD).recordInto(imageLayer),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(AppSpace.SM)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = AppSize.ButtonHeight)
                    .clip(AppShape.Base)
                    .background(AppColors.Accent)
                    .clickable(role = Role.Button, onClick = onShare),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.share_share), style = AppType.Title, color = AppColors.OnAccent)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = AppSize.ButtonHeight)
                    .clip(AppShape.Base)
                    .border(AppSize.Hairline, AppColors.Ink, AppShape.Base)
                    .clickable(role = Role.Button, onClick = onSave),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.share_save), style = AppType.Title, color = AppColors.Ink)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Segment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .weight(1f)
            .height(AppSize.SegmentHeight)
            .clip(AppShape.Base)
            .background(if (selected) AppColors.Surface else AppColors.SegmentTrack)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = AppType.Label.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = AppColors.Ink,
        )
    }
}

/** Draws the content as usual and also records it, scaled up to the PNG width, into [layer]. */
private fun Modifier.recordInto(layer: GraphicsLayer?): Modifier =
    if (layer == null) {
        this
    } else {
        drawWithContent {
            val factor = SHARE_IMAGE_WIDTH_PX / size.width
            layer.record(size = IntSize(SHARE_IMAGE_WIDTH_PX, (size.height * factor).roundToInt())) {
                scale(factor, pivot = Offset.Zero) { this@drawWithContent.drawContent() }
            }
            drawContent()
        }
    }
