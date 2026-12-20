package com.example.vit_dating.domain.model

enum class SubscriptionTier(val dbValue: String) {
    FREE("free"),
    VIT_PLUS("vit_plus")
}

enum class EntitlementStatus(val dbValue: String) {
    ACTIVE("active"),
    GRACE_PERIOD("grace_period"),
    EXPIRED("expired"),
    REVOKED("revoked")
}

data class EntitlementInfo(
    val tier: SubscriptionTier = SubscriptionTier.FREE,
    val status: EntitlementStatus = EntitlementStatus.EXPIRED,
    val productId: String? = null,
    val expiresAtIso: String? = null,
    val isLocalPreview: Boolean = false
) {
    val isVitPlusActive: Boolean
        get() = tier == SubscriptionTier.VIT_PLUS &&
            (status == EntitlementStatus.ACTIVE || status == EntitlementStatus.GRACE_PERIOD)
}

data class SubscriptionPlan(
    val productId: String,
    val offerToken: String,
    val title: String,
    val periodLabel: String,
    val formattedPrice: String,
    val badge: String? = null
)

data class PurchaseVerificationResult(
    val entitlement: EntitlementInfo,
    val shouldAcknowledge: Boolean
)
