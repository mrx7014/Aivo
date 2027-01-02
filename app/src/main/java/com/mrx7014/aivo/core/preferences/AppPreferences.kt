package com.mrx7014.aivo.core.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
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

const val DEFAULT_DPI_SCALE = 0.90f

enum class UiComplexityMode {
    SIMPLE,
    ADVANCED
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val colorPalette: AppColorPalette = AppColorPalette.TEAL,
    val appIcon: AppIconVariant = AppIconVariant.DEFAULT,
    val floatingNavBar: Boolean = false,
    val fontScale: Float = 1.0f,
    val dpiScale: Float = DEFAULT_DPI_SCALE,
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
    val uiComplexityMode: UiComplexityMode = UiComplexityMode.ADVANCED,
    val hasCompletedGuidedTour: Boolean = false,
    val guidedTourMuted: Boolean = false,
    val dismissedHintIds: Set<String> = emptySet(),
    val autoUpdateCheckEnabled: Boolean = true,
    val lastUpdateCheckAt: Long = 0L,
    val lastSeenWhatsNewVersionCode: Int = 0,
    val autoBackupEnabled: Boolean = false,
    val autoBackupFolderUri: String = "",
    val autoBackupRetentionCount: Int = 4,
    val autoBackupLastRunAt: Long = 0L,
    val hasAutoBackupPassphrase: Boolean = false,
    val dataSaverEnabled: Boolean = true,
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
        val UI_COMPLEXITY_MODE = stringPreferencesKey("ui_complexity_mode")
        val HAS_COMPLETED_GUIDED_TOUR = booleanPreferencesKey("has_completed_guided_tour")
        val GUIDED_TOUR_MUTED = booleanPreferencesKey("guided_tour_muted")
        val DISMISSED_HINTS_CSV = stringPreferencesKey("dismissed_hints_csv")
        val AUTO_UPDATE_CHECK_ENABLED = booleanPreferencesKey("auto_update_check_enabled")
        val LAST_UPDATE_CHECK_AT = longPreferencesKey("last_update_check_at")
        val LAST_SEEN_WHATS_NEW_VERSION = intPreferencesKey("last_seen_whats_new_version")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_FOLDER_URI = stringPreferencesKey("auto_backup_folder_uri")
        val AUTO_BACKUP_RETENTION_COUNT = intPreferencesKey("auto_backup_retention_count")
        val AUTO_BACKUP_LAST_RUN_AT = longPreferencesKey("auto_backup_last_run_at")
        val AUTO_BACKUP_PASSPHRASE_ENC = stringPreferencesKey("auto_backup_passphrase_enc")
        val DATA_SAVER_ENABLED = booleanPreferencesKey("data_saver_enabled")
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
        val dismissedHints = prefs[Keys.DISMISSED_HINTS_CSV]
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            .orEmpty()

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
            dpiScale = (prefs[Keys.DPI_SCALE] ?: DEFAULT_DPI_SCALE).coerceIn(0.75f, 1.30f),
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
            uiComplexityMode = prefs[Keys.UI_COMPLEXITY_MODE]?.let {
                runCatching { UiComplexityMode.valueOf(it) }.getOrDefault(UiComplexityMode.ADVANCED)
            } ?: UiComplexityMode.ADVANCED,
            hasCompletedGuidedTour = prefs[Keys.HAS_COMPLETED_GUIDED_TOUR] ?: false,
            guidedTourMuted = prefs[Keys.GUIDED_TOUR_MUTED] ?: false,
            dismissedHintIds = dismissedHints,
            autoUpdateCheckEnabled = prefs[Keys.AUTO_UPDATE_CHECK_ENABLED] ?: true,
            lastUpdateCheckAt = prefs[Keys.LAST_UPDATE_CHECK_AT] ?: 0L,
            lastSeenWhatsNewVersionCode = prefs[Keys.LAST_SEEN_WHATS_NEW_VERSION] ?: 0,
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: false,
            autoBackupFolderUri = prefs[Keys.AUTO_BACKUP_FOLDER_URI].orEmpty(),
            autoBackupRetentionCount = (prefs[Keys.AUTO_BACKUP_RETENTION_COUNT] ?: 4).coerceIn(1, 20),
            autoBackupLastRunAt = prefs[Keys.AUTO_BACKUP_LAST_RUN_AT] ?: 0L,
            hasAutoBackupPassphrase = !prefs[Keys.AUTO_BACKUP_PASSPHRASE_ENC].isNullOrBlank(),
            dataSaverEnabled = prefs[Keys.DATA_SAVER_ENABLED] ?: true,
            promptTemplates = templates,
            recentModels = recentModels
        )
    }

    suspend fun setAutoUpdateCheckEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_UPDATE_CHECK_ENABLED] = enabled }
    }

    suspend fun setLastUpdateCheckAt(timestampMs: Long) {
        dataStore.edit { it[Keys.LAST_UPDATE_CHECK_AT] = timestampMs }
    }

    suspend fun setLastSeenWhatsNewVersionCode(versionCode: Int) {
        dataStore.edit { it[Keys.LAST_SEEN_WHATS_NEW_VERSION] = versionCode }
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
    }

    suspend fun setAutoBackupFolderUri(uriString: String) {
        dataStore.edit { it[Keys.AUTO_BACKUP_FOLDER_URI] = uriString.trim() }
    }

    suspend fun setAutoBackupRetentionCount(count: Int) {
        dataStore.edit { it[Keys.AUTO_BACKUP_RETENTION_COUNT] = count.coerceIn(1, 20) }
    }

    suspend fun setAutoBackupLastRunAt(timestampMs: Long) {
        dataStore.edit { it[Keys.AUTO_BACKUP_LAST_RUN_AT] = timestampMs }
    }

    suspend fun setAutoBackupPassphrase(passphrase: String) {
        dataStore.edit { prefs ->
            if (passphrase.isBlank()) {
                prefs.remove(Keys.AUTO_BACKUP_PASSPHRASE_ENC)
            } else {
                prefs[Keys.AUTO_BACKUP_PASSPHRASE_ENC] = secretCipher.encrypt(passphrase)
            }
        }
    }

    suspend fun getAutoBackupPassphrase(): String {
        val enc = dataStore.data.first()[Keys.AUTO_BACKUP_PASSPHRASE_ENC].orEmpty()
        return if (enc.isBlank()) "" else runCatching { secretCipher.decrypt(enc) }.getOrDefault("")
    }

    suspend fun setDataSaverEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.DATA_SAVER_ENABLED] = enabled }
    }

    suspend fun setUiComplexityMode(mode: UiComplexityMode) {
        dataStore.edit { it[Keys.UI_COMPLEXITY_MODE] = mode.name }
    }

    suspend fun setGuidedTourCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.HAS_COMPLETED_GUIDED_TOUR] = completed }
    }

    suspend fun setGuidedTourMuted(muted: Boolean) {
        dataStore.edit { it[Keys.GUIDED_TOUR_MUTED] = muted }
    }

    suspend fun dismissHint(hintId: String) {
        val clean = hintId.trim()
        if (clean.isEmpty()) return
        dataStore.edit { prefs ->
            val current = prefs[Keys.DISMISSED_HINTS_CSV]
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toMutableSet()
                ?: mutableSetOf()
            current.add(clean)
            prefs[Keys.DISMISSED_HINTS_CSV] = current.joinToString(",")
        }
    }

    suspend fun resetGuidedTourAndHints() {
        dataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_GUIDED_TOUR] = false
            prefs.remove(Keys.DISMISSED_HINTS_CSV)
        }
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
