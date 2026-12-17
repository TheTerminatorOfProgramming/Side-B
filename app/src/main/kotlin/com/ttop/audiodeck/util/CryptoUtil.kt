/*
 * Copyright (c) 2025 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.util

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

fun String.encodeMd5(): String {
    val md = MessageDigest.getInstance("MD5")
    val digest = md.digest(this.toByteArray())
    return digest.joinToString("") { "%02x".format(it) }
}

/**
 * Encrypts sensitive strings using Android Keystore AES/GCM/NoPadding with a random 12-byte IV.
 * Transparently supports decrypting legacy AES/CBC payloads stored by earlier versions.
 */
object CryptoUtil {

    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "AudioDeck_CryptoUtil_v2"
    private const val GCM_ALGORITHM = "AES/GCM/NoPadding"
    private const val GCM_IV_LENGTH_BYTES = 12
    private const val GCM_TAG_LENGTH_BITS = 128

    private const val PREFIX_V2_KEYSTORE = "v2:"
    private const val PREFIX_V2_FALLBACK = "v2f:"

    private const val LEGACY_ALGORITHM = "AES/CBC/PKCS5Padding"
    private val legacyKeySpec = SecretKeySpec("BoomingMusic_CUC".toByteArray(Charsets.UTF_8), "AES")
    private val legacyIvSpec = IvParameterSpec("1234567890123456".toByteArray(Charsets.UTF_8))

    private val secureRandom = SecureRandom()

    fun encrypt(value: String): String {
        val plaintext = value.toByteArray(Charsets.UTF_8)
        val keystoreKey = getOrCreateKeystoreKey()
        return if (keystoreKey != null) {
            PREFIX_V2_KEYSTORE + encryptGcm(plaintext, keystoreKey, generateIv = false)
        } else {
            PREFIX_V2_FALLBACK + encryptGcm(plaintext, legacyKeySpec, generateIv = true)
        }
    }

    fun decrypt(value: String): String {
        return when {
            value.startsWith(PREFIX_V2_KEYSTORE) -> {
                val key = getOrCreateKeystoreKey()
                    ?: throw IllegalStateException("AndroidKeyStore key unavailable for v2 payload")
                decryptGcm(value.removePrefix(PREFIX_V2_KEYSTORE), key)
            }
            value.startsWith(PREFIX_V2_FALLBACK) -> {
                decryptGcm(value.removePrefix(PREFIX_V2_FALLBACK), legacyKeySpec)
            }
            else -> decryptLegacy(value)
        }
    }

    private fun encryptGcm(plaintext: ByteArray, key: SecretKey, generateIv: Boolean): String {
        val cipher = Cipher.getInstance(GCM_ALGORITHM)
        val iv: ByteArray
        if (generateIv) {
            iv = ByteArray(GCM_IV_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        } else {
            // AndroidKeyStore requires randomized encryption (provider-generated IV).
            cipher.init(Cipher.ENCRYPT_MODE, key)
            iv = cipher.iv
        }
        val ciphertext = cipher.doFinal(plaintext)
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return Base64.getEncoder().encodeToString(combined)
    }

    private fun decryptGcm(payload: String, key: SecretKey): String {
        val combined = Base64.getMimeDecoder().decode(payload)
        require(combined.size > GCM_IV_LENGTH_BYTES) { "Invalid GCM ciphertext" }
        val iv = combined.copyOfRange(0, GCM_IV_LENGTH_BYTES)
        val ciphertext = combined.copyOfRange(GCM_IV_LENGTH_BYTES, combined.size)
        val cipher = Cipher.getInstance(GCM_ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    internal fun encryptLegacyForTest(value: String): String {
        val cipher = Cipher.getInstance(LEGACY_ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, legacyKeySpec, legacyIvSpec)
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(encrypted)
    }

    private fun decryptLegacy(value: String): String {
        val cipher = Cipher.getInstance(LEGACY_ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, legacyKeySpec, legacyIvSpec)
        val decoded = Base64.getMimeDecoder().decode(value)
        val decrypted = cipher.doFinal(decoded)
        return String(decrypted, Charsets.UTF_8)
    }

    @Synchronized
    private fun getOrCreateKeystoreKey(): SecretKey? {
        return runCatching {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            (keyStore.getKey(KEY_ALIAS, null) as? SecretKey) ?: run {
                val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
                val spec = KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
                keyGenerator.init(spec)
                keyGenerator.generateKey()
            }
        }.getOrNull()
    }
}
