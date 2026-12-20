package com.example.vit_dating.data.repository

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.domain.model.ChatMessage
import com.example.vit_dating.domain.model.MessageDeliveryStatus
import com.example.vit_dating.domain.repository.ChatRepository
import com.example.vit_dating.domain.validation.MessageValidator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * Debug-only local preview chat repository for testing conversations offline.
 * Never wired in release builds (see AppConfig.dataSourceMode).
 */
class LocalPreviewChatRepository : ChatRepository {
    private val threads = MutableStateFlow<Map<String, List<ChatMessage>>>(
        mapOf(
            "preview-match-seed" to listOf(
                ChatMessage(
                    id = "seed-msg-1",
                    matchId = "preview-match-seed",
                    senderId = "seed_ishita",
                    body = "Hey! Saw you're also at Bibwewadi campus.",
                    createdAtEpochMs = System.currentTimeMillis() - 7_200_000L,
                    readAtEpochMs = System.currentTimeMillis() - 7_000_000L,
                    isMine = false
                ),
                ChatMessage(
                    id = "seed-msg-2",
                    matchId = "preview-match-seed",
                    senderId = "preview-user-local",
                    body = "Yep! Surviving OS labs one coffee at a time.",
                    createdAtEpochMs = System.currentTimeMillis() - 5_400_000L,
                    readAtEpochMs = System.currentTimeMillis() - 5_000_000L,
                    isMine = true
                ),
                ChatMessage(
                    id = "seed-msg-3",
                    matchId = "preview-match-seed",
                    senderId = "seed_ishita",
                    body = "Vohra chai after OS lab?",
                    createdAtEpochMs = System.currentTimeMillis() - 3_600_000L,
                    isMine = false
                )
            )
        )
    )

    override fun observeMessages(matchId: String): Flow<List<ChatMessage>> =
        threads.map { map -> map[matchId].orEmpty() }

    override suspend fun loadMessages(matchId: String): AppResult<List<ChatMessage>> =
        AppResult.Success(threads.value[matchId].orEmpty())

    override suspend fun sendMessage(matchId: String, body: String): AppResult<ChatMessage> {
        val validBody = when (val result = MessageValidator.validate(body)) {
            is AppResult.Success -> result.data
            is AppResult.Failure -> return result
        }
        delay(120)
        val message = ChatMessage(
            id = "local-${UUID.randomUUID().toString().take(8)}",
            matchId = matchId,
            senderId = "preview-user-local",
            body = validBody,
            createdAtEpochMs = System.currentTimeMillis(),
            isMine = true,
            status = MessageDeliveryStatus.SENT
        )
        val current = threads.value.toMutableMap()
        current[matchId] = current[matchId].orEmpty() + message
        threads.value = current
        return AppResult.Success(message)
    }

    override suspend fun markRead(matchId: String): AppResult<Unit> {
        val now = System.currentTimeMillis()
        val current = threads.value.toMutableMap()
        val list = current[matchId] ?: return AppResult.Success(Unit)
        current[matchId] = list.map { msg ->
            if (!msg.isMine && msg.readAtEpochMs == null) msg.copy(readAtEpochMs = now) else msg
        }
        threads.value = current
        return AppResult.Success(Unit)
    }

    override suspend fun registerFcmToken(token: String): AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun unregisterFcmToken(token: String): AppResult<Unit> = AppResult.Success(Unit)
}
