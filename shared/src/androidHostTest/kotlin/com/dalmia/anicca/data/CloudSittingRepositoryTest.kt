package com.dalmia.anicca.data

import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.testing.FakeAuthRepository
import com.dalmia.anicca.testing.FakeSittingDocs
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class CloudSittingRepositoryTest {
    private var now = Instant.parse("2026-12-14T06:00:00Z")
    private val clock =
        object : Clock {
            override fun now(): Instant = now
        }
    private val auth = FakeAuthRepository().apply { current.value = FakeAuthRepository.USER }
    private val docs = FakeSittingDocs()
    private val sittings = CloudSittingRepository(auth, docs, clock)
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

    @Test
    fun `sittings come back newest first`() =
        runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            sittings.save(sitting("b", "2026-12-14T06:00:00Z"))

            val ids = sittings.sittings().first().map { it.id }

            assertThat(ids).containsExactly("b", "a").inOrder()
        }

    @Test
    fun `a saved sitting comes back unchanged`() =
        runTest {
            val original = sitting("a", "2026-12-13T06:02:00Z")

            sittings.save(original)

            assertThat(sittings.sitting("a").first()).isEqualTo(original)
        }

    @Test
    fun `a sitting added by hand keeps no Anapana choice`() =
        runTest {
            val manual = sitting("m", "2026-12-13T06:02:00Z", startWithAnapana = null)

            sittings.save(manual)

            assertThat(sittings.sitting("m").first()).isEqualTo(manual)
        }

    @Test
    fun `a timed sitting without Anapana comes back unchanged`() =
        runTest {
            val original = sitting("v", "2026-12-13T18:30:00Z", startWithAnapana = false)

            sittings.save(original)

            assertThat(sittings.sitting("v").first()).isEqualTo(original)
        }

    @Test
    fun `a sitting is saved under the signed-in account`() =
        runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))

            assertThat(docs.byUser.value.keys).containsExactly(uid)
            assertThat(
                docs.byUser.value
                    .getValue(uid)
                    .keys,
            ).containsExactly("a")
        }

    @Test
    fun `a deleted sitting disappears from the list and the detail`() =
        runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))

            sittings.delete("a")

            assertThat(sittings.sittings().first()).isEmpty()
            assertThat(sittings.sitting("a").first()).isNull()
        }

    @Test
    fun `editing a sitting keeps when it was first created`() =
        runTest {
            val created = now.toEpochMilliseconds()
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            now += 600.seconds

            sittings.save(sitting("a", "2026-12-13T07:00:00Z"))

            val doc =
                docs.byUser.value
                    .getValue(uid)
                    .getValue("a")
            assertThat(doc.createdAtMs).isEqualTo(created)
            assertThat(doc.updatedAtMs).isEqualTo(now.toEpochMilliseconds())
            assertThat(doc.startedAtMs).isEqualTo(Instant.parse("2026-12-13T07:00:00Z").toEpochMilliseconds())
        }

    @Test
    fun `a new sitting is saved without waiting for the server`() =
        runTest {
            // Like Firestore: asking for a sitting the phone does not have waits for the server.
            val noAnswer =
                object : SittingDocs by docs {
                    override fun one(
                        uid: String,
                        id: String,
                    ): Flow<SittingDoc?> = docs.one(uid, id).filterNotNull()
                }

            withTimeout(1_000) {
                CloudSittingRepository(auth, noAnswer, clock).add(sitting("a", "2026-12-13T06:00:00Z"))
            }

            val doc =
                docs.byUser.value
                    .getValue(uid)
                    .getValue("a")
            assertThat(doc.createdAtMs).isEqualTo(now.toEpochMilliseconds())
            assertThat(doc.updatedAtMs).isEqualTo(now.toEpochMilliseconds())
        }

    @Test
    fun `signed out, there are no sittings`() =
        runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))

            auth.signOut()

            assertThat(sittings.sittings().first()).isEmpty()
            assertThat(sittings.sitting("a").first()).isNull()
        }

    @Test
    fun `signing back in brings the sittings back`() =
        runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            auth.signOut()

            auth.signIn()

            assertThat(sittings.sittings().first().map { it.id }).containsExactly("a")
        }

    @Test
    fun `another account does not see my sittings`() =
        runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))

            auth.current.value = FakeAuthRepository.USER.copy(id = "someone-else")

            assertThat(sittings.sittings().first()).isEmpty()
        }

    @Test
    fun `deleting all removes my sittings and leaves another account's alone`() =
        runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))
            sittings.save(sitting("b", "2026-12-14T06:00:00Z"))
            docs.put("someone-else", sitting("c", "2026-12-14T06:00:00Z").toDoc(1L, 1L))

            sittings.deleteAll()

            assertThat(sittings.sittings().first()).isEmpty()
            assertThat(
                docs.byUser.value
                    .getValue("someone-else")
                    .keys,
            ).containsExactly("c")
        }

    @Test
    fun `saving while signed out is refused`() {
        auth.current.value = null

        assertThrows(IllegalStateException::class.java) {
            kotlinx.coroutines.runBlocking { sittings.save(sitting("a", "2026-12-13T06:00:00Z")) }
        }
        assertThat(docs.byUser.value).isEmpty()
    }

    @Test
    fun `an unknown source is read as a timed sitting`() =
        runTest {
            docs.put(uid, sitting("a", "2026-12-13T06:00:00Z").toDoc(1L, 1L).copy(source = "something-new"))

            assertThat(sittings.sitting("a").first()?.source).isEqualTo(SittingSource.PLAYER)
        }

    @Test
    fun `the time sat in each part comes back unchanged`() =
        runTest {
            val parts = mapOf(Section.ANAPANA to 600L, Section.VIPASSANA to 2700L, Section.METTA to 300L)
            val original = sitting("a", "2026-12-13T06:00:00Z").copy(partSeconds = parts)

            sittings.save(original)

            assertThat(sittings.sitting("a").first()).isEqualTo(original)
        }

    @Test
    fun `a sitting without Anapana stores no Anapana part`() =
        runTest {
            val parts = mapOf(Section.VIPASSANA to 3300L, Section.METTA to 0L)
            val original = sitting("v", "2026-12-13T06:00:00Z", startWithAnapana = false).copy(partSeconds = parts)

            sittings.save(original)

            val doc =
                docs.byUser.value
                    .getValue(uid)
                    .getValue("v")
            assertThat(doc.anapanaSeconds).isNull()
            assertThat(doc.toMap()).doesNotContainKey("anapanaSeconds")
            assertThat(doc.toMap()).containsAtLeast("vipassanaSeconds", 3300L, "mettaSeconds", 0L)
            assertThat(sittings.sitting("v").first()).isEqualTo(original)
        }

    @Test
    fun `an older sitting with no parts reads as parts not known`() =
        runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))

            val doc =
                docs.byUser.value
                    .getValue(uid)
                    .getValue("a")
            assertThat(doc.toMap().keys).containsNoneOf("anapanaSeconds", "vipassanaSeconds", "mettaSeconds")
            assertThat(sittings.sitting("a").first()?.partSeconds).isNull()
        }

    @Test
    fun `whether a timed sitting had no skips comes back unchanged`() =
        runTest {
            val original = sitting("a", "2026-12-13T06:00:00Z").copy(noSkips = true)

            sittings.save(original)

            assertThat(
                docs.byUser.value
                    .getValue(uid)
                    .getValue("a")
                    .toMap(),
            ).containsEntry("noSkips", true)
            assertThat(sittings.sitting("a").first()).isEqualTo(original)
        }

    @Test
    fun `a name and a note come back unchanged`() =
        runTest {
            val original =
                sitting(
                    "a",
                    "2026-12-13T06:00:00Z",
                ).copy(name = "Morning by the lake", note = "Calm, a little sleepy")

            sittings.save(original)

            val doc =
                docs.byUser.value
                    .getValue(uid)
                    .getValue("a")
            assertThat(doc.toMap()).containsAtLeast("name", "Morning by the lake", "note", "Calm, a little sleepy")
            assertThat(sittings.sitting("a").first()).isEqualTo(original)
        }

    @Test
    fun `a sitting with skips not known stores no skips field`() =
        runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))

            assertThat(
                docs.byUser.value
                    .getValue(uid)
                    .getValue("a")
                    .toMap(),
            ).doesNotContainKey("noSkips")
            assertThat(sittings.sitting("a").first()?.noSkips).isNull()
        }

    @Test
    fun `a sitting without a name or note stores neither field`() =
        runTest {
            sittings.save(sitting("a", "2026-12-13T06:00:00Z"))

            val doc =
                docs.byUser.value
                    .getValue(uid)
                    .getValue("a")
            assertThat(doc.toMap().keys).containsNoneOf("name", "note")
            assertThat(sittings.sitting("a").first()?.name).isNull()
            assertThat(sittings.sitting("a").first()?.note).isNull()
        }
}
