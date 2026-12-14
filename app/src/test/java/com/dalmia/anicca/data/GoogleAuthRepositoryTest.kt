package com.dalmia.anicca.data

import android.os.Bundle
import androidx.credentials.CustomCredential
import androidx.credentials.PasswordCredential
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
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
}
