package com.example.vit_dating.data.dto

import com.example.vit_dating.domain.model.EntitlementInfo
import com.example.vit_dating.domain.model.EntitlementStatus
import com.example.vit_dating.domain.model.SubscriptionTier
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class EntitlementDto(
    @SerialName("user_id") val userId: String,
    val tier: String = "free",
    val status: String = "expired",
    @SerialName("product_id") val productId: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null
)

@Serializable
data class VerifyPurchaseRequestDto(
    val productId: String,
    val purchaseToken: String
)

@Serializable
data class VerifyPurchaseResponseDto(
    val tier: String = "free",
    val status: String = "expired",
    val expiresAt: String? = null,
    val shouldAcknowledge: Boolean = false
)

fun EntitlementDto.toDomain(): EntitlementInfo = EntitlementInfo(
    tier = SubscriptionTier.entries.firstOrNull { it.dbValue == tier } ?: SubscriptionTier.FREE,
    status = EntitlementStatus.entries.firstOrNull { it.dbValue == status } ?: EntitlementStatus.EXPIRED,
    productId = productId,
    expiresAtIso = expiresAt,
    isLocalPreview = false
)
