package com.dalmia.anicca.ui.welcome

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.ic_logo_diya
import com.dalmia.anicca.shared.resources.ic_logo_diya_night
import com.dalmia.anicca.shared.resources.welcome_continue
import com.dalmia.anicca.shared.resources.welcome_disclaimer
import com.dalmia.anicca.shared.resources.welcome_failed
import com.dalmia.anicca.shared.resources.welcome_name
import com.dalmia.anicca.shared.resources.welcome_signing_in
import com.dalmia.anicca.shared.resources.welcome_tagline
import com.dalmia.anicca.ui.common.stringResource
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import com.dalmia.anicca.ui.theme.themedDrawable
import org.jetbrains.compose.resources.painterResource

/**
 * The first screen: logo, name, tagline, one button, and the only disclaimer in the app.
 * [signingIn] shows a spinner in the button; [failed] shows "Could not sign in, try again" at the top.
 */
@Composable
fun WelcomeScreen(
    signingIn: Boolean,
    failed: Boolean,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxSize()
            .background(AppColors.Surface)
            .systemBarsPadding()
            .padding(start = AppSpace.LG, end = AppSpace.LG, top = AppSpace.XL, bottom = AppSpace.XL),
    ) {
        WelcomeContent(signingIn, onContinue)
        if (failed) {
            Text(
                stringResource(Res.string.welcome_failed),
                style = AppType.Body.copy(fontWeight = FontWeight.SemiBold),
                color = AppColors.OnAccent,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(AppColors.Destructive, AppShape.Base)
                        .padding(AppSpace.MD)
                        .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun WelcomeContent(
    signingIn: Boolean,
    onContinue: () -> Unit,
) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(1f))
        Image(
            painter = painterResource(themedDrawable(Res.drawable.ic_logo_diya, Res.drawable.ic_logo_diya_night)),
            contentDescription = null,
            modifier = Modifier.size(width = AppSize.WelcomeLogoWidth, height = AppSize.WelcomeLogoHeight),
        )
        Spacer(Modifier.height(AppSpace.LG))
        Text(stringResource(Res.string.welcome_name), style = AppType.Wordmark, color = AppColors.Ink)
        Spacer(Modifier.height(AppSpace.XS))
        Text(
            stringResource(Res.string.welcome_tagline),
            style = AppType.Title.copy(fontWeight = FontWeight.Normal),
            color = AppColors.Ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onContinue,
            enabled = !signingIn,
            shape = AppShape.Base,
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = AppColors.Accent,
                    contentColor = AppColors.OnAccent,
                    disabledContainerColor = AppColors.Accent,
                    disabledContentColor = AppColors.OnAccent,
                ),
            modifier = Modifier.fillMaxWidth().height(AppSize.ButtonHeight),
        ) {
            // The words stay, hidden, under the spinner so the button keeps its size.
            Box(contentAlignment = Alignment.Center) {
                Text(
                    stringResource(Res.string.welcome_continue),
                    style = AppType.Title,
                    modifier = Modifier.alpha(if (signingIn) 0f else 1f),
                )
                if (signingIn) {
                    val signingInLabel = stringResource(Res.string.welcome_signing_in)
                    CircularProgressIndicator(
                        color = AppColors.OnAccent,
                        strokeWidth = AppSize.ProgressTrack,
                        modifier = Modifier.size(AppSize.Icon).semantics { contentDescription = signingInLabel },
                    )
                }
            }
        }
        Spacer(Modifier.height(AppSpace.MD))
        Text(
            stringResource(Res.string.welcome_disclaimer),
            style = AppType.Caption,
            color = AppColors.Ink,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
