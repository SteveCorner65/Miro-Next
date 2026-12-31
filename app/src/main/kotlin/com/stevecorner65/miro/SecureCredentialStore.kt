package com.stevecorner65.miro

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
 * Android Keystore-backed AES-GCM credential storage for Cloud LLM API keys
 * and AniList OAuth tokens. Secrets are NEVER stored in plaintext backups or logs.
 */
class SecureCredentialStore(context: Context) {
    private val prefs = context.getSharedPreferences("miro_secure_creds", Context.MODE_PRIVATE)

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private fun saveSecret(prefKey: String, value: String) {
        if (value.isBlank()) {
            prefs.edit().remove(prefKey).apply()
            return
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(value.trim().toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + encrypted.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
        prefs.edit().putString(prefKey, Base64.encodeToString(combined, Base64.NO_WRAP)).apply()
    }

    private fun getSecret(prefKey: String): String {
        val encoded = prefs.getString(prefKey, null) ?: return ""
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            val iv = combined.copyOfRange(0, GCM_IV_LENGTH)
            val ciphertext = combined.copyOfRange(GCM_IV_LENGTH, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrDefault("")
    }

    fun saveApiKey(value: String) = saveSecret(PREF_API_KEY, value)
    fun getApiKey(): String = getSecret(PREF_API_KEY)
    fun hasApiKey(): Boolean = getApiKey().isNotBlank()

    fun saveAniListToken(value: String) = saveSecret(PREF_ANILIST_TOKEN, value)
    fun getAniListToken(): String = getSecret(PREF_ANILIST_TOKEN)
    fun hasAniListToken(): Boolean = getAniListToken().isNotBlank()

    fun saveMalTokens(accessToken: String, refreshToken: String = "") {
        saveSecret(PREF_MAL_ACCESS_TOKEN, accessToken)
        if (refreshToken.isNotBlank()) saveSecret(PREF_MAL_REFRESH_TOKEN, refreshToken)
    }

    fun getMalAccessToken(): String = getSecret(PREF_MAL_ACCESS_TOKEN)
    fun getMalRefreshToken(): String = getSecret(PREF_MAL_REFRESH_TOKEN)
    fun hasMalToken(): Boolean = getMalAccessToken().isNotBlank()

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "miro_cloud_api_key_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val PREF_API_KEY = "enc_cloud_api_key"
        const val PREF_ANILIST_TOKEN = "enc_anilist_oauth_token"
        const val PREF_MAL_ACCESS_TOKEN = "enc_mal_access_token"
        const val PREF_MAL_REFRESH_TOKEN = "enc_mal_refresh_token"
        const val GCM_IV_LENGTH = 12
    }
}

