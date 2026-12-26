package com.mrx7014.aivo.ui.screens.uncensored

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.core.preferences.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UncensoredViewModel @Inject constructor(
    private val preferences: AppPreferences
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

    fun addModel(name: String, rawUrl: String, logoUrl: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val created = preferences.addUncensoredModel(name = name, rawUrl = rawUrl, logoUrl = logoUrl)
            onResult(created != null)
        }
    }

    fun updateModel(
        modelId: String,
        newName: String,
        rawUrl: String,
        logoUrl: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val ok = preferences.updateUncensoredModel(
                modelId = modelId,
                newName = newName,
                rawUrl = rawUrl,
                logoUrl = logoUrl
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

    fun setWebSearchEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setUncensoredWebSearch(enabled)
        }
    }

    fun setSanitizePiiEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setUncensoredSanitizePii(enabled)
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
