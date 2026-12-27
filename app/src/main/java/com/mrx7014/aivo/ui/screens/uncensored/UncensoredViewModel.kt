package com.mrx7014.aivo.ui.screens.uncensored

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
import com.mrx7014.aivo.core.preferences.UserSettings
import com.mrx7014.aivo.data.remote.EndpointTestResult
import com.mrx7014.aivo.data.remote.EndpointTester
import com.mrx7014.aivo.data.repository.ChatRepository
import com.mrx7014.aivo.domain.model.ProviderPreset
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UncensoredViewModel @Inject constructor(
    private val preferences: AppPreferences,
    private val endpointTester: EndpointTester,
    private val chatRepository: ChatRepository
) : ViewModel() {

    val settings: StateFlow<UserSettings> = preferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings()
    )

    fun activateModel(modelId: String) {
        viewModelScope.launch {
            preferences.activateUncensoredModel(modelId)
        }
    }

    fun deactivateUncensoredMode() {
        viewModelScope.launch {
            preferences.setUncensoredMode(false)
        }
    }

    fun testModelConnection(
        preset: ProviderPreset,
        rawUrl: String,
        modelId: String,
        apiKey: String,
        customName: String,
        existingModelIdKey: String? = null,
        onResult: (EndpointTestResult) -> Unit
    ) {
        viewModelScope.launch {
            val effectiveKey = if (apiKey.isBlank() && existingModelIdKey != null) {
                val existing = settings.value.uncensoredModels.firstOrNull { it.id == existingModelIdKey }
                if (existing != null) preferences.decryptUncensoredApiKey(existing) else ""
            } else {
                apiKey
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

    fun addModel(
        name: String,
        rawUrl: String,
        logoUrl: String,
        providerPreset: ProviderPreset,
        modelId: String,
        apiKey: String,
        resolvedEndpointOverride: String? = null,
        resolvedApiModeOverride: String? = null,
        resolvedDescriptionOverride: String? = null,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val effectiveUrl = rawUrl.trim().ifBlank { providerPreset.defaultBaseUrl }
            var endpointOverride = resolvedEndpointOverride
            var apiModeOverride = resolvedApiModeOverride
            var descOverride = resolvedDescriptionOverride
            var finalModelId = modelId.trim()
            var finalName = name.trim()

            // Live-resolve HF Space or Blog links when user saves directly without clicking Test first
            val staticParsed = HuggingFaceUrlParser.parse(effectiveUrl, finalName, finalModelId)
            if (staticParsed != null && staticParsed.needsLiveDiscovery && endpointOverride.isNullOrBlank()) {
                val (resolved, _) = endpointTester.resolveInputLive(
                    rawUrl = effectiveUrl,
                    customName = finalName,
                    customModelId = finalModelId,
                    apiKey = apiKey
                )
                if (resolved != null) {
                    endpointOverride = resolved.endpointUrl
                    if (apiModeOverride.isNullOrBlank()) apiModeOverride = resolved.apiMode
                    if (descOverride.isNullOrBlank()) descOverride = resolved.description
                    if (finalModelId.isBlank()) finalModelId = resolved.suggestedModelId
                    if (finalName.isBlank()) finalName = resolved.suggestedName
                }
            }

            val created = preferences.addUncensoredModel(
                name = finalName,
                rawUrl = effectiveUrl,
                logoUrl = logoUrl,
                providerPreset = providerPreset,
                modelId = finalModelId,
                rawApiKey = apiKey,
                endpointUrlOverride = endpointOverride,
                apiModeOverride = apiModeOverride,
                descriptionOverride = descOverride
            )
            onResult(created != null)
        }
    }

    fun updateModel(
        modelIdKey: String,
        newName: String,
        rawUrl: String,
        logoUrl: String,
        providerPreset: ProviderPreset,
        modelId: String,
        newApiKey: String?,
        resolvedEndpointOverride: String? = null,
        resolvedApiModeOverride: String? = null,
        resolvedDescriptionOverride: String? = null,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val effectiveUrl = rawUrl.trim().ifBlank { providerPreset.defaultBaseUrl }
            var endpointOverride = resolvedEndpointOverride
            var apiModeOverride = resolvedApiModeOverride
            var descOverride = resolvedDescriptionOverride
            var finalModelId = modelId.trim()
            var finalName = newName.trim()

            val staticParsed = HuggingFaceUrlParser.parse(effectiveUrl, finalName, finalModelId)
            if (staticParsed != null && staticParsed.needsLiveDiscovery && endpointOverride.isNullOrBlank()) {
                val (resolved, _) = endpointTester.resolveInputLive(
                    rawUrl = effectiveUrl,
                    customName = finalName,
                    customModelId = finalModelId,
                    apiKey = newApiKey.orEmpty()
                )
                if (resolved != null) {
                    endpointOverride = resolved.endpointUrl
                    if (apiModeOverride.isNullOrBlank()) apiModeOverride = resolved.apiMode
                    if (descOverride.isNullOrBlank()) descOverride = resolved.description
                    if (finalModelId.isBlank()) finalModelId = resolved.suggestedModelId
                    if (finalName.isBlank()) finalName = resolved.suggestedName
                }
            }

            val ok = preferences.updateUncensoredModel(
                modelIdKey = modelIdKey,
                newName = finalName,
                rawUrl = effectiveUrl,
                logoUrl = logoUrl,
                providerPreset = providerPreset,
                modelId = finalModelId,
                newApiKey = newApiKey,
                endpointUrlOverride = endpointOverride,
                apiModeOverride = apiModeOverride,
                descriptionOverride = descOverride
            )
            onResult(ok)
        }
    }

    fun deleteModel(modelId: String) {
        viewModelScope.launch {
            preferences.deleteUncensoredModel(modelId)
        }
    }

    fun resetBuiltInXortron() {
        viewModelScope.launch {
            preferences.resetBuiltInXortron()
        }
    }

    fun setSanitizePiiEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setUncensoredSanitizePii(enabled)
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setUncensoredBiometricEnabled(enabled)
        }
    }

    fun setAutoLockOnBackground(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setUncensoredAutoLockOnBackground(enabled)
        }
    }

    fun wipeUncensoredChats(onResult: (Int) -> Unit) {
        viewModelScope.launch {
            val count = chatRepository.wipeUncensoredData()
            onResult(count)
        }
    }

    fun verifyPassword(candidate: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = preferences.verifyUncensoredPassword(candidate)
            onResult(ok)
        }
    }

    fun resetPasswordWithAnswer(answer: String, newPassword: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = preferences.resetUncensoredPasswordWithAnswer(answer, newPassword)
            onResult(ok)
        }
    }
}
