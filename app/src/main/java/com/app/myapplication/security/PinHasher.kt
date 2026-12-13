package com.app.myapplication.security

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Salted PIN hashing for the optional app-lock PIN fallback.
 * Stored format: saltHex:hashHex (SHA-256 of salt bytes + PIN UTF-8). Never plaintext.
 */
object PinHasher {

    fun hashPin(pin: String): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return salt.toHex() + ":" + digest(salt, pin)
    }

    fun verify(pin: String, stored: String): Boolean {
        if (stored.isBlank()) return false
        val parts = stored.split(":", limit = 2)
        if (parts.size != 2) return false
        val salt = runCatching { parts[0].hexToBytes() }.getOrElse { return false }
        return digest(salt, pin) == parts[1]
    }

    fun isValidPinFormat(pin: String): Boolean =
        pin.length in 4..8 && pin.all { it.isDigit() }

    private fun digest(salt: ByteArray, pin: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        return md.digest(pin.toByteArray(Charsets.UTF_8)).toHex()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray {
        require(length % 2 == 0)
        return ByteArray(length / 2) { i ->
            ((Character.digit(this[2 * i], 16) shl 4) + Character.digit(this[2 * i + 1], 16)).toByte()
        }
    }
}
