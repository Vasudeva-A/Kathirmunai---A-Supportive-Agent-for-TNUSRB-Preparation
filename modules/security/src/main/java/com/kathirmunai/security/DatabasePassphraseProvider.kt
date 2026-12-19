package com.kathirmunai.security

import android.content.Context
import android.util.Base64
import java.security.SecureRandom

/**
 * Generates and protects a random 256-bit SQLCipher database passphrase using
 * [KeystoreKeyManager] (AES-256-GCM). Only the encrypted blob + IV are stored in
 * app-private SharedPreferences (allowBackup=false).
 */
class DatabasePassphraseProvider(
    context: Context,
    private val keyManager: KeystoreKeyManager = KeystoreKeyManager()
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun getOrCreatePassphrase(): ByteArray {
        val ivB64 = prefs.getString(KEY_IV, null)
        val ctB64 = prefs.getString(KEY_CIPHERTEXT, null)
        if (ivB64 != null && ctB64 != null) {
            val payload = KeystoreKeyManager.EncryptedPayload(
                iv = Base64.decode(ivB64, Base64.NO_WRAP),
                ciphertext = Base64.decode(ctB64, Base64.NO_WRAP)
            )
            return keyManager.decrypt(payload)
        }

        val fresh = ByteArray(PASSPHRASE_BYTES)
        SecureRandom().nextBytes(fresh)
        val encrypted = keyManager.encrypt(fresh)
        prefs.edit()
            .putString(KEY_IV, Base64.encodeToString(encrypted.iv, Base64.NO_WRAP))
            .putString(KEY_CIPHERTEXT, Base64.encodeToString(encrypted.ciphertext, Base64.NO_WRAP))
            .apply()
        return fresh
    }

    @Synchronized
    fun clearPassphrase() {
        prefs.edit().remove(KEY_IV).remove(KEY_CIPHERTEXT).apply()
        keyManager.deleteKey()
    }

    companion object {
        private const val PREFS_NAME = "kathirmunai_sec_meta"
        private const val KEY_IV = "db_key_iv"
        private const val KEY_CIPHERTEXT = "db_key_ct"
        private const val PASSPHRASE_BYTES = 32
    }
}
