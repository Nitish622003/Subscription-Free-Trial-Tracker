package com.app.myapplication.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Device-bound AES-256-GCM encryption for scheduled local backups using Android Keystore.
 * File layout: magic "RNWB1" (5 bytes) + IV (12 bytes) + ciphertext (with GCM auth tag).
 * No third-party dependency; the key never leaves the keystore.
 */
object BackupCrypto {
    private val MAGIC = byteArrayOf('R'.code.toByte(), 'N'.code.toByte(), 'W'.code.toByte(), 'B'.code.toByte(), '1'.code.toByte())
    private const val KEY_ALIAS = "renewals_local_backup_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_LENGTH = 12
    private const val TAG_BITS = 128
    private const val KEYSTORE = "AndroidKeyStore"

    fun isEncrypted(bytes: ByteArray): Boolean =
        bytes.size > MAGIC.size + IV_LENGTH && MAGIC.indices.all { bytes[it] == MAGIC[it] }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    fun encrypt(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        require(iv.size == IV_LENGTH) { "Unexpected GCM IV length" }
        val cipherText = cipher.doFinal(plain)
        return MAGIC + iv + cipherText
    }

    fun decrypt(data: ByteArray): ByteArray {
        require(isEncrypted(data)) { "Not an encrypted backup" }
        val iv = data.copyOfRange(MAGIC.size, MAGIC.size + IV_LENGTH)
        val cipherText = data.copyOfRange(MAGIC.size + IV_LENGTH, data.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_BITS, iv))
        return cipher.doFinal(cipherText)
    }
}
