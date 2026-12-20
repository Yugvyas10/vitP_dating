package com.example.vit_dating.feature.discovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.domain.model.DiscoveryCandidate
import com.example.vit_dating.domain.model.DiscoveryFilters
import com.example.vit_dating.domain.model.QuotaState
import com.example.vit_dating.domain.model.ReportReason
import com.example.vit_dating.domain.model.SwipeDirection
import com.example.vit_dating.domain.repository.DiscoveryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MatchCelebration(
    val matchId: String,
    val candidate: DiscoveryCandidate
)

data class DiscoveryUiState(
    val candidates: List<DiscoveryCandidate> = emptyList(),
    val filters: DiscoveryFilters = DiscoveryFilters(),
    val quota: QuotaState = QuotaState(),
    val isLoading: Boolean = true,
    val isSwiping: Boolean = false,
    val errorMessage: String? = null,
    val limitReachedMessage: String? = null,
    val statusMessage: String? = null,
    val matchCelebration: MatchCelebration? = null,
    val selectedDetailCandidate: DiscoveryCandidate? = null,
    val showFiltersSheet: Boolean = false,
    val openPaywallRequested: Boolean = false
)

class DiscoveryViewModel(
    private val discoveryRepository: DiscoveryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DiscoveryUiState())
    val uiState: StateFlow<DiscoveryUiState> = _uiState.asStateFlow()

    init {
        loadDeck()
    }

    fun loadDeck(filters: DiscoveryFilters = _uiState.value.filters) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    filters = filters,
                    errorMessage = null,
                    limitReachedMessage = null
                )
            }
            val quotaResult = discoveryRepository.loadQuota()
            val quota = (quotaResult as? AppResult.Success)?.data ?: _uiState.value.quota

            when (val result = discoveryRepository.loadCandidates(filters)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            candidates = result.data,
                            quota = quota,
                            errorMessage = null
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            quota = quota,
                            errorMessage = result.error.message
                        )
                    }
                }
            }
        }
    }

    fun swipeTopCard(direction: SwipeDirection) {
        val current = _uiState.value
        val candidate = current.candidates.firstOrNull() ?: return
        if (current.isSwiping) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSwiping = true, errorMessage = null, statusMessage = null) }
            when (val result = discoveryRepository.recordSwipe(candidate, direction)) {
                is AppResult.Success -> {
                    val outcome = result.data
                    val remaining = current.candidates.drop(1)
                    val celebration = if (outcome.isMatch && outcome.matchId != null) {
                        MatchCelebration(
                            matchId = outcome.matchId,
                            candidate = outcome.matchedCandidate ?: candidate
                        )
                    } else {
                        null
                    }
                    _uiState.update {
                        it.copy(
                            candidates = remaining,
                            quota = outcome.quotaState,
                            isSwiping = false,
                            matchCelebration = celebration,
                            selectedDetailCandidate = if (it.selectedDetailCandidate?.id == candidate.id) null else it.selectedDetailCandidate
                        )
                    }
                }
                is AppResult.Failure -> {
                    when (result.error) {
                        is UiError.RateLimited -> {
                            _uiState.update {
                                it.copy(isSwiping = false, limitReachedMessage = result.error.message)
                            }
                        }
                        else -> {
                            _uiState.update {
                                it.copy(isSwiping = false, errorMessage = result.error.message)
                            }
                        }
                    }
                }
            }
        }
    }

    fun rewind() {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
            when (val result = discoveryRepository.rewindLastSwipe()) {
                is AppResult.Success -> {
                    val rewound = result.data
                    if (rewound != null) {
                        _uiState.update {
                            it.copy(candidates = listOf(rewound) + it.candidates)
                        }
                    } else {
                        _uiState.update { it.copy(statusMessage = "Nothing to rewind yet.") }
                    }
                }
                is AppResult.Failure -> {
                    if (result.error is UiError.Forbidden) {
                        _uiState.update { it.copy(openPaywallRequested = true) }
                    } else {
                        _uiState.update { it.copy(errorMessage = result.error.message) }
                    }
                }
            }
        }
    }

    fun blockCandidate(candidate: DiscoveryCandidate) {
        viewModelScope.launch {
            when (val result = discoveryRepository.blockUser(candidate.id)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            candidates = it.candidates.filterNot { c -> c.id == candidate.id },
                            selectedDetailCandidate = null,
                            statusMessage = "${candidate.displayName} has been blocked."
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update { it.copy(errorMessage = result.error.message) }
                }
            }
        }
    }

    fun reportCandidate(candidate: DiscoveryCandidate, reason: ReportReason, details: String = "") {
        viewModelScope.launch {
            when (val result = discoveryRepository.reportUser(candidate.id, reason, details)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            selectedDetailCandidate = null,
                            statusMessage = "Report submitted. Our team will review it."
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update { it.copy(errorMessage = result.error.message) }
                }
            }
        }
    }

    fun openFilters() = _uiState.update { it.copy(showFiltersSheet = true) }
    fun closeFilters() = _uiState.update { it.copy(showFiltersSheet = false) }
    fun applyFilters(filters: DiscoveryFilters) {
        _uiState.update { it.copy(showFiltersSheet = false) }
        loadDeck(filters)
    }

    fun openDetail(candidate: DiscoveryCandidate) = _uiState.update { it.copy(selectedDetailCandidate = candidate) }
    fun closeDetail() = _uiState.update { it.copy(selectedDetailCandidate = null) }
    fun dismissMatchCelebration() = _uiState.update { it.copy(matchCelebration = null) }
    fun dismissLimitBanner() = _uiState.update { it.copy(limitReachedMessage = null) }
    fun dismissStatusMessage() = _uiState.update { it.copy(statusMessage = null) }
    fun consumePaywallRequest() = _uiState.update { it.copy(openPaywallRequested = false) }

    companion object {
        fun factory(discoveryRepository: DiscoveryRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    DiscoveryViewModel(discoveryRepository) as T
            }
    }
}
