package com.example.vit_dating.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.domain.model.ChatMessage
import com.example.vit_dating.domain.model.MessageDeliveryStatus
import com.example.vit_dating.domain.repository.ChatRepository
import com.example.vit_dating.domain.repository.DiscoveryRepository
import com.example.vit_dating.domain.validation.MessageValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ChatUiState(
    val matchId: String = "",
    val matchName: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val composerText: String = "",
    val errorMessage: String? = null,
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    val isUnmatched: Boolean = false
)

class ChatViewModel(
    private val matchId: String,
    private val matchName: String,
    private val chatRepository: ChatRepository,
    private val discoveryRepository: DiscoveryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState(matchId = matchId, matchName = matchName))
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val initial = chatRepository.loadMessages(matchId)
            when (initial) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        val localOnly = state.messages.filter {
                            (it.status == MessageDeliveryStatus.FAILED || it.status == MessageDeliveryStatus.SENDING) &&
                                initial.data.none { remote -> remote.id == it.id }
                        }
                        state.copy(
                            messages = (initial.data + localOnly).sortedBy { it.createdAtEpochMs },
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                    if (chatRepository.markRead(matchId) is AppResult.Success) {
                        discoveryRepository.markMatchReadLocally(matchId)
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = initial.error.message
                        )
                    }
                    if (initial.error is UiError.Unauthorized || initial.error is UiError.Forbidden) {
                        return@launch
                    }
                }
            }

            chatRepository.observeMessages(matchId).collect { list ->
                _uiState.update { state ->
                    val localOnly = state.messages.filter {
                        (it.status == MessageDeliveryStatus.FAILED || it.status == MessageDeliveryStatus.SENDING) &&
                            list.none { remote -> remote.id == it.id }
                    }
                    state.copy(
                        messages = (list + localOnly).sortedBy { it.createdAtEpochMs },
                        isLoading = false
                    )
                }
            }
        }
    }

    fun onComposerChanged(value: String) {
        _uiState.update {
            it.copy(
                composerText = value.take(MessageValidator.MAX_MESSAGE_LENGTH + 1),
                errorMessage = null
            )
        }
    }

    fun sendMessage() {
        val raw = _uiState.value.composerText
        val validBody = when (val validation = MessageValidator.validate(raw)) {
            is AppResult.Success -> validation.data
            is AppResult.Failure -> {
                _uiState.update { it.copy(errorMessage = validation.error.message) }
                return
            }
        }
        _uiState.update { it.copy(composerText = "", errorMessage = null) }
        dispatchMessage(validBody, retryId = null)
    }

    fun retryMessage(message: ChatMessage) {
        if (message.status != MessageDeliveryStatus.FAILED) return
        dispatchMessage(message.body, retryId = message.id)
    }

    private fun dispatchMessage(body: String, retryId: String?) {
        val tempId = retryId ?: "pending-${UUID.randomUUID().toString().take(8)}"
        val optimistic = ChatMessage(
            id = tempId,
            matchId = matchId,
            senderId = "me",
            body = body,
            createdAtEpochMs = System.currentTimeMillis(),
            isMine = true,
            status = MessageDeliveryStatus.SENDING
        )
        _uiState.update { state ->
            val withoutOld = state.messages.filterNot { it.id == tempId }
            state.copy(messages = withoutOld + optimistic, isSending = true, errorMessage = null)
        }

        viewModelScope.launch {
            when (val result = chatRepository.sendMessage(matchId, body)) {
                is AppResult.Success -> {
                    val sent = result.data
                    _uiState.update { state ->
                        val cleaned = state.messages.filterNot { it.id == tempId || it.id == sent.id }
                        state.copy(
                            messages = (cleaned + sent).sortedBy { it.createdAtEpochMs },
                            isSending = false
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update { state ->
                        val updated = state.messages.map {
                            if (it.id == tempId) it.copy(status = MessageDeliveryStatus.FAILED) else it
                        }
                        state.copy(
                            messages = updated,
                            isSending = false,
                            errorMessage = result.error.message
                        )
                    }
                }
            }
        }
    }

    fun unmatch() {
        viewModelScope.launch {
            when (val result = discoveryRepository.unmatch(matchId)) {
                is AppResult.Success -> _uiState.update { it.copy(isUnmatched = true) }
                is AppResult.Failure -> _uiState.update { it.copy(errorMessage = result.error.message) }
            }
        }
    }

    companion object {
        fun factory(
            matchId: String,
            matchName: String,
            chatRepository: ChatRepository,
            discoveryRepository: DiscoveryRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ChatViewModel(matchId, matchName, chatRepository, discoveryRepository) as T
        }
    }
}
