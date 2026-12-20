package com.example.vit_dating.domain.model

enum class MessageDeliveryStatus {
    SENDING,
    SENT,
    FAILED
}

data class ChatMessage(
    val id: String,
    val matchId: String,
    val senderId: String,
    val body: String,
    val createdAtEpochMs: Long,
    val readAtEpochMs: Long? = null,
    val isMine: Boolean,
    val status: MessageDeliveryStatus = MessageDeliveryStatus.SENT
)
