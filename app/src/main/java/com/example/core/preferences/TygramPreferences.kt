package com.example.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tygramDataStore: DataStore<Preferences> by preferencesDataStore(name = "tygram_prefs")

data class TygramSettings(
    val onboardingCompleted: Boolean = false,
    val isAuthenticated: Boolean = false,
    val darkTheme: Boolean = true,
    val compactChatList: Boolean = false,
    val activeAccountId: String = "acc_primary",
    val unifiedInbox: Boolean = false,
    val appLockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val pinSalt: String = "",
    val pinHash: String = "",
    val screenshotProtection: Boolean = false,
    val hideSensitivePreviews: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val feedNotificationsEnabled: Boolean = true,
    val notificationProfile: String = "Balanced",
    val aiEnabled: Boolean = true,
    val aiConsentGranted: Boolean = false,
    val feedSortMode: String = "PERSONALIZED",
    val feedExcludeMuted: Boolean = true,
    val feedMutedKeywords: Set<String> = emptySet(),
    val feedHiddenChannels: Set<String> = emptySet(),
    val feedPrioritizedChannels: Set<String> = emptySet(),
    val languageLabel: String = "English",
    val chatWallpaperStyle: String = "Obsidian",
)

class TygramPreferences(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val IS_AUTHENTICATED = booleanPreferencesKey("is_authenticated")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val COMPACT_CHAT_LIST = booleanPreferencesKey("compact_chat_list")
        val ACTIVE_ACCOUNT_ID = stringPreferencesKey("active_account_id")
        val UNIFIED_INBOX = booleanPreferencesKey("unified_inbox")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val SCREENSHOT_PROTECTION = booleanPreferencesKey("screenshot_protection")
        val HIDE_SENSITIVE_PREVIEWS = booleanPreferencesKey("hide_sensitive_previews")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val FEED_NOTIFICATIONS_ENABLED = booleanPreferencesKey("feed_notifications_enabled")
        val NOTIFICATION_PROFILE = stringPreferencesKey("notification_profile")
        val AI_ENABLED = booleanPreferencesKey("ai_enabled")
        val AI_CONSENT_GRANTED = booleanPreferencesKey("ai_consent_granted")
        val FEED_SORT_MODE = stringPreferencesKey("feed_sort_mode")
        val FEED_EXCLUDE_MUTED = booleanPreferencesKey("feed_exclude_muted")
        val FEED_MUTED_KEYWORDS = stringSetPreferencesKey("feed_muted_keywords")
        val FEED_HIDDEN_CHANNELS = stringSetPreferencesKey("feed_hidden_channels")
        val FEED_PRIORITIZED_CHANNELS = stringSetPreferencesKey("feed_prioritized_channels")
        val LANGUAGE_LABEL = stringPreferencesKey("language_label")
        val CHAT_WALLPAPER_STYLE = stringPreferencesKey("chat_wallpaper_style")
    }

    val settingsFlow: Flow<TygramSettings> = context.tygramDataStore.data.map { prefs ->
        TygramSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            isAuthenticated = prefs[Keys.IS_AUTHENTICATED] ?: false,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            compactChatList = prefs[Keys.COMPACT_CHAT_LIST] ?: false,
            activeAccountId = prefs[Keys.ACTIVE_ACCOUNT_ID] ?: "acc_primary",
            unifiedInbox = prefs[Keys.UNIFIED_INBOX] ?: false,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            screenshotProtection = prefs[Keys.SCREENSHOT_PROTECTION] ?: false,
            hideSensitivePreviews = prefs[Keys.HIDE_SENSITIVE_PREVIEWS] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            feedNotificationsEnabled = prefs[Keys.FEED_NOTIFICATIONS_ENABLED] ?: true,
            notificationProfile = prefs[Keys.NOTIFICATION_PROFILE] ?: "Balanced",
            aiEnabled = prefs[Keys.AI_ENABLED] ?: true,
            aiConsentGranted = prefs[Keys.AI_CONSENT_GRANTED] ?: false,
            feedSortMode = prefs[Keys.FEED_SORT_MODE] ?: "PERSONALIZED",
            feedExcludeMuted = prefs[Keys.FEED_EXCLUDE_MUTED] ?: true,
            feedMutedKeywords = prefs[Keys.FEED_MUTED_KEYWORDS] ?: emptySet(),
            feedHiddenChannels = prefs[Keys.FEED_HIDDEN_CHANNELS] ?: emptySet(),
            feedPrioritizedChannels = prefs[Keys.FEED_PRIORITIZED_CHANNELS] ?: emptySet(),
            languageLabel = prefs[Keys.LANGUAGE_LABEL] ?: "English",
            chatWallpaperStyle = prefs[Keys.CHAT_WALLPAPER_STYLE] ?: "Obsidian",
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.tygramDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setAuthenticated(authenticated: Boolean) {
        context.tygramDataStore.edit { it[Keys.IS_AUTHENTICATED] = authenticated }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.tygramDataStore.edit { it[Keys.DARK_THEME] = dark }
    }

    suspend fun setCompactChatList(compact: Boolean) {
        context.tygramDataStore.edit { it[Keys.COMPACT_CHAT_LIST] = compact }
    }

    suspend fun setActiveAccountId(id: String) {
        context.tygramDataStore.edit { it[Keys.ACTIVE_ACCOUNT_ID] = id }
    }

    suspend fun setUnifiedInbox(enabled: Boolean) {
        context.tygramDataStore.edit { it[Keys.UNIFIED_INBOX] = enabled }
    }

    suspend fun setAppLock(enabled: Boolean, salt: String = "", hash: String = "") {
        context.tygramDataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = enabled
            if (!enabled) {
                it[Keys.PIN_SALT] = ""
                it[Keys.PIN_HASH] = ""
                it[Keys.BIOMETRIC_ENABLED] = false
            } else if (salt.isNotBlank() && hash.isNotBlank()) {
                it[Keys.PIN_SALT] = salt
                it[Keys.PIN_HASH] = hash
            }
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.tygramDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setScreenshotProtection(enabled: Boolean) {
        context.tygramDataStore.edit { it[Keys.SCREENSHOT_PROTECTION] = enabled }
    }

    suspend fun setHideSensitivePreviews(enabled: Boolean) {
        context.tygramDataStore.edit { it[Keys.HIDE_SENSITIVE_PREVIEWS] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.tygramDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setFeedNotificationsEnabled(enabled: Boolean) {
        context.tygramDataStore.edit { it[Keys.FEED_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setNotificationProfile(profile: String) {
        context.tygramDataStore.edit { it[Keys.NOTIFICATION_PROFILE] = profile }
    }

    suspend fun setAiEnabled(enabled: Boolean) {
        context.tygramDataStore.edit { it[Keys.AI_ENABLED] = enabled }
    }

    suspend fun setAiConsentGranted(granted: Boolean) {
        context.tygramDataStore.edit { it[Keys.AI_CONSENT_GRANTED] = granted }
    }

    suspend fun setFeedSortMode(mode: String) {
        context.tygramDataStore.edit { it[Keys.FEED_SORT_MODE] = mode }
    }

    suspend fun setFeedExcludeMuted(exclude: Boolean) {
        context.tygramDataStore.edit { it[Keys.FEED_EXCLUDE_MUTED] = exclude }
    }

    suspend fun toggleMutedKeyword(keyword: String, add: Boolean) {
        val clean = keyword.trim().lowercase()
        if (clean.isEmpty()) return
        context.tygramDataStore.edit { prefs ->
            val current = prefs[Keys.FEED_MUTED_KEYWORDS] ?: emptySet()
            prefs[Keys.FEED_MUTED_KEYWORDS] = if (add) current + clean else current - clean
        }
    }

    suspend fun toggleHiddenChannel(channelHandle: String, hide: Boolean) {
        context.tygramDataStore.edit { prefs ->
            val current = prefs[Keys.FEED_HIDDEN_CHANNELS] ?: emptySet()
            prefs[Keys.FEED_HIDDEN_CHANNELS] = if (hide) current + channelHandle else current - channelHandle
        }
    }

    suspend fun togglePrioritizedChannel(channelHandle: String, prioritize: Boolean) {
        context.tygramDataStore.edit { prefs ->
            val current = prefs[Keys.FEED_PRIORITIZED_CHANNELS] ?: emptySet()
            prefs[Keys.FEED_PRIORITIZED_CHANNELS] = if (prioritize) current + channelHandle else current - channelHandle
        }
    }

    suspend fun setLanguageLabel(lang: String) {
        context.tygramDataStore.edit { it[Keys.LANGUAGE_LABEL] = lang }
    }

    suspend fun setChatWallpaperStyle(style: String) {
        context.tygramDataStore.edit { it[Keys.CHAT_WALLPAPER_STYLE] = style }
    }

    suspend fun clearAll() {
        context.tygramDataStore.edit { it.clear() }
    }
}
