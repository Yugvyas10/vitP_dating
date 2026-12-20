package com.example.vit_dating.data.repository

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.core.security.SafeLogger
import com.example.vit_dating.data.dto.EntitlementDto
import com.example.vit_dating.data.dto.VerifyPurchaseRequestDto
import com.example.vit_dating.data.dto.VerifyPurchaseResponseDto
import com.example.vit_dating.data.dto.toDomain
import com.example.vit_dating.domain.model.EntitlementInfo
import com.example.vit_dating.domain.model.EntitlementStatus
import com.example.vit_dating.domain.model.PurchaseVerificationResult
import com.example.vit_dating.domain.model.SubscriptionTier
import com.example.vit_dating.domain.repository.BillingRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.postgrest
import io.ktor.client.call.body
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Server-authoritative billing & entitlement repository.
 * Client NEVER writes directly to `entitlements`; all mutations go through Edge Functions.
 */
class SupabaseBillingRepository(
    private val client: SupabaseClient
) : BillingRepository {

    private val _entitlement = MutableStateFlow(EntitlementInfo())
    override val entitlement: StateFlow<EntitlementInfo> = _entitlement.asStateFlow()

    override suspend fun refreshEntitlement(): AppResult<EntitlementInfo> = runCatching {
        val userId = client.auth.currentUserOrNull()?.id
            ?: return@runCatching AppResult.Failure(UiError.Unauthorized())

        val dto = client.postgrest["entitlements"]
            .select {
                filter { eq("user_id", userId) }
            }
            .decodeSingleOrNull<EntitlementDto>()

        val info = dto?.toDomain() ?: EntitlementInfo()
        _entitlement.value = info
        AppResult.Success(info)
    }.getOrElse { error ->
        SafeLogger.w(TAG, "refreshEntitlement failed", error)
        AppResult.Failure(UiError.Network("Could not check membership status."))
    }

    override suspend fun verifyAndPersistPurchase(
        productId: String,
        purchaseToken: String
    ): AppResult<PurchaseVerificationResult> = runCatching {
        val response = client.functions.invoke(
            function = "verify-play-purchase",
            body = VerifyPurchaseRequestDto(productId = productId, purchaseToken = purchaseToken)
        )
        val payload = response.body<VerifyPurchaseResponseDto>()
        val info = EntitlementInfo(
            tier = SubscriptionTier.entries.firstOrNull { it.dbValue == payload.tier } ?: SubscriptionTier.FREE,
            status = EntitlementStatus.entries.firstOrNull { it.dbValue == payload.status } ?: EntitlementStatus.EXPIRED,
            productId = productId,
            expiresAtIso = payload.expiresAt,
            isLocalPreview = false
        )
        _entitlement.value = info
        AppResult.Success(
            PurchaseVerificationResult(
                entitlement = info,
                shouldAcknowledge = payload.shouldAcknowledge
            )
        )
    }.getOrElse { error ->
        SafeLogger.w(TAG, "verifyAndPersistPurchase failed", error)
        AppResult.Failure(UiError.Server("Could not verify purchase with server. It will retry automatically."))
    }

    override suspend fun deleteAccount(): AppResult<Unit> = runCatching {
        client.functions.invoke(function = "delete-account")
        client.auth.signOut()
        _entitlement.value = EntitlementInfo()
        AppResult.Success(Unit)
    }.getOrElse { error ->
        SafeLogger.w(TAG, "deleteAccount failed", error)
        AppResult.Failure(UiError.Server("Could not delete account right now. Please try again."))
    }

    private companion object {
        const val TAG = "SupabaseBillingRepo"
    }
}
