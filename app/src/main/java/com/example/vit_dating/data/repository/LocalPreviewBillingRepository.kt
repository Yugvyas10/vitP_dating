package com.example.vit_dating.data.repository

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.domain.model.EntitlementInfo
import com.example.vit_dating.domain.model.EntitlementStatus
import com.example.vit_dating.domain.model.PurchaseVerificationResult
import com.example.vit_dating.domain.model.SubscriptionTier
import com.example.vit_dating.domain.repository.BillingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Debug-only local preview billing repository.
 * Always remains on FREE tier — NEVER grants fake client-side premium entitlements.
 */
class LocalPreviewBillingRepository : BillingRepository {
    private val _entitlement = MutableStateFlow(
        EntitlementInfo(
            tier = SubscriptionTier.FREE,
            status = EntitlementStatus.EXPIRED,
            isLocalPreview = true
        )
    )
    override val entitlement: StateFlow<EntitlementInfo> = _entitlement.asStateFlow()

    override suspend fun refreshEntitlement(): AppResult<EntitlementInfo> =
        AppResult.Success(_entitlement.value)

    override suspend fun verifyAndPersistPurchase(
        productId: String,
        purchaseToken: String
    ): AppResult<PurchaseVerificationResult> =
        AppResult.Failure(
            UiError.BackendNotConfigured(
                "Premium verification requires a configured Supabase backend and Play Console product IDs."
            )
        )

    override suspend fun deleteAccount(): AppResult<Unit> = AppResult.Success(Unit)
}
