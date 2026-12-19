package com.kathirmunai.security

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Pure PBKDF2-HMAC-SHA256 PIN hashing utilities (zero Android dependencies for unit testing).
 */
object PinHasher {
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    fun isValidPinFormat(pin: String): Boolean =
        pin.length == 4 && pin.all { it in '0'..'9' }

    fun generateSalt(): ByteArray {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        return salt
    }

    fun hashPin(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun verify(pin: String, salt: ByteArray, expectedHash: ByteArray): Boolean {
        if (!isValidPinFormat(pin)) return false
        val actual = hashPin(pin, salt)
        return MessageDigest.isEqual(actual, expectedHash)
    }
}

/**
 * Optional 4-digit app lock backed by PBKDF2-HMAC-SHA256 + random salt + Keystore metadata.
 * Stores zero plaintext PINs anywhere on disk.
 */
class PinLockManager(
    context: Context,
    private val keyManager: KeystoreKeyManager = KeystoreKeyManager("kathirmunai_pin_key")
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isLockEnabled(): Boolean =
        prefs.contains(KEY_SALT) && prefs.contains(KEY_HASH_CT) && prefs.contains(KEY_HASH_IV)

    fun enablePin(pin: String): Boolean {
        if (!PinHasher.isValidPinFormat(pin)) return false
        val salt = PinHasher.generateSalt()
        val digest = PinHasher.hashPin(pin, salt)
        val encrypted = keyManager.encrypt(digest)
        prefs.edit()
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_HASH_IV, Base64.encodeToString(encrypted.iv, Base64.NO_WRAP))
            .putString(KEY_HASH_CT, Base64.encodeToString(encrypted.ciphertext, Base64.NO_WRAP))
            .apply()
        return true
    }

    fun verifyPin(pin: String): Boolean {
        val saltB64 = prefs.getString(KEY_SALT, null) ?: return false
        val ivB64 = prefs.getString(KEY_HASH_IV, null) ?: return false
        val ctB64 = prefs.getString(KEY_HASH_CT, null) ?: return false
        return try {
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val payload = KeystoreKeyManager.EncryptedPayload(
                iv = Base64.decode(ivB64, Base64.NO_WRAP),
                ciphertext = Base64.decode(ctB64, Base64.NO_WRAP)
            )
            val expected = keyManager.decrypt(payload)
            PinHasher.verify(pin, salt, expected)
        } catch (_: Exception) {
            false
        }
    }

    fun disableLock() {
        prefs.edit().remove(KEY_SALT).remove(KEY_HASH_IV).remove(KEY_HASH_CT).apply()
        keyManager.deleteKey()
    }

    companion object {
        private const val PREFS_NAME = "kathirmunai_pin_meta"
        private const val KEY_SALT = "pin_salt"
        private const val KEY_HASH_IV = "pin_iv"
        private const val KEY_HASH_CT = "pin_ct"
    }
}
