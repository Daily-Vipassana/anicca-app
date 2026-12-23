package com.dalmia.anicca.testing

import com.dalmia.anicca.data.SittingDoc
import com.dalmia.anicca.data.SittingDocs
import com.dalmia.anicca.domain.AccountSteps
import com.dalmia.anicca.domain.Analytics
import com.dalmia.anicca.domain.AppEvent
import com.dalmia.anicca.domain.AuthRepository
import com.dalmia.anicca.domain.SignInResult
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingRepository
import com.dalmia.anicca.domain.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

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

class FakeAuthRepository(
    /** How the Google sheet ends: SignedIn = picks an account. */
    var signInResult: SignInResult = SignInResult.SignedIn,
    override val offersApple: Boolean = false,
) : AuthRepository {
    val current = MutableStateFlow<User?>(null)
    var signInCalls = 0
    var appleSignInCalls = 0

    override val user: Flow<User?> = current

    override suspend fun signIn(): SignInResult {
        signInCalls++
        if (signInResult == SignInResult.SignedIn) current.value = USER
        return signInResult
    }

    override suspend fun signInWithApple(): SignInResult {
        appleSignInCalls++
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

/** The cloud store in memory: a map per account, like Firestore's offline copy. */
class FakeSittingDocs : SittingDocs {
    val byUser = MutableStateFlow<Map<String, Map<String, SittingDoc>>>(emptyMap())

    override fun all(uid: String): Flow<List<SittingDoc>> = byUser.map { it[uid].orEmpty().values.toList() }

    override fun one(
        uid: String,
        id: String,
    ): Flow<SittingDoc?> = byUser.map { it[uid]?.get(id) }

    override fun put(
        uid: String,
        doc: SittingDoc,
    ) {
        byUser.update { it + (uid to (it[uid].orEmpty() + (doc.id to doc))) }
    }

    override fun remove(
        uid: String,
        id: String,
    ) {
        byUser.update { it + (uid to (it[uid].orEmpty() - id)) }
    }

    override suspend fun removeAll(uid: String) {
        byUser.update { it - uid }
    }
}
