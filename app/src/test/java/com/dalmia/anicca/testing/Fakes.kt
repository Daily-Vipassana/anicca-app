package com.dalmia.anicca.testing

import com.dalmia.anicca.AppContainer
import com.dalmia.anicca.domain.NotificationAccess
import com.dalmia.anicca.domain.NotificationState
import com.dalmia.anicca.domain.PartMinutes
import com.dalmia.anicca.domain.ReminderSettings
import com.dalmia.anicca.domain.ReminderSettingsRepository
import com.dalmia.anicca.domain.SettingsSync
import com.dalmia.anicca.domain.SitSettingsRepository
import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.domain.ThemeMode
import com.dalmia.anicca.domain.ThemeSettingsRepository
import com.dalmia.anicca.domain.TimedSession
import com.dalmia.anicca.domain.TipsRepository
import com.dalmia.anicca.domain.ZonedClock
import com.dalmia.anicca.player.PlayerStatus
import com.dalmia.anicca.player.SittingPlayer
import com.dalmia.anicca.ui.nav.AppNavigator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.datetime.TimeZoneContext
import kotlin.time.Instant

/** In-memory stand-ins for screen tests. */
class FakeAppContainer(
    override val clock: ZonedClock =
        TestClock(Instant.parse("2026-12-14T06:00:00Z"), TimeZoneContext.System.get("Asia/Kolkata")),
    override val sittings: FakeSittingRepository = FakeSittingRepository(),
    override val auth: FakeAuthRepository = FakeAuthRepository(),
    override val reminderSettings: FakeReminderSettingsRepository = FakeReminderSettingsRepository(),
    override val tips: FakeTipsRepository = FakeTipsRepository(),
    override val sitSettings: FakeSitSettingsRepository = FakeSitSettingsRepository(),
    override val player: FakeSittingPlayer = FakeSittingPlayer(),
    override val notifications: FakeNotificationAccess = FakeNotificationAccess(),
    override val analytics: FakeAnalytics = FakeAnalytics(),
    override val account: FakeAccountSteps = FakeAccountSteps(),
    override val themeSettings: FakeThemeSettingsRepository = FakeThemeSettingsRepository(),
    override val settingsSync: FakeSettingsSync = FakeSettingsSync(),
) : AppContainer

class FakeThemeSettingsRepository : ThemeSettingsRepository {
    val current = MutableStateFlow(ThemeMode.DEVICE)

    override fun mode(): Flow<ThemeMode> = current

    override suspend fun save(mode: ThemeMode) {
        current.value = mode
    }

    val pickedLanguage = MutableStateFlow<String?>(null)

    override fun language(): Flow<String?> = pickedLanguage

    override suspend fun saveLanguage(code: String) {
        pickedLanguage.value = code
    }
}

/** Counts the waits. While [hold] is set, a wait lasts until it completes. */
class FakeSettingsSync : SettingsSync {
    var waits = 0
    var hold: kotlinx.coroutines.CompletableDeferred<Unit>? = null

    override suspend fun awaitLoaded() {
        waits++
        hold?.await()
    }
}

class FakeReminderSettingsRepository : ReminderSettingsRepository {
    val current = MutableStateFlow(ReminderSettings())

    override fun settings(): Flow<ReminderSettings> = current

    override suspend fun save(settings: ReminderSettings) {
        current.value = settings
    }
}

/** Seen by default, so screens other than the tips tests never show them. */
class FakeTipsRepository : TipsRepository {
    val seen = MutableStateFlow(true)

    override fun seen(): Flow<Boolean> = seen

    override suspend fun markSeen() {
        seen.value = true
    }
}

/** On by default, as on a new phone. */
class FakeSitSettingsRepository : SitSettingsRepository {
    val anapana = MutableStateFlow(true)

    override fun startWithAnapana(): Flow<Boolean> = anapana

    override suspend fun saveStartWithAnapana(on: Boolean) {
        anapana.value = on
    }

    val minutes = MutableStateFlow(PartMinutes())

    /** False holds every save back, as a slow phone would; the last one asked for is in [lastSaved]. */
    var savesArrive = true
    var lastSaved: PartMinutes? = null

    override fun partMinutes(): Flow<PartMinutes> = minutes

    override suspend fun savePartMinutes(minutes: PartMinutes) {
        lastSaved = minutes
        if (savesArrive) this.minutes.value = minutes
    }
}

/** Notifications as a test sets them. Allowed by default; records each time settings were opened. */
class FakeNotificationAccess : NotificationAccess {
    var current = NotificationState.ALLOWED
    var explain = false
    var settingsOpened = 0

    override fun state(): NotificationState = current

    override fun shouldExplain(): Boolean = explain

    override fun openSettings() {
        settingsOpened++
    }
}

/** Records where a screen asked to go, e.g. "home", "sitting:abc". */
class FakeNavigator : AppNavigator {
    val visited = mutableListOf<String>()

    override fun back() {
        visited += "back"
    }

    override fun home() {
        visited += "home"
    }

    override fun welcome() {
        visited += "welcome"
    }

    override fun sit() {
        visited += "sit"
    }

    override fun player() {
        visited += "player"
    }

    override fun progress() {
        visited += "progress"
    }

    override fun calendar() {
        visited += "calendar"
    }

    override fun add() {
        visited += "add"
    }

    override fun edit(id: String) {
        visited += "edit:$id"
    }

    override fun profile() {
        visited += "profile"
    }

    override fun sitting(
        id: String,
        petals: Boolean,
    ) {
        visited += if (petals) "sitting:$id" else "sitting:$id:no-petals"
    }

    override fun share(id: String) {
        visited += "share:$id"
    }

    override fun note(id: String) {
        visited += "note:$id"
    }
}

/** Records what screens asked the player to do; tests set [current] to show a state. */
class FakeSittingPlayer : SittingPlayer {
    val current = MutableStateFlow<PlayerStatus>(PlayerStatus.Idle)
    val calls = mutableListOf<String>()
    var finishedId: String? = "saved-1"

    override val status: StateFlow<PlayerStatus> = current

    override fun start(plan: SittingPlan) {
        calls += "start:${plan.startWithAnapana}"
        current.value = PlayerStatus.Active(Instant.fromEpochMilliseconds(0), TimedSession.start(plan, 0))
    }

    override fun pause() {
        calls += "pause"
    }

    override fun resume() {
        calls += "resume"
    }

    override fun skipToNext() {
        calls += "skip"
    }

    override suspend fun finish(): String? {
        calls += "finish"
        return finishedId
    }

    override fun discard() {
        calls += "discard"
        current.value = PlayerStatus.Idle
    }

    override fun acknowledgeCompleted() {
        calls += "acknowledge"
    }
}
