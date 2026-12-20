package com.example.vit_dating.domain.repository

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.domain.model.EntitlementInfo
import com.example.vit_dating.domain.model.PurchaseVerificationResult
import kotlinx.coroutines.flow.StateFlow

interface BillingRepository {
    val entitlement: StateFlow<EntitlementInfo>

    suspend fun refreshEntitlement(): AppResult<EntitlementInfo>

    suspend fun verifyAndPersistPurchase(
        productId: String,
        purchaseToken: String
    ): AppResult<PurchaseVerificationResult>

    suspend fun deleteAccount(): AppResult<Unit>
}
