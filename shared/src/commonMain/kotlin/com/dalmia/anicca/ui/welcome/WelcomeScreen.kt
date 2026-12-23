package com.dalmia.anicca.ui.welcome

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.ic_apple
import com.dalmia.anicca.shared.resources.ic_logo_diya
import com.dalmia.anicca.shared.resources.ic_logo_diya_night
import com.dalmia.anicca.shared.resources.welcome_continue
import com.dalmia.anicca.shared.resources.welcome_continue_apple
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
import com.dalmia.anicca.ui.theme.LocalPalette
import com.dalmia.anicca.ui.theme.NightPalette
import com.dalmia.anicca.ui.theme.themedDrawable
import org.jetbrains.compose.resources.painterResource

/** Which button was tapped: it shows the spinner. */
enum class SignInWay { Google, Apple }

/**
 * The first screen: logo, name, tagline, the sign-in buttons, and the only disclaimer in the app.
 * [onApple] null hides Continue with Apple (Android). While [signingIn], both buttons do nothing and the
 * tapped one shows a spinner; [failed] shows "Could not sign in, try again" at the top.
 */
@Composable
fun WelcomeScreen(
    signingIn: SignInWay?,
    failed: Boolean,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    onApple: (() -> Unit)? = null,
) {
    Box(
        modifier
            .fillMaxSize()
            .background(AppColors.Surface)
            .systemBarsPadding()
            .padding(start = AppSpace.LG, end = AppSpace.LG, top = AppSpace.XL, bottom = AppSpace.XL),
    ) {
        WelcomeContent(signingIn, onContinue, onApple)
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
    signingIn: SignInWay?,
    onContinue: () -> Unit,
    onApple: (() -> Unit)?,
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
        SignInButton(
            text = stringResource(Res.string.welcome_continue),
            style = AppType.Title,
            spinning = signingIn == SignInWay.Google,
            enabled = signingIn == null,
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = AppColors.OnAccent),
            onClick = onContinue,
        )
        if (onApple != null) {
            // Apple's rules for this button: black on the light screen, white on the dark one, the
            // iPhone's own lettering (the system font), and Apple's logo.
            val dark = LocalPalette.current == NightPalette
            val black = AppColors.DarkBackground
            val white = AppColors.DarkText
            val (back, front) = if (dark) white to black else black to white
            Spacer(Modifier.height(AppSpace.MD))
            SignInButton(
                text = stringResource(Res.string.welcome_continue_apple),
                style = AppType.Title.copy(fontFamily = FontFamily.Default),
                spinning = signingIn == SignInWay.Apple,
                enabled = signingIn == null,
                colors = ButtonDefaults.buttonColors(containerColor = back, contentColor = front),
                onClick = onApple,
                icon = {
                    Icon(painterResource(Res.drawable.ic_apple), null, Modifier.size(AppSize.MenuIcon))
                    Spacer(Modifier.width(AppSpace.SM))
                },
            )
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

/** A full-width sign-in button. While [spinning], a spinner covers the words, which stay so the size holds. */
@Composable
private fun SignInButton(
    text: String,
    style: TextStyle,
    spinning: Boolean,
    enabled: Boolean,
    colors: ButtonColors,
    onClick: () -> Unit,
    icon: (@Composable RowScope.() -> Unit)? = null,
) {
    // Disabled looks the same as enabled: only the spinner shows that sign-in is under way.
    val look = colors.copy(disabledContainerColor = colors.containerColor, disabledContentColor = colors.contentColor)
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = AppShape.Base,
        colors = look,
        modifier = Modifier.fillMaxWidth().height(AppSize.ButtonHeight),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.alpha(if (spinning) 0f else 1f)) {
                icon?.invoke(this)
                Text(text, style = style)
            }
            if (spinning) {
                val signingInLabel = stringResource(Res.string.welcome_signing_in)
                CircularProgressIndicator(
                    color = colors.contentColor,
                    strokeWidth = AppSize.ProgressTrack,
                    modifier = Modifier.size(AppSize.Icon).semantics { contentDescription = signingInLabel },
                )
            }
        }
    }
}
