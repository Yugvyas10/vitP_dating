package com.example.vit_dating.data.repository

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.domain.model.ChatMessage
import com.example.vit_dating.domain.repository.ChatRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class UnconfiguredChatRepository : ChatRepository {
    override fun observeMessages(matchId: String): Flow<List<ChatMessage>> = flowOf(emptyList())

    override suspend fun loadMessages(matchId: String): AppResult<List<ChatMessage>> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun sendMessage(matchId: String, body: String): AppResult<ChatMessage> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun markRead(matchId: String): AppResult<Unit> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun registerFcmToken(token: String): AppResult<Unit> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun unregisterFcmToken(token: String): AppResult<Unit> =
        AppResult.Failure(UiError.BackendNotConfigured())
}
