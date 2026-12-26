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

    fun setXortronEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setUncensoredMode(enabled)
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
}
