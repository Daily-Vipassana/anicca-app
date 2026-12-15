package com.dalmia.anicca.data

import android.os.Bundle
import androidx.credentials.CustomCredential
import androidx.credentials.PasswordCredential
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import com.dalmia.anicca.domain.SignInResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The happy path (a real Google token) can't be faked here: the Google library rejects made-up tokens.
 * It is checked by signing in on the emulator and phone instead (see the PR's test steps).
 */
@RunWith(AndroidJUnit4::class)
class GoogleAuthRepositoryTest {
    @Test
    fun `a saved password is not a Google sign-in`() {
        val password = PasswordCredential("aman", "secret")

        assertThat(googleIdToken(password)).isNull()
    }

    @Test
    fun `some other custom credential is not a Google sign-in`() {
        val other = CustomCredential("com.example.other", Bundle())

        assertThat(googleIdToken(other)).isNull()
    }

    private val reported = mutableListOf<Exception>()

    @Test
    fun `a finished sign-in is signed in and reports nothing`() =
        runTest {
            assertThat(signInResult(reported::add) {}).isEqualTo(SignInResult.SignedIn)
            assertThat(reported).isEmpty()
        }

    @Test
    fun `closing Google's sheet is cancelled and reports nothing`() =
        runTest {
            val result = signInResult(reported::add) { throw GetCredentialCancellationException() }

            assertThat(result).isEqualTo(SignInResult.Cancelled)
            assertThat(reported).isEmpty()
        }

    @Test
    fun `a Google error fails and is reported`() =
        runTest {
            val error = GetCredentialUnknownException("[28444] Developer console is not set up correctly.")

            assertThat(signInResult(reported::add) { throw error }).isEqualTo(SignInResult.Failed)
            assertThat(reported).containsExactly(error)
        }

    @Test
    fun `a Firebase error fails and is reported`() =
        runTest {
            val error = IllegalStateException("Firebase rejected the token")

            assertThat(signInResult(reported::add) { throw error }).isEqualTo(SignInResult.Failed)
            assertThat(reported).containsExactly(error)
        }

    @Test
    fun `leaving the screen mid sign-in is not reported`() =
        runTest {
            val result = runCatching { signInResult(reported::add) { throw CancellationException() } }

            assertThat(result.exceptionOrNull()).isInstanceOf(CancellationException::class.java)
            assertThat(reported).isEmpty()
        }
}
