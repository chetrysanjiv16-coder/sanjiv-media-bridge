package com.sanjiv.mediabridge.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts and stores OAuth access tokens locally using an AES-256-GCM key
 * held inside the hardware-backed Android Keystore. No plain-text tokens are
 * ever written to disk, and no secrets are hard-coded in source.
 */
class KeystoreTokenStorage(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveAccessToken(token: String) {
        val encrypted = encrypt(token.toByteArray(Charsets.UTF_8))
        prefs.edit().putString(KEY_ACCESS_TOKEN, encrypted).apply()
    }

    fun getAccessToken(): String? {
        val encoded = prefs.getString(KEY_ACCESS_TOKEN, null) ?: return null
        return runCatching {
            String(decrypt(encoded), Charsets.UTF_8)
        }.getOrNull()
    }

    fun saveAccountEmail(email: String?) {
        if (email.isNullOrBlank()) {
            prefs.edit().remove(KEY_ACCOUNT_EMAIL).apply()
        } else {
            prefs.edit().putString(KEY_ACCOUNT_EMAIL, encrypt(email.toByteArray(Charsets.UTF_8))).apply()
        }
    }

    fun getAccountEmail(): String? {
        val encoded = prefs.getString(KEY_ACCOUNT_EMAIL, null) ?: return null
        return runCatching {
            String(decrypt(encoded), Charsets.UTF_8)
        }.getOrNull()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    private fun getOrCreateKey(): SecretKey {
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

    private fun encrypt(plainBytes: ByteArray): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainBytes)
        val combined = ByteArray(1 + iv.size + cipherBytes.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(cipherBytes, 0, combined, 1 + iv.size, cipherBytes.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): ByteArray {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        val ivSize = combined[0].toInt() and 0xFF
        val iv = combined.copyOfRange(1, 1 + ivSize)
        val cipherBytes = combined.copyOfRange(1 + ivSize, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(cipherBytes)
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "sanjiv_media_bridge_oauth_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREFS_NAME = "secure_oauth_prefs"
        private const val KEY_ACCESS_TOKEN = "enc_access_token"
        private const val KEY_ACCOUNT_EMAIL = "enc_account_email"
    }
}
