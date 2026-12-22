package com.dalmia.anicca

import androidx.compose.runtime.staticCompositionLocalOf
import com.dalmia.anicca.domain.AccountSteps
import com.dalmia.anicca.domain.Analytics
import com.dalmia.anicca.domain.AuthRepository
import com.dalmia.anicca.domain.NotificationAccess
import com.dalmia.anicca.domain.ReminderSettingsRepository
import com.dalmia.anicca.domain.SettingsSync
import com.dalmia.anicca.domain.SitSettingsRepository
import com.dalmia.anicca.domain.SittingRepository
import com.dalmia.anicca.domain.ThemeSettingsRepository
import com.dalmia.anicca.domain.TipsRepository
import com.dalmia.anicca.domain.ZonedClock
import com.dalmia.anicca.player.SittingPlayer

/** Everything screens need, built once. Tests build their own with fakes. */
interface AppContainer {
    val clock: ZonedClock
    val sittings: SittingRepository
    val auth: AuthRepository
    val reminderSettings: ReminderSettingsRepository

    /** Whether Home still has to show the three tips on the bottom bar. */
    val tips: TipsRepository

    /** Whether Sit opens with "Start with Anapana" on. */
    val sitSettings: SitSettingsRepository

    /** Notification permission and settings, for turning reminders on. */
    val notifications: NotificationAccess

    /** Counts what people do, in Google Analytics. */
    val analytics: Analytics

    /** The one timed sitting, shared by the Sit and player screens and the background service. */
    val player: SittingPlayer

    /** Light, dark or the same as the phone. */
    val themeSettings: ThemeSettingsRepository

    /** Settings that follow the account to every phone. */
    val settingsSync: SettingsSync

    /** The steps of deleting the account (see [com.dalmia.anicca.domain.deleteAccount]). */
    val account: AccountSteps
}

/** Screens read the container from here instead of reaching for the Application. */
val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("No AppContainer provided") }
