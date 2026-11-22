package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.domain.model.AiProvider
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class ProviderKeySummary(
    val provider: AiProvider,
    val hasValidKey: Boolean,
    val maskedKey: String
)

/**
 * Encrypts user-supplied third-party AI API keys at rest on-device using Android KeyStore AES-256-GCM.
 * Keys never leave the device (never synced to Firestore or logged).
 */
class ApiKeyVault(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        "duality_secure_byok_prefs",
        Context.MODE_PRIVATE
    )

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

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + encrypted.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String? {
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size < 14) return null
            val ivLen = combined[0].toInt() and 0xFF
            if (ivLen <= 0 || combined.size <= 1 + ivLen) return null
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val ciphertext = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun saveValidatedKey(provider: AiProvider, rawKey: String) {
        if (!provider.requiresUserKey) return
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) return
        val encrypted = encrypt(trimmed)
        prefs.edit()
            .putString(keyPref(provider), encrypted)
            .putString(maskPref(provider), maskSecret(trimmed))
            .putBoolean(validPref(provider), true)
            .putString(PREF_ACTIVE_PROVIDER, provider.name)
            .apply()
    }

    fun clearKey(provider: AiProvider) {
        prefs.edit()
            .remove(keyPref(provider))
            .remove(maskPref(provider))
            .remove(validPref(provider))
            .apply()
        if (getSelectedProvider() == provider) {
            val fallback = firstValidByokProvider() ?: AiProvider.INCLUDED_PRO
            setSelectedProvider(fallback)
        }
    }

    fun getDecryptedKey(provider: AiProvider): String? {
        if (!provider.requiresUserKey) return null
        if (!prefs.getBoolean(validPref(provider), false)) return null
        val encoded = prefs.getString(keyPref(provider), null) ?: return null
        return decrypt(encoded)?.takeIf { it.isNotBlank() }
    }

    fun hasValidKey(provider: AiProvider): Boolean {
        return provider.requiresUserKey &&
            prefs.getBoolean(validPref(provider), false) &&
            !prefs.getString(keyPref(provider), null).isNullOrBlank()
    }

    fun getSelectedProvider(): AiProvider {
        return AiProvider.fromRaw(prefs.getString(PREF_ACTIVE_PROVIDER, AiProvider.INCLUDED_PRO.name))
    }

    fun setSelectedProvider(provider: AiProvider) {
        prefs.edit().putString(PREF_ACTIVE_PROVIDER, provider.name).apply()
    }

    fun firstValidByokProvider(): AiProvider? {
        return listOf(AiProvider.GEMINI, AiProvider.OPENAI, AiProvider.CLAUDE, AiProvider.DEEPSEEK)
            .firstOrNull { hasValidKey(it) }
    }

    fun getAllSummaries(): List<ProviderKeySummary> {
        return listOf(AiProvider.GEMINI, AiProvider.OPENAI, AiProvider.CLAUDE, AiProvider.DEEPSEEK).map { p ->
            ProviderKeySummary(
                provider = p,
                hasValidKey = hasValidKey(p),
                maskedKey = prefs.getString(maskPref(p), "") ?: ""
            )
        }
    }

    fun resolveUsableProvider(isPro: Boolean): Pair<AiProvider, String?>? {
        val preferred = getSelectedProvider()
        if (preferred == AiProvider.INCLUDED_PRO) {
            if (isPro) return AiProvider.INCLUDED_PRO to null
            val byok = firstValidByokProvider() ?: return null
            return byok to getDecryptedKey(byok)
        }
        val key = getDecryptedKey(preferred)
        if (!key.isNullOrBlank()) return preferred to key
        if (isPro) return AiProvider.INCLUDED_PRO to null
        val byok = firstValidByokProvider() ?: return null
        return byok to getDecryptedKey(byok)
    }

    private fun maskSecret(secret: String): String {
        if (secret.length <= 8) return "••••••••"
        return "${secret.take(4)}••••${secret.takeLast(4)}"
    }

    private fun keyPref(provider: AiProvider) = "enc_key_${provider.name}"
    private fun maskPref(provider: AiProvider) = "mask_key_${provider.name}"
    private fun validPref(provider: AiProvider) = "valid_key_${provider.name}"

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "duality_byok_aes_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val PREF_ACTIVE_PROVIDER = "selected_ai_provider"
    }
}
