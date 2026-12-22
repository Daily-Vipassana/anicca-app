package com.dalmia.anicca.domain

import com.dalmia.anicca.testing.FakeAccountSteps
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class AccountDeletionTest {
    @Test
    fun `deleting runs every step in order and ends deleted`() =
        runTest {
            val steps = FakeAccountSteps()

            val result = deleteAccount(steps)

            assertThat(result).isEqualTo(DeleteAccountResult.Deleted)
            assertThat(steps.ran)
                .containsExactly(
                    "isOnline",
                    "confirmAccount",
                    "stopSitting",
                    "deleteSittings",
                    "deleteSettings",
                    "deleteUser",
                    "wipePhone",
                ).inOrder()
        }

    @Test
    fun `offline, nothing is touched`() =
        runTest {
            val steps = FakeAccountSteps(online = false)

            assertThat(deleteAccount(steps)).isEqualTo(DeleteAccountResult.NoConnection)
            assertThat(steps.ran).containsExactly("isOnline")
        }

    @Test
    fun `closing Google's sheet deletes nothing`() =
        runTest {
            val steps = FakeAccountSteps(confirms = false)

            assertThat(deleteAccount(steps)).isEqualTo(DeleteAccountResult.Cancelled)
            assertThat(steps.ran).containsExactly("isOnline", "confirmAccount").inOrder()
        }

    @Test
    fun `when Google cannot confirm the account, nothing is deleted`() =
        runTest {
            val steps = FakeAccountSteps(failAt = "confirmAccount")

            assertThat(deleteAccount(steps)).isEqualTo(DeleteAccountResult.Failed)
            assertThat(steps.ran).containsExactly("isOnline", "confirmAccount").inOrder()
        }

    @Test
    fun `when the sittings cannot be deleted, the account is kept`() =
        runTest {
            val steps = FakeAccountSteps(failAt = "deleteSittings")

            assertThat(deleteAccount(steps)).isEqualTo(DeleteAccountResult.Failed)
            assertThat(steps.ran).doesNotContain("deleteUser")
            assertThat(steps.ran).doesNotContain("wipePhone")
        }

    @Test
    fun `when the settings cannot be deleted, the account is kept`() =
        runTest {
            val steps = FakeAccountSteps(failAt = "deleteSettings")

            assertThat(deleteAccount(steps)).isEqualTo(DeleteAccountResult.Failed)
            assertThat(steps.ran).doesNotContain("deleteUser")
            assertThat(steps.ran).doesNotContain("wipePhone")
        }

    @Test
    fun `when the account cannot be deleted, the phone is left alone`() =
        runTest {
            val steps = FakeAccountSteps(failAt = "deleteUser")

            assertThat(deleteAccount(steps)).isEqualTo(DeleteAccountResult.Failed)
            assertThat(steps.ran).doesNotContain("wipePhone")
        }

    @Test
    fun `a failed wipe of the phone still counts as deleted`() =
        runTest {
            val steps = FakeAccountSteps(failAt = "wipePhone")

            assertThat(deleteAccount(steps)).isEqualTo(DeleteAccountResult.Deleted)
        }
}
