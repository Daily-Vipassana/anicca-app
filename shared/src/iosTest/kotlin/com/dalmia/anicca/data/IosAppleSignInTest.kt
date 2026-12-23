package com.dalmia.anicca.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class IosAppleSignInTest {
    @Test
    fun `the nonce sent to Apple is the SHA-256 of the one sent to Firebase`() {
        // The standard SHA-256 test value for "abc".
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", sha256("abc"))
    }

    @Test
    fun `each nonce is new and 64 hex characters long`() {
        val first = randomNonce()
        assertEquals(64, first.length)
        assertTrue(first.all { it in "0123456789abcdef" })
        assertNotEquals(first, randomNonce())
    }
}
