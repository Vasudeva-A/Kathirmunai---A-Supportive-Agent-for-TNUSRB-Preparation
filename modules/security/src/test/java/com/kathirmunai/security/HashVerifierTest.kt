package com.kathirmunai.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class HashVerifierTest {

    private val abcSha256 = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"

    @Test
    fun sha256Hex_matchesKnownVectorForBytesAndStream() {
        val data = "abc".toByteArray(Charsets.UTF_8)
        assertEquals(abcSha256, HashVerifier.sha256Hex(data))
        assertEquals(abcSha256, HashVerifier.sha256Hex(ByteArrayInputStream(data)))
    }

    @Test
    fun verifySha256_acceptsCaseInsensitiveAndRejectsTamperedOrMalformed() {
        val data = "abc".toByteArray(Charsets.UTF_8)
        assertTrue(HashVerifier.verifySha256(data, abcSha256.uppercase()))
        assertFalse(HashVerifier.verifySha256("abd".toByteArray(Charsets.UTF_8), abcSha256))
        assertFalse(HashVerifier.verifySha256(data, "short"))
        assertFalse(HashVerifier.verifySha256(data, ""))
    }
}
