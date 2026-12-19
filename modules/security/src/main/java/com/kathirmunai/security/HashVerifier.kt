package com.kathirmunai.security

import java.io.InputStream
import java.security.MessageDigest

/**
 * Pure Kotlin SHA-256 integrity verification utilities for content packs and PDFs.
 * Uses constant-time comparison when verifying expected digests.
 */
object HashVerifier {

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.toHexString()
    }

    fun sha256Hex(inputStream: InputStream): String {
        val md = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        var read = inputStream.read(buffer)
        while (read > 0) {
            md.update(buffer, 0, read)
            read = inputStream.read(buffer)
        }
        return md.digest().toHexString()
    }

    fun verifySha256(bytes: ByteArray, expectedHex: String): Boolean =
        constantTimeHexEquals(sha256Hex(bytes), expectedHex)

    fun verifySha256(inputStream: InputStream, expectedHex: String): Boolean =
        constantTimeHexEquals(sha256Hex(inputStream), expectedHex)

    fun constantTimeHexEquals(actualHex: String, expectedHex: String): Boolean {
        val a = actualHex.trim().lowercase().toByteArray(Charsets.US_ASCII)
        val b = expectedHex.trim().lowercase().toByteArray(Charsets.US_ASCII)
        if (a.size != 64 || b.size != 64) return false
        return MessageDigest.isEqual(a, b)
    }

    private fun ByteArray.toHexString(): String {
        val chars = CharArray(size * 2)
        val hex = "0123456789abcdef"
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            chars[i * 2] = hex[v ushr 4]
            chars[i * 2 + 1] = hex[v and 0x0F]
        }
        return String(chars)
    }
}
