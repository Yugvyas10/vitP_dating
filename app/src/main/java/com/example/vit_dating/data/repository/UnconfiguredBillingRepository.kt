package com.example.vit_dating.data.repository

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.domain.model.EntitlementInfo
import com.example.vit_dating.domain.model.PurchaseVerificationResult
import com.example.vit_dating.domain.repository.BillingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class UnconfiguredBillingRepository : BillingRepository {
    override val entitlement: StateFlow<EntitlementInfo> =
        MutableStateFlow(EntitlementInfo()).asStateFlow()

    override suspend fun refreshEntitlement(): AppResult<EntitlementInfo> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun verifyAndPersistPurchase(
        productId: String,
        purchaseToken: String
    ): AppResult<PurchaseVerificationResult> =
        AppResult.Failure(UiError.BackendNotConfigured())

    override suspend fun deleteAccount(): AppResult<Unit> =
        AppResult.Failure(UiError.BackendNotConfigured())
}
