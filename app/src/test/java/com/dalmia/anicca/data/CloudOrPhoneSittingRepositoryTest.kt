package com.dalmia.anicca.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.domain.MoveResult
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.testing.FakeAuthRepository
import com.dalmia.anicca.testing.FakeSittingDocs
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

// Robolectric, for the warnings a failed move writes to the phone's log.
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class CloudOrPhoneSittingRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private var now = Instant.parse("2026-12-14T06:00:00Z")
    private val clock =
        object : Clock() {
            override fun getZone() = ZoneOffset.UTC

            override fun withZone(zone: java.time.ZoneId?) = this

            override fun instant() = now
        }
    private val scope = TestScope(UnconfinedTestDispatcher())
    private val settings =
        PreferenceDataStoreFactory.create(scope = scope.backgroundScope) {
            File(folder.root, "settings.preferences_pb")
        }
    private val auth = FakeAuthRepository().apply { current.value = FakeAuthRepository.USER }
    private val cloud = FakeSittingDocs()
    private val phone = FakeSittingDocs()
    private var online = true
    private val sittings = CloudOrPhoneSittingRepository(auth, cloud, phone, settings, { online }, clock)
    private val uid = FakeAuthRepository.USER.id

    private fun sitting(
        id: String,
        startedAt: String,
        startWithAnapana: Boolean? = true,
    ) = Sitting(
        id = id,
        startedAt = Instant.parse(startedAt),
        timeSatSeconds = 3_600,
        source = if (startWithAnapana == null) SittingSource.MANUAL else SittingSource.PLAYER,
        startWithAnapana = startWithAnapana,
    )

    private fun FakeSittingDocs.ids(account: String = uid) = byUser.value[account].orEmpty().keys

    @Test
    fun `sittings come back newest first`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            sittings.save(sitting("b", "2026-12-14T06:00:00Z"))

            val ids = sittings.sittings().first().map { it.id }

            assertThat(ids).containsExactly("b", "a").inOrder()
        }

    @Test
    fun `a saved sitting comes back unchanged`() =
        scope.runTest {
            val original = sitting("a", "2026-12-13T06:02:00Z")

            sittings.save(original)

            assertThat(sittings.sitting("a").first()).isEqualTo(original)
        }

    @Test
    fun `a sitting added by hand keeps no Anapana choice`() =
        scope.runTest {
            val manual = sitting("m", "2026-12-13T06:02:00Z", startWithAnapana = null)

            sittings.save(manual)

            assertThat(sittings.sitting("m").first()).isEqualTo(manual)
        }

    @Test
    fun `a timed sitting without Anapana comes back unchanged`() =
        scope.runTest {
            val original = sitting("v", "2026-12-13T18:30:00Z", startWithAnapana = false)

            sittings.save(original)

            assertThat(sittings.sitting("v").first()).isEqualTo(original)
        }

    @Test
    fun `a sitting is saved under the signed-in account`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))

            assertThat(cloud.byUser.value.keys).containsExactly(uid)
            assertThat(cloud.ids()).containsExactly("a")
        }

    @Test
    fun `a deleted sitting disappears from the list and the detail`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))

            sittings.delete("a")

            assertThat(sittings.sittings().first()).isEmpty()
            assertThat(sittings.sitting("a").first()).isNull()
        }

    @Test
    fun `editing a sitting keeps when it was first created`() =
        scope.runTest {
            val created = now.toEpochMilli()
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            now = now.plusSeconds(600)

            sittings.save(sitting("a", "2026-12-13T07:00:00Z"))

            val doc =
                cloud.byUser.value
                    .getValue(uid)
                    .getValue("a")
            assertThat(doc.createdAtMs).isEqualTo(created)
            assertThat(doc.updatedAtMs).isEqualTo(now.toEpochMilli())
            assertThat(doc.startedAtMs).isEqualTo(Instant.parse("2026-12-13T07:00:00Z").toEpochMilli())
        }

    @Test
    fun `a new sitting is saved without waiting for the server`() =
        scope.runTest {
            // Like Firestore: asking for a sitting the phone does not have waits for the server.
            val noAnswer =
                object : SittingDocs by cloud {
                    override fun one(
                        uid: String,
                        id: String,
                    ): Flow<SittingDoc?> = cloud.one(uid, id).filterNotNull()
                }

            withTimeout(1_000) {
                CloudOrPhoneSittingRepository(auth, noAnswer, phone, settings, { online }, clock)
                    .add(sitting("a", "2026-12-13T06:00:00Z"))
            }

            val doc =
                cloud.byUser.value
                    .getValue(uid)
                    .getValue("a")
            assertThat(doc.createdAtMs).isEqualTo(now.toEpochMilli())
            assertThat(doc.updatedAtMs).isEqualTo(now.toEpochMilli())
        }

    @Test
    fun `signed out, there are no sittings`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))

            auth.signOut()

            assertThat(sittings.sittings().first()).isEmpty()
            assertThat(sittings.sitting("a").first()).isNull()
        }

    @Test
    fun `signed out, there are no sittings from the phone either`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            sittings.moveToPhone()

            auth.signOut()

            assertThat(sittings.sittings().first()).isEmpty()
            assertThat(sittings.sitting("a").first()).isNull()
        }

    @Test
    fun `signing back in brings the sittings back`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            auth.signOut()

            auth.signIn()

            assertThat(sittings.sittings().first().map { it.id }).containsExactly("a")
        }

    @Test
    fun `another account does not see my sittings`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))

            auth.current.value = FakeAuthRepository.USER.copy(id = "someone-else")

            assertThat(sittings.sittings().first()).isEmpty()
        }

    @Test
    fun `deleting all removes my sittings and leaves another account's alone`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            sittings.save(sitting("b", "2026-12-14T06:00:00Z"))
            cloud.put("someone-else", sitting("c", "2026-12-14T06:00:00Z").toDoc(1L, 1L))

            sittings.deleteAll()

            assertThat(sittings.sittings().first()).isEmpty()
            assertThat(cloud.ids("someone-else")).containsExactly("c")
        }

    @Test
    fun `deleting all empties both the cloud and the phone`() =
        scope.runTest {
            cloud.put(uid, sitting("a", "2026-12-13T06:00:00Z").toDoc(1L, 1L))
            phone.put(uid, sitting("b", "2026-12-14T06:00:00Z").toDoc(1L, 1L))

            sittings.deleteAll()

            assertThat(cloud.ids()).isEmpty()
            assertThat(phone.ids()).isEmpty()
        }

    @Test
    fun `saving while signed out is refused`() {
        auth.current.value = null

        assertThrows(IllegalStateException::class.java) {
            kotlinx.coroutines.runBlocking { sittings.save(sitting("a", "2026-12-13T06:00:00Z")) }
        }
        assertThat(cloud.byUser.value).isEmpty()
    }

    @Test
    fun `an unknown source is read as a timed sitting`() =
        scope.runTest {
            cloud.put(uid, sitting("a", "2026-12-13T06:00:00Z").toDoc(1L, 1L).copy(source = "something-new"))

            assertThat(sittings.sitting("a").first()?.source).isEqualTo(SittingSource.PLAYER)
        }

    @Test
    fun `the time sat in each part comes back unchanged`() =
        scope.runTest {
            val parts = mapOf(Section.ANAPANA to 600L, Section.VIPASSANA to 2700L, Section.METTA to 300L)
            val original = sitting("a", "2026-12-13T06:00:00Z").copy(partSeconds = parts)

            sittings.save(original)

            assertThat(sittings.sitting("a").first()).isEqualTo(original)
        }

    @Test
    fun `a sitting without Anapana stores no Anapana part`() =
        scope.runTest {
            val parts = mapOf(Section.VIPASSANA to 3300L, Section.METTA to 0L)
            val original = sitting("v", "2026-12-13T06:00:00Z", startWithAnapana = false).copy(partSeconds = parts)

            sittings.save(original)

            val doc =
                cloud.byUser.value
                    .getValue(uid)
                    .getValue("v")
            assertThat(doc.anapanaSeconds).isNull()
            assertThat(doc.toMap()).doesNotContainKey("anapanaSeconds")
            assertThat(doc.toMap()).containsAtLeast("vipassanaSeconds", 3300L, "mettaSeconds", 0L)
            assertThat(sittings.sitting("v").first()).isEqualTo(original)
        }

    @Test
    fun `an older sitting with no parts reads as parts not known`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))

            val doc =
                cloud.byUser.value
                    .getValue(uid)
                    .getValue("a")
            assertThat(doc.toMap().keys).containsNoneOf("anapanaSeconds", "vipassanaSeconds", "mettaSeconds")
            assertThat(sittings.sitting("a").first()?.partSeconds).isNull()
        }

    @Test
    fun `moving to the phone copies every sitting, turns the setting on and empties the cloud`() =
        scope.runTest {
            val a = sitting("a", "2026-12-13T06:00:00Z")
            val b = sitting("b", "2026-12-14T06:00:00Z")
            sittings.save(a)
            sittings.save(b)

            val result = sittings.moveToPhone()

            assertThat(result).isEqualTo(MoveResult.Moved)
            assertThat(sittings.phoneOnly().first()).isTrue()
            assertThat(cloud.ids()).isEmpty()
            assertThat(phone.ids()).containsExactly("a", "b")
            assertThat(sittings.sittings().first()).containsExactly(b, a).inOrder()
        }

    @Test
    fun `moving back to the cloud uploads every sitting and empties the phone`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            sittings.moveToPhone()

            val result = sittings.moveToCloud()

            assertThat(result).isEqualTo(MoveResult.Moved)
            assertThat(sittings.phoneOnly().first()).isFalse()
            assertThat(phone.ids()).isEmpty()
            assertThat(cloud.ids()).containsExactly("a")
        }

    @Test
    fun `with no connection a move changes nothing`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            online = false

            val result = sittings.moveToPhone()

            assertThat(result).isEqualTo(MoveResult.NoConnection)
            assertThat(sittings.phoneOnly().first()).isFalse()
            assertThat(cloud.ids()).containsExactly("a")
            assertThat(phone.ids()).isEmpty()
        }

    @Test
    fun `a failed copy changes nothing and the move fails`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            phone.failOn = "putAll"

            val result = sittings.moveToPhone()

            assertThat(result).isEqualTo(MoveResult.Failed)
            assertThat(sittings.phoneOnly().first()).isFalse()
            assertThat(cloud.ids()).containsExactly("a")
        }

    @Test
    fun `moving while signed out fails`() =
        scope.runTest {
            auth.current.value = null

            assertThat(sittings.moveToPhone()).isEqualTo(MoveResult.Failed)
            assertThat(sittings.phoneOnly().first()).isFalse()
        }

    @Test
    fun `a failed last delete still counts as moved`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            cloud.failOn = "removeAll"

            val result = sittings.moveToPhone()

            assertThat(result).isEqualTo(MoveResult.Moved)
            assertThat(sittings.phoneOnly().first()).isTrue()
            assertThat(phone.ids()).containsExactly("a")
            assertThat(cloud.ids()).containsExactly("a")
        }

    @Test
    fun `the leftover cleanup does nothing while the sittings are in the cloud`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))

            sittings.moveLeftoverCloudSittings()

            assertThat(cloud.ids()).containsExactly("a")
        }

    @Test
    fun `a sitting saved in the cloud before the settings arrived moves to the phone at the next start`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            sittings.moveToPhone()
            // Saved after signing back in, while the phone still read the setting as cloud.
            cloud.put(uid, sitting("late", "2026-12-14T06:00:00Z").toDoc(2L, 2L))

            sittings.moveLeftoverCloudSittings()

            assertThat(phone.ids()).containsExactly("a", "late")
            assertThat(cloud.ids()).isEmpty()
        }

    @Test
    fun `of two copies of one sitting, the newer one is kept on the phone`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            sittings.save(sitting("b", "2026-12-13T07:00:00Z"))
            cloud.failOn = "removeAll"
            sittings.moveToPhone()
            cloud.failOn = null
            // "a" edited on the phone since; "b" edited in the cloud since.
            now = now.plusSeconds(60)
            sittings.save(sitting("a", "2026-12-13T06:30:00Z"))
            cloud.put(uid, sitting("b", "2026-12-13T07:30:00Z").toDoc(1L, now.plusSeconds(60).toEpochMilli()))

            sittings.moveLeftoverCloudSittings()

            assertThat(sittings.sitting("a").first()?.startedAt).isEqualTo(Instant.parse("2026-12-13T06:30:00Z"))
            assertThat(sittings.sitting("b").first()?.startedAt).isEqualTo(Instant.parse("2026-12-13T07:30:00Z"))
            assertThat(cloud.ids()).isEmpty()
        }

    @Test
    fun `moving back to the cloud keeps a sitting that was left in the cloud`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            sittings.moveToPhone()
            cloud.put(uid, sitting("late", "2026-12-14T06:00:00Z").toDoc(2L, 2L))

            sittings.moveToCloud()

            assertThat(cloud.ids()).containsExactly("a", "late")
            assertThat(phone.ids()).isEmpty()
        }

    @Test
    fun `turning the switch on keeps the sittings already on the phone`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            // On the phone already, for example when the switch showed off after signing back in.
            phone.put(uid, sitting("kept", "2026-12-12T06:00:00Z").toDoc(1L, 1L))

            sittings.moveToPhone()

            assertThat(phone.ids()).containsExactly("a", "kept")
        }

    @Test
    fun `a sitting saved during a move waits for it and goes to the new place`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            val hold = CompletableDeferred<Unit>()
            cloud.holdFetchAll = hold

            val move = async { sittings.moveToPhone() }
            val add = async { sittings.add(sitting("b", "2026-12-14T06:00:00Z")) }
            hold.complete(Unit)
            move.await()
            add.await()

            assertThat(phone.ids()).containsExactly("a", "b")
            assertThat(cloud.ids()).isEmpty()
        }

    @Test
    fun `a failed move at app start keeps the sittings in the cloud and does not crash`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            sittings.moveToPhone()
            cloud.put(uid, sitting("late", "2026-12-14T06:00:00Z").toDoc(2L, 2L))
            phone.failOn = "putAll"

            sittings.moveLeftoverCloudSittings()

            assertThat(cloud.ids()).containsExactly("late")
            assertThat(phone.ids()).containsExactly("a")
        }

    @Test
    fun `moving to where the sittings already are changes nothing`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            sittings.moveToPhone()

            val result = sittings.moveToPhone()

            assertThat(result).isEqualTo(MoveResult.Moved)
            assertThat(phone.ids()).containsExactly("a")
        }

    @Test
    fun `a sitting saved while on the phone goes to the phone`() =
        scope.runTest {
            sittings.moveToPhone()

            sittings.add(sitting("a", "2026-12-13T06:00:00Z"))
            sittings.save(sitting("b", "2026-12-14T06:00:00Z"))

            assertThat(phone.ids()).containsExactly("a", "b")
            assertThat(cloud.ids()).isEmpty()
        }

    @Test
    fun `a sitting deleted while on the phone is deleted from the phone`() =
        scope.runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            sittings.moveToPhone()

            sittings.delete("a")

            assertThat(phone.ids()).isEmpty()
            assertThat(sittings.sitting("a").first()).isNull()
        }
}
