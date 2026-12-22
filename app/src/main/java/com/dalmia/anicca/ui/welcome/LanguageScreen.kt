package com.dalmia.anicca.ui.welcome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.Languages
import com.dalmia.anicca.ui.common.LanguageList
import com.dalmia.anicca.ui.nav.AppNavigator
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.AppShape
import com.dalmia.anicca.ui.theme.AppSize
import com.dalmia.anicca.ui.theme.AppSpace
import com.dalmia.anicca.ui.theme.AppType
import kotlinx.coroutines.launch

/**
 * Right after sign-in, when no language is saved yet. The phone's language starts ticked.
 * Continue saves the ticked one, then Home opens. Back leaves the app with nothing saved, so this shows again.
 */
@Composable
fun LanguageRoute(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
) {
    val settings = LocalAppContainer.current.themeSettings
    val scope = rememberCoroutineScope()
    var selected by rememberSaveable { mutableStateOf(Languages.defaultFor(phoneLanguages())) }
    // Home opens once the language is saved. Saving it can also restart the screen in the new
    // language; this still runs after the restart, so Home opens either way.
    val saved by remember { settings.language() }.collectAsStateWithLifecycle(null)
    LaunchedEffect(saved) { if (saved != null) navigator.home() }

    LanguageScreen(
        selected = selected,
        onPick = { selected = it },
        onContinue = { scope.launch { settings.saveLanguage(selected) } },
        modifier = modifier,
    )
}

/** The phone's languages, in its order. */
private fun phoneLanguages(): List<String> {
    val locales = LocaleListCompat.getDefault()
    return (0 until locales.size()).mapNotNull { locales[it]?.language }
}

@Composable
fun LanguageScreen(
    selected: String,
    onPick: (String) -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(AppColors.Surface)
            .systemBarsPadding()
            .padding(start = AppSpace.LG, end = AppSpace.LG, top = AppSpace.XL, bottom = AppSpace.XL),
    ) {
        Text(stringResource(R.string.language_title), style = AppType.ScreenTitle, color = AppColors.Ink)
        Spacer(Modifier.height(AppSpace.LG))
        LanguageList(selected = selected, onPick = onPick, modifier = Modifier.weight(1f))
        Spacer(Modifier.height(AppSpace.MD))
        Button(
            onClick = onContinue,
            shape = AppShape.Base,
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = AppColors.OnAccent),
            modifier = Modifier.fillMaxWidth().height(AppSize.ButtonHeight),
        ) {
            Text(stringResource(R.string.language_continue), style = AppType.Title)
        }
    }
}
