package com.mohammed.smartstudents.data

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Helper for securely hashing and verifying passwords with a random salt (SHA-256).
 * Format stored in SQLite: "<saltHex>:<hashHex>"
 */
object PasswordUtils {

    private const val SALT_BYTES = 16

    fun hashPassword(plainPassword: String): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val hash = sha256(salt + plainPassword.toByteArray(Charsets.UTF_8))
        return "${salt.toHex()}:${hash.toHex()}"
    }

    fun verifyPassword(plainPassword: String, storedValue: String): Boolean {
        val parts = storedValue.split(":")
        if (parts.size != 2) return false
        val salt = parts[0].hexToBytes() ?: return false
        val expectedHash = parts[1]
        val computedHash = sha256(salt + plainPassword.toByteArray(Charsets.UTF_8)).toHex()
        return MessageDigest.isEqual(
            expectedHash.toByteArray(Charsets.UTF_8),
            computedHash.toByteArray(Charsets.UTF_8)
        )
    }

    private fun sha256(input: ByteArray): ByteArray {
        return MessageDigest.getInstance("SHA-256").digest(input)
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray? {
        if (length % 2 != 0) return null
        return try {
            ByteArray(length / 2) { index ->
                substring(index * 2, index * 2 + 2).toInt(16).toByte()
            }
        } catch (_: NumberFormatException) {
            null
        }
    }
}
