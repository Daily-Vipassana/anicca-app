package com.dalmia.anicca.ui.welcome

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.dalmia.anicca.R
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType

/** The first screen: logo, name, tagline, one button, and the only disclaimer in the app. */
@Composable
fun WelcomeScreen(
    signingIn: Boolean,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(AppColors.Surface)
            .systemBarsPadding()
            .padding(start = AppSpace.LG, end = AppSpace.LG, top = AppSpace.XL, bottom = AppSpace.XL),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        Image(
            painter = painterResource(R.drawable.ic_logo_diya),
            contentDescription = null,
            modifier = Modifier.size(width = AppSize.WelcomeLogoWidth, height = AppSize.WelcomeLogoHeight),
        )
        Spacer(Modifier.height(AppSpace.LG))
        Text(stringResource(R.string.welcome_name), style = AppType.Wordmark, color = AppColors.Ink)
        Spacer(Modifier.height(AppSpace.XS))
        Text(
            stringResource(R.string.welcome_tagline),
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
            Text(stringResource(R.string.welcome_continue), style = AppType.Title)
        }
        Spacer(Modifier.height(AppSpace.MD))
        Text(
            stringResource(R.string.welcome_disclaimer),
            style = AppType.Caption,
            color = AppColors.Ink,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
