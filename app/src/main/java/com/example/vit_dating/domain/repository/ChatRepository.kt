package com.example.vit_dating.domain.repository

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.domain.model.ChatMessage
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun observeMessages(matchId: String): Flow<List<ChatMessage>>

    suspend fun loadMessages(matchId: String): AppResult<List<ChatMessage>>

    suspend fun sendMessage(matchId: String, body: String): AppResult<ChatMessage>

    suspend fun markRead(matchId: String): AppResult<Unit>

    suspend fun registerFcmToken(token: String): AppResult<Unit>

    suspend fun unregisterFcmToken(token: String): AppResult<Unit>
}
