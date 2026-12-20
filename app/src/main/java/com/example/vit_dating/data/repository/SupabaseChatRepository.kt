package com.example.vit_dating.data.repository

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.core.security.SafeLogger
import com.example.vit_dating.data.dto.DeviceTokenUpsertDto
import com.example.vit_dating.data.dto.MessageDto
import com.example.vit_dating.data.dto.MessageInsertDto
import com.example.vit_dating.data.dto.toDomain
import com.example.vit_dating.domain.model.ChatMessage
import com.example.vit_dating.domain.repository.ChatRepository
import com.example.vit_dating.domain.validation.MessageValidator
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupabaseChatRepository(
    private val client: SupabaseClient
) : ChatRepository {

    override fun observeMessages(matchId: String): Flow<List<ChatMessage>> = channelFlow {
        val currentUserId = client.auth.currentUserOrNull()?.id ?: return@channelFlow
        val state = MutableStateFlow<List<ChatMessage>>(emptyList())

        val initial = loadMessages(matchId)
        if (initial is AppResult.Success) {
            state.value = initial.data
            send(state.value)
        }

        val channel = client.realtime.channel("chat-$matchId")
        val inserts = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
            table = "messages"
            filter("match_id", FilterOperator.EQ, matchId)
        }
        val updates = channel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
            table = "messages"
            filter("match_id", FilterOperator.EQ, matchId)
        }

        val insertJob = launch {
            inserts.collect { action ->
                val message = action.decodeRecord<MessageDto>().toDomain(currentUserId)
                if (state.value.none { it.id == message.id }) {
                    state.value = (state.value + message).sortedBy { it.createdAtEpochMs }
                    send(state.value)
                }
            }
        }
        val updateJob = launch {
            updates.collect { action ->
                val updated = action.decodeRecord<MessageDto>().toDomain(currentUserId)
                state.value = state.value.map { if (it.id == updated.id) updated else it }
                send(state.value)
            }
        }

        runCatching { channel.subscribe() }.onFailure { error ->
            SafeLogger.w(TAG, "Realtime subscription failed: ${error::class.simpleName}")
        }

        awaitCloseCleanup(insertJob, updateJob) {
            runCatching { client.realtime.removeChannel(channel) }
        }
    }

    private suspend fun kotlinx.coroutines.channels.ProducerScope<*>.awaitCloseCleanup(
        vararg jobs: kotlinx.coroutines.Job,
        onClose: suspend () -> Unit
    ) {
        try {
            kotlinx.coroutines.awaitCancellation()
        } finally {
            jobs.forEach { it.cancel() }
            onClose()
        }
    }

    override suspend fun loadMessages(matchId: String): AppResult<List<ChatMessage>> = runCatching {
        val currentUserId = client.auth.currentUserOrNull()?.id
            ?: return@runCatching AppResult.Failure(UiError.Unauthorized())
        val rows = client.postgrest["messages"]
            .select {
                filter { eq("match_id", matchId) }
                order("created_at", Order.ASCENDING)
            }
            .decodeList<MessageDto>()
            .map { it.toDomain(currentUserId) }
        AppResult.Success(rows)
    }.getOrElse { error ->
        SafeLogger.w(TAG, "loadMessages failed: ${error::class.simpleName}")
        val msg = error.message.orEmpty()
        when {
            msg.contains("42501") || msg.contains("not authorized", ignoreCase = true) ||
                msg.contains("permission", ignoreCase = true) ->
                AppResult.Failure(UiError.Forbidden("You don't have permission to view this conversation."))
            else ->
                AppResult.Failure(UiError.Network("Could not load messages."))
        }
    }

    override suspend fun sendMessage(matchId: String, body: String): AppResult<ChatMessage> {
        val validBody = when (val result = MessageValidator.validate(body)) {
            is AppResult.Success -> result.data
            is AppResult.Failure -> return result
        }
        return runCatching {
            val currentUserId = client.auth.currentUserOrNull()?.id
                ?: return@runCatching AppResult.Failure(UiError.Unauthorized())
            val inserted = client.postgrest["messages"]
                .insert(
                    MessageInsertDto(
                        matchId = matchId,
                        senderId = currentUserId,
                        body = validBody
                    )
                ) {
                    select()
                }
                .decodeSingle<MessageDto>()
            AppResult.Success(inserted.toDomain(currentUserId))
        }.getOrElse { error ->
            SafeLogger.w(TAG, "sendMessage failed: ${error::class.simpleName}")
            val msg = error.message.orEmpty()
            when {
                msg.contains("42501") || msg.contains("not authorized", ignoreCase = true) ||
                    msg.contains("permission", ignoreCase = true) ->
                    AppResult.Failure(UiError.Forbidden("You can no longer message this match."))
                else ->
                    AppResult.Failure(UiError.Server("Message could not be sent. Tap to retry."))
            }
        }
    }

    override suspend fun markRead(matchId: String): AppResult<Unit> = runCatching {
        client.postgrest.rpc(
            function = "mark_messages_read",
            parameters = buildJsonObject { put("p_match_id", matchId) }
        )
        AppResult.Success(Unit)
    }.getOrElse {
        AppResult.Failure(UiError.Network("Could not update read receipt."))
    }

    override suspend fun registerFcmToken(token: String): AppResult<Unit> {
        val validToken = com.example.vit_dating.core.notifications.FcmTokenSyncManager
            .normalizeAndValidateToken(token)
            ?: return AppResult.Failure(UiError.Validation("Invalid device token format."))

        return runCatching {
            val currentUserId = client.auth.currentUserOrNull()?.id
                ?: return@runCatching AppResult.Failure(UiError.Unauthorized())
            client.postgrest["device_tokens"].upsert(
                value = DeviceTokenUpsertDto(
                    userId = currentUserId,
                    fcmToken = validToken,
                    platform = "android"
                )
            ) {
                onConflict = "fcm_token"
            }
            AppResult.Success(Unit)
        }.getOrElse { error ->
            // Never log the raw FCM token or exception payloads that may echo request bodies.
            SafeLogger.w(TAG, "registerFcmToken failed: ${error::class.simpleName}")
            AppResult.Failure(UiError.Server("Could not register notification token."))
        }
    }

    override suspend fun unregisterFcmToken(token: String): AppResult<Unit> {
        val validToken = com.example.vit_dating.core.notifications.FcmTokenSyncManager
            .normalizeAndValidateToken(token)
            ?: return AppResult.Success(Unit)

        return runCatching {
            val currentUserId = client.auth.currentUserOrNull()?.id
                ?: return@runCatching AppResult.Failure(UiError.Unauthorized())
            client.postgrest["device_tokens"].delete {
                filter {
                    eq("user_id", currentUserId)
                    eq("fcm_token", validToken)
                }
            }
            AppResult.Success(Unit)
        }.getOrElse { error ->
            SafeLogger.w(TAG, "unregisterFcmToken failed: ${error::class.simpleName}")
            AppResult.Failure(UiError.Server("Could not remove notification token."))
        }
    }

    private companion object {
        const val TAG = "SupabaseChatRepo"
    }
}
