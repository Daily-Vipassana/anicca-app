@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.dalmia.anicca.data

import platform.Foundation.NSError
import swiftPMImport.anicca.shared.kGIDSignInErrorCodeCanceled
import swiftPMImport.anicca.shared.kGIDSignInErrorCodeKeychain
import swiftPMImport.anicca.shared.kGIDSignInErrorDomain
import kotlin.test.Test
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
    fun `the same code from another library is not cancelled`() {
        assertFalse(isCancelled(NSError.errorWithDomain("NSURLErrorDomain", kGIDSignInErrorCodeCanceled, null)))
    }
}
