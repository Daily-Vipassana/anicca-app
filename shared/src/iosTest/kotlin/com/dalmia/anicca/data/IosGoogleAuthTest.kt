@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.dalmia.anicca.data

import kotlinx.coroutines.runBlocking
import platform.Foundation.NSError
import swiftPMImport.anicca.shared.kGIDSignInErrorCodeCanceled
import swiftPMImport.anicca.shared.kGIDSignInErrorCodeKeychain
import swiftPMImport.anicca.shared.kGIDSignInErrorDomain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IosGoogleAuthTest {
    @Test
    fun `closing the Google page counts as cancelled`() {
        assertTrue(isCancelled(NSError.errorWithDomain(kGIDSignInErrorDomain, kGIDSignInErrorCodeCanceled, null)))
    }

    @Test
    fun `another Google error is not cancelled`() {
        assertFalse(isCancelled(NSError.errorWithDomain(kGIDSignInErrorDomain, kGIDSignInErrorCodeKeychain, null)))
    }

    @Test
    fun `the account on this phone is used without asking`() =
        runBlocking<Unit> {
            assertEquals("saved", quietOrAsk({ "saved" }, { error("asked") }))
        }

    @Test
    fun `with no account on this phone Google's page is shown`() =
        runBlocking<Unit> {
            assertEquals("picked", quietOrAsk({ null }, { "picked" }))
        }

    @Test
    fun `a saved account that fails shows Google's page instead of failing`() =
        runBlocking<Unit> {
            assertEquals("picked", quietOrAsk({ error("expired") }, { "picked" }))
        }

    @Test
    fun `closing Google's page is not mistaken for a failed saved account`() =
        runBlocking<Unit> {
            assertFailsWith<SignInCancelled> { quietOrAsk<String>({ throw SignInCancelled() }, { "picked" }) }
        }

    @Test
    fun `the same code from another library is not cancelled`() {
        assertFalse(isCancelled(NSError.errorWithDomain("NSURLErrorDomain", kGIDSignInErrorCodeCanceled, null)))
    }
}
