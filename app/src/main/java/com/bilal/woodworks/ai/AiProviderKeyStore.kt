package com.bilal.woodworks.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import com.bilal.woodworks.data.local.prefs.AiProviderType
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores user-entered third-party AI provider API keys locally on-device using
 * Android Keystore AES/GCM/NoPadding encryption. Keys are never logged, never
 * saved in plaintext DataStore, and never included in JSON backup exports.
 */
class AiProviderKeyStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveKey(provider: AiProviderType, rawKey: String): Boolean {
        if (provider == AiProviderType.FIREBASE_DEFAULT) return false
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) {
            removeKey(provider)
            return true
        }
        return runCatching {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + encrypted.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
            val encoded = Base64.encodeToString(combined, Base64.NO_WRAP)
            prefs.edit().putString(prefKey(provider), encoded).apply()
            true
        }.getOrElse { e ->
            Log.e(TAG, "Failed to encrypt API key for ${provider.name}", e)
            false
        }
    }

    fun getKey(provider: AiProviderType): String? {
        if (provider == AiProviderType.FIREBASE_DEFAULT) return null
        val encoded = prefs.getString(prefKey(provider), null) ?: return null
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size < 2) return@runCatching null
            val ivLen = combined[0].toInt() and 0xFF
            if (combined.size <= 1 + ivLen) return@runCatching null
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val cipherText = combined.copyOfRange(1 + ivLen, combined.size)
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8).trim().takeIf { it.isNotEmpty() }
        }.getOrElse { e ->
            Log.w(TAG, "Failed to decrypt API key for ${provider.name}; clearing stale entry", e)
            removeKey(provider)
            null
        }
    }

    fun hasKey(provider: AiProviderType): Boolean =
        provider != AiProviderType.FIREBASE_DEFAULT && !prefs.getString(prefKey(provider), null).isNullOrBlank()

    fun removeKey(provider: AiProviderType) {
        prefs.edit().remove(prefKey(provider)).apply()
    }

    fun maskedKey(provider: AiProviderType): String? {
        val key = getKey(provider) ?: return null
        return mask(key)
    }

    private fun prefKey(provider: AiProviderType): String = "enc_key_${provider.name}"

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val TAG = "AiProviderKeyStore"
        private const val PREFS_NAME = "woodcraft_ai_keys_enc"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "woodcraft_ai_provider_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128

        fun mask(key: String): String {
            val t = key.trim()
            if (t.length <= 8) return "••••••••"
            return "${t.take(4)}••••${t.takeLast(4)}"
        }
    }
}
