package com.example.vit_dating.feature.matches

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.domain.model.MatchSummary
import com.example.vit_dating.domain.repository.DiscoveryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MatchesUiState(
    val searchQuery: String = "",
    val newMatches: List<MatchSummary> = emptyList(),
    val conversations: List<MatchSummary> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isEmpty: Boolean = true
)

class MatchesViewModel(
    private val discoveryRepository: DiscoveryRepository
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val isLoading = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<MatchesUiState> = combine(
        discoveryRepository.matches,
        query,
        isLoading,
        errorMessage
    ) { allMatches, search, loading, error ->
        val trimmed = search.trim().lowercase()
        val filtered = if (trimmed.isEmpty()) {
            allMatches
        } else {
            allMatches.filter {
                it.otherName.lowercase().contains(trimmed) ||
                    it.otherBranch.lowercase().contains(trimmed) ||
                    it.otherCampus.displayName.lowercase().contains(trimmed)
            }
        }
        val newOnes = filtered.filter { it.lastMessagePreview == null }
            .sortedByDescending { it.matchedAtEpochMs }
        val active = filtered.filter { it.lastMessagePreview != null }
            .sortedByDescending { it.lastMessageAtEpochMs ?: it.matchedAtEpochMs }
        MatchesUiState(
            searchQuery = search,
            newMatches = newOnes,
            conversations = active,
            isLoading = loading,
            errorMessage = error,
            isEmpty = allMatches.isEmpty()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MatchesUiState(isLoading = true)
    )

    init {
        discoveryRepository.startRealtimeSync()
        refreshMatches()
    }

    fun onSearchChanged(value: String) {
        query.value = value
    }

    fun refreshMatches() {
        if (isLoading.value) return
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null
            when (val result = discoveryRepository.loadMatches()) {
                is AppResult.Success -> {
                    errorMessage.value = null
                }
                is AppResult.Failure -> {
                    errorMessage.value = result.error.message
                }
            }
            isLoading.value = false
        }
    }

    companion object {
        fun factory(discoveryRepository: DiscoveryRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    MatchesViewModel(discoveryRepository) as T
            }
    }
}
