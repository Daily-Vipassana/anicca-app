package com.dalmia.anicca.testing

import com.dalmia.anicca.AppContainer
import com.dalmia.anicca.data.SittingDoc
import com.dalmia.anicca.data.SittingDocs
import com.dalmia.anicca.domain.AccountSteps
import com.dalmia.anicca.domain.Analytics
import com.dalmia.anicca.domain.AppEvent
import com.dalmia.anicca.domain.AuthRepository
import com.dalmia.anicca.domain.MoveResult
import com.dalmia.anicca.domain.NotificationAccess
import com.dalmia.anicca.domain.NotificationState
import com.dalmia.anicca.domain.PausedSitting
import com.dalmia.anicca.domain.PausedSittingRepository
import com.dalmia.anicca.domain.ReminderSettings
import com.dalmia.anicca.domain.ReminderSettingsRepository
import com.dalmia.anicca.domain.SettingsSync
import com.dalmia.anicca.domain.SignInResult
import com.dalmia.anicca.domain.SitSettingsRepository
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.domain.SittingRepository
import com.dalmia.anicca.domain.SittingStorage
import com.dalmia.anicca.domain.ThemeMode
import com.dalmia.anicca.domain.ThemeSettingsRepository
import com.dalmia.anicca.domain.TimedSession
import com.dalmia.anicca.domain.TipsRepository
import com.dalmia.anicca.domain.User
import com.dalmia.anicca.player.PlayerStatus
import com.dalmia.anicca.player.SittingPlayer
import com.dalmia.anicca.ui.nav.AppNavigator
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/** In-memory stand-ins for screen tests. */
class FakeAppContainer(
    override val clock: Clock = Clock.fixed(Instant.parse("2026-12-14T06:00:00Z"), ZoneId.of("Asia/Kolkata")),
    override val sittings: FakeSittingRepository = FakeSittingRepository(),
    override val pausedSitting: FakePausedSittingRepository = FakePausedSittingRepository(),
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
    override val sittingStorage: FakeSittingStorage = FakeSittingStorage(),
) : AppContainer

/**
 * Answers every move with [result]. Like the real move, one that ends in [MoveResult.Moved] flips [phoneOnly] before
 * it returns; while [hold] is set, the move then waits for it.
 */
class FakeSittingStorage : SittingStorage {
    val phoneOnly = MutableStateFlow(false)
    var result = MoveResult.Moved
    val moves = mutableListOf<String>()
    var hold: CompletableDeferred<Unit>? = null

    override fun phoneOnly(): Flow<Boolean> = phoneOnly

    override suspend fun moveToPhone(): MoveResult = move("toPhone", true)

    override suspend fun moveToCloud(): MoveResult = move("toCloud", false)

    private suspend fun move(
        name: String,
        toPhone: Boolean,
    ): MoveResult {
        moves += name
        val answer = result
        if (answer == MoveResult.Moved) phoneOnly.value = toPhone
        hold?.await()
        return answer
    }
}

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

/** Keeps every event logged, in order, with the one detail it carries: minutes or which reminder. */
class FakeAnalytics : Analytics {
    val logged = mutableListOf<Pair<AppEvent, Any?>>()

    override fun log(
        event: AppEvent,
        minutes: Long?,
        reminder: String?,
    ) {
        logged += event to (minutes ?: reminder)
    }
}

/** Records each step it runs. Set a flag to make a step answer differently, or a step name in [failAt] to make it throw. */
class FakeAccountSteps(
    var online: Boolean = true,
    var confirms: Boolean = true,
    var failAt: String? = null,
) : AccountSteps {
    val ran = mutableListOf<String>()

    /** While set, deleteSittings waits here, so a test can look at the screen mid-delete. */
    var holdDeleteSittings: kotlinx.coroutines.CompletableDeferred<Unit>? = null

    private fun run(step: String) {
        ran += step
        if (failAt == step) error("$step failed")
    }

    override fun isOnline() = online.also { ran += "isOnline" }

    override suspend fun confirmAccount(): Boolean {
        run("confirmAccount")
        return confirms
    }

    override fun stopSitting() = run("stopSitting")

    override suspend fun deleteSittings() {
        holdDeleteSittings?.await()
        run("deleteSittings")
    }

    override suspend fun deleteSettings() = run("deleteSettings")

    override suspend fun deleteUser() = run("deleteUser")

    override suspend fun wipePhone() = run("wipePhone")
}

class FakeSittingRepository : SittingRepository {
    val all = MutableStateFlow<List<Sitting>>(emptyList())

    override fun sittings(): Flow<List<Sitting>> = all.map { list -> list.sortedByDescending { it.startedAt } }

    override fun sitting(id: String): Flow<Sitting?> = all.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun add(sitting: Sitting) = save(sitting)

    override suspend fun save(sitting: Sitting) {
        all.value = all.value.filterNot { it.id == sitting.id } + sitting
    }

    override suspend fun delete(id: String) {
        all.value = all.value.filterNot { it.id == id }
    }

    override suspend fun deleteAll() {
        all.value = emptyList()
    }
}

class FakePausedSittingRepository : PausedSittingRepository {
    val current = MutableStateFlow<PausedSitting?>(null)

    override fun paused(): Flow<PausedSitting?> = current

    override suspend fun save(paused: PausedSitting) {
        current.value = paused
    }

    override suspend fun clear() {
        current.value = null
    }
}

class FakeAuthRepository(
    /** How the Google sheet ends: SignedIn = picks an account. */
    var signInResult: SignInResult = SignInResult.SignedIn,
) : AuthRepository {
    val current = MutableStateFlow<User?>(null)
    var signInCalls = 0

    override val user: Flow<User?> = current

    override suspend fun signIn(): SignInResult {
        signInCalls++
        if (signInResult == SignInResult.SignedIn) current.value = USER
        return signInResult
    }

    override suspend fun signOut() {
        current.value = null
    }

    companion object {
        val USER = User(id = "u1", name = "Aman Dalmia", email = "aman@example.com")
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
}

/** Records what screens asked the player to do; tests set [current] to show a state. */
class FakeSittingPlayer : SittingPlayer {
    val current = MutableStateFlow<PlayerStatus>(PlayerStatus.Idle)
    val calls = mutableListOf<String>()
    var finishedId: String? = "saved-1"

    override val status: StateFlow<PlayerStatus> = current

    override fun start(plan: SittingPlan) {
        calls += "start:${plan.startWithAnapana}"
        current.value = PlayerStatus.Active(Instant.EPOCH, TimedSession.start(plan, 0))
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

/** A store of sittings in memory, cloud or phone: a map per account. Set [failOn] to a call's name to make it throw. */
class FakeSittingDocs : SittingDocs {
    val byUser = MutableStateFlow<Map<String, Map<String, SittingDoc>>>(emptyMap())
    var failOn: String? = null

    /** While set, [fetchAll] reads the sittings, then waits for it, so a test can act in the middle of a move. */
    var holdFetchAll: CompletableDeferred<Unit>? = null

    private fun call(name: String) {
        if (failOn == name) error("$name failed")
    }

    override fun all(uid: String): Flow<List<SittingDoc>> = byUser.map { it[uid].orEmpty().values.toList() }

    override fun one(
        uid: String,
        id: String,
    ): Flow<SittingDoc?> = byUser.map { it[uid]?.get(id) }

    override suspend fun put(
        uid: String,
        doc: SittingDoc,
    ) {
        byUser.update { it + (uid to (it[uid].orEmpty() + (doc.id to doc))) }
    }

    override suspend fun remove(
        uid: String,
        id: String,
    ) {
        byUser.update { it + (uid to (it[uid].orEmpty() - id)) }
    }

    override suspend fun fetchAll(uid: String): List<SittingDoc> {
        val all =
            byUser.value[uid]
                .orEmpty()
                .values
                .toList()
        holdFetchAll?.await()
        return all
    }

    override suspend fun putAll(
        uid: String,
        docs: List<SittingDoc>,
    ) {
        call("putAll")
        byUser.update { it + (uid to (it[uid].orEmpty() + docs.associateBy { doc -> doc.id })) }
    }

    override suspend fun removeAll(uid: String) {
        call("removeAll")
        byUser.update { it - uid }
    }
}
