package com.example.vit_dating.data.dto

import com.example.vit_dating.domain.model.ChatMessage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

@Serializable
data class MessageDto(
    val id: String,
    @SerialName("match_id") val matchId: String,
    @SerialName("sender_id") val senderId: String,
    val body: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("read_at") val readAt: String? = null
)

@Serializable
data class MessageInsertDto(
    @SerialName("match_id") val matchId: String,
    @SerialName("sender_id") val senderId: String,
    val body: String
)

@Serializable
data class DeviceTokenUpsertDto(
    @SerialName("user_id") val userId: String,
    @SerialName("fcm_token") val fcmToken: String,
    val platform: String = "android"
)

fun MessageDto.toDomain(currentUserId: String): ChatMessage = ChatMessage(
    id = id,
    matchId = matchId,
    senderId = senderId,
    body = body,
    createdAtEpochMs = parseIsoTimestampMillis(createdAt),
    readAtEpochMs = readAt?.let(::parseIsoTimestampMillis),
    isMine = senderId == currentUserId
)

/**
 * API 24-safe ISO-8601 UTC timestamp parser for Supabase timestamptz strings.
 */
fun parseIsoTimestampMillis(iso: String): Long {
    val trimmed = iso.trim()
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'"
    )
    for (pattern in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.parse(trimmed)?.time
        }.getOrNull()
        if (parsed != null) return parsed
    }
    return System.currentTimeMillis()
}
