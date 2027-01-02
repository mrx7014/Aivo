package com.mrx7014.aivo.core.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mrx7014.aivo.core.crypto.SecretCipher
import com.mrx7014.aivo.core.crypto.SecurityQuestion
import com.mrx7014.aivo.core.crypto.UncensoredPasswordHasher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class RecentModelEntry(
    val providerId: String,
    val modelId: String,
    val lastUsedAt: Long = System.currentTimeMillis()
)

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED
}

enum class AppColorPalette {
    TEAL,
    VIOLET,
    CORAL,
    AMBER,
    EMERALD,
    COBALT
}

enum class AppIconVariant(val aliasClassName: String) {
    DEFAULT("com.mrx7014.aivo.MainActivityDefault"),
    NEO_SPARK("com.mrx7014.aivo.MainActivityNeo"),
    OBSIDIAN("com.mrx7014.aivo.MainActivityObsidian"),
    SOLAR_CORAL("com.mrx7014.aivo.MainActivityCoral"),
    EMERALD_PULSE("com.mrx7014.aivo.MainActivityEmerald"),
    ARCTIC_PRISM("com.mrx7014.aivo.MainActivityArctic"),
    GOLDEN_AURA("com.mrx7014.aivo.MainActivityGolden"),
    CRIMSON_EYE("com.mrx7014.aivo.MainActivityCrimson"),
    XORTRON_CREST("com.mrx7014.aivo.MainActivityXortron")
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
    val colorPalette: AppColorPalette = AppColorPalette.TEAL,
    val appIcon: AppIconVariant = AppIconVariant.DEFAULT,
    val floatingNavBar: Boolean = false,
    val fontScale: Float = 1.0f,
    val dpiScale: Float = 1.0f,
    val appLanguage: String = "system",
    val activeProviderId: String? = null,
    val activePersonaId: String? = null,
    val voiceLanguage: String = "auto",
    val voiceEngineComponent: String = "",
    val autoSpeakReplies: Boolean = false,
    val searchApiProvider: SearchApiProvider = SearchApiProvider.NONE,
    val searchCustomUrl: String = "",
    val hasSearchApiKey: Boolean = false,
    val uncensoredMode: Boolean = false,
    val uncensoredWebSearch: Boolean = false,
    val uncensoredSanitizePii: Boolean = true,
    val chatWebSearchEnabled: Boolean = false,
    val chatThinkingEnabled: Boolean = false,
    val uncensoredModels: List<UncensoredModel> = UncensoredModelsDefaults.DEFAULT_LIST,
    val activeUncensoredModelId: String = UncensoredModelsDefaults.XORTRON_ID,
    val hasUncensoredPassword: Boolean = false,
    val uncensoredRecoveryQuestionId: String? = null,
    val uncensoredBiometricEnabled: Boolean = false,
    val uncensoredAutoLockOnBackground: Boolean = true,
    val hasPlayedDarkBootIntro: Boolean = false,
    val followUpSuggestionsEnabled: Boolean = false,
    val promptTemplates: List<PromptTemplate> = PromptTemplatesDefaults.DEFAULT_LIST,
    val recentModels: List<RecentModelEntry> = emptyList()
) {
    val activeUncensoredModel: UncensoredModel
        get() = uncensoredModels.firstOrNull { it.id == activeUncensoredModelId }
            ?: uncensoredModels.firstOrNull()
            ?: UncensoredModelsDefaults.XORTRON
}

@Singleton
class AppPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val secretCipher: SecretCipher
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val COLOR_PALETTE = stringPreferencesKey("color_palette")
        val APP_ICON = stringPreferencesKey("app_icon")
        val FLOATING_NAV_BAR = booleanPreferencesKey("floating_nav_bar")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val DPI_SCALE = floatPreferencesKey("dpi_scale")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val ACTIVE_PROVIDER_ID = stringPreferencesKey("active_provider_id")
        val ACTIVE_PERSONA_ID = stringPreferencesKey("active_persona_id")
        val VOICE_LANGUAGE = stringPreferencesKey("voice_language")
        val VOICE_ENGINE_COMPONENT = stringPreferencesKey("voice_engine_component")
        val AUTO_SPEAK_REPLIES = booleanPreferencesKey("auto_speak_replies")
        val SEARCH_API_PROVIDER = stringPreferencesKey("search_api_provider")
        val SEARCH_CUSTOM_URL = stringPreferencesKey("search_custom_url")
        val SEARCH_API_KEY_ENC = stringPreferencesKey("search_api_key_enc")
        val UNCENSORED_MODE = booleanPreferencesKey("uncensored_mode")
        val UNCENSORED_WEB_SEARCH = booleanPreferencesKey("uncensored_web_search")
        val UNCENSORED_SANITIZE_PII = booleanPreferencesKey("uncensored_sanitize_pii")
        val CHAT_WEB_SEARCH_ENABLED = booleanPreferencesKey("chat_web_search_enabled")
        val CHAT_THINKING_ENABLED = booleanPreferencesKey("chat_thinking_enabled")
        val UNCENSORED_MODELS_JSON = stringPreferencesKey("uncensored_models_json")
        val ACTIVE_UNCENSORED_MODEL_ID = stringPreferencesKey("active_uncensored_model_id")
        val UNCENSORED_PASS_HASH = stringPreferencesKey("uncensored_pass_hash")
        val UNCENSORED_PASS_SALT = stringPreferencesKey("uncensored_pass_salt")
        val UNCENSORED_RECOVERY_Q_ID = stringPreferencesKey("uncensored_recovery_q_id")
        val UNCENSORED_RECOVERY_A_HASH = stringPreferencesKey("uncensored_recovery_a_hash")
        val UNCENSORED_RECOVERY_A_SALT = stringPreferencesKey("uncensored_recovery_a_salt")
        val UNCENSORED_BIOMETRIC_ENABLED = booleanPreferencesKey("uncensored_biometric_enabled")
        val UNCENSORED_AUTO_LOCK_BG = booleanPreferencesKey("uncensored_auto_lock_bg")
        val HAS_PLAYED_DARK_BOOT_INTRO = booleanPreferencesKey("has_played_dark_boot_intro")
        val FOLLOW_UP_SUGGESTIONS_ENABLED = booleanPreferencesKey("follow_up_suggestions_enabled")
        val PROMPT_TEMPLATES_JSON = stringPreferencesKey("prompt_templates_json")
        val RECENT_MODELS_JSON = stringPreferencesKey("recent_models_json")
    }

    private fun decodeUncensoredModels(raw: String?): List<UncensoredModel> {
        if (raw.isNullOrBlank()) return UncensoredModelsDefaults.DEFAULT_LIST
        val parsed = runCatching { json.decodeFromString<List<UncensoredModel>>(raw) }.getOrNull()
        return if (parsed.isNullOrEmpty()) UncensoredModelsDefaults.DEFAULT_LIST else parsed
    }

    private fun decodePromptTemplates(raw: String?): List<PromptTemplate> {
        if (raw.isNullOrBlank()) return PromptTemplatesDefaults.DEFAULT_LIST
        val custom = runCatching { json.decodeFromString<List<PromptTemplate>>(raw) }.getOrNull().orEmpty()
        return PromptTemplatesDefaults.DEFAULT_LIST + custom.filterNot { it.isBuiltIn }
    }

    private fun decodeRecentModels(raw: String?): List<RecentModelEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<RecentModelEntry>>(raw) }.getOrDefault(emptyList())
    }

    val settingsFlow: Flow<UserSettings> = dataStore.data.map { prefs ->
        val models = decodeUncensoredModels(prefs[Keys.UNCENSORED_MODELS_JSON])
        val savedActiveId = prefs[Keys.ACTIVE_UNCENSORED_MODEL_ID]
        val resolvedActiveId = savedActiveId?.takeIf { id -> models.any { it.id == id } }
            ?: models.first().id
        val hasPassword = !prefs[Keys.UNCENSORED_PASS_HASH].isNullOrBlank() &&
            !prefs[Keys.UNCENSORED_PASS_SALT].isNullOrBlank()
        val templates = decodePromptTemplates(prefs[Keys.PROMPT_TEMPLATES_JSON])
        val recentModels = decodeRecentModels(prefs[Keys.RECENT_MODELS_JSON])

        UserSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrDefault(ThemeMode.SYSTEM)
            } ?: ThemeMode.SYSTEM,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            colorPalette = prefs[Keys.COLOR_PALETTE]?.let {
                runCatching { AppColorPalette.valueOf(it) }.getOrDefault(AppColorPalette.TEAL)
            } ?: AppColorPalette.TEAL,
            appIcon = prefs[Keys.APP_ICON]?.let {
                runCatching { AppIconVariant.valueOf(it) }.getOrDefault(AppIconVariant.DEFAULT)
            } ?: AppIconVariant.DEFAULT,
            floatingNavBar = prefs[Keys.FLOATING_NAV_BAR] ?: false,
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.80f, 1.50f),
            dpiScale = (prefs[Keys.DPI_SCALE] ?: 1.0f).coerceIn(0.75f, 1.30f),
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "system",
            activeProviderId = prefs[Keys.ACTIVE_PROVIDER_ID],
            activePersonaId = prefs[Keys.ACTIVE_PERSONA_ID],
            voiceLanguage = prefs[Keys.VOICE_LANGUAGE] ?: "auto",
            voiceEngineComponent = prefs[Keys.VOICE_ENGINE_COMPONENT] ?: "",
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK_REPLIES] ?: false,
            searchApiProvider = prefs[Keys.SEARCH_API_PROVIDER]?.let {
                runCatching { SearchApiProvider.valueOf(it) }.getOrDefault(SearchApiProvider.NONE)
            } ?: SearchApiProvider.NONE,
            searchCustomUrl = prefs[Keys.SEARCH_CUSTOM_URL] ?: "",
            hasSearchApiKey = !prefs[Keys.SEARCH_API_KEY_ENC].isNullOrEmpty(),
            uncensoredMode = prefs[Keys.UNCENSORED_MODE] ?: false,
            uncensoredWebSearch = prefs[Keys.UNCENSORED_WEB_SEARCH] ?: false,
            uncensoredSanitizePii = prefs[Keys.UNCENSORED_SANITIZE_PII] ?: true,
            chatWebSearchEnabled = prefs[Keys.CHAT_WEB_SEARCH_ENABLED] ?: false,
            chatThinkingEnabled = prefs[Keys.CHAT_THINKING_ENABLED] ?: false,
            uncensoredModels = models,
            activeUncensoredModelId = resolvedActiveId,
            hasUncensoredPassword = hasPassword,
            uncensoredRecoveryQuestionId = if (hasPassword) prefs[Keys.UNCENSORED_RECOVERY_Q_ID] else null,
            uncensoredBiometricEnabled = hasPassword && (prefs[Keys.UNCENSORED_BIOMETRIC_ENABLED] ?: false),
            uncensoredAutoLockOnBackground = prefs[Keys.UNCENSORED_AUTO_LOCK_BG] ?: true,
            hasPlayedDarkBootIntro = prefs[Keys.HAS_PLAYED_DARK_BOOT_INTRO] ?: false,
            followUpSuggestionsEnabled = prefs[Keys.FOLLOW_UP_SUGGESTIONS_ENABLED] ?: false,
            promptTemplates = templates,
            recentModels = recentModels
        )
    }

    suspend fun setFollowUpSuggestionsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.FOLLOW_UP_SUGGESTIONS_ENABLED] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setColorPalette(palette: AppColorPalette) {
        dataStore.edit {
            it[Keys.COLOR_PALETTE] = palette.name
            it[Keys.DYNAMIC_COLOR] = false
        }
    }

    suspend fun setAppIcon(variant: AppIconVariant) {
        dataStore.edit { it[Keys.APP_ICON] = variant.name }
    }

    suspend fun setFloatingNavBar(enabled: Boolean) {
        dataStore.edit { it[Keys.FLOATING_NAV_BAR] = enabled }
    }

    suspend fun setFontScale(scale: Float) {
        dataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.80f, 1.50f) }
    }

    suspend fun setDpiScale(scale: Float) {
        dataStore.edit { it[Keys.DPI_SCALE] = scale.coerceIn(0.75f, 1.30f) }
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

    suspend fun setVoiceEngineComponent(component: String) {
        dataStore.edit { it[Keys.VOICE_ENGINE_COMPONENT] = component.trim() }
    }

    suspend fun setHasPlayedDarkBootIntro(played: Boolean) {
        dataStore.edit { it[Keys.HAS_PLAYED_DARK_BOOT_INTRO] = played }
    }

    suspend fun setAutoSpeakReplies(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_SPEAK_REPLIES] = enabled }
    }

    suspend fun setUncensoredMode(enabled: Boolean) {
        dataStore.edit { it[Keys.UNCENSORED_MODE] = enabled }
    }

    suspend fun activateUncensoredModel(modelId: String) {
        dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_UNCENSORED_MODEL_ID] = modelId
            prefs[Keys.UNCENSORED_MODE] = true
        }
    }

    suspend fun setChatWebSearchEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.CHAT_WEB_SEARCH_ENABLED] = enabled }
    }

    suspend fun setChatThinkingEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.CHAT_THINKING_ENABLED] = enabled }
    }

    suspend fun addUncensoredModel(
        name: String,
        rawUrl: String,
        logoUrl: String = "",
        providerPreset: com.mrx7014.aivo.domain.model.ProviderPreset = com.mrx7014.aivo.domain.model.ProviderPreset.HUGGINGFACE,
        modelId: String = "",
        rawApiKey: String = "",
        endpointUrlOverride: String? = null,
        apiModeOverride: String? = null,
        descriptionOverride: String? = null
    ): UncensoredModel? {
        val effectiveUrl = rawUrl.trim().ifBlank { providerPreset.defaultBaseUrl }
        val parsed = HuggingFaceUrlParser.parse(effectiveUrl, name, modelId) ?: return null
        val encryptedKey = if (rawApiKey.trim().isNotEmpty()) secretCipher.encrypt(rawApiKey.trim()) else ""
        val resolvedMode = apiModeOverride ?: if (providerPreset != com.mrx7014.aivo.domain.model.ProviderPreset.HUGGINGFACE) {
            UncensoredApiMode.OPENAI
        } else {
            parsed.apiMode
        }
        val created = UncensoredModel(
            id = "dark-${UUID.randomUUID()}",
            name = parsed.suggestedName,
            sourceUrl = parsed.sourceUrl,
            endpointUrl = endpointUrlOverride?.takeIf { it.isNotBlank() } ?: parsed.endpointUrl,
            logoUrl = logoUrl.trim(),
            description = descriptionOverride?.takeIf { it.isNotBlank() } ?: parsed.description,
            isBuiltIn = false,
            providerPresetName = providerPreset.name,
            modelId = modelId.trim().ifBlank { parsed.suggestedModelId },
            apiMode = resolvedMode,
            encryptedApiKey = encryptedKey
        )
        dataStore.edit { prefs ->
            val current = decodeUncensoredModels(prefs[Keys.UNCENSORED_MODELS_JSON])
            prefs[Keys.UNCENSORED_MODELS_JSON] = json.encodeToString(current + created)
        }
        return created
    }

    suspend fun updateUncensoredModel(
        modelIdKey: String,
        newName: String,
        rawUrl: String,
        logoUrl: String,
        providerPreset: com.mrx7014.aivo.domain.model.ProviderPreset = com.mrx7014.aivo.domain.model.ProviderPreset.HUGGINGFACE,
        modelId: String = "",
        newApiKey: String? = null,
        endpointUrlOverride: String? = null,
        apiModeOverride: String? = null,
        descriptionOverride: String? = null
    ): Boolean {
        val effectiveUrl = rawUrl.trim().ifBlank { providerPreset.defaultBaseUrl }
        val parsed = HuggingFaceUrlParser.parse(effectiveUrl, newName, modelId) ?: return false
        val newEncryptedKey = when {
            newApiKey == null -> null
            newApiKey.isBlank() -> ""
            else -> secretCipher.encrypt(newApiKey.trim())
        }
        dataStore.edit { prefs ->
            val current = decodeUncensoredModels(prefs[Keys.UNCENSORED_MODELS_JSON])
            val updated = current.map { existing ->
                if (existing.id == modelIdKey) {
                    val resolvedMode = apiModeOverride
                        ?: if (existing.isBuiltIn && parsed.sourceUrl == UncensoredModelsDefaults.XORTRON.sourceUrl) {
                            UncensoredApiMode.DARKLINK
                        } else if (providerPreset != com.mrx7014.aivo.domain.model.ProviderPreset.HUGGINGFACE) {
                            UncensoredApiMode.OPENAI
                        } else {
                            parsed.apiMode
                        }
                    existing.copy(
                        name = parsed.suggestedName,
                        sourceUrl = parsed.sourceUrl,
                        endpointUrl = endpointUrlOverride?.takeIf { it.isNotBlank() } ?: parsed.endpointUrl,
                        logoUrl = logoUrl.trim(),
                        providerPresetName = providerPreset.name,
                        modelId = modelId.trim().ifBlank { parsed.suggestedModelId },
                        apiMode = resolvedMode,
                        encryptedApiKey = newEncryptedKey ?: existing.encryptedApiKey,
                        description = descriptionOverride?.takeIf { it.isNotBlank() }
                            ?: if (existing.isBuiltIn && parsed.sourceUrl == UncensoredModelsDefaults.XORTRON.sourceUrl) {
                                UncensoredModelsDefaults.XORTRON.description
                            } else {
                                parsed.description
                            }
                    )
                } else {
                    existing
                }
            }
            prefs[Keys.UNCENSORED_MODELS_JSON] = json.encodeToString(updated)
        }
        return true
    }

    fun decryptUncensoredApiKey(model: UncensoredModel): String =
        if (model.encryptedApiKey.isBlank()) "" else runCatching { secretCipher.decrypt(model.encryptedApiKey) }.getOrDefault("")

    suspend fun deleteUncensoredModel(modelId: String) {
        if (modelId == UncensoredModelsDefaults.XORTRON_ID) return
        dataStore.edit { prefs ->
            val current = decodeUncensoredModels(prefs[Keys.UNCENSORED_MODELS_JSON])
            val remaining = current.filterNot { it.id == modelId }.ifEmpty { UncensoredModelsDefaults.DEFAULT_LIST }
            prefs[Keys.UNCENSORED_MODELS_JSON] = json.encodeToString(remaining)
            if (prefs[Keys.ACTIVE_UNCENSORED_MODEL_ID] == modelId) {
                prefs[Keys.ACTIVE_UNCENSORED_MODEL_ID] = remaining.first().id
            }
        }
    }

    suspend fun resetBuiltInXortron() {
        dataStore.edit { prefs ->
            val current = decodeUncensoredModels(prefs[Keys.UNCENSORED_MODELS_JSON])
            val updated = current.map {
                if (it.id == UncensoredModelsDefaults.XORTRON_ID) UncensoredModelsDefaults.XORTRON else it
            }
            prefs[Keys.UNCENSORED_MODELS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun setUncensoredWebSearch(enabled: Boolean) {
        dataStore.edit { it[Keys.UNCENSORED_WEB_SEARCH] = enabled }
    }

    suspend fun setUncensoredSanitizePii(enabled: Boolean) {
        dataStore.edit { it[Keys.UNCENSORED_SANITIZE_PII] = enabled }
    }

    suspend fun setUncensoredPassword(password: String, question: SecurityQuestion, answer: String) {
        val passHash = UncensoredPasswordHasher.hashPassword(password)
        val answerHash = UncensoredPasswordHasher.hashAnswer(answer)
        dataStore.edit { prefs ->
            prefs[Keys.UNCENSORED_PASS_HASH] = passHash.hashBase64
            prefs[Keys.UNCENSORED_PASS_SALT] = passHash.saltBase64
            prefs[Keys.UNCENSORED_RECOVERY_Q_ID] = question.id
            prefs[Keys.UNCENSORED_RECOVERY_A_HASH] = answerHash.hashBase64
            prefs[Keys.UNCENSORED_RECOVERY_A_SALT] = answerHash.saltBase64
        }
    }

    suspend fun verifyUncensoredPassword(candidate: String): Boolean {
        val prefs = dataStore.data.first()
        return UncensoredPasswordHasher.verifyPassword(
            candidate = candidate,
            storedHashBase64 = prefs[Keys.UNCENSORED_PASS_HASH].orEmpty(),
            storedSaltBase64 = prefs[Keys.UNCENSORED_PASS_SALT].orEmpty()
        )
    }

    suspend fun verifyUncensoredRecoveryAnswer(candidate: String): Boolean {
        val prefs = dataStore.data.first()
        return UncensoredPasswordHasher.verifyAnswer(
            candidate = candidate,
            storedHashBase64 = prefs[Keys.UNCENSORED_RECOVERY_A_HASH].orEmpty(),
            storedSaltBase64 = prefs[Keys.UNCENSORED_RECOVERY_A_SALT].orEmpty()
        )
    }

    suspend fun resetUncensoredPasswordWithAnswer(answer: String, newPassword: String): Boolean {
        if (!verifyUncensoredRecoveryAnswer(answer)) return false
        val newHash = UncensoredPasswordHasher.hashPassword(newPassword)
        dataStore.edit { prefs ->
            prefs[Keys.UNCENSORED_PASS_HASH] = newHash.hashBase64
            prefs[Keys.UNCENSORED_PASS_SALT] = newHash.saltBase64
        }
        return true
    }

    suspend fun clearUncensoredPassword() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.UNCENSORED_PASS_HASH)
            prefs.remove(Keys.UNCENSORED_PASS_SALT)
            prefs.remove(Keys.UNCENSORED_RECOVERY_Q_ID)
            prefs.remove(Keys.UNCENSORED_RECOVERY_A_HASH)
            prefs.remove(Keys.UNCENSORED_RECOVERY_A_SALT)
        }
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

    suspend fun setUncensoredBiometricEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.UNCENSORED_BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setUncensoredAutoLockOnBackground(enabled: Boolean) {
        dataStore.edit { it[Keys.UNCENSORED_AUTO_LOCK_BG] = enabled }
    }

    suspend fun addPromptTemplate(command: String, title: String, promptText: String) {
        val cleanCmd = PromptTemplatesDefaults.normalizeCommand(command).removePrefix("/")
        if (cleanCmd.isBlank() || promptText.isBlank()) return
        val newTpl = PromptTemplate(
            id = "tpl-${UUID.randomUUID()}",
            command = cleanCmd,
            title = title.trim().ifBlank { cleanCmd },
            titleAr = title.trim().ifBlank { cleanCmd },
            promptText = promptText.trimEnd() + "\n\n",
            isBuiltIn = false
        )
        dataStore.edit { prefs ->
            val currentCustom = runCatching {
                json.decodeFromString<List<PromptTemplate>>(prefs[Keys.PROMPT_TEMPLATES_JSON].orEmpty())
            }.getOrDefault(emptyList()).filterNot { it.isBuiltIn || it.command.equals(cleanCmd, ignoreCase = true) }
            prefs[Keys.PROMPT_TEMPLATES_JSON] = json.encodeToString(currentCustom + newTpl)
        }
    }

    suspend fun deletePromptTemplate(templateId: String) {
        dataStore.edit { prefs ->
            val currentCustom = runCatching {
                json.decodeFromString<List<PromptTemplate>>(prefs[Keys.PROMPT_TEMPLATES_JSON].orEmpty())
            }.getOrDefault(emptyList()).filterNot { it.id == templateId }
            prefs[Keys.PROMPT_TEMPLATES_JSON] = json.encodeToString(currentCustom)
        }
    }

    suspend fun recordRecentModel(providerId: String, modelId: String) {
        val cleanProvider = providerId.trim()
        val cleanModel = modelId.trim()
        if (cleanProvider.isEmpty() || cleanModel.isEmpty()) return
        dataStore.edit { prefs ->
            val current = decodeRecentModels(prefs[Keys.RECENT_MODELS_JSON])
            val updated = buildList {
                add(RecentModelEntry(providerId = cleanProvider, modelId = cleanModel, lastUsedAt = System.currentTimeMillis()))
                current.forEach { entry ->
                    if (!(entry.providerId == cleanProvider && entry.modelId.equals(cleanModel, ignoreCase = true))) {
                        add(entry)
                    }
                }
            }.take(10)
            prefs[Keys.RECENT_MODELS_JSON] = json.encodeToString(updated)
        }
    }
}
