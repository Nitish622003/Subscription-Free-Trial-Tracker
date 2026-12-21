package com.app.myapplication.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * PIN hashing for the optional app-lock fallback.
 *
 * Current format: `pbkdf2$<alg>$<iterations>$<saltHex>$<hashHex>` (PBKDF2, 120k iterations,
 * 16-byte salt, 256-bit key). Legacy installs stored `saltHex:hashHex` (single salted SHA-256);
 * [verify] still accepts those and [needsUpgrade] tells the caller to re-hash after a successful
 * unlock, so existing PINs keep working while quietly becoming stronger.
 */
object PinHasher {

    private const val PREFIX = "pbkdf2"
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16

    fun hashPin(pin: String): String {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val algorithm = preferredAlgorithm()
        val hash = derive(pin, salt, ITERATIONS, algorithm)
        return "$PREFIX\$$algorithm\$$ITERATIONS\$${salt.toHex()}\$${hash.toHex()}"
    }

    fun verify(pin: String, stored: String): Boolean {
        if (stored.isBlank()) return false
        return if (stored.startsWith("$PREFIX\$")) verifyPbkdf2(pin, stored) else verifyLegacy(pin, stored)
    }

    /** True when [stored] uses the old single-digest format and should be re-hashed. */
    fun needsUpgrade(stored: String): Boolean =
        stored.isNotBlank() && !stored.startsWith("$PREFIX\$")

    fun isValidPinFormat(pin: String): Boolean =
        pin.length in 4..8 && pin.all { it.isDigit() }

    private fun verifyPbkdf2(pin: String, stored: String): Boolean {
        val parts = stored.split("$")
        if (parts.size != 5) return false
        val algorithm = parts[1]
        val iterations = parts[2].toIntOrNull()?.takeIf { it in 1..1_000_000 } ?: return false
        val salt = runCatching { parts[3].hexToBytes() }.getOrElse { return false }
        val expected = parts[4]
        val actual = runCatching { derive(pin, salt, iterations, algorithm).toHex() }.getOrElse { return false }
        return MessageDigest.isEqual(actual.toByteArray(), expected.toByteArray())
    }

    private fun verifyLegacy(pin: String, stored: String): Boolean {
        val parts = stored.split(":", limit = 2)
        if (parts.size != 2) return false
        val salt = runCatching { parts[0].hexToBytes() }.getOrElse { return false }
        val actual = legacyDigest(salt, pin).toHex()
        return MessageDigest.isEqual(actual.toByteArray(), parts[1].toByteArray())
    }

    /** HMAC-SHA256 where the platform supports it (API 26+); HMAC-SHA1 otherwise. */
    private fun preferredAlgorithm(): String {
        val sha256 = runCatching { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256") }.isSuccess
        return if (sha256) "sha256" else "sha1"
    }

    private fun derive(pin: String, salt: ByteArray, iterations: Int, algorithm: String): ByteArray {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmac" + algorithm.uppercase())
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_BITS)
        return try {
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun legacyDigest(salt: ByteArray, pin: String): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        return md.digest(pin.toByteArray(Charsets.UTF_8))
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray {
        require(length % 2 == 0)
        return ByteArray(length / 2) { i ->
            ((Character.digit(this[2 * i], 16) shl 4) + Character.digit(this[2 * i + 1], 16)).toByte()
        }
    }
}
