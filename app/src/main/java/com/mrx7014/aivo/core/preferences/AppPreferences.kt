package com.mrx7014.aivo.core.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mrx7014.aivo.core.crypto.SecretCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED
}

enum class SearchApiProvider {
    NONE,
    TAVILY,
    BRAVE,
    SERPER,
    CUSTOM
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val appLanguage: String = "system",
    val activeProviderId: String? = null,
    val activePersonaId: String? = null,
    val voiceLanguage: String = "auto",
    val autoSpeakReplies: Boolean = false,
    val searchApiProvider: SearchApiProvider = SearchApiProvider.NONE,
    val searchCustomUrl: String = "",
    val hasSearchApiKey: Boolean = false,
    val uncensoredMode: Boolean = false,
    val uncensoredWebSearch: Boolean = false,
    val uncensoredSanitizePii: Boolean = true
)

@Singleton
class AppPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val secretCipher: SecretCipher
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val ACTIVE_PROVIDER_ID = stringPreferencesKey("active_provider_id")
        val ACTIVE_PERSONA_ID = stringPreferencesKey("active_persona_id")
        val VOICE_LANGUAGE = stringPreferencesKey("voice_language")
        val AUTO_SPEAK_REPLIES = booleanPreferencesKey("auto_speak_replies")
        val SEARCH_API_PROVIDER = stringPreferencesKey("search_api_provider")
        val SEARCH_CUSTOM_URL = stringPreferencesKey("search_custom_url")
        val SEARCH_API_KEY_ENC = stringPreferencesKey("search_api_key_enc")
        val UNCENSORED_MODE = booleanPreferencesKey("uncensored_mode")
        val UNCENSORED_WEB_SEARCH = booleanPreferencesKey("uncensored_web_search")
        val UNCENSORED_SANITIZE_PII = booleanPreferencesKey("uncensored_sanitize_pii")
    }

    val settingsFlow: Flow<UserSettings> = dataStore.data.map { prefs ->
        UserSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrDefault(ThemeMode.SYSTEM)
            } ?: ThemeMode.SYSTEM,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "system",
            activeProviderId = prefs[Keys.ACTIVE_PROVIDER_ID],
            activePersonaId = prefs[Keys.ACTIVE_PERSONA_ID],
            voiceLanguage = prefs[Keys.VOICE_LANGUAGE] ?: "auto",
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK_REPLIES] ?: false,
            searchApiProvider = prefs[Keys.SEARCH_API_PROVIDER]?.let {
                runCatching { SearchApiProvider.valueOf(it) }.getOrDefault(SearchApiProvider.NONE)
            } ?: SearchApiProvider.NONE,
            searchCustomUrl = prefs[Keys.SEARCH_CUSTOM_URL] ?: "",
            hasSearchApiKey = !prefs[Keys.SEARCH_API_KEY_ENC].isNullOrEmpty(),
            uncensoredMode = prefs[Keys.UNCENSORED_MODE] ?: false,
            uncensoredWebSearch = prefs[Keys.UNCENSORED_WEB_SEARCH] ?: false,
            uncensoredSanitizePii = prefs[Keys.UNCENSORED_SANITIZE_PII] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setAppLanguage(languageTag: String) {
        dataStore.edit { it[Keys.APP_LANGUAGE] = languageTag }
    }

    suspend fun setActiveProviderId(providerId: String?) {
        dataStore.edit {
            if (providerId == null) it.remove(Keys.ACTIVE_PROVIDER_ID)
            else it[Keys.ACTIVE_PROVIDER_ID] = providerId
        }
    }

    suspend fun setActivePersonaId(personaId: String?) {
        dataStore.edit {
            if (personaId == null) it.remove(Keys.ACTIVE_PERSONA_ID)
            else it[Keys.ACTIVE_PERSONA_ID] = personaId
        }
    }

    suspend fun setVoiceLanguage(language: String) {
        dataStore.edit { it[Keys.VOICE_LANGUAGE] = language }
    }

    suspend fun setAutoSpeakReplies(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_SPEAK_REPLIES] = enabled }
    }

    suspend fun setUncensoredMode(enabled: Boolean) {
        dataStore.edit { it[Keys.UNCENSORED_MODE] = enabled }
    }

    suspend fun setUncensoredWebSearch(enabled: Boolean) {
        dataStore.edit { it[Keys.UNCENSORED_WEB_SEARCH] = enabled }
    }

    suspend fun setUncensoredSanitizePii(enabled: Boolean) {
        dataStore.edit { it[Keys.UNCENSORED_SANITIZE_PII] = enabled }
    }

    suspend fun setSearchConfig(
        provider: SearchApiProvider,
        customUrl: String,
        newApiKey: String?
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.SEARCH_API_PROVIDER] = provider.name
            prefs[Keys.SEARCH_CUSTOM_URL] = customUrl.trim()
            if (newApiKey != null) {
                if (newApiKey.isBlank()) {
                    prefs.remove(Keys.SEARCH_API_KEY_ENC)
                } else {
                    prefs[Keys.SEARCH_API_KEY_ENC] = secretCipher.encrypt(newApiKey.trim())
                }
            }
        }
    }

    suspend fun getDecryptedSearchApiKey(): String {
        val enc = dataStore.data.first()[Keys.SEARCH_API_KEY_ENC].orEmpty()
        return if (enc.isEmpty()) "" else secretCipher.decrypt(enc)
    }
}
