package com.mrx7014.aivo.ui.screens.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrx7014.aivo.data.repository.SavedBookmark
import com.mrx7014.aivo.data.repository.SavedBookmarkKind
import com.mrx7014.aivo.data.repository.SavedBookmarkRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SavedLibraryFilter {
    ALL,
    REPLIES,
    CODE
}

data class SavedLibraryUiState(
    val isLoaded: Boolean = false,
    val bookmarks: List<SavedBookmark> = emptyList(),
    val filter: SavedLibraryFilter = SavedLibraryFilter.ALL,
    val searchQuery: String = ""
)

@HiltViewModel
class SavedLibraryViewModel @Inject constructor(
    private val bookmarkRepository: SavedBookmarkRepository
) : ViewModel() {

    private val filterFlow = MutableStateFlow(SavedLibraryFilter.ALL)
    private val queryFlow = MutableStateFlow("")

    val uiState: StateFlow<SavedLibraryUiState> = combine(
        bookmarkRepository.observeAll(),
        filterFlow,
        queryFlow
    ) { all, filter, query ->
        val clean = query.trim()
        val filtered = all.filter { item ->
            val matchesKind = when (filter) {
                SavedLibraryFilter.ALL -> true
                SavedLibraryFilter.REPLIES -> item.kind == SavedBookmarkKind.REPLY
                SavedLibraryFilter.CODE -> item.kind == SavedBookmarkKind.CODE_BLOCK
            }
            val matchesQuery = clean.isEmpty() ||
                item.title.contains(clean, ignoreCase = true) ||
                item.content.contains(clean, ignoreCase = true) ||
                item.conversationTitle.contains(clean, ignoreCase = true) ||
                item.codeLanguage.contains(clean, ignoreCase = true)
            matchesKind && matchesQuery
        }
        SavedLibraryUiState(
            isLoaded = true,
            bookmarks = filtered,
            filter = filter,
            searchQuery = query
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SavedLibraryUiState()
    )

    fun selectFilter(filter: SavedLibraryFilter) {
        filterFlow.value = filter
    }

    fun updateSearchQuery(query: String) {
        queryFlow.value = query
    }

    fun deleteBookmark(id: String) {
        viewModelScope.launch {
            bookmarkRepository.deleteBookmark(id)
        }
    }

    fun restoreBookmark(bookmark: SavedBookmark) {
        viewModelScope.launch {
            bookmarkRepository.restoreBookmark(bookmark)
        }
    }
}
