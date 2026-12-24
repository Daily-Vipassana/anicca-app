package com.dalmia.anicca.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.savedstate.read
import com.dalmia.anicca.LocalAppContainer
import com.dalmia.anicca.ui.add.AddRoute
import com.dalmia.anicca.ui.add.EditRoute
import com.dalmia.anicca.ui.calendar.CalendarRoute
import com.dalmia.anicca.ui.home.HomeRoute
import com.dalmia.anicca.ui.note.NoteRoute
import com.dalmia.anicca.ui.player.PlayerRoute
import com.dalmia.anicca.ui.profile.ProfileRoute
import com.dalmia.anicca.ui.progress.ProgressRoute
import com.dalmia.anicca.ui.share.ShareRoute
import com.dalmia.anicca.ui.sit.SitRoute
import com.dalmia.anicca.ui.sitting.SittingRoute
import com.dalmia.anicca.ui.welcome.LanguageRoute
import com.dalmia.anicca.ui.welcome.WelcomeRoute
import kotlinx.coroutines.flow.first

/** The whole app. Signed out → Welcome. Signed in with no language saved → the language screen. Else Home. */
@Composable
fun AppNavHost() {
    val container = LocalAppContainer.current
    val startRoute by produceState<String?>(initialValue = null, container) {
        value =
            when {
                container.auth.user.first() == null -> Routes.WELCOME
                container.themeSettings.language().first() == null -> Routes.LANGUAGE
                else -> Routes.HOME
            }
    }
    val start = startRoute ?: return
    val controller = rememberNavController()
    val navigator = remember(controller) { NavControllerNavigator(controller) }

    NavHost(controller, startDestination = start) {
        composable(Routes.WELCOME) { WelcomeRoute(navigator) }
        composable(Routes.LANGUAGE) { LanguageRoute(navigator) }
        composable(Routes.HOME) { HomeRoute(navigator) }
        composable(Routes.SIT) { SitRoute(navigator) }
        composable(Routes.PLAYER) { PlayerRoute(navigator) }
        composable(Routes.PROGRESS) { ProgressRoute(navigator) }
        composable(Routes.CALENDAR) { CalendarRoute(navigator) }
        composable(Routes.ADD) { AddRoute(navigator) }
        composable(Routes.EDIT) { EditRoute(navigator, it.arguments?.read { getStringOrNull("id") }.orEmpty()) }
        composable(Routes.PROFILE) { ProfileRoute(navigator) }
        sittingScreen(navigator)
        composable(Routes.SHARE) { ShareRoute(navigator, it.arguments?.read { getStringOrNull("id") }.orEmpty()) }
        composable(Routes.NOTE) { NoteRoute(navigator, it.arguments?.read { getStringOrNull("id") }.orEmpty()) }
    }
}

/** The sitting screen. Shared with tests, so they use the real route and its petals switch. */
fun NavGraphBuilder.sittingScreen(navigator: AppNavigator) {
    composable(Routes.SITTING, arguments = listOf(navArgument("petals") { defaultValue = true })) {
        SittingRoute(
            navigator,
            it.arguments?.read { getStringOrNull("id") }.orEmpty(),
            petals =
                it.arguments?.read { getBooleanOrNull("petals") } ?: true,
        )
    }
}

class NavControllerNavigator(
    private val nav: NavHostController,
) : AppNavigator {
    override fun back() {
        nav.popBackStack()
    }

    override fun home() = clearTo(Routes.HOME)

    override fun welcome() = clearTo(Routes.WELCOME)

    override fun sit() = go(Routes.SIT)

    override fun player() = go(Routes.PLAYER)

    override fun progress() = go(Routes.PROGRESS)

    override fun calendar() = go(Routes.CALENDAR)

    override fun add() = go(Routes.ADD)

    override fun edit(id: String) = go(Routes.edit(id))

    override fun profile() = go(Routes.PROFILE)

    override fun sitting(
        id: String,
        petals: Boolean,
    ) = go(Routes.sitting(id, petals))

    override fun share(id: String) = go(Routes.share(id))

    override fun note(id: String) = go(Routes.note(id))

    private fun go(route: String) {
        nav.navigate(route) { launchSingleTop = true }
    }

    private fun clearTo(route: String) {
        nav.navigate(route) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }
}
