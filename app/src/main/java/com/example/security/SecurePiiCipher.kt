package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts sensitive customer PII persisted locally (phone number, delivery addresses,
 * precise coordinates, cached cart) using an AndroidKeyStore-backed AES-256-GCM key.
 *
 * When running inside JVM unit/Robolectric environments where AndroidKeyStore hardware/TEE
 * is unavailable, encryption falls back to a process-scoped in-memory AES-256-GCM key so
 * plaintext PII is never written unencrypted to preferences even during automated tests.
 */
object SecurePiiCipher {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "greenleaf_pii_aes_gcm_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PREFIX_ENC = "enc:v1:"
    private const val GCM_TAG_LENGTH_BITS = 128

    @Volatile
    private var testFallbackKey: SecretKey? = null

    fun encrypt(plainText: String): String {
        if (plainText.isEmpty()) return ""
        val key = getOrCreateSecretKey() ?: return ""
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val encryptedBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
            "$PREFIX_ENC$ivB64:$dataB64"
        } catch (_: Throwable) {
            ""
        }
    }

    fun decrypt(storedValue: String): String {
        if (storedValue.isEmpty()) return ""
        if (!storedValue.startsWith(PREFIX_ENC)) {
            // Backward compatibility with unencrypted legacy records before Keystore upgrade
            return storedValue
        }
        val key = getOrCreateSecretKey() ?: return ""
        return try {
            val payload = storedValue.removePrefix(PREFIX_ENC)
            val sep = payload.indexOf(':')
            if (sep <= 0) return ""
            val iv = Base64.decode(payload.substring(0, sep), Base64.NO_WRAP)
            val cipherBytes = Base64.decode(payload.substring(sep + 1), Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        } catch (_: Throwable) {
            ""
        }
    }

    fun isEncrypted(storedValue: String): Boolean = storedValue.startsWith(PREFIX_ENC)

    @Synchronized
    private fun getOrCreateSecretKey(): SecretKey? {
        try {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER)
            ks.load(null)
            val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            return keyGen.generateKey()
        } catch (_: Throwable) {
            val isTestRuntime = android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
                System.getProperty("java.vm.name")?.contains("HotSpot", ignoreCase = true) == true
            if (!isTestRuntime) return null
            // Fallback for Robolectric / non-TEE unit test JVMs only
            testFallbackKey?.let { return it }
            return try {
                val gen = KeyGenerator.getInstance("AES")
                gen.init(256)
                gen.generateKey().also { testFallbackKey = it }
            } catch (_: Throwable) {
                null
            }
        }
    }
}
