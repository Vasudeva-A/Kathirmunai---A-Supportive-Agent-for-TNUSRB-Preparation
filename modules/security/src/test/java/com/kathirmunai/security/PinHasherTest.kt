package com.kathirmunai.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {
    @Test
    fun formatValidation_acceptsOnlyFourDigits() {
        assertTrue(PinHasher.isValidPinFormat("0429"))
        assertFalse(PinHasher.isValidPinFormat("123"))
        assertFalse(PinHasher.isValidPinFormat("12345"))
        assertFalse(PinHasher.isValidPinFormat("12a4"))
    }

    @Test
    fun hashAndVerify_roundTripsAndRejectsWrongPinOrSalt() {
        val salt = PinHasher.generateSalt()
        val digest = PinHasher.hashPin("2580", salt)
        assertTrue(PinHasher.verify("2580", salt, digest))
        assertFalse(PinHasher.verify("2581", salt, digest))
        assertFalse(PinHasher.verify("2580", PinHasher.generateSalt(), digest))
    }
}
