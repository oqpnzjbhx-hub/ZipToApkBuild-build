package com.ziptoapk.build.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

/**
 * Strong local encryption for tokens and sensitive data.
 * Uses AES256-GCM via AndroidX Security Crypto 1.0.0 API.
 */
class SecureStorage(context: Context) {

    private val masterKeyAlias: String = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        "zip_to_apk_secure_prefs",
        masterKeyAlias,
        context,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    companion object {
        private const val KEY_GITHUB_TOKEN = "github_pat"
        private const val KEY_GITHUB_USER = "github_user"
        private const val KEY_GITHUB_AVATAR = "github_avatar"
        private const val KEY_AI_API_KEY = "ai_api_key"
        private const val KEY_AI_BASE_URL = "ai_base_url"
        private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
        private const val KEY_PRIVACY_MODE = "privacy_mode"
        private const val KEY_LANGUAGE = "language"
    }

    fun saveGitHubToken(token: String) {
        prefs.edit().putString(KEY_GITHUB_TOKEN, token).apply()
    }

    fun getGitHubToken(): String? = prefs.getString(KEY_GITHUB_TOKEN, null)

    fun saveGitHubUser(login: String, avatarUrl: String?) {
        prefs.edit()
            .putString(KEY_GITHUB_USER, login)
            .putString(KEY_GITHUB_AVATAR, avatarUrl)
            .apply()
    }

    fun getGitHubUser(): String? = prefs.getString(KEY_GITHUB_USER, null)
    fun getGitHubAvatar(): String? = prefs.getString(KEY_GITHUB_AVATAR, null)

    fun clearGitHub() {
        prefs.edit()
            .remove(KEY_GITHUB_TOKEN)
            .remove(KEY_GITHUB_USER)
            .remove(KEY_GITHUB_AVATAR)
            .apply()
    }

    fun saveAiApiKey(key: String) {
        prefs.edit().putString(KEY_AI_API_KEY, key).apply()
    }

    fun getAiApiKey(): String? = prefs.getString(KEY_AI_API_KEY, null)

    fun saveAiBaseUrl(url: String) {
        prefs.edit().putString(KEY_AI_BASE_URL, url).apply()
    }

    fun getAiBaseUrl(): String =
        prefs.getString(KEY_AI_BASE_URL, "https://api.openai.com/v1") ?: "https://api.openai.com/v1"

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APP_LOCK_ENABLED, enabled).apply()
    }

    fun isAppLockEnabled(): Boolean = prefs.getBoolean(KEY_APP_LOCK_ENABLED, false)

    fun setPrivacyMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PRIVACY_MODE, enabled).apply()
    }

    fun isPrivacyMode(): Boolean = prefs.getBoolean(KEY_PRIVACY_MODE, false)

    fun setLanguage(lang: String) {
        prefs.edit().putString(KEY_LANGUAGE, lang).apply()
    }

    fun getLanguage(): String = prefs.getString(KEY_LANGUAGE, "ar") ?: "ar"

    fun clearAllSensitiveData() {
        prefs.edit().clear().apply()
    }

    fun hasGitHubToken(): Boolean = !getGitHubToken().isNullOrBlank()
}
