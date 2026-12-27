package com.mrx7014.aivo.ui.screens.settings

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrx7014.aivo.core.backup.BackupImportSummary
import com.mrx7014.aivo.core.backup.EncryptedBackupManager
import com.mrx7014.aivo.core.icons.AppIconManager
import com.mrx7014.aivo.core.preferences.AppColorPalette
import com.mrx7014.aivo.core.preferences.AppIconVariant
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.core.preferences.SearchApiProvider
import com.mrx7014.aivo.core.preferences.ThemeMode
import com.mrx7014.aivo.core.preferences.UserSettings
import com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
import com.mrx7014.aivo.data.remote.DiscoveredLocalServer
import com.mrx7014.aivo.data.remote.EndpointTestResult
import com.mrx7014.aivo.data.remote.EndpointTester
import com.mrx7014.aivo.data.remote.LocalNetworkScanner
import com.mrx7014.aivo.data.repository.ProviderRepository
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.ProviderPreset
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val providers: List<ProviderConfig> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val checkingProviderIds: Set<String> = emptySet(),
    val discoveredServers: List<DiscoveredLocalServer> = emptyList(),
    val isScanningLan: Boolean = false,
    val hasScannedLan: Boolean = false,
    val statusMessage: String? = null
)

private data class LanScanState(
    val servers: List<DiscoveredLocalServer> = emptyList(),
    val isScanning: Boolean = false,
    val hasScanned: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val providerRepository: ProviderRepository,
    private val endpointTester: EndpointTester,
    private val backupManager: EncryptedBackupManager,
    private val localNetworkScanner: LocalNetworkScanner,
    private val preferences: AppPreferences
) : ViewModel() {

    private val checkingIds = MutableStateFlow<Set<String>>(emptySet())
    private val lanState = MutableStateFlow(LanScanState())
    private val statusMsg = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        providerRepository.observeProviders(),
        preferences.settingsFlow,
        checkingIds,
        lanState,
        statusMsg
    ) { providers, settings, checking, lan, msg ->
        SettingsUiState(
            providers = providers,
            settings = settings,
            checkingProviderIds = checking,
            discoveredServers = lan.servers,
            isScanningLan = lan.isScanning,
            hasScannedLan = lan.hasScanned,
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun scanLocalNetwork() {
        if (lanState.value.isScanning) return
        viewModelScope.launch {
            lanState.update { it.copy(isScanning = true) }
            try {
                val found = localNetworkScanner.scan()
                lanState.value = LanScanState(servers = found, isScanning = false, hasScanned = true)
            } catch (_: Exception) {
                lanState.update { it.copy(isScanning = false, hasScanned = true) }
            }
        }
    }

    fun exportEncryptedBackup(passphrase: String, onResult: (Result<ByteArray>) -> Unit) {
        viewModelScope.launch {
            onResult(backupManager.exportEncrypted(passphrase))
        }
    }

    fun importEncryptedBackup(bytes: ByteArray, passphrase: String, onResult: (Result<BackupImportSummary>) -> Unit) {
        viewModelScope.launch {
            onResult(backupManager.importEncrypted(bytes, passphrase))
        }
    }

    fun setUncensoredBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setUncensoredBiometricEnabled(enabled) }
    }

    fun setUncensoredAutoLockOnBackground(enabled: Boolean) {
        viewModelScope.launch { preferences.setUncensoredAutoLockOnBackground(enabled) }
    }

    fun testProviderConnection(
        existingProviderId: String?,
        preset: ProviderPreset,
        rawUrl: String,
        modelId: String,
        apiKeyInput: String,
        apiKeyTouched: Boolean,
        customName: String,
        onResult: (EndpointTestResult) -> Unit
    ) {
        viewModelScope.launch {
            val effectiveKey = if (!apiKeyTouched && existingProviderId != null) {
                providerRepository.getProviderWithSecret(existingProviderId)?.apiKey.orEmpty()
            } else {
                apiKeyInput
            }
            val result = endpointTester.testEndpoint(
                preset = preset,
                rawUrl = rawUrl,
                modelId = modelId,
                apiKey = effectiveKey,
                customName = customName
            )
            onResult(result)
        }
    }

    fun saveProvider(
        id: String?,
        name: String,
        preset: ProviderPreset,
        baseUrl: String,
        newApiKey: String?,
        defaultModel: String,
        fallbackEnabled: Boolean,
        priority: Int,
        setAsActive: Boolean
    ) {
        viewModelScope.launch {
            var resolvedBase = baseUrl.trim()
            var resolvedModel = defaultModel.trim()
            var resolvedName = name.trim()

            // Support all Hugging Face URLs (Spaces, Blogs, .hf.space, Model Repos) in Normal Mode too
            val parsed = HuggingFaceUrlParser.parse(resolvedBase, resolvedName, resolvedModel)
            if (parsed != null && (parsed.needsLiveDiscovery || preset == ProviderPreset.HUGGINGFACE)) {
                val (live, _) = if (parsed.needsLiveDiscovery) {
                    endpointTester.resolveInputLive(
                        rawUrl = resolvedBase,
                        customName = resolvedName,
                        customModelId = resolvedModel,
                        apiKey = newApiKey.orEmpty()
                    )
                } else {
                    parsed to emptyList()
                }
                val finalParsed = live ?: parsed
                resolvedBase = finalParsed.baseUrl
                if (resolvedModel.isBlank()) resolvedModel = finalParsed.suggestedModelId
                if (resolvedName.isBlank()) resolvedName = finalParsed.suggestedName
            }

            providerRepository.saveProvider(
                id = id,
                name = resolvedName,
                preset = preset,
                baseUrl = resolvedBase,
                newApiKey = newApiKey,
                defaultModel = resolvedModel,
                fallbackEnabled = fallbackEnabled,
                priority = priority,
                setAsActive = setAsActive
            )
        }
    }

    fun deleteProvider(id: String) {
        viewModelScope.launch {
            providerRepository.deleteProvider(id)
        }
    }

    fun setActiveProvider(id: String) {
        viewModelScope.launch {
            providerRepository.setActiveProvider(id)
        }
    }

    fun checkProviderHealth(id: String) {
        viewModelScope.launch {
            checkingIds.update { it + id }
            try {
                providerRepository.checkHealth(id)
            } finally {
                checkingIds.update { it - id }
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferences.setDynamicColor(enabled) }
    }

    fun setColorPalette(palette: AppColorPalette) {
        viewModelScope.launch { preferences.setColorPalette(palette) }
    }

    fun setAppIcon(context: Context, variant: AppIconVariant) {
        viewModelScope.launch {
            preferences.setAppIcon(variant)
            AppIconManager.applyIcon(context.applicationContext, variant)
        }
    }

    fun setFloatingNavBar(enabled: Boolean) {
        viewModelScope.launch { preferences.setFloatingNavBar(enabled) }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch { preferences.setFontScale(scale) }
    }

    fun setDpiScale(scale: Float) {
        viewModelScope.launch { preferences.setDpiScale(scale) }
    }

    fun setAppLanguage(languageTag: String) {
        viewModelScope.launch {
            preferences.setAppLanguage(languageTag)
            val locales = if (languageTag == "system") {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(languageTag)
            }
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }

    fun setVoiceLanguage(language: String) {
        viewModelScope.launch { preferences.setVoiceLanguage(language) }
    }

    fun setAutoSpeakReplies(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoSpeakReplies(enabled) }
    }

    fun saveSearchConfig(
        provider: SearchApiProvider,
        customUrl: String,
        newApiKey: String?
    ) {
        viewModelScope.launch {
            preferences.setSearchConfig(provider, customUrl, newApiKey)
        }
    }

    fun setUncensoredPassword(
        password: String,
        question: com.mrx7014.aivo.core.crypto.SecurityQuestion,
        answer: String
    ) {
        viewModelScope.launch {
            preferences.setUncensoredPassword(password, question, answer)
        }
    }

    fun verifyUncensoredPassword(candidate: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(preferences.verifyUncensoredPassword(candidate))
        }
    }

    fun resetUncensoredPasswordWithAnswer(
        answer: String,
        newPassword: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            onResult(preferences.resetUncensoredPasswordWithAnswer(answer, newPassword))
        }
    }

    fun clearUncensoredPassword() {
        viewModelScope.launch {
            preferences.clearUncensoredPassword()
        }
    }

    fun clearStatusMessage() {
        statusMsg.value = null
    }
}
