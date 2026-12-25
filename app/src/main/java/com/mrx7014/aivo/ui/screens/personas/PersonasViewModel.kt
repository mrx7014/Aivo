package com.mrx7014.aivo.ui.screens.personas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.data.repository.ChatRepository
import com.mrx7014.aivo.data.repository.PersonaRepository
import com.mrx7014.aivo.domain.model.AllowedTool
import com.mrx7014.aivo.domain.model.Persona
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PersonasUiState(
    val personas: List<Persona> = emptyList(),
    val activePersonaId: String? = null
)

@HiltViewModel
class PersonasViewModel @Inject constructor(
    private val personaRepository: PersonaRepository,
    private val chatRepository: ChatRepository,
    private val preferences: AppPreferences
) : ViewModel() {

    init {
        viewModelScope.launch {
            personaRepository.ensureDefaultPersonas()
        }
    }

    val uiState: StateFlow<PersonasUiState> = combine(
        personaRepository.observePersonas(),
        preferences.settingsFlow
    ) { personas, settings ->
        PersonasUiState(
            personas = personas,
            activePersonaId = settings.activePersonaId ?: personas.firstOrNull { it.isDefault }?.id
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PersonasUiState()
    )

    fun setActivePersona(personaId: String, activeConversationId: String? = null) {
        viewModelScope.launch {
            personaRepository.setActivePersona(personaId)
            if (activeConversationId != null) {
                chatRepository.updatePersona(activeConversationId, personaId)
            }
        }
    }

    fun savePersona(
        id: String?,
        name: String,
        avatar: String,
        identity: String,
        userInfo: String,
        abilities: String,
        allowedTools: Set<AllowedTool>,
        temperature: Float,
        setAsActive: Boolean
    ) {
        viewModelScope.launch {
            personaRepository.savePersona(
                id = id,
                name = name,
                avatar = avatar,
                identity = identity,
                userInfo = userInfo,
                abilities = abilities,
                allowedTools = allowedTools,
                temperature = temperature,
                setAsActive = setAsActive
            )
        }
    }

    fun deletePersona(id: String) {
        viewModelScope.launch {
            personaRepository.deletePersona(id)
        }
    }
}
