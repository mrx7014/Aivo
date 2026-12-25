package com.mrx7014.aivo.ui.screens.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrx7014.aivo.data.repository.MemoryRepository
import com.mrx7014.aivo.domain.model.MemoryEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MemoryViewModel @Inject constructor(
    private val memoryRepository: MemoryRepository
) : ViewModel() {

    val memories: StateFlow<List<MemoryEntry>> = memoryRepository.observeMemories()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun saveMemory(id: String? = null, content: String, category: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            memoryRepository.saveMemory(id = id, content = content, category = category)
        }
    }

    fun toggleEnabled(entry: MemoryEntry, enabled: Boolean) {
        viewModelScope.launch {
            memoryRepository.setEnabled(entry, enabled)
        }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch {
            memoryRepository.deleteMemory(id)
        }
    }
}
